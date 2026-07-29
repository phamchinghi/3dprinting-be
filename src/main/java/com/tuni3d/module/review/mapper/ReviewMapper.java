package com.tuni3d.module.review.mapper;

import com.tuni3d.module.review.dto.ReviewResponse;
import com.tuni3d.module.review.entity.ProductReview;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReviewMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "userId",    source = "user.id")
    @Mapping(target = "userName",  source = "user.name")
    ReviewResponse toResponse(ProductReview review);
}
