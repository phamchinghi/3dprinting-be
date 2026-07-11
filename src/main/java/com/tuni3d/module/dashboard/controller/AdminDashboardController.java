package com.tuni3d.module.dashboard.controller;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.module.dashboard.dto.DashboardStatsResponse;
import com.tuni3d.module.dashboard.service.DashboardService;
import com.tuni3d.module.order.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Dashboard (Admin)", description = "Aggregate stats cho admin dashboard — ROLE_ADMIN hoặc SUPERADMIN")
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
public class AdminDashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Aggregate stats: orders, revenue (trừ CANCELLED), users, products active, blog posts")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getStats()));
    }

    @Operation(summary = "N đơn gần nhất (clamp 1-50, default 5) — full OrderResponse với items snapshot")
    @GetMapping("/recent-orders")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> recentOrders(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getRecentOrders(limit)));
    }

    @Operation(summary = "Map status → count cho cả 5 status (PENDING/CONFIRMED/SHIPPED/DELIVERED/CANCELLED)")
    @GetMapping("/orders-by-status")
    public ResponseEntity<ApiResponse<Map<OrderStatus, Long>>> ordersByStatus() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getOrdersByStatus()));
    }
}
