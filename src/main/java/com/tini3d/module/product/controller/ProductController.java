package com.tini3d.module.product.controller;

import com.tini3d.common.enums.ProductBadge;
import com.tini3d.common.response.ApiResponse;
import com.tini3d.common.response.PageResponse;
import com.tini3d.module.product.dto.ProductResponse;
import com.tini3d.module.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Product (Public)", description = "Public product endpoints — không cần auth, chỉ trả product is_active=true")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "List products — filter category (slug) · price range · badge; paginated")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> list(
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) ProductBadge badge,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(ApiResponse.success(
                productService.listActive(page, size, category, badge, minPrice, maxPrice, sort)));
    }

    @Operation(summary = "Search products — case-insensitive ILIKE on name + description; only active")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(productService.search(q, page, size)));
    }

    @Operation(summary = "Get product by slug — only returns active products")
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<ProductResponse>> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(productService.getActiveBySlug(slug)));
    }
}
