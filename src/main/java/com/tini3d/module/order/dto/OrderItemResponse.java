package com.tini3d.module.order.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class OrderItemResponse {

    private UUID id;
    private UUID productId;        // null nếu product đã bị xóa (snapshot pattern)
    private String productName;
    private String productEmoji;
    private int quantity;
    private long unitPrice;
    private long subtotal;
}
