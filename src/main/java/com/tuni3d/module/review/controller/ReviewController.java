package com.tuni3d.module.review.controller;

import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.common.util.SecurityUtil;
import com.tuni3d.module.review.dto.MyReviewStatusResponse;
import com.tuni3d.module.review.dto.ReviewRequest;
import com.tuni3d.module.review.dto.ReviewResponse;
import com.tuni3d.module.review.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Review", description = "Đánh giá sản phẩm — chỉ user đã mua (đơn DELIVERED) mới được viết")
@RestController
@RequestMapping("/api/products/{slug}/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "List reviews của 1 product — public, sort createdAt DESC")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> list(
            @PathVariable String slug,
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.listByProductSlug(slug, page, size)));
    }

    @Operation(summary = "Trạng thái review của user đang đăng nhập cho product này (đã mua? đã review chưa?)")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MyReviewStatusResponse>> myStatus(@PathVariable String slug) {
        UUID userId = SecurityUtil.currentUserId();
        return ResponseEntity.ok(ApiResponse.success(reviewService.getMyStatus(slug, userId)));
    }

    @Operation(summary = "Viết review mới — 403 nếu chưa mua (DELIVERED), 409 nếu đã review rồi")
    @PostMapping
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @PathVariable String slug, @Valid @RequestBody ReviewRequest request) {
        UUID userId = SecurityUtil.currentUserId();
        ReviewResponse body = reviewService.create(slug, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Review created", body));
    }

    @Operation(summary = "Sửa review của chính mình")
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<ReviewResponse>> updateMine(
            @PathVariable String slug, @Valid @RequestBody ReviewRequest request) {
        UUID userId = SecurityUtil.currentUserId();
        return ResponseEntity.ok(ApiResponse.success("Review updated", reviewService.updateMine(slug, userId, request)));
    }

    @Operation(summary = "Xóa review của chính mình")
    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deleteMine(@PathVariable String slug) {
        UUID userId = SecurityUtil.currentUserId();
        reviewService.deleteMine(slug, userId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }
}
