package com.tuni3d.module.notification.listener;

import com.tuni3d.module.order.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * P4-2: Broadcast order events qua STOMP. Admin FE subscribe `/topic/orders` để nhận
 * OrderResponse payload realtime khi user đặt hàng (kể cả guest checkout).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketOrderListener {

    private final SimpMessagingTemplate messaging;

    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        try {
            messaging.convertAndSend("/topic/orders", event.order());
        } catch (Exception e) {
            // WebSocket failure không được break order creation flow — chỉ log.
            log.warn("WebSocket broadcast /topic/orders failed: {}", e.getMessage());
        }
    }
}
