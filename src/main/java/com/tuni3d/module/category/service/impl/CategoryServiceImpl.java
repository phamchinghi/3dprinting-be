package com.tuni3d.module.category.service.impl;

import com.tuni3d.common.exception.AppException;
import com.tuni3d.common.exception.ErrorCode;
import com.tuni3d.module.category.dto.CategoryResponse;
import com.tuni3d.module.category.dto.CreateCategoryRequest;
import com.tuni3d.module.category.dto.UpdateCategoryRequest;
import com.tuni3d.module.category.entity.Category;
import com.tuni3d.module.category.mapper.CategoryMapper;
import com.tuni3d.module.category.repository.CategoryRepository;
import com.tuni3d.config.CacheConfig;
import com.tuni3d.module.category.service.CategoryService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @PersistenceContext
    private EntityManager entityManager;

    // ── Public read ──────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        List<Category> categories = listAllCategoriesCached();
        return categories.stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Cacheable(value = CacheConfig.CACHE_CATEGORIES, key = "'all'")
    private List<Category> listAllCategoriesCached() {
        return categoryRepository.findAllByOrderBySortOrderAscNameViAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getBySlug(String slug) {
        Category category = categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        return categoryMapper.toResponse(category);
    }

    // ── Admin write ──────────────────────────────────────────────────────────

    @Override
    @CacheEvict(value = CacheConfig.CACHE_CATEGORIES, allEntries = true)
    public CategoryResponse create(CreateCategoryRequest request) {
        // VALIDATE — slug uniqueness
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new AppException(ErrorCode.SLUG_ALREADY_EXISTS);
        }

        // INITIALIZE + UPDATE
        Category category = new Category();
        category.setSlug(request.getSlug());
        category.setNameVi(request.getNameVi());
        category.setNameEn(request.getNameEn());
        category.setIconEmoji(request.getIconEmoji());
        category.setDescriptionVi(request.getDescriptionVi());
        category.setDescriptionEn(request.getDescriptionEn());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : (short) 0);

        // COMMIT
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_CATEGORIES, allEntries = true)
    public CategoryResponse update(UUID id, UpdateCategoryRequest request) {
        // INITIALIZE
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

        // UPDATE — partial: null fields skipped
        if (request.getNameVi() != null)         category.setNameVi(request.getNameVi());
        if (request.getNameEn() != null)         category.setNameEn(request.getNameEn());
        if (request.getIconEmoji() != null)      category.setIconEmoji(request.getIconEmoji());
        if (request.getDescriptionVi() != null)  category.setDescriptionVi(request.getDescriptionVi());
        if (request.getDescriptionEn() != null)  category.setDescriptionEn(request.getDescriptionEn());
        if (request.getSortOrder() != null)      category.setSortOrder(request.getSortOrder());

        // COMMIT
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    @CacheEvict(value = CacheConfig.CACHE_CATEGORIES, allEntries = true)
    public void delete(UUID id) {
        // VALIDATE — category must exist + must have no products (FK NO ACTION)
        if (!categoryRepository.existsById(id)) {
            throw new AppException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        long productCount = entityManager.createQuery(
                "SELECT COUNT(p) FROM Product p WHERE p.category.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        if (productCount > 0) {
            throw new AppException(ErrorCode.CATEGORY_HAS_PRODUCTS);
        }

        // COMMIT
        categoryRepository.deleteById(id);
    }
}
