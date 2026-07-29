package com.tuni3d.module.review.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MyReviewStatusResponse {
    /** True nếu user có ít nhất 1 đơn DELIVERED chứa sản phẩm này. */
    private boolean hasPurchased;
    /** Review hiện có của user cho sản phẩm này, null nếu chưa đánh giá. */
    private ReviewResponse review;
}
