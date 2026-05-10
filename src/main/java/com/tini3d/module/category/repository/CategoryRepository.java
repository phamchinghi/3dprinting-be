package com.tini3d.module.category.repository;

import com.tini3d.module.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    /** Sorted by sort_order ASC, then name_vi ASC for stable display. */
    List<Category> findAllByOrderBySortOrderAscNameViAsc();
}
