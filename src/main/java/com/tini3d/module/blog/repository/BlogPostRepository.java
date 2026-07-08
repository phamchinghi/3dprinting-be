package com.tini3d.module.blog.repository;

import com.tini3d.module.blog.entity.BlogPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface BlogPostRepository extends JpaRepository<BlogPost, UUID>, JpaSpecificationExecutor<BlogPost> {

    Optional<BlogPost> findBySlug(String slug);

    Optional<BlogPost> findBySlugAndIsPublishedTrue(String slug);

    boolean existsBySlug(String slug);

    // Public list: chỉ trả bài đã publish, sort publishedAt DESC
    Page<BlogPost> findByIsPublishedTrueOrderByPublishedAtDesc(Pageable pageable);

    long countByIsPublishedTrue();
}
