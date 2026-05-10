-- =============================================================================
--  V3 — Add password_hash to users + drop FK on audit columns
--
--  Why:
--  1. Email/password registration needs a password_hash column (nullable because
--     social-login users — Google, Facebook, Phone — have no password).
--
--  2. users.created_by / updated_by originally referenced admin_users(id).
--     With JPA Auditing (AuditorAware), any authenticated actor's UUID gets
--     written to these columns. When a customer updates their own profile
--     (P1-3), their UUID is in `users`, not `admin_users` → FK violation.
--     Dropping the FK matches the pattern already used in `orders`,
--     `order_shipping`, and `order_items` (plain UUID, no FK).
-- =============================================================================

-- 1. Add nullable password_hash column
ALTER TABLE users ADD COLUMN password_hash TEXT;

-- 2. Drop FK constraints on audit columns (if they exist)
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_created_by_fkey;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_updated_by_fkey;
