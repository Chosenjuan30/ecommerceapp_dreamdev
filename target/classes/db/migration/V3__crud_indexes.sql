-- =====================================================
-- V3__crud_indexes.sql
-- Additional indexes for CRUD query performance
-- =====================================================

-- Users: search by name (admin user management)
CREATE INDEX IF NOT EXISTS idx_user_name
    ON users(first_name, last_name);

CREATE INDEX IF NOT EXISTS idx_user_created
    ON users(created_at DESC);

-- Products: common CRUD filters
CREATE INDEX IF NOT EXISTS idx_product_brand
    ON products(brand);

CREATE INDEX IF NOT EXISTS idx_product_created
    ON products(created_at DESC);

CREATE INDEX IF NOT EXISTS idx_product_price_range
    ON products(price, discount_price);

-- Orders: CRUD list queries
CREATE INDEX IF NOT EXISTS idx_order_created
    ON orders(created_at DESC);

CREATE INDEX IF NOT EXISTS idx_order_user_status
    ON orders(user_id, status);

-- Notifications: CRUD read/unread
CREATE INDEX IF NOT EXISTS idx_notif_user_created
    ON notifications(user_id, created_at DESC);

-- Coupons: CRUD lookups
CREATE INDEX IF NOT EXISTS idx_coupon_active
    ON coupons(is_active, expires_at);

-- Vendor profiles: CRUD admin list
CREATE INDEX IF NOT EXISTS idx_vendor_created
    ON vendor_profiles(created_at DESC);

-- Reviews: CRUD product ratings
CREATE INDEX IF NOT EXISTS idx_review_rating
    ON reviews(product_id, rating);
