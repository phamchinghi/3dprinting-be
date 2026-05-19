package com.tini3d.module.payment.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentUrlResponse {

    /** URL FE redirect user tới — VNPay payment page hoặc MoMo deeplink. */
    private String paymentUrl;

    /** Mã giao dịch nội bộ — FE log để tracking. */
    private String txnRef;

    /** Gateway: VNPAY · MOMO · ZALOPAY */
    private String gateway;
}
