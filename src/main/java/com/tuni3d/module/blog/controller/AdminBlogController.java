package com.tuni3d.module.blog.controller;

import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.common.util.SecurityUtil;
import com.tuni3d.module.blog.dto.BlogPostResponse;
import com.tuni3d.module.blog.dto.CreateBlogPostRequest;
import com.tuni3d.module.blog.dto.PublishBlogPostRequest;
import com.tuni3d.module.blog.dto.UpdateBlogPostRequest;
import com.tuni3d.module.blog.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Blog (Admin)", description = "Quản lý bài viết blog — ROLE_ADMIN hoặc ROLE_SUPERADMIN")
@RestController
@RequestMapping("/api/admin/blog")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
public class AdminBlogController {

    private final BlogService blogService;

    @Operation(summary = "List all posts cho admin — bao gồm cả draft; filter isPublished optional")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BlogPostResponse>>> list(
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Boolean isPublished) {
        return ResponseEntity.ok(ApiResponse.success(blogService.listAllForAdmin(page, size, isPublished)));
    }

    @Operation(summary = "Get post by id — admin xem cả draft (không như public GET /api/blog/{slug})")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BlogPostResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(blogService.getById(id)));
    }

    @Operation(summary = "Create post — author = admin đang đăng nhập; publishedAt set khi isPublished=true")
    @PostMapping
    public ResponseEntity<ApiResponse<BlogPostResponse>> create(@Valid @RequestBody CreateBlogPostRequest request) {
        UUID authorId = SecurityUtil.currentUserId();
        BlogPostResponse body = blogService.create(request, authorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Blog post created", body));
    }

    @Operation(summary = "Update post — partial; slug immutable (DTO @Pattern guard)")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BlogPostResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBlogPostRequest request) {
        return ResponseEntity.ok(ApiResponse.success(blogService.update(id, request)));
    }

    @Operation(summary = "Publish / Unpublish post — publish=true lần đầu sẽ stamp publishedAt")
    @PutMapping("/{id}/publish")
    public ResponseEntity<ApiResponse<BlogPostResponse>> setPublish(
            @PathVariable UUID id,
            @Valid @RequestBody PublishBlogPostRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                blogService.setPublish(id, request.getIsPublished())));
    }

    @Operation(summary = "Delete post — hard delete")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        blogService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Blog post deleted", null));
    }
}
