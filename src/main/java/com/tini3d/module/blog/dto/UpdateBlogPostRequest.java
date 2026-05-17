package com.tini3d.module.blog.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class UpdateBlogPostRequest {

    /** Slug-immutable guard giống P1-4/P1-5 — client không được gửi slug. */
    @Pattern(regexp = "^$", message = "Slug không được phép cập nhật — tạo bài viết mới nếu cần đổi slug")
    private String slug;

    @Size(max = 300)
    private String title;

    private String excerpt;
    private String content;
    @Size(max = 10) private String emoji;

    private UUID categoryId;        // gửi null không phân biệt được với "không update" → xem service note
}
