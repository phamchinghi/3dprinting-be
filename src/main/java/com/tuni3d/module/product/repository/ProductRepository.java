package com.tuni3d.module.product.repository;

import com.tuni3d.module.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySlugAndIsActiveTrue(String slug);

    boolean existsBySlug(String slug);

    long countByIsActiveTrue();

    /**
     * Pragmatic search: case-insensitive ILIKE trên name + description + long_description.
     * Đơn giản, không cần migration, hoạt động tốt cho catalog Việt (VN dictionary cho
     * to_tsvector chưa có sẵn — sẽ nâng cấp lên FTS thật khi catalog scale lớn).
     * Kết quả chỉ trả product đang active.
     */
    @Query("""
            SELECT p FROM Product p
             WHERE p.isActive = true
               AND (LOWER(p.name)             LIKE LOWER(CONCAT('%', :q, '%'))
                 OR LOWER(p.description)      LIKE LOWER(CONCAT('%', :q, '%'))
                 OR LOWER(p.longDescription)  LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Product> search(@Param("q") String q, Pageable pageable);
}
