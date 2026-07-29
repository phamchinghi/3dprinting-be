package com.tuni3d.module.review.service.impl;

import com.tuni3d.common.exception.AppException;
import com.tuni3d.common.exception.ErrorCode;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.order.repository.OrderItemRepository;
import com.tuni3d.module.product.entity.Product;
import com.tuni3d.module.product.repository.ProductRepository;
import com.tuni3d.module.review.dto.MyReviewStatusResponse;
import com.tuni3d.module.review.dto.ReviewRequest;
import com.tuni3d.module.review.dto.ReviewResponse;
import com.tuni3d.module.review.entity.ProductReview;
import com.tuni3d.module.review.mapper.ReviewMapper;
import com.tuni3d.module.review.repository.ProductReviewRepository;
import com.tuni3d.module.review.service.ReviewService;
import com.tuni3d.module.user.entity.User;
import com.tuni3d.module.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewServiceImpl implements ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReviewMapper reviewMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listByProductSlug(String slug, int page, int size) {
        Product product = getActiveProductOrThrow(slug);
        Page<ProductReview> result = reviewRepository.findByProductIdOrderByCreatedAtDesc(
                product.getId(), PageRequest.of(Math.max(0, page - 1), size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(reviewMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public MyReviewStatusResponse getMyStatus(String slug, UUID userId) {
        Product product = getActiveProductOrThrow(slug);
        boolean hasPurchased = orderItemRepository.existsDeliveredPurchase(product.getId(), userId);
        ReviewResponse review = reviewRepository.findByProductIdAndUserId(product.getId(), userId)
                .map(reviewMapper::toResponse)
                .orElse(null);
        return MyReviewStatusResponse.builder()
                .hasPurchased(hasPurchased)
                .review(review)
                .build();
    }

    @Override
    public ReviewResponse create(String slug, UUID userId, ReviewRequest request) {
        // INITIALIZE
        Product product = getActiveProductOrThrow(slug);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // VALIDATE
        if (!orderItemRepository.existsDeliveredPurchase(product.getId(), userId)) {
            throw new AppException(ErrorCode.PRODUCT_NOT_PURCHASED);
        }
        if (reviewRepository.existsByProductIdAndUserId(product.getId(), userId)) {
            throw new AppException(ErrorCode.REVIEW_ALREADY_EXISTS);
        }

        // INITIALIZE + UPDATE
        ProductReview review = new ProductReview();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(request.getRating());
        review.setComment(request.getComment());

        // COMMIT
        review = reviewRepository.save(review);
        return reviewMapper.toResponse(review);
    }

    @Override
    public ReviewResponse updateMine(String slug, UUID userId, ReviewRequest request) {
        // INITIALIZE
        Product product = getActiveProductOrThrow(slug);
        ProductReview review = reviewRepository.findByProductIdAndUserId(product.getId(), userId)
                .orElseThrow(() -> new AppException(ErrorCode.REVIEW_NOT_FOUND));

        // UPDATE
        review.setRating(request.getRating());
        review.setComment(request.getComment());

        // COMMIT
        review = reviewRepository.save(review);
        return reviewMapper.toResponse(review);
    }

    @Override
    public void deleteMine(String slug, UUID userId) {
        Product product = getActiveProductOrThrow(slug);
        ProductReview review = reviewRepository.findByProductIdAndUserId(product.getId(), userId)
                .orElseThrow(() -> new AppException(ErrorCode.REVIEW_NOT_FOUND));
        reviewRepository.delete(review);
    }

    private Product getActiveProductOrThrow(String slug) {
        return productRepository.findBySlugAndIsActiveTrue(slug)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
