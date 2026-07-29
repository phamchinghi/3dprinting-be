package com.tuni3d.module.review.service;

import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.review.dto.MyReviewStatusResponse;
import com.tuni3d.module.review.dto.ReviewRequest;
import com.tuni3d.module.review.dto.ReviewResponse;

import java.util.UUID;

public interface ReviewService {

    /** Public — danh sách review của 1 product, sort createdAt DESC. */
    PageResponse<ReviewResponse> listByProductSlug(String slug, int page, int size);

    /** hasPurchased + review hiện có (null nếu chưa đánh giá) của user cho product này. */
    MyReviewStatusResponse getMyStatus(String slug, UUID userId);

    /** VALIDATE: đã mua (order DELIVERED) + chưa từng review sản phẩm này. */
    ReviewResponse create(String slug, UUID userId, ReviewRequest request);

    /** Sửa review của chính mình — không re-check purchase (đã có review nghĩa là từng hợp lệ). */
    ReviewResponse updateMine(String slug, UUID userId, ReviewRequest request);

    void deleteMine(String slug, UUID userId);
}
