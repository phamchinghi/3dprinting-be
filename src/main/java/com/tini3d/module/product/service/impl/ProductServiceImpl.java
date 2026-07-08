package com.tini3d.module.product.service.impl;

import com.tini3d.common.enums.ProductBadge;
import com.tini3d.common.exception.AppException;
import com.tini3d.common.exception.ErrorCode;
import com.tini3d.common.response.PageResponse;
import com.tini3d.module.category.entity.Category;
import com.tini3d.module.category.repository.CategoryRepository;
import com.tini3d.module.product.dto.AddTagRequest;
import com.tini3d.module.product.dto.CreateProductRequest;
import com.tini3d.module.product.dto.ProductResponse;
import com.tini3d.module.product.dto.UpdateProductRequest;
import com.tini3d.module.product.entity.Product;
import com.tini3d.module.product.entity.ProductImage;
import com.tini3d.module.product.entity.ProductTag;
import com.tini3d.module.product.mapper.ProductMapper;
import com.tini3d.module.product.repository.ProductRepository;
import com.tini3d.module.product.repository.ProductTagRepository;
import com.tini3d.config.CacheConfig;
import com.tini3d.module.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductTagRepository productTagRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    // ── Public read ──────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listActive(int page, int size,
                                                    String categorySlug,
                                                    ProductBadge badge,
                                                    Long minPrice, Long maxPrice,
                                                    String sort) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize  = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(pageIndex, pageSize, parseSort(sort));

        // Build dynamic spec — null filters are skipped (Specification API avoids
        // the `:x IS NULL OR p.field = :x` JPQL pattern that bit us on listUsers)
        Specification<Product> spec = (root, query, cb) -> cb.isTrue(root.get("isActive"));
        if (categorySlug != null && !categorySlug.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("category").get("slug"), categorySlug));
        }
        if (badge != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("badge"), badge));
        }
        if (minPrice != null) {
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        }

        Page<Product> result = productRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(productMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getActiveBySlug(String slug) {
        Product product = getActiveProductBySlugCached(slug);
        return productMapper.toResponse(product);
    }

    @Cacheable(value = CacheConfig.CACHE_PRODUCTS, key = "'slug:' + #slug")
    private Product getActiveProductBySlugCached(String slug) {
        return productRepository.findBySlugAndIsActiveTrue(slug)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String q, int page, int size) {
        if (q == null || q.isBlank()) {
            // Empty query → empty result (don't accidentally list all products)
            return PageResponse.from(Page.empty());
        }
        int pageIndex = Math.max(0, page - 1);
        int pageSize  = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "rating"));

        Page<Product> result = productRepository.search(q.trim(), pageable);
        return PageResponse.from(result.map(productMapper::toResponse));
    }

    // ── Admin write ──────────────────────────────────────────────────────────

    @Override
    @CacheEvict(value = CacheConfig.CACHE_PRODUCTS, allEntries = true)
    public ProductResponse create(CreateProductRequest request) {
        // VALIDATE — slug uniqueness + category exists
        if (productRepository.existsBySlug(request.getSlug())) {
            throw new AppException(ErrorCode.SLUG_ALREADY_EXISTS);
        }
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

        // INITIALIZE + UPDATE
        Product product = new Product();
        product.setSlug(request.getSlug());
        product.setName(request.getName());
        product.setCategory(category);
        product.setPrice(request.getPrice());
        product.setOldPrice(request.getOldPrice());
        product.setBadge(request.getBadge());
        product.setDescription(request.getDescription());
        product.setLongDescription(request.getLongDescription());
        product.setMaterial(request.getMaterial());
        product.setDimensions(request.getDimensions());
        product.setInStock(request.getInStock() == null || request.getInStock());
        product.setVideoUrl(request.getVideoUrl());
        product.setActive(request.getIsActive() == null || request.getIsActive());
        applyImages(product, request.getImages());

        // COMMIT
        return productMapper.toResponse(productRepository.save(product));
    }

    /** Replace all images cho product. null = bỏ qua (giữ nguyên). [] = clear hết. */
    private void applyImages(Product product, java.util.List<String> urls) {
        if (urls == null) return;
        product.getImages().clear();
        short order = 0;
        for (String url : urls) {
            if (url == null || url.isBlank()) continue;
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setUrl(url);
            img.setSortOrder(order++);
            product.getImages().add(img);
        }
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_PRODUCTS, allEntries = true)
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        // INITIALIZE
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));

        // VALIDATE — only when changing category
        if (request.getCategoryId() != null
                && !request.getCategoryId().equals(product.getCategory().getId())) {
            Category newCategory = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
            product.setCategory(newCategory);
        }

        // UPDATE — partial: null fields skipped
        if (request.getName() != null)            product.setName(request.getName());
        if (request.getPrice() != null)           product.setPrice(request.getPrice());
        if (request.getOldPrice() != null)        product.setOldPrice(request.getOldPrice());
        if (request.getBadge() != null)           product.setBadge(request.getBadge());
        if (request.getDescription() != null)     product.setDescription(request.getDescription());
        if (request.getLongDescription() != null) product.setLongDescription(request.getLongDescription());
        if (request.getMaterial() != null)        product.setMaterial(request.getMaterial());
        if (request.getDimensions() != null)      product.setDimensions(request.getDimensions());
        if (request.getInStock() != null)         product.setInStock(request.getInStock());
        if (request.getVideoUrl() != null)        product.setVideoUrl(request.getVideoUrl());
        if (request.getIsActive() != null)        product.setActive(request.getIsActive());
        applyImages(product, request.getImages());

        // COMMIT
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_PRODUCTS, allEntries = true)
    public void delete(UUID id) {
        // VALIDATE
        if (!productRepository.existsById(id)) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        // COMMIT — product_tags cascades via ON DELETE CASCADE in DDL;
        // order_items.product_id has ON DELETE SET NULL (snapshot pattern preserves history)
        productRepository.deleteById(id);
    }

    // ── Admin tag ops ────────────────────────────────────────────────────────

    @Override
    @CacheEvict(value = CacheConfig.CACHE_PRODUCTS, allEntries = true)
    public ProductResponse addTag(UUID productId, AddTagRequest request) {
        // INITIALIZE + VALIDATE
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
        String tag = request.getTag().trim();
        if (productTagRepository.existsByProductIdAndTag(productId, tag)) {
            throw new AppException(ErrorCode.TAG_ALREADY_EXISTS);
        }

        // UPDATE + COMMIT — add via owning collection so cascade saves
        ProductTag pt = new ProductTag();
        pt.setProduct(product);
        pt.setTag(tag);
        product.getTags().add(pt);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_PRODUCTS, allEntries = true)
    public ProductResponse removeTag(UUID productId, String tag) {
        // INITIALIZE + VALIDATE
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
        ProductTag pt = productTagRepository.findByProductIdAndTag(productId, tag)
                .orElseThrow(() -> new AppException(ErrorCode.TAG_NOT_FOUND));

        // UPDATE + COMMIT — remove from owning collection (orphanRemoval=true deletes row)
        product.getTags().removeIf(t -> t.getId().equals(pt.getId()));
        return productMapper.toResponse(productRepository.save(product));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Sort parseSort(String sort) {
        if (sort == null) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sort) {
            case "price-asc"  -> Sort.by(Sort.Direction.ASC,  "price");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "rating"     -> Sort.by(Sort.Direction.DESC, "rating");
            case "newest"     -> Sort.by(Sort.Direction.DESC, "createdAt");
            default           -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
