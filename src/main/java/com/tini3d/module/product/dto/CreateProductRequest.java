package com.tini3d.module.product.dto;

import com.tini3d.common.enums.ProductBadge;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CreateProductRequest {

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug chỉ chứa chữ thường, số và dấu gạch ngang")
    private String slug;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    private UUID categoryId;

    @Positive
    private long price;

    @Positive
    private Long oldPrice;

    @Size(max = 10)
    private String emoji;

    private ProductBadge badge;

    private String description;
    private String longDescription;

    @Size(max = 200)
    private String material;

    @Size(max = 100)
    private String dimensions;

    private Boolean inStock;            // default true in service if null

    @Size(max = 500)
    private String videoUrl;

    private Boolean isActive;           // default true in service if null
}
