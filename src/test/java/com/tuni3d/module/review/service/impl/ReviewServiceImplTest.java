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
import com.tuni3d.module.user.entity.User;
import com.tuni3d.module.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test thuần Mockito (không Spring context, không DB) cho ReviewServiceImpl —
 * cover mọi nhánh business logic: purchase-gate, duplicate-guard, not-found, CRUD.
 * Query JPQL thật (OrderItemRepository.existsDeliveredPurchase) và @Formula
 * (Product.rating/reviewCount) đã verify sống qua docker + curl trong lúc build
 * tính năng — không lặp lại ở đây vì Mockito mock repository nên không chạm SQL thật.
 */
@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock private ProductReviewRepository reviewRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private ReviewMapper reviewMapper;

    private ReviewServiceImpl service;

    private static final String SLUG = "mo-hinh-rong-phun-lua";

    private UUID productId;
    private UUID userId;
    private Product product;
    private User user;

    @BeforeEach
    void setUp() {
        service = new ReviewServiceImpl(reviewRepository, productRepository, userRepository, orderItemRepository, reviewMapper);

        productId = UUID.randomUUID();
        userId = UUID.randomUUID();

        product = new Product();
        product.setId(productId);
        product.setSlug(SLUG);

        user = new User();
        user.setId(userId);
        user.setName("Nguyễn Văn An");
    }

    private static ReviewRequest requestOf(int rating, String comment) {
        ReviewRequest r = new ReviewRequest();
        r.setRating(rating);
        r.setComment(comment);
        return r;
    }

    private static void assertErrorCode(Throwable ex, ErrorCode expected) {
        assertThat(ex).isInstanceOf(AppException.class);
        assertThat(((AppException) ex).getErrorCode()).isEqualTo(expected);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  listByProductSlug
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("listByProductSlug")
    class ListByProductSlug {

        @Test
        @DisplayName("trả về danh sách review đã map khi product tồn tại")
        void returnsMappedPage_whenProductExists() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));

            ProductReview entity = new ProductReview();
            ReviewResponse mapped = ReviewResponse.builder().id(UUID.randomUUID()).rating(5).build();
            Page<ProductReview> page = new PageImpl<>(List.of(entity));
            when(reviewRepository.findByProductIdOrderByCreatedAtDesc(eq(productId), any())).thenReturn(page);
            when(reviewMapper.toResponse(entity)).thenReturn(mapped);

            PageResponse<ReviewResponse> result = service.listByProductSlug(SLUG, 1, 20);

            assertThat(result.getItems()).containsExactly(mapped);
            assertThat(result.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_FOUND khi slug không tồn tại / không active")
        void throwsProductNotFound_whenSlugMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.listByProductSlug(SLUG, 1, 20));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_FOUND);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  getMyStatus
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getMyStatus")
    class GetMyStatus {

        @Test
        @DisplayName("hasPurchased=true, review=null khi đã mua (DELIVERED) nhưng chưa đánh giá")
        void purchasedNotYetReviewed() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(true);
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.empty());

            MyReviewStatusResponse status = service.getMyStatus(SLUG, userId);

            assertThat(status.isHasPurchased()).isTrue();
            assertThat(status.getReview()).isNull();
        }

        @Test
        @DisplayName("hasPurchased=true, review khác null khi user đã đánh giá rồi")
        void purchasedAndAlreadyReviewed() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(true);

            ProductReview existing = new ProductReview();
            ReviewResponse mapped = ReviewResponse.builder().id(UUID.randomUUID()).rating(4).build();
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.of(existing));
            when(reviewMapper.toResponse(existing)).thenReturn(mapped);

            MyReviewStatusResponse status = service.getMyStatus(SLUG, userId);

            assertThat(status.isHasPurchased()).isTrue();
            assertThat(status.getReview()).isEqualTo(mapped);
        }

        @Test
        @DisplayName("hasPurchased=false khi chưa từng có đơn DELIVERED cho sản phẩm này")
        void notPurchased() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(false);
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.empty());

            MyReviewStatusResponse status = service.getMyStatus(SLUG, userId);

            assertThat(status.isHasPurchased()).isFalse();
            assertThat(status.getReview()).isNull();
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_FOUND khi slug không tồn tại")
        void throwsProductNotFound_whenSlugMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.getMyStatus(SLUG, userId));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_FOUND);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  create
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("tạo review thành công khi đã mua (DELIVERED) và chưa từng đánh giá sản phẩm này")
        void createsSuccessfully_whenPurchasedAndNotYetReviewed() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(true);
            when(reviewRepository.existsByProductIdAndUserId(productId, userId)).thenReturn(false);
            when(reviewRepository.save(any(ProductReview.class))).thenAnswer(inv -> inv.getArgument(0));

            ReviewResponse mapped = ReviewResponse.builder().rating(5).comment("Rất đẹp").build();
            when(reviewMapper.toResponse(any(ProductReview.class))).thenReturn(mapped);

            ReviewResponse result = service.create(SLUG, userId, requestOf(5, "Rất đẹp"));

            assertThat(result).isEqualTo(mapped);
            verify(reviewRepository).save(argThatReview(r ->
                    r.getProduct() == product
                            && r.getUser() == user
                            && r.getRating() == 5
                            && "Rất đẹp".equals(r.getComment())));
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_PURCHASED khi chưa có đơn DELIVERED chứa sản phẩm này — không được save")
        void throwsProductNotPurchased_whenNoDeliveredOrder() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(false);

            Throwable ex = catchThrowable(() -> service.create(SLUG, userId, requestOf(5, null)));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_PURCHASED);
            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("ném REVIEW_ALREADY_EXISTS khi user đã đánh giá sản phẩm này rồi — không được save")
        void throwsReviewAlreadyExists_whenDuplicateReview() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(orderItemRepository.existsDeliveredPurchase(productId, userId)).thenReturn(true);
            when(reviewRepository.existsByProductIdAndUserId(productId, userId)).thenReturn(true);

            Throwable ex = catchThrowable(() -> service.create(SLUG, userId, requestOf(4, null)));

            assertErrorCode(ex, ErrorCode.REVIEW_ALREADY_EXISTS);
            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_FOUND khi slug không tồn tại — không query purchase/user")
        void throwsProductNotFound_whenSlugMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.create(SLUG, userId, requestOf(5, null)));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_FOUND);
            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("ném USER_NOT_FOUND khi userId trong JWT không còn tồn tại trong DB")
        void throwsUserNotFound_whenUserMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.create(SLUG, userId, requestOf(5, null)));

            assertErrorCode(ex, ErrorCode.USER_NOT_FOUND);
            verify(reviewRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  updateMine
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateMine")
    class UpdateMine {

        @Test
        @DisplayName("sửa rating + comment của review hiện có, không re-check purchase")
        void updatesExistingReview() {
            ProductReview existing = new ProductReview();
            existing.setProduct(product);
            existing.setUser(user);
            existing.setRating(2);
            existing.setComment("cũ");

            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.of(existing));
            when(reviewRepository.save(existing)).thenReturn(existing);

            ReviewResponse mapped = ReviewResponse.builder().rating(4).comment("mới").build();
            when(reviewMapper.toResponse(existing)).thenReturn(mapped);

            ReviewResponse result = service.updateMine(SLUG, userId, requestOf(4, "mới"));

            assertThat(result).isEqualTo(mapped);
            assertThat(existing.getRating()).isEqualTo(4);
            assertThat(existing.getComment()).isEqualTo("mới");
            // updateMine không được gọi lại existsDeliveredPurchase — sửa review không re-gate mua hàng
            verify(orderItemRepository, never()).existsDeliveredPurchase(any(), any());
        }

        @Test
        @DisplayName("ném REVIEW_NOT_FOUND khi user chưa từng đánh giá sản phẩm này")
        void throwsReviewNotFound_whenNoExistingReview() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.updateMine(SLUG, userId, requestOf(3, null)));

            assertErrorCode(ex, ErrorCode.REVIEW_NOT_FOUND);
            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_FOUND khi slug không tồn tại")
        void throwsProductNotFound_whenSlugMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.updateMine(SLUG, userId, requestOf(3, null)));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_FOUND);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  deleteMine
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteMine")
    class DeleteMine {

        @Test
        @DisplayName("xóa review hiện có của user")
        void deletesExistingReview() {
            ProductReview existing = new ProductReview();
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.of(existing));

            service.deleteMine(SLUG, userId);

            verify(reviewRepository).delete(existing);
        }

        @Test
        @DisplayName("ném REVIEW_NOT_FOUND khi user chưa từng đánh giá sản phẩm này")
        void throwsReviewNotFound_whenNoExistingReview() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.of(product));
            when(reviewRepository.findByProductIdAndUserId(productId, userId)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.deleteMine(SLUG, userId));

            assertErrorCode(ex, ErrorCode.REVIEW_NOT_FOUND);
            verify(reviewRepository, never()).delete(any());
        }

        @Test
        @DisplayName("ném PRODUCT_NOT_FOUND khi slug không tồn tại")
        void throwsProductNotFound_whenSlugMissing() {
            when(productRepository.findBySlugAndIsActiveTrue(SLUG)).thenReturn(Optional.empty());

            Throwable ex = catchThrowable(() -> service.deleteMine(SLUG, userId));

            assertErrorCode(ex, ErrorCode.PRODUCT_NOT_FOUND);
            verify(reviewRepository, never()).delete(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private static Throwable catchThrowable(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        return org.assertj.core.api.Assertions.catchThrowable(callable);
    }

    private static ProductReview argThatReview(java.util.function.Predicate<ProductReview> predicate) {
        return org.mockito.ArgumentMatchers.argThat(predicate::test);
    }
}
