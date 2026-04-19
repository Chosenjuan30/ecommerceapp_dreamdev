-- =====================================================
-- ECommerce Platform - Full Schema
-- V1__init_schema.sql
-- =====================================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ── Users ────────────────────────────────────────────
CREATE TABLE users (
    id                   UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    first_name           VARCHAR(100) NOT NULL,
    last_name            VARCHAR(100) NOT NULL,
    email                VARCHAR(150) NOT NULL UNIQUE,
    phone_number         VARCHAR(20) UNIQUE,
    password             VARCHAR(255) NOT NULL,
    role                 VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
    is_active            BOOLEAN DEFAULT FALSE,
    is_email_verified    BOOLEAN DEFAULT FALSE,
    profile_picture_url  TEXT,
    last_login_at        TIMESTAMP,
    last_spin_at         TIMESTAMP,
    wallet_balance       DOUBLE PRECISION DEFAULT 0.0,
    verification_token   VARCHAR(255),
    reset_password_token VARCHAR(255),
    reset_token_expiry   TIMESTAMP,
    is_deleted           BOOLEAN DEFAULT FALSE,
    created_at           TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_user_email       ON users(email);
CREATE INDEX idx_user_phone       ON users(phone_number);
CREATE INDEX idx_user_role        ON users(role);
CREATE INDEX idx_user_active      ON users(is_active);

-- ── Addresses ────────────────────────────────────────
CREATE TABLE addresses (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    street_address  TEXT NOT NULL,
    city            VARCHAR(100) NOT NULL,
    state           VARCHAR(100) NOT NULL,
    postal_code     VARCHAR(20),
    country         VARCHAR(100) NOT NULL,
    is_default      BOOLEAN DEFAULT FALSE,
    label           VARCHAR(100),
    is_deleted      BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_address_user ON addresses(user_id);

-- ── Categories ───────────────────────────────────────
CREATE TABLE categories (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    image_url   TEXT,
    parent_id   UUID REFERENCES categories(id),
    is_active   BOOLEAN DEFAULT TRUE,
    is_deleted  BOOLEAN DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ── Vendor Profiles ───────────────────────────────────
CREATE TABLE vendor_profiles (
    id                   UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id              UUID NOT NULL UNIQUE REFERENCES users(id),
    business_name        VARCHAR(200) NOT NULL,
    business_description TEXT,
    business_email       VARCHAR(150),
    business_phone       VARCHAR(20),
    cac_number           VARCHAR(50) UNIQUE,
    logo_url             TEXT,
    bank_account_number  VARCHAR(20),
    bank_name            VARCHAR(100),
    account_name         VARCHAR(200),
    status               VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    rejection_reason     TEXT,
    total_sales          DOUBLE PRECISION DEFAULT 0.0,
    rating               DOUBLE PRECISION DEFAULT 0.0,
    rating_count         INTEGER DEFAULT 0,
    is_deleted           BOOLEAN DEFAULT FALSE,
    created_at           TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_vendor_status ON vendor_profiles(status);
CREATE INDEX idx_vendor_user   ON vendor_profiles(user_id);

-- ── Products ─────────────────────────────────────────
CREATE TABLE products (
    id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    vendor_id        UUID NOT NULL REFERENCES vendor_profiles(id),
    category_id      UUID REFERENCES categories(id),
    name             VARCHAR(300) NOT NULL,
    description      TEXT,
    price            NUMERIC(12,2) NOT NULL,
    discount_price   NUMERIC(12,2),
    stock_quantity   INTEGER NOT NULL DEFAULT 0,
    brand            VARCHAR(100),
    sku              VARCHAR(100),
    weight           VARCHAR(50),
    dimensions       VARCHAR(100),
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    average_rating   DOUBLE PRECISION DEFAULT 0.0,
    review_count     INTEGER DEFAULT 0,
    sales_count      INTEGER DEFAULT 0,
    is_deleted       BOOLEAN DEFAULT FALSE,
    created_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_product_vendor   ON products(vendor_id);
CREATE INDEX idx_product_category ON products(category_id);
CREATE INDEX idx_product_status   ON products(status);
CREATE INDEX idx_product_name     ON products(name);
CREATE INDEX idx_product_price    ON products(price);

-- Product images (element collection)
CREATE TABLE product_images (
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    image_url  TEXT NOT NULL
);

-- Product tags
CREATE TABLE product_tags (
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    tag        VARCHAR(100) NOT NULL
);

-- ── Carts ────────────────────────────────────────────
CREATE TABLE carts (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL UNIQUE REFERENCES users(id),
    coupon_code     VARCHAR(50),
    discount_amount NUMERIC(12,2) DEFAULT 0,
    is_deleted      BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE cart_items (
    id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    cart_id    UUID NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity   INTEGER NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL,
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_cart_items_cart ON cart_items(cart_id);

-- ── Orders ───────────────────────────────────────────
CREATE TABLE orders (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_number        VARCHAR(30) NOT NULL UNIQUE,
    user_id             UUID NOT NULL REFERENCES users(id),
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    shipping_address_id UUID REFERENCES addresses(id),
    subtotal            NUMERIC(12,2) NOT NULL,
    shipping_fee        NUMERIC(12,2) DEFAULT 0,
    discount_amount     NUMERIC(12,2) DEFAULT 0,
    total_amount        NUMERIC(12,2) NOT NULL,
    coupon_code         VARCHAR(50),
    tracking_number     VARCHAR(100),
    estimated_delivery  TIMESTAMP,
    delivered_at        TIMESTAMP,
    cancelled_at        TIMESTAMP,
    cancellation_reason TEXT,
    delivery_notes      TEXT,
    is_deleted          BOOLEAN DEFAULT FALSE,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_order_user   ON orders(user_id);
CREATE INDEX idx_order_status ON orders(status);
CREATE INDEX idx_order_number ON orders(order_number);

CREATE TABLE order_items (
    id                UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id          UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id        UUID NOT NULL REFERENCES products(id),
    product_name      VARCHAR(300) NOT NULL,
    product_image_url TEXT,
    quantity          INTEGER NOT NULL,
    unit_price        NUMERIC(12,2) NOT NULL,
    total_price       NUMERIC(12,2) NOT NULL,
    vendor_id         VARCHAR(100),
    vendor_name       VARCHAR(200),
    is_deleted        BOOLEAN DEFAULT FALSE,
    created_at        TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_order_items_order ON order_items(order_id);

CREATE TABLE order_status_history (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id        UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    previous_status VARCHAR(20),
    new_status      VARCHAR(20) NOT NULL,
    changed_at      TIMESTAMP DEFAULT NOW(),
    changed_by      VARCHAR(200),
    note            TEXT,
    is_deleted      BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ── Payments ─────────────────────────────────────────
CREATE TABLE payments (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id           UUID NOT NULL UNIQUE REFERENCES orders(id),
    user_id            UUID NOT NULL REFERENCES users(id),
    payment_reference  VARCHAR(100) NOT NULL UNIQUE,
    external_reference VARCHAR(200),
    amount             NUMERIC(12,2) NOT NULL,
    payment_method     VARCHAR(30) NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    gateway_response   TEXT,
    paid_at            TIMESTAMP,
    refunded_at        TIMESTAMP,
    failure_reason     TEXT,
    is_deleted         BOOLEAN DEFAULT FALSE,
    created_at         TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_reference ON payments(payment_reference);
CREATE INDEX idx_payment_order     ON payments(order_id);
CREATE INDEX idx_payment_user      ON payments(user_id);

-- ── Notifications ────────────────────────────────────
CREATE TABLE notifications (
    id           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title        VARCHAR(200) NOT NULL,
    message      TEXT NOT NULL,
    type         VARCHAR(50) NOT NULL,
    reference_id VARCHAR(200),
    is_read      BOOLEAN DEFAULT FALSE,
    is_deleted   BOOLEAN DEFAULT FALSE,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_user    ON notifications(user_id);
CREATE INDEX idx_notification_read    ON notifications(is_read);
CREATE INDEX idx_notification_created ON notifications(created_at);

-- ── Reviews ──────────────────────────────────────────
CREATE TABLE reviews (
    id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id UUID NOT NULL REFERENCES products(id),
    user_id    UUID NOT NULL REFERENCES users(id),
    rating     INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT,
    order_id   VARCHAR(100),
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_review_product ON reviews(product_id);
CREATE INDEX idx_review_user    ON reviews(user_id);

-- ── Coupons ──────────────────────────────────────────
CREATE TABLE coupons (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code                VARCHAR(50) NOT NULL UNIQUE,
    discount_percentage DOUBLE PRECISION,
    discount_amount     NUMERIC(12,2),
    min_order_amount    NUMERIC(12,2),
    max_uses            INTEGER,
    used_count          INTEGER DEFAULT 0,
    expires_at          TIMESTAMP,
    is_active           BOOLEAN DEFAULT TRUE,
    is_single_use       BOOLEAN DEFAULT FALSE,
    is_deleted          BOOLEAN DEFAULT FALSE,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ── Spin Results ─────────────────────────────────────
CREATE TABLE spin_results (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id),
    prize_name  VARCHAR(100) NOT NULL,
    prize_type  VARCHAR(30) NOT NULL,
    prize_value DOUBLE PRECISION,
    coupon_code VARCHAR(50),
    is_used     BOOLEAN DEFAULT FALSE,
    is_deleted  BOOLEAN DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_spin_user ON spin_results(user_id);
