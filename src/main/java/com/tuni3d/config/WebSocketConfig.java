package com.tuni3d.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * P4-2: STOMP over WebSocket. Admin frontend subscribe `/topic/orders` để nhận order
 * mới broadcast realtime. Server gửi qua `SimpMessagingTemplate.convertAndSend()`.
 *
 * SECURITY note: hiện chưa enforce JWT trên WebSocket handshake — đủ cho admin trang
 * private network. Production cần thêm `ChannelInterceptor` parse Authorization header
 * trong CONNECT frame (xem noted.md P4-2).
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Simple in-memory broker — đủ cho single instance. Multi-instance dùng external broker
        // (Redis pub/sub hoặc RabbitMQ STOMP relay) — out of scope hiện tại.
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // SockJS fallback cho browser cũ không hỗ trợ native WebSocket.
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:*")
                .withSockJS();
    }
}
