package com.tini3d.module.category.mapper;

import com.tini3d.module.category.dto.CategoryResponse;
import com.tini3d.module.category.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    CategoryResponse toResponse(Category category);
}
