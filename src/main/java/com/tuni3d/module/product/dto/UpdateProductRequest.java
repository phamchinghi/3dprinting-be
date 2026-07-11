package com.tuni3d.module.product.dto;

import com.tuni3d.common.enums.ProductBadge;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Partial update — null fields are skipped.
 * Slug is intentionally NOT updatable (would break SEO links + outbound product URLs).
 */
@Getter
@Setter
public class UpdateProductRequest {

    @Size(max = 200)
    private String name;

    private UUID categoryId;

    @Positive
    private Long price;

    @Positive
    private Long oldPrice;

    private ProductBadge badge;

    private String description;
    private String longDescription;

    @Size(max = 200)
    private String material;

    @Size(max = 100)
    private String dimensions;

    private Boolean inStock;

    // null = không update; [] = clear toàn bộ ảnh; [..] = replace toàn bộ
    private java.util.List<String> images;

    @Size(max = 500)
    private String videoUrl;

    private Boolean isActive;

    // Slug guard: client gửi slug → reject với lỗi rõ ràng
    @Pattern(regexp = "^$", message = "Slug không được phép cập nhật — tạo product mới nếu cần đổi slug")
    private String slug;
}
