package com.tini3d.module.product.controller;

import com.tini3d.common.response.ApiResponse;
import com.tini3d.module.product.dto.AddTagRequest;
import com.tini3d.module.product.dto.CreateProductRequest;
import com.tini3d.module.product.dto.ProductResponse;
import com.tini3d.module.product.dto.UpdateProductRequest;
import com.tini3d.module.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Admin Product", description = "Quản lý product (ROLE_ADMIN / ROLE_SUPERADMIN)")
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
public class AdminProductController {

    private final ProductService productService;

    @Operation(summary = "Create new product")
    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> create(
            @Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created", productService.create(request)));
    }

    @Operation(summary = "Update product — partial; slug is immutable")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Product updated", productService.update(id, request)));
    }

    @Operation(summary = "Delete product — product_tags cascade; order_items snapshot preserved (FK SET NULL)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }

    @Operation(summary = "Add tag to product")
    @PostMapping("/{id}/tags")
    public ResponseEntity<ApiResponse<ProductResponse>> addTag(
            @PathVariable UUID id,
            @Valid @RequestBody AddTagRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Tag added", productService.addTag(id, request)));
    }

    @Operation(summary = "Remove tag from product")
    @DeleteMapping("/{id}/tags/{tag}")
    public ResponseEntity<ApiResponse<ProductResponse>> removeTag(
            @PathVariable UUID id,
            @PathVariable String tag) {
        return ResponseEntity.ok(ApiResponse.success("Tag removed", productService.removeTag(id, tag)));
    }
}
