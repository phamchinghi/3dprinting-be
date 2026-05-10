-- =============================================================================
--  TiNi 3D Store — Database Schema
--  Database  : PostgreSQL 15+
--  Source    : ../../../database/01_ddl.sql
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ─── Custom ENUM types ───────────────────────────────────────────────────────
CREATE TYPE user_provider    AS ENUM ('google', 'facebook', 'phone', 'email');
CREATE TYPE account_status   AS ENUM ('active', 'inactive');
CREATE TYPE admin_role       AS ENUM ('admin', 'superadmin');
CREATE TYPE product_badge    AS ENUM ('new', 'sale', 'hot');
CREATE TYPE order_status     AS ENUM ('pending', 'confirmed', 'shipped', 'delivered', 'cancelled');
CREATE TYPE payment_method   AS ENUM ('cod', 'bank', 'ewallet');

-- =============================================================================
--  TABLE: admin_users
-- =============================================================================
CREATE TABLE admin_users (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    username       VARCHAR(50)   UNIQUE NOT NULL,
    password_hash  TEXT          NOT NULL,
    name           VARCHAR(100)  NOT NULL,
    role           admin_role    NOT NULL DEFAULT 'admin',
    status         account_status NOT NULL DEFAULT 'active',
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL
);

-- =============================================================================
--  TABLE: users
-- =============================================================================
CREATE TABLE users (
    id             UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(100)   NOT NULL,
    email          VARCHAR(255)   UNIQUE,
    phone          VARCHAR(20)    UNIQUE,
    avatar_url     TEXT,
    provider       user_provider  NOT NULL,
    provider_id    VARCHAR(255),
    order_count    INT            NOT NULL DEFAULT 0,
    status         account_status NOT NULL DEFAULT 'active',
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by     UUID           REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by     UUID           REFERENCES admin_users(id) ON DELETE SET NULL,
    CONSTRAINT chk_users_contact CHECK (email IS NOT NULL OR phone IS NOT NULL)
);

-- =============================================================================
--  TABLE: categories
-- =============================================================================
CREATE TABLE categories (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    slug           VARCHAR(50)   UNIQUE NOT NULL,
    name_vi        VARCHAR(100)  NOT NULL,
    name_en        VARCHAR(100)  NOT NULL,
    icon_emoji     VARCHAR(10),
    description_vi TEXT,
    description_en TEXT,
    sort_order     SMALLINT      NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by     UUID          REFERENCES admin_users(id) ON DELETE SET NULL
);

-- =============================================================================
--  TABLE: products
-- =============================================================================
CREATE TABLE products (
    id               UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    slug             VARCHAR(100)   UNIQUE NOT NULL,
    name             VARCHAR(200)   NOT NULL,
    category_id      UUID           NOT NULL REFERENCES categories(id),
    price            BIGINT         NOT NULL CHECK (price > 0),
    old_price        BIGINT         CHECK (old_price > 0),
    emoji            VARCHAR(10),
    badge            product_badge,
    description      TEXT,
    long_description TEXT,
    material         VARCHAR(200),
    dimensions       VARCHAR(100),
    in_stock         BOOLEAN        NOT NULL DEFAULT TRUE,
    rating           DECIMAL(3,2)   NOT NULL DEFAULT 0.00
                                    CHECK (rating BETWEEN 0 AND 5),
    review_count     INT            NOT NULL DEFAULT 0,
    video_url        TEXT,
    is_active        BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by       UUID           REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by       UUID           REFERENCES admin_users(id) ON DELETE SET NULL
);

-- =============================================================================
--  TABLE: product_tags
-- =============================================================================
CREATE TABLE product_tags (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id  UUID         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    tag         VARCHAR(50)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  UUID         REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by  UUID         REFERENCES admin_users(id) ON DELETE SET NULL,
    UNIQUE (product_id, tag)
);

-- =============================================================================
--  TABLE: blog_categories
-- =============================================================================
CREATE TABLE blog_categories (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    slug        VARCHAR(50)  UNIQUE NOT NULL,
    name        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  UUID         REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by  UUID         REFERENCES admin_users(id) ON DELETE SET NULL
);

-- =============================================================================
--  TABLE: blog_posts
-- =============================================================================
CREATE TABLE blog_posts (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    slug          VARCHAR(100)  UNIQUE NOT NULL,
    title         VARCHAR(300)  NOT NULL,
    excerpt       TEXT,
    content       TEXT,
    emoji         VARCHAR(10),
    category_id   UUID          REFERENCES blog_categories(id) ON DELETE SET NULL,
    author_id     UUID          REFERENCES admin_users(id) ON DELETE SET NULL,
    is_published  BOOLEAN       NOT NULL DEFAULT FALSE,
    published_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by    UUID          REFERENCES admin_users(id) ON DELETE SET NULL,
    updated_by    UUID          REFERENCES admin_users(id) ON DELETE SET NULL
);

-- =============================================================================
--  TABLE: orders
-- =============================================================================
CREATE TABLE orders (
    id             UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number   VARCHAR(20)     UNIQUE NOT NULL,
    user_id        UUID            REFERENCES users(id) ON DELETE SET NULL,
    status         order_status    NOT NULL DEFAULT 'pending',
    payment_method payment_method  NOT NULL,
    subtotal       BIGINT          NOT NULL CHECK (subtotal >= 0),
    shipping_fee   BIGINT          NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0),
    total          BIGINT          NOT NULL CHECK (total >= 0),
    note           TEXT,
    created_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID
);

-- =============================================================================
--  TABLE: order_shipping
-- =============================================================================
CREATE TABLE order_shipping (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id    UUID          UNIQUE NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    first_name  VARCHAR(50)   NOT NULL,
    last_name   VARCHAR(50)   NOT NULL,
    email       VARCHAR(255),
    phone       VARCHAR(20)   NOT NULL,
    address     TEXT          NOT NULL,
    district    VARCHAR(100),
    province    VARCHAR(100)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID
);

-- =============================================================================
--  TABLE: order_items
-- =============================================================================
CREATE TABLE order_items (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id       UUID          NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id     UUID          REFERENCES products(id) ON DELETE SET NULL,
    product_name   VARCHAR(200)  NOT NULL,
    product_emoji  VARCHAR(10),
    quantity       INT           NOT NULL CHECK (quantity > 0),
    unit_price     BIGINT        NOT NULL CHECK (unit_price > 0),
    subtotal       BIGINT        NOT NULL CHECK (subtotal > 0),
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID
);

-- =============================================================================
--  INDEXES
-- =============================================================================
CREATE INDEX idx_products_category    ON products(category_id);
CREATE INDEX idx_products_slug        ON products(slug);
CREATE INDEX idx_products_active      ON products(is_active) WHERE is_active = TRUE;
CREATE INDEX idx_product_tags_product ON product_tags(product_id);
CREATE INDEX idx_blog_posts_slug      ON blog_posts(slug);
CREATE INDEX idx_blog_posts_category  ON blog_posts(category_id);
CREATE INDEX idx_blog_posts_published ON blog_posts(published_at DESC) WHERE is_published = TRUE;
CREATE INDEX idx_orders_user          ON orders(user_id);
CREATE INDEX idx_orders_status        ON orders(status);
CREATE INDEX idx_orders_created       ON orders(created_at DESC);
CREATE INDEX idx_order_items_order    ON order_items(order_id);
CREATE INDEX idx_users_email          ON users(email) WHERE email IS NOT NULL;
CREATE INDEX idx_users_phone          ON users(phone) WHERE phone IS NOT NULL;

-- =============================================================================
--  TRIGGER: auto-update updated_at on every UPDATE
-- =============================================================================
CREATE OR REPLACE FUNCTION fn_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_admin_users_updated_at   BEFORE UPDATE ON admin_users   FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_users_updated_at         BEFORE UPDATE ON users         FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_categories_updated_at    BEFORE UPDATE ON categories    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_products_updated_at      BEFORE UPDATE ON products      FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_product_tags_updated_at  BEFORE UPDATE ON product_tags  FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_blog_categories_updated_at BEFORE UPDATE ON blog_categories FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_blog_posts_updated_at    BEFORE UPDATE ON blog_posts    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_orders_updated_at        BEFORE UPDATE ON orders        FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_order_shipping_updated_at BEFORE UPDATE ON order_shipping FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
CREATE TRIGGER trg_order_items_updated_at   BEFORE UPDATE ON order_items   FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();
