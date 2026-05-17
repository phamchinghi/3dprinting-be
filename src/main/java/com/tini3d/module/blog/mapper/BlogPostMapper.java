package com.tini3d.module.blog.mapper;

import com.tini3d.module.blog.dto.BlogPostResponse;
import com.tini3d.module.blog.entity.BlogPost;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BlogPostMapper {

    @Mapping(target = "categoryId",   source = "category.id")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "authorId",     source = "author.id")
    @Mapping(target = "authorName",   source = "author.name")
    BlogPostResponse toResponse(BlogPost post);
}
