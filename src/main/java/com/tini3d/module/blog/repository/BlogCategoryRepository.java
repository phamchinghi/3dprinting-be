package com.tini3d.module.blog.repository;

import com.tini3d.module.blog.entity.BlogCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BlogCategoryRepository extends JpaRepository<BlogCategory, UUID> {

    Optional<BlogCategory> findBySlug(String slug);

    List<BlogCategory> findAllByOrderByNameAsc();
}
