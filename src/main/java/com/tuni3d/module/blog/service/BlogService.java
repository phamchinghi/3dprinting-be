package com.tuni3d.module.blog.service;

import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.blog.dto.BlogCategoryResponse;
import com.tuni3d.module.blog.dto.BlogPostResponse;
import com.tuni3d.module.blog.dto.CreateBlogPostRequest;
import com.tuni3d.module.blog.dto.UpdateBlogPostRequest;

import java.util.List;
import java.util.UUID;

public interface BlogService {

    // ── Public read ──────────────────────────────────────────────────────────
    PageResponse<BlogPostResponse> listPublished(int page, int size);
    BlogPostResponse getPublishedBySlug(String slug);
    List<BlogCategoryResponse> listCategories();

    // ── Admin ────────────────────────────────────────────────────────────────
    PageResponse<BlogPostResponse> listAllForAdmin(int page, int size, Boolean isPublished);
    BlogPostResponse getById(UUID id);
    BlogPostResponse create(CreateBlogPostRequest request, UUID authorId);
    BlogPostResponse update(UUID id, UpdateBlogPostRequest request);
    BlogPostResponse setPublish(UUID id, boolean publish);
    void delete(UUID id);
}
