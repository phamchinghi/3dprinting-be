package com.tuni3d.module.payment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CreatePaymentRequest {

    @NotNull
    private UUID orderId;

    /** Returns URL FE redirect tới sau khi VNPay xử lý xong. Optional — default từ config. */
    private String returnUrl;
}
