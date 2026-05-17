package com.tini3d.module.blog.controller;

import com.tini3d.common.response.ApiResponse;
import com.tini3d.common.response.PageResponse;
import com.tini3d.module.blog.dto.BlogCategoryResponse;
import com.tini3d.module.blog.dto.BlogPostResponse;
import com.tini3d.module.blog.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Blog (Public)", description = "Public blog endpoints — chỉ trả bài đã publish")
@RestController
@RequestMapping("/api/blog")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @Operation(summary = "List blog posts — chỉ bài đã publish, sort publishedAt DESC, paginated")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BlogPostResponse>>> list(
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(blogService.listPublished(page, size)));
    }

    @Operation(summary = "Get blog post by slug — chỉ bài đã publish")
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<BlogPostResponse>> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(blogService.getPublishedBySlug(slug)));
    }

    @Operation(summary = "List blog categories — sort by name ASC")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<BlogCategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.success(blogService.listCategories()));
    }
}
