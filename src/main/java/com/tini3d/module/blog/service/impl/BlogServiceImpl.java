package com.tini3d.module.blog.service.impl;

import com.tini3d.common.exception.AppException;
import com.tini3d.common.exception.ErrorCode;
import com.tini3d.common.response.PageResponse;
import com.tini3d.module.admin.entity.AdminUser;
import com.tini3d.module.admin.repository.AdminUserRepository;
import com.tini3d.module.blog.dto.BlogCategoryResponse;
import com.tini3d.module.blog.dto.BlogPostResponse;
import com.tini3d.module.blog.dto.CreateBlogPostRequest;
import com.tini3d.module.blog.dto.UpdateBlogPostRequest;
import com.tini3d.module.blog.entity.BlogCategory;
import com.tini3d.module.blog.entity.BlogPost;
import com.tini3d.module.blog.mapper.BlogCategoryMapper;
import com.tini3d.module.blog.mapper.BlogPostMapper;
import com.tini3d.module.blog.repository.BlogCategoryRepository;
import com.tini3d.module.blog.repository.BlogPostRepository;
import com.tini3d.config.CacheConfig;
import com.tini3d.module.blog.service.BlogService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class BlogServiceImpl implements BlogService {

    private final BlogPostRepository       postRepository;
    private final BlogCategoryRepository   categoryRepository;
    private final AdminUserRepository      adminUserRepository;
    private final BlogPostMapper           postMapper;
    private final BlogCategoryMapper       categoryMapper;

    // ── Public read ──────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BlogPostResponse> listPublished(int page, int size) {
        Page<BlogPost> p = postRepository.findByIsPublishedTrueOrderByPublishedAtDesc(
                PageRequest.of(Math.max(0, page - 1), Math.max(1, size)));
        return PageResponse.from(p.map(postMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public BlogPostResponse getPublishedBySlug(String slug) {
        BlogPost post = getPublishedBlogBySlugCached(slug);
        return postMapper.toResponse(post);
    }

    @Cacheable(value = CacheConfig.CACHE_BLOG_POSTS, key = "'slug:' + #slug")
    private BlogPost getPublishedBlogBySlugCached(String slug) {
        return postRepository.findBySlugAndIsPublishedTrue(slug)
                .orElseThrow(() -> new AppException(ErrorCode.BLOG_POST_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlogCategoryResponse> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc()
                .stream().map(categoryMapper::toResponse).toList();
    }

    // ── Admin ────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BlogPostResponse> listAllForAdmin(int page, int size, Boolean isPublished) {
        // Dynamic filter via Specifications — tránh JPQL `:x IS NULL OR ...` pattern
        Specification<BlogPost> spec = (root, q, cb) -> cb.conjunction();
        if (isPublished != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("isPublished"), isPublished));
        }
        Page<BlogPost> p = postRepository.findAll(spec,
                PageRequest.of(Math.max(0, page - 1), Math.max(1, size),
                        Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.from(p.map(postMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public BlogPostResponse getById(UUID id) {
        return postMapper.toResponse(postRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.BLOG_POST_NOT_FOUND)));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_BLOG_POSTS, allEntries = true)
    public BlogPostResponse create(CreateBlogPostRequest request, UUID authorId) {
        // VALIDATE — slug uniqueness
        if (postRepository.existsBySlug(request.getSlug())) {
            throw new AppException(ErrorCode.SLUG_ALREADY_EXISTS);
        }

        // INITIALIZE
        BlogPost post = new BlogPost();
        post.setSlug(request.getSlug());
        post.setTitle(request.getTitle());
        post.setExcerpt(request.getExcerpt());
        post.setContent(request.getContent());
        post.setEmoji(request.getEmoji());

        // VALIDATE + load category (optional)
        if (request.getCategoryId() != null) {
            BlogCategory category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.BLOG_CATEGORY_NOT_FOUND));
            post.setCategory(category);
        }

        // Author = admin đang đăng nhập (createdBy auto-set qua AuditorAware, nhưng author là field business riêng)
        AdminUser author = adminUserRepository.findById(authorId)
                .orElseThrow(() -> new AppException(ErrorCode.ADMIN_NOT_FOUND));
        post.setAuthor(author);

        // UPDATE — publish state
        boolean publish = Boolean.TRUE.equals(request.getIsPublished());
        post.setPublished(publish);
        if (publish) post.setPublishedAt(Instant.now());

        // COMMIT
        return postMapper.toResponse(postRepository.save(post));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_BLOG_POSTS, allEntries = true)
    public BlogPostResponse update(UUID id, UpdateBlogPostRequest request) {
        // INITIALIZE
        BlogPost post = postRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.BLOG_POST_NOT_FOUND));

        // UPDATE — partial (null skip; slug-immutable enforced bằng DTO @Pattern("^$"))
        if (request.getTitle()   != null) post.setTitle(request.getTitle());
        if (request.getExcerpt() != null) post.setExcerpt(request.getExcerpt());
        if (request.getContent() != null) post.setContent(request.getContent());
        if (request.getEmoji()   != null) post.setEmoji(request.getEmoji());

        // Category: vì null không phân biệt "không update" vs "clear", convention ở đây là
        // null = giữ nguyên (giống các Update khác trong dự án). Muốn clear category dùng endpoint riêng (chưa cần).
        if (request.getCategoryId() != null) {
            BlogCategory category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.BLOG_CATEGORY_NOT_FOUND));
            post.setCategory(category);
        }

        // COMMIT
        return postMapper.toResponse(postRepository.save(post));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_BLOG_POSTS, allEntries = true)
    public BlogPostResponse setPublish(UUID id, boolean publish) {
        BlogPost post = postRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.BLOG_POST_NOT_FOUND));

        // Stamp publishedAt khi chuyển từ unpublished → published; KHÔNG xóa khi unpublish
        // (giữ history publishedAt để biết bài đã từng publish lúc nào). Nếu cần reset
        // thì admin xóa hẳn rồi tạo lại.
        if (publish && !post.isPublished()) {
            post.setPublishedAt(Instant.now());
        }
        post.setPublished(publish);

        return postMapper.toResponse(postRepository.save(post));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_BLOG_POSTS, allEntries = true)
    public void delete(UUID id) {
        if (!postRepository.existsById(id)) {
            throw new AppException(ErrorCode.BLOG_POST_NOT_FOUND);
        }
        postRepository.deleteById(id);
    }
}
