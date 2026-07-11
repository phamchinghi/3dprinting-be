package com.tuni3d.module.category.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class CategoryResponse {
    private UUID id;
    private String slug;
    private String nameVi;
    private String nameEn;
    private String iconEmoji;
    private String descriptionVi;
    private String descriptionEn;
    private short sortOrder;
    private Instant createdAt;
}
