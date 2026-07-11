package com.tuni3d.module.blog.mapper;

import com.tuni3d.module.blog.dto.BlogCategoryResponse;
import com.tuni3d.module.blog.entity.BlogCategory;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BlogCategoryMapper {

    BlogCategoryResponse toResponse(BlogCategory category);
}
