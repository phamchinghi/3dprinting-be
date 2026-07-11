package com.tuni3d.module.product.repository;

import com.tuni3d.module.product.entity.ProductTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductTagRepository extends JpaRepository<ProductTag, UUID> {

    Optional<ProductTag> findByProductIdAndTag(UUID productId, String tag);

    boolean existsByProductIdAndTag(UUID productId, String tag);
}
