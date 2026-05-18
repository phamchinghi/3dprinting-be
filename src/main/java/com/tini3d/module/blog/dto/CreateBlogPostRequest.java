package com.tini3d.module.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CreateBlogPostRequest {

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug chỉ được chứa a-z, 0-9 và dấu gạch ngang")
    private String slug;

    @NotBlank
    @Size(max = 300)
    private String title;

    private String excerpt;          // optional
    private String content;          // optional khi tạo, có thể bổ sung khi publish
    @Size(max = 10) private String emoji;

    private UUID categoryId;         // optional — null = chưa gán category

    private Boolean isPublished;     // optional; default false trong service
}
