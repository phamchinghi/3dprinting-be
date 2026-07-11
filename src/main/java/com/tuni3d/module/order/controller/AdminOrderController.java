package com.tuni3d.module.order.controller;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.order.dto.OrderResponse;
import com.tuni3d.module.order.dto.UpdateOrderStatusRequest;
import com.tuni3d.module.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@Tag(name = "Order (Admin)", description = "Quản lý đơn hàng — ROLE_ADMIN hoặc ROLE_SUPERADMIN")
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "List all orders — filter status + date range; paginated; sort createdAt DESC")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> list(
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.listAll(page, size, status, fromDate, toDate)));
    }

    @Operation(summary = "Get order by id (admin sees any order)")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getById(id)));
    }

    @Operation(summary = "Update order status — DELIVERED/CANCELLED là terminal, không revert được")
    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateStatus(id, request.getStatus())));
    }

    @Operation(summary = "Delete order — hard delete (order_shipping + order_items CASCADE)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        orderService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Order deleted", null));
    }
}
