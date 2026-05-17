package com.tini3d.module.blog.mapper;

import com.tini3d.module.blog.dto.BlogCategoryResponse;
import com.tini3d.module.blog.entity.BlogCategory;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BlogCategoryMapper {

    BlogCategoryResponse toResponse(BlogCategory category);
}
