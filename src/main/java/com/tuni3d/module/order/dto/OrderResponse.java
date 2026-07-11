package com.tuni3d.module.order.dto;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.enums.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class OrderResponse {

    private UUID id;
    private String orderNumber;
    private UUID userId;                  // null cho guest checkout
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private long subtotal;
    private long shippingFee;
    private long total;
    private String note;
    private OrderShippingResponse shipping;
    private List<OrderItemResponse> items;
    private Instant createdAt;
}
