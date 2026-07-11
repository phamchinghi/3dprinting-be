package com.tuni3d.module.order.repository;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.module.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByOrderNumber(String orderNumber);

    boolean existsByOrderNumber(String orderNumber);

    // User-scoped list: dùng cho GET /api/orders (user xem đơn của mình)
    Page<Order> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    // ── Dashboard aggregates (P1-8) ──────────────────────────────────────────
    long countByStatus(OrderStatus status);

    /**
     * Tổng doanh thu = SUM(total) trừ đơn CANCELLED. Trả 0 nếu không có đơn nào (COALESCE).
     */
    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.status <> com.tuni3d.common.enums.OrderStatus.CANCELLED")
    long sumRevenue();
}
