package com.tuni3d.module.product.dto;

import com.tuni3d.common.enums.ProductBadge;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class ProductResponse {
    private UUID id;
    private String slug;
    private String name;

    // Embedded category info — minimal, không lồng full CategoryResponse để tránh N+1
    private UUID categoryId;
    private String categorySlug;
    private String categoryNameVi;
    private String categoryNameEn;

    private long price;
    private Long oldPrice;
    private ProductBadge badge;

    private String description;
    private String longDescription;
    private String material;
    private String dimensions;

    private boolean inStock;
    private BigDecimal rating;
    private int reviewCount;
    private List<String> images;
    private String videoUrl;
    private boolean isActive;

    private List<String> tags;
    private Instant createdAt;
}
