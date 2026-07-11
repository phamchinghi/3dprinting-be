package com.tuni3d.module.payment.controller;

import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.module.payment.dto.CreatePaymentRequest;
import com.tuni3d.module.payment.dto.PaymentUrlResponse;
import com.tuni3d.module.payment.service.VNPayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "Payment", description = "Payment gateway integrations — VNPay (P3-2). MoMo/ZaloPay pending — xem noted.md")
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final VNPayService vnPayService;

    @Operation(summary = "Create VNPay payment URL từ orderId — FE redirect user tới `paymentUrl`")
    @PostMapping("/vnpay/create")
    public ResponseEntity<ApiResponse<PaymentUrlResponse>> createVNPay(
            @Valid @RequestBody CreatePaymentRequest request,
            HttpServletRequest httpReq) {
        String ip = extractClientIp(httpReq);
        return ResponseEntity.ok(ApiResponse.success("Payment URL created",
                vnPayService.createPaymentUrl(request, ip)));
    }

    @Operation(summary = "VNPay IPN callback — server-to-server, verify signature + update order status. Public endpoint.")
    @GetMapping("/vnpay/ipn")
    public Map<String, String> ipnVNPay(HttpServletRequest req) {
        Map<String, String> params = new HashMap<>();
        Enumeration<String> names = req.getParameterNames();
        while (names.hasMoreElements()) {
            String n = names.nextElement();
            params.put(n, req.getParameter(n));
        }
        return vnPayService.handleIpn(params);
    }

    private static String extractClientIp(HttpServletRequest req) {
        String h = req.getHeader("X-Forwarded-For");
        if (h != null && !h.isBlank()) return h.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
