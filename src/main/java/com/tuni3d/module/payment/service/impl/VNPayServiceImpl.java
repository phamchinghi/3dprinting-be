package com.tuni3d.module.payment.service.impl;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.exception.AppException;
import com.tuni3d.common.exception.ErrorCode;
import com.tuni3d.module.order.entity.Order;
import com.tuni3d.module.order.repository.OrderRepository;
import com.tuni3d.module.payment.dto.CreatePaymentRequest;
import com.tuni3d.module.payment.dto.PaymentUrlResponse;
import com.tuni3d.module.payment.service.VNPayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * P3-2: VNPay implementation theo spec https://sandbox.vnpayment.vn/apis/docs/.
 * KHÔNG có request được sent thật trong tests vì cần TMN_CODE / HASH_SECRET sandbox
 * — xem noted.md. Code tạo URL + verify signature đúng spec, sẵn sàng prod khi credentials
 * được set qua env vars.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class VNPayServiceImpl implements VNPayService {

    private static final DateTimeFormatter VNPAY_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final OrderRepository orderRepository;

    @Value("${app.payment.vnpay.tmn-code:}")    private String tmnCode;
    @Value("${app.payment.vnpay.hash-secret:}") private String hashSecret;
    @Value("${app.payment.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String payUrl;
    @Value("${app.payment.vnpay.return-url:http://localhost:5173/payment/return}")
    private String defaultReturnUrl;

    @Override
    public PaymentUrlResponse createPaymentUrl(CreatePaymentRequest request, String clientIp) {
        if (tmnCode == null || tmnCode.isBlank() || hashSecret == null || hashSecret.isBlank()) {
            // Production check — không cho phép payment khi credentials chưa cấu hình
            throw new AppException(ErrorCode.INTERNAL_ERROR);
        }
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        // VNPay required params — TreeMap auto-sort key alphabetically (signature requirement)
        Map<String, String> params = new TreeMap<>();
        String txnRef = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String createDate = LocalDateTime.now(VN_ZONE).format(VNPAY_DATE_FMT);

        params.put("vnp_Version",    "2.1.0");
        params.put("vnp_Command",    "pay");
        params.put("vnp_TmnCode",    tmnCode);
        params.put("vnp_Amount",     String.valueOf(order.getTotal() * 100)); // VNPay: amount × 100
        params.put("vnp_CurrCode",   "VND");
        params.put("vnp_TxnRef",     txnRef);
        params.put("vnp_OrderInfo",  "Thanh toan don hang " + order.getOrderNumber());
        params.put("vnp_OrderType",  "other");
        params.put("vnp_Locale",     "vn");
        params.put("vnp_ReturnUrl",  request.getReturnUrl() != null ? request.getReturnUrl() : defaultReturnUrl);
        params.put("vnp_IpAddr",     clientIp != null ? clientIp : "127.0.0.1");
        params.put("vnp_CreateDate", createDate);

        String hashData = buildHashData(params);
        String secureHash = hmacSha512(hashSecret, hashData);
        String query = buildQueryString(params) + "&vnp_SecureHash=" + secureHash;

        return PaymentUrlResponse.builder()
                .paymentUrl(payUrl + "?" + query)
                .txnRef(txnRef)
                .gateway("VNPAY")
                .build();
    }

    @Override
    public Map<String, String> handleIpn(Map<String, String> params) {
        // VERIFY signature
        String receivedHash = params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");
        TreeMap<String, String> sorted = new TreeMap<>(params);
        String computedHash = hmacSha512(hashSecret, buildHashData(sorted));
        if (!computedHash.equalsIgnoreCase(receivedHash)) {
            return Map.of("RspCode", "97", "Message", "Invalid signature");
        }

        // VNPay: vnp_ResponseCode "00" = success, "24" = user cancel
        String responseCode = params.get("vnp_ResponseCode");
        String orderInfo = params.get("vnp_OrderInfo");   // "Thanh toan don hang <orderNumber>"
        String orderNumber = orderInfo != null && orderInfo.contains(" ") ?
                orderInfo.substring(orderInfo.lastIndexOf(' ') + 1) : null;
        if (orderNumber == null) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }
        Order order = orderRepository.findByOrderNumber(orderNumber).orElse(null);
        if (order == null) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }

        if ("00".equals(responseCode)) {
            // Idempotent: nếu đã CONFIRMED hoặc xa hơn thì không downgrade
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CONFIRMED);
                orderRepository.save(order);
            }
            return Map.of("RspCode", "00", "Message", "Confirm Success");
        }
        // Khác success → đánh dấu CANCELLED (nếu chưa terminal)
        if (order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.CANCELLED);
            orderRepository.save(order);
        }
        return Map.of("RspCode", "00", "Message", "Confirm Success");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static String buildHashData(Map<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder();
        sortedParams.forEach((k, v) -> {
            if (v != null && !v.isEmpty()) {
                if (sb.length() > 0) sb.append('&');
                sb.append(URLEncoder.encode(k, StandardCharsets.US_ASCII))
                  .append('=')
                  .append(URLEncoder.encode(v, StandardCharsets.US_ASCII));
            }
        });
        return sb.toString();
    }

    private static String buildQueryString(Map<String, String> sortedParams) {
        // Same as hashData per VNPay spec — they encode tham số rồi hash result.
        return buildHashData(new LinkedHashMap<>(sortedParams));
    }

    private static String hmacSha512(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.error("HMAC-SHA512 failed", e);
            throw new AppException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
