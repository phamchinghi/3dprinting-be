package com.tuni3d.module.order.service;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.order.dto.CreateOrderRequest;
import com.tuni3d.module.order.dto.OrderResponse;

import java.time.LocalDate;
import java.util.UUID;

public interface OrderService {

    // ── Public / authenticated user ──────────────────────────────────────────

    /** Tạo order; userId null = guest checkout */
    OrderResponse create(UUID userId, CreateOrderRequest request);

    /** List đơn của user đang đăng nhập (own-orders) */
    PageResponse<OrderResponse> listMine(UUID userId, int page, int size);

    /** Chi tiết đơn — chỉ owner mới xem được (ngoại trừ admin trong AdminOrderService) */
    OrderResponse getMine(UUID userId, UUID orderId);

    // ── Admin ────────────────────────────────────────────────────────────────

    PageResponse<OrderResponse> listAll(int page, int size, OrderStatus status, LocalDate fromDate, LocalDate toDate);

    OrderResponse getById(UUID id);

    OrderResponse updateStatus(UUID id, OrderStatus status);

    void delete(UUID id);
}
