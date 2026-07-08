-- =============================================================================
--  V5 — Multi-image cho product + bỏ emoji
--
--  Why:
--  1. Trước: 1 product có 1 image_url + 1 emoji. Yêu cầu mới: nhiều ảnh / 1 product.
--  2. Bỏ emoji khỏi product (vẫn giữ ở blog + category — đó là tính năng riêng).
--  3. order_items.product_emoji giữ nguyên để lịch sử đơn hàng cũ không vỡ;
--     đơn mới sẽ set null (không có nguồn để snapshot).
-- =============================================================================

-- 1. Bảng product_images — quan hệ many-to-one với products
CREATE TABLE product_images (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id  UUID         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    url         TEXT         NOT NULL,
    sort_order  SMALLINT     NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL
);

CREATE INDEX idx_product_images_product ON product_images(product_id);

--CREATE TRIGGER trg_product_images_updated_at
--    BEFORE UPDATE ON product_images
--    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- 2. Migrate existing image_url sang product_images (giữ data cũ nếu có)
INSERT INTO product_images (product_id, url, sort_order)
SELECT id, image_url, 0 FROM products WHERE image_url IS NOT NULL AND image_url <> '';

-- 3. Drop emoji + image_url khỏi products
ALTER TABLE products DROP COLUMN emoji;
ALTER TABLE products DROP COLUMN image_url;
