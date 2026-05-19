package com.tini3d.module.order.event;

import com.tini3d.module.order.dto.OrderResponse;

/**
 * Fired sau khi `OrderService.create()` COMMIT thành công.
 * Listener (xem `module/notification/.../WebSocketOrderListener`) broadcast qua STOMP.
 */
public record OrderPlacedEvent(OrderResponse order) {}
