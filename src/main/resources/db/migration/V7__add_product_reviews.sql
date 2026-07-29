-- =============================================================================
--  V7 — Add product_reviews table
--
--  Why: Đánh giá sản phẩm (1-5 sao + comment). Chỉ user đã MUA sản phẩm (tồn tại
--  order_item với order.status = 'delivered') mới được đánh giá — validate ở tầng
--  service, không phải DB. 1 review / user / product (UNIQUE) — gửi lại coi như sửa.
--  created_by/updated_by KHÔNG có FK — giống orders/order_shipping/order_items,
--  vì actor luôn là customer (users.id), không phải admin_users.id.
--
--  products.rating / products.review_count (V1) từ nay đổi thành GIÁ TRỊ TÍNH ĐỘNG
--  (Hibernate @Formula, xem Product.java) — trung bình cộng + đếm số dòng ở đây,
--  không còn là cột lưu tĩnh nữa.
-- =============================================================================

CREATE TABLE product_reviews (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id  UUID          NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id     UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating      INT           NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     TEXT,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    CONSTRAINT uq_product_reviews_product_user UNIQUE (product_id, user_id)
);

CREATE INDEX idx_product_reviews_product ON product_reviews(product_id);

CREATE TRIGGER trg_product_reviews_updated_at
    BEFORE UPDATE ON product_reviews
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
