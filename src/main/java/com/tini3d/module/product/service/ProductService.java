package com.tini3d.module.product.service;

import com.tini3d.common.enums.ProductBadge;
import com.tini3d.common.response.PageResponse;
import com.tini3d.module.product.dto.AddTagRequest;
import com.tini3d.module.product.dto.CreateProductRequest;
import com.tini3d.module.product.dto.ProductResponse;
import com.tini3d.module.product.dto.UpdateProductRequest;

import java.util.UUID;

public interface ProductService {

    // Public read
    PageResponse<ProductResponse> listActive(int page, int size,
                                             String categorySlug,
                                             ProductBadge badge,
                                             Long minPrice, Long maxPrice,
                                             String sort);
    ProductResponse getActiveBySlug(String slug);
    PageResponse<ProductResponse> search(String q, int page, int size);

    // Admin write
    ProductResponse create(CreateProductRequest request);
    ProductResponse update(UUID id, UpdateProductRequest request);
    void delete(UUID id);

    // Admin tag ops
    ProductResponse addTag(UUID productId, AddTagRequest request);
    ProductResponse removeTag(UUID productId, String tag);
}
