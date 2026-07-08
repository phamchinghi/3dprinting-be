-- =============================================================================
--  V4 — Add image_url to products
--
--  Why: Admin cần upload ảnh sản phẩm (trước đây chỉ có video_url + emoji).
--  Nullable vì product cũ chưa có ảnh, và emoji vẫn dùng làm fallback hiển thị.
-- =============================================================================

ALTER TABLE products ADD COLUMN image_url TEXT;
