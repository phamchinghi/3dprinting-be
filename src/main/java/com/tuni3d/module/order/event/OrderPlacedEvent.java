package com.tuni3d.module.order.event;

import com.tuni3d.module.order.dto.OrderResponse;

/**
 * Fired sau khi `OrderService.create()` COMMIT thành công.
 * Listener (xem `module/notification/.../WebSocketOrderListener`) broadcast qua STOMP.
 */
public record OrderPlacedEvent(OrderResponse order) {}
