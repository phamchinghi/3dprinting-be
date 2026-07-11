package com.tuni3d.module.blog.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class BlogPostResponse {

    private UUID id;
    private String slug;
    private String title;
    private String excerpt;
    private String content;
    private String emoji;

    // Category embed — null nếu post chưa gán category hoặc category đã bị xóa (FK SET NULL)
    private UUID categoryId;
    private String categorySlug;
    private String categoryName;

    // Author embed — null nếu admin đã bị xóa (FK SET NULL)
    private UUID authorId;
    private String authorName;

    private boolean isPublished;
    private Instant publishedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
