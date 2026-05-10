package com.tini3d.module.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCategoryRequest {

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug chỉ chứa chữ thường, số và dấu gạch ngang")
    private String slug;

    @NotBlank
    @Size(max = 100)
    private String nameVi;

    @NotBlank
    @Size(max = 100)
    private String nameEn;

    @Size(max = 10)
    private String iconEmoji;

    private String descriptionVi;
    private String descriptionEn;

    private Short sortOrder;        // optional — defaults to 0 in service if null
}
