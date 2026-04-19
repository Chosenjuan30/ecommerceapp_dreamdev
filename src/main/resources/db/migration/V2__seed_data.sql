-- =====================================================
-- V2__seed_data.sql — Seed categories and admin user
-- =====================================================

-- Default admin user  (password: Admin@1234)
INSERT INTO users (id, first_name, last_name, email, password, role, is_active, is_email_verified, wallet_balance)
VALUES (
    uuid_generate_v4(),
    'Super', 'Admin',
    'admin@ecommerce.com',
    '$2a$12$LwxRXRRN3N6LJJx9Z6dCHOUzA3BfMBiBlUoXk1a6.cLYqGl0aX4ly',
    'ADMIN',
    TRUE, TRUE, 0.0
) ON CONFLICT (email) DO NOTHING;

-- Root categories
INSERT INTO categories (id, name, description, is_active) VALUES
    ('11111111-0000-0000-0000-000000000001', 'Electronics',     'Gadgets, phones, laptops, accessories', TRUE),
    ('11111111-0000-0000-0000-000000000002', 'Fashion',         'Clothing, shoes, bags and accessories', TRUE),
    ('11111111-0000-0000-0000-000000000003', 'Home & Living',   'Furniture, appliances, decor',          TRUE),
    ('11111111-0000-0000-0000-000000000004', 'Health & Beauty', 'Skincare, wellness, supplements',       TRUE),
    ('11111111-0000-0000-0000-000000000005', 'Food & Grocery',  'Fresh produce, packaged food, drinks',  TRUE),
    ('11111111-0000-0000-0000-000000000006', 'Sports',          'Fitness equipment, sportswear',         TRUE),
    ('11111111-0000-0000-0000-000000000007', 'Books',           'Textbooks, novels, self-help',          TRUE),
    ('11111111-0000-0000-0000-000000000008', 'Automotive',      'Car accessories, spare parts',          TRUE)
ON CONFLICT (name) DO NOTHING;

-- Sub-categories
INSERT INTO categories (id, name, description, parent_id, is_active) VALUES
    (uuid_generate_v4(), 'Smartphones',    'All smartphones',       '11111111-0000-0000-0000-000000000001', TRUE),
    (uuid_generate_v4(), 'Laptops',        'Laptops and notebooks', '11111111-0000-0000-0000-000000000001', TRUE),
    (uuid_generate_v4(), 'Accessories',    'Phone accessories',     '11111111-0000-0000-0000-000000000001', TRUE),
    (uuid_generate_v4(), 'Men''s Clothing','Shirts, trousers, etc', '11111111-0000-0000-0000-000000000002', TRUE),
    (uuid_generate_v4(), 'Women''s Fashion','Dresses, handbags',    '11111111-0000-0000-0000-000000000002', TRUE),
    (uuid_generate_v4(), 'Sneakers',       'Casual & sports shoes', '11111111-0000-0000-0000-000000000002', TRUE)
ON CONFLICT (name) DO NOTHING;

-- Sample promo coupons
INSERT INTO coupons (code, discount_percentage, min_order_amount, max_uses, is_active, expires_at) VALUES
    ('WELCOME10', 10.0,  0,    1000, TRUE, NOW() + INTERVAL '1 year'),
    ('SAVE20',    20.0,  5000, 500,  TRUE, NOW() + INTERVAL '90 days'),
    ('NEWUSER15', 15.0,  2000, 2000, TRUE, NOW() + INTERVAL '6 months')
ON CONFLICT (code) DO NOTHING;
