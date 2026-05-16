package com.tini3d.module.order.controller;

import com.tini3d.common.response.ApiResponse;
import com.tini3d.common.response.PageResponse;
import com.tini3d.common.util.SecurityUtil;
import com.tini3d.module.order.dto.CreateOrderRequest;
import com.tini3d.module.order.dto.OrderResponse;
import com.tini3d.module.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Order", description = "Public + user-scoped order endpoints (POST cho phép guest checkout)")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "Place order — guest checkout allowed; nếu có Bearer token sẽ gán userId từ JWT")
    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> create(@Valid @RequestBody CreateOrderRequest request) {
        UUID userId = SecurityUtil.currentUserIdOptional().orElse(null);
        OrderResponse body = orderService.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Order created", body));
    }

    @Operation(summary = "List my orders — chỉ trả đơn của user đang đăng nhập, sắp xếp createdAt DESC")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> listMine(
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = SecurityUtil.currentUserId();
        return ResponseEntity.ok(ApiResponse.success(orderService.listMine(userId, page, size)));
    }

    @Operation(summary = "Get my order by id — chỉ chủ đơn xem được (403 nếu không phải owner)")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getMine(@PathVariable UUID id) {
        UUID userId = SecurityUtil.currentUserId();
        return ResponseEntity.ok(ApiResponse.success(orderService.getMine(userId, id)));
    }
}
