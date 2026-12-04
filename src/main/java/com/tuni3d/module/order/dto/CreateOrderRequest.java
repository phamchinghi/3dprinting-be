package com.tuni3d.module.order.dto;

import com.tuni3d.common.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CreateOrderRequest {

    @NotEmpty(message = "items must not be empty")
    @Valid
    private List<CreateOrderItemRequest> items;

    @NotNull(message = "shipping is required")
    @Valid
    private CreateOrderShippingRequest shipping;

    // Optional — đặt hàng không thanh toán online; mặc định COD (admin xác nhận qua điện thoại)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    private String note;     // optional
}
