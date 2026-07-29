package com.tuni3d.module.product.entity;

import com.tuni3d.common.entity.BaseEntity;
import com.tuni3d.common.enums.ProductBadge;
import com.tuni3d.module.category.entity.Category;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Formula;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products")
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private long price;

    @Column(name = "old_price")
    private Long oldPrice;

    @Column
    private ProductBadge badge;

    @Column
    private String description;

    @Column(name = "long_description")
    private String longDescription;

    @Column(length = 200)
    private String material;

    @Column(length = 100)
    private String dimensions;

    @Column(name = "in_stock", nullable = false)
    private boolean inStock = true;

    // Tính động từ product_reviews (giống User.orderCount) — luôn chính xác, không
    // cần cập nhật thủ công mỗi khi có review mới/sửa/xóa.
    @Formula("(SELECT COALESCE(ROUND(AVG(r.rating), 2), 0) FROM product_reviews r WHERE r.product_id = id)")
    private BigDecimal rating;

    @Formula("(SELECT COUNT(*) FROM product_reviews r WHERE r.product_id = id)")
    private int reviewCount;

    @Column(name = "video_url")
    private String videoUrl;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<ProductImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductTag> tags = new ArrayList<>();
}
