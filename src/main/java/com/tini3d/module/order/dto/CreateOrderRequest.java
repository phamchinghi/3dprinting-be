package com.tini3d.module.order.dto;

import com.tini3d.common.enums.PaymentMethod;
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

    @NotNull(message = "paymentMethod is required")
    private PaymentMethod paymentMethod;

    private String note;     // optional
}
