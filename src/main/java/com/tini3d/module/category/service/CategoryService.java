package com.tini3d.module.category.service;

import com.tini3d.module.category.dto.CategoryResponse;
import com.tini3d.module.category.dto.CreateCategoryRequest;
import com.tini3d.module.category.dto.UpdateCategoryRequest;

import java.util.List;
import java.util.UUID;

public interface CategoryService {

    // Public
    List<CategoryResponse> listAll();
    CategoryResponse getBySlug(String slug);

    // Admin
    CategoryResponse create(CreateCategoryRequest request);
    CategoryResponse update(UUID id, UpdateCategoryRequest request);
    void delete(UUID id);
}
