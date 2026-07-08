package com.tini3d.module.product.mapper;

import com.tini3d.module.product.dto.ProductResponse;
import com.tini3d.module.product.entity.Product;
import com.tini3d.module.product.entity.ProductImage;
import com.tini3d.module.product.entity.ProductTag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "categoryId",     source = "category.id")
    @Mapping(target = "categorySlug",   source = "category.slug")
    @Mapping(target = "categoryNameVi", source = "category.nameVi")
    @Mapping(target = "categoryNameEn", source = "category.nameEn")
    @Mapping(target = "images",         source = "images",    qualifiedByName = "imagesToUrls")
    @Mapping(target = "tags",           source = "tags",      qualifiedByName = "tagsToStrings")
    ProductResponse toResponse(Product product);

    @Named("tagsToStrings")
    default List<String> tagsToStrings(List<ProductTag> tags) {
        return tags == null ? List.of() : tags.stream().map(ProductTag::getTag).toList();
    }

    @Named("imagesToUrls")
    default List<String> imagesToUrls(List<ProductImage> images) {
        return images == null ? List.of() : images.stream().map(ProductImage::getUrl).toList();
    }
}
