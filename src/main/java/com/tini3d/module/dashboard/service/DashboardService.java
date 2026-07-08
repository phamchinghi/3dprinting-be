package com.tini3d.module.dashboard.service;

import com.tini3d.common.enums.OrderStatus;
import com.tini3d.module.dashboard.dto.DashboardStatsResponse;
import com.tini3d.module.order.dto.OrderResponse;

import java.util.List;
import java.util.Map;

public interface DashboardService {

    /** Aggregate counts: tổng orders, revenue (trừ CANCELLED), users, products active, blog posts. */
    DashboardStatsResponse getStats();

    /** N đơn gần nhất, sort createdAt DESC. */
    List<OrderResponse> getRecentOrders(int limit);

    /** Map status → count cho cả 5 status (kể cả 0). */
    Map<OrderStatus, Long> getOrdersByStatus();
}
