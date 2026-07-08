package com.tini3d.module.payment.service;

import com.tini3d.module.payment.dto.CreatePaymentRequest;
import com.tini3d.module.payment.dto.PaymentUrlResponse;

import java.util.Map;

public interface VNPayService {

    /** Build VNPay URL với HMAC-SHA512 signature. */
    PaymentUrlResponse createPaymentUrl(CreatePaymentRequest request, String clientIp);

    /**
     * Verify IPN callback signature + update Order.status nếu thành công.
     * Trả response code per VNPay spec ({@code RspCode}+{@code Message}).
     */
    Map<String, String> handleIpn(Map<String, String> params);
}
