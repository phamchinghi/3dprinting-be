package com.tini3d.module.category.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Partial update — null fields are skipped.
 * Slug is intentionally NOT updatable (would break SEO links).
 */
@Getter
@Setter
public class UpdateCategoryRequest {

    @Size(max = 100)
    private String nameVi;

    @Size(max = 100)
    private String nameEn;

    @Size(max = 10)
    private String iconEmoji;

    private String descriptionVi;
    private String descriptionEn;

    private Short sortOrder;

    // Not allowed in partial update — kept here so client unknowingly sending
    // it gets a clear 400 instead of silent ignore. Reject in controller via @Pattern null.
    @Pattern(regexp = "^$", message = "Slug không được phép cập nhật — tạo category mới nếu cần đổi slug")
    private String slug;
}
