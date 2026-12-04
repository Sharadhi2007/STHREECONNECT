-- ============================================================================
-- SthreeConnect Sample Data Script (MySQL 8.x / MariaDB Compatible)
-- Run AFTER schema.sql.
-- Safe development/demo accounts: all demo users share demo password Demo@1234
-- (for local demonstration only; do not use in production).
-- ============================================================================

USE sthreeconnect_db;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE expenses;
TRUNCATE TABLE earnings_records;
TRUNCATE TABLE group_announcements;
TRUNCATE TABLE notifications;
TRUNCATE TABLE material_requests;
TRUNCATE TABLE raw_materials;
TRUNCATE TABLE order_allocations;
TRUNCATE TABLE production_tasks;
TRUNCATE TABLE order_items;
TRUNCATE TABLE orders;
TRUNCATE TABLE cart_items;
TRUNCATE TABLE carts;
TRUNCATE TABLE products;
TRUNCATE TABLE product_categories;
TRUNCATE TABLE group_members;
TRUNCATE TABLE shg_groups;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- BCrypt hash for demo password: Demo@1234
-- 1. Users: 3 Group Leaders (1-3), 11 SHG Members (4-14), 3 Customers (15-17)
INSERT INTO users (id, full_name, email, phone, password_hash, role, is_active) VALUES
(1,  'Lakshmi Devi',     'leader.pragati@sthreeconnect.demo',   '9845011001', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'GROUP_LEADER', TRUE),
(2,  'Kavitha Rao',      'leader.sahyadri@sthreeconnect.demo',  '9845011002', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'GROUP_LEADER', TRUE),
(3,  'Meena Kumari',     'leader.narmada@sthreeconnect.demo',   '9845011003', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'GROUP_LEADER', TRUE),

(4,  'Ananya Sharma',    'ananya@sthreeconnect.demo',           '9845022001', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(5,  'Bhavani Nair',     'bhavani@sthreeconnect.demo',          '9845022002', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(6,  'Chitra Verma',     'chitra@sthreeconnect.demo',           '9845022003', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(7,  'Deepa Kulkarni',   'deepa@sthreeconnect.demo',            '9845022004', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(8,  'Esha Patel',       'esha@sthreeconnect.demo',             '9845022005', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(9,  'Fathima Begum',    'fathima@sthreeconnect.demo',          '9845022006', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(10, 'Geetha Krishnan',  'geetha@sthreeconnect.demo',           '9845022007', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(11, 'Harini Gowda',     'harini@sthreeconnect.demo',           '9845022008', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(12, 'Indira Joshi',     'indira@sthreeconnect.demo',           '9845022009', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(13, 'Jyothi Reddy',     'jyothi@sthreeconnect.demo',           '9845022010', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),
(14, 'Kalpana Das',      'kalpana@sthreeconnect.demo',          '9845022011', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'SHG_MEMBER', TRUE),

(15, 'Rohan Deshmukh',   'customer@sthreeconnect.demo',         '9845033001', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'CUSTOMER', TRUE),
(16, 'Priya Menon',      'priya.customer@sthreeconnect.demo',   '9845033002', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'CUSTOMER', TRUE),
(17, 'Arjun Hegde',      'arjun.customer@sthreeconnect.demo',   '9845033003', '$2a$10$3pKt/tyYZnJ4MA.5eViOrerTWnNeGA4Dh5mEFx8AowHhue2znHY7.', 'CUSTOMER', TRUE);

-- 2. SHG Groups (3 groups)
INSERT INTO shg_groups (id, name, description, location, registration_code, leader_id, contact_phone, contact_email) VALUES
(1, 'Pragati Women SHG',       'Specializing in eco-friendly bamboo handicrafts, jute bags, and handloom weaves.', 'Mysuru, Karnataka',   'PRAG-2026', 1, '9845011001', 'leader.pragati@sthreeconnect.demo'),
(2, 'Sahyadri Mahila Sangha',  'Producers of natural spice blends, cold-pressed oils, millet snacks, and organic foods.', 'Shivamogga, Karnataka', 'SAHY-2026', 2, '9845011002', 'leader.sahyadri@sthreeconnect.demo'),
(3, 'Narmada Gramin Artisans', 'Creators of terracotta home decor, block-printed textiles, and beaded jewelry.', 'Dharwad, Karnataka',  'NARM-2026', 3, '9845011003', 'leader.narmada@sthreeconnect.demo');

-- 3. Group Members (11 members across the 3 groups; 1 pending join request in group 1)
INSERT INTO group_members (id, group_id, user_id, status, specialty, daily_capacity, joined_at) VALUES
(1,  1, 4,  'APPROVED', 'Bamboo & Cane Weaving',      30, '2026-08-10 10:00:00'),
(2,  1, 5,  'APPROVED', 'Jute Tote Stitching',        25, '2026-08-12 10:00:00'),
(3,  1, 6,  'APPROVED', 'Handloom Cotton Finishing',  25, '2026-08-15 10:00:00'),
(4,  1, 7,  'APPROVED', 'Natural Dyeing & Packaging', 20, '2026-08-20 10:00:00'),
(5,  1, 8,  'PENDING',  'Macrame & Wall Hangings',    15, NULL),

(6,  2, 9,  'APPROVED', 'Organic Spice Blending',     35, '2026-08-14 09:30:00'),
(7,  2, 10, 'APPROVED', 'Millet Laddoo & Snacks',     30, '2026-08-18 09:30:00'),
(8,  2, 11, 'APPROVED', 'Herbal Tea & Pickle Packing',25, '2026-08-22 09:30:00'),

(9,  3, 12, 'APPROVED', 'Terracotta Pottery',         20, '2026-08-11 11:00:00'),
(10, 3, 13, 'APPROVED', 'Block Print Cotton Scarves', 25, '2026-08-19 11:00:00'),
(11, 3, 14, 'APPROVED', 'Beaded & Terracotta Jewelry',30, '2026-08-25 11:00:00');

-- 4. Product Categories
INSERT INTO product_categories (id, name, description) VALUES
(1, 'Handicrafts',             'Handcrafted bamboo, cane, jute, and traditional artisan crafts'),
(2, 'Handmade Clothing',       'Handloom sarees, dupattas, kurtis, and block-printed apparel'),
(3, 'Food Products',           'Traditional homemade snacks, pickles, spice mixes, and preserves'),
(4, 'Home Decorations',        'Terracotta lamps, wall hangings, table runners, and artisanal decor'),
(5, 'Accessories',             'Handwoven tote bags, jewelry, pouches, and embroidered accessories'),
(6, 'Organic Products',        'Chemical-free honey, herbal soaps, cold-pressed oils, and teas'),
(7, 'Other Handmade Products', 'Eco-friendly stationery, gift hampers, and custom handmade items');

-- 5. Products (14 realistic products)
INSERT INTO products (id, group_id, created_by, category_id, name, description, price, available_quantity, is_available, image_url) VALUES
(1,  1, 1, 1, 'Handwoven Bamboo Basket Set',      'Set of 3 durable, eco-friendly bamboo storage baskets crafted by Pragati artisans.', 480.00, 140, TRUE, '/images/products/bamboo-basket.svg'),
(2,  1, 4, 5, 'Eco Jute & Cotton Tote Bag',       'Sturdy hand-stitched jute shopping tote with cotton handles and traditional motif.', 290.00, 220, TRUE, '/images/products/jute-tote.svg'),
(3,  1, 5, 2, 'Handloom Cotton Stole',            'Soft breathable handloom cotton stole dyed with natural indigo and turmeric.', 550.00, 75,  TRUE, '/images/products/cotton-stole.svg'),
(4,  1, 6, 4, 'Boho Macrame Wall Hanging',        'Intricately knotted unbleached cotton cord wall decor for living spaces.', 620.00, 45,  TRUE, '/images/products/macrame-decor.svg'),
(5,  1, 7, 7, 'Seed-Paper Handmade Gift Box',     'Set of 10 plantable seed-paper greeting cards with pressed wildflowers.', 340.00, 90,  TRUE, '/images/products/seed-cards.svg'),

(6,  2, 2, 3, 'Homemade Mango & Garlic Pickle',   'Sun-cured traditional Karnataka style pickle prepared with cold-pressed sesame oil.', 240.00, 120, TRUE, '/images/products/mango-pickle.svg'),
(7,  2, 9, 6, 'Wild Forest Raw Honey (500g)',     'Unprocessed ethically harvested forest honey rich in natural antioxidants.', 420.00, 80,  TRUE, '/images/products/forest-honey.svg'),
(8,  2, 10,3, 'Ragi & Jaggery Millet Laddoo Box', 'Nutritious box of 12 handmade finger-millet and organic jaggery laddoos.', 280.00, 110, TRUE, '/images/products/millet-laddoo.svg'),
(9,  2, 11,6, 'Tulsi & Lemongrass Herbal Tea',    'Aromatic caffeine-free herbal infusion dried naturally by Sahyadri women.', 210.00, 95,  TRUE, '/images/products/herbal-tea.svg'),
(10, 2, 2, 6, 'Neem & Sandalwood Handmade Soap',  'Pack of 3 cold-process herbal bath bars crafted with pure botanical oils.', 260.00, 130, TRUE, '/images/products/herbal-soap.svg'),

(11, 3, 3, 4, 'Hand-Painted Terracotta Diya Set', 'Festive set of 8 kiln-fired clay diyas hand-painted with mineral pigments.', 320.00, 160, TRUE, '/images/products/terracotta-diya.svg'),
(12, 3, 12,4, 'Terracotta Planter Trio',          'Breathable handcrafted clay tabletop planters ideal for succulents and herbs.', 590.00, 60,  TRUE, '/images/products/terracotta-planter.svg'),
(13, 3, 13,2, 'Block-Printed Mulmul Dupatta',     'Lightweight cotton mulmul dupatta featuring hand-carved wooden block prints.', 690.00, 50,  TRUE, '/images/products/block-dupatta.svg'),
(14, 3, 14,5, 'Handcrafted Terracotta Necklace',  'Lightweight kiln-baked clay and cotton thread statement necklace with earrings.', 390.00, 85,  TRUE, '/images/products/clay-jewelry.svg');

-- 6. Carts
INSERT INTO carts (id, customer_id) VALUES (1, 15), (2, 16), (3, 17);

INSERT INTO cart_items (id, cart_id, product_id, quantity) VALUES
(1, 1, 7, 2),
(2, 1, 11, 1);

-- 7. Orders (including a 100-unit corporate gift order for Collaborative Order Allocation!)
INSERT INTO orders (id, order_number, customer_id, group_id, total_amount, status, shipping_address, contact_phone, notes, created_at, updated_at) VALUES
(1, 'ORD-2026-1001', 15, 1, 29000.00, 'IN_PRODUCTION',      '42 MG Road, Indiranagar, Bengaluru 560038', '9845033001', 'Bulk corporate eco-gift order of 100 jute bags', '2026-11-26 10:15:00', '2026-11-27 09:00:00'),
(2, 'ORD-2026-1002', 16, 1, 4800.00,  'COMPLETED',          '18 Saraswathipuram, Mysuru 570009',         '9845033002', 'Deliver before weekend event',                    '2026-10-18 14:20:00', '2026-10-28 16:30:00'),
(3, 'ORD-2026-1003', 17, 1, 2750.00,  'COMPLETED',          '77 Malleshwaram, Bengaluru 560003',          '9845033003', 'Gift wrap requested',                             '2026-11-10 11:00:00', '2026-11-18 17:00:00'),
(4, 'ORD-2026-1004', 15, 1, 1240.00,  'NEW_ORDER',          '42 MG Road, Indiranagar, Bengaluru 560038', '9845033001', 'Call upon arrival',                               '2026-12-02 15:30:00', '2026-12-02 15:30:00'),
(5, 'ORD-2026-1005', 16, 2, 1680.00,  'COMPLETED',          '18 Saraswathipuram, Mysuru 570009',         '9845033002', 'Standard delivery',                               '2026-11-12 09:45:00', '2026-11-19 14:10:00'),
(6, 'ORD-2026-1006', 17, 3, 1950.00,  'READY_FOR_DELIVERY', '77 Malleshwaram, Bengaluru 560003',          '9845033003', 'Fragile clay items - pack carefully',             '2026-11-28 13:00:00', '2026-12-01 18:00:00');

-- 8. Order Items
INSERT INTO order_items (id, order_id, product_id, product_name, quantity, unit_price, subtotal) VALUES
(1, 1, 2,  'Eco Jute & Cotton Tote Bag',       100, 290.00, 29000.00),
(2, 2, 1,  'Handwoven Bamboo Basket Set',      10,  480.00, 4800.00),
(3, 3, 3,  'Handloom Cotton Stole',            5,   550.00, 2750.00),
(4, 4, 4,  'Boho Macrame Wall Hanging',        2,   620.00, 1240.00),
(5, 5, 7,  'Wild Forest Raw Honey (500g)',     4,   420.00, 1680.00),
(6, 6, 14, 'Handcrafted Terracotta Necklace',  5,   390.00, 1950.00);

-- 9. Collaborative Order Allocations (100 bags divided: 30 + 25 + 25 + 20!)
INSERT INTO order_allocations (id, order_id, order_item_id, member_id, assigned_by, assigned_quantity, completed_quantity, status, notes) VALUES
(1, 1, 1, 4, 1, 30, 30, 'COMPLETED',   'Stitching & bamboo handle attachment complete'),
(2, 1, 1, 5, 1, 25, 20, 'IN_PROGRESS', '20 totes finished, 5 handles remaining'),
(3, 1, 1, 6, 1, 25, 15, 'IN_PROGRESS', '15 totes completed with motif print'),
(4, 1, 1, 7, 1, 20, 0,  'ASSIGNED',    'Queued for natural dye finishing and quality check'),

(5, 2, 2, 4, 1, 6,  6,  'COMPLETED',   'Completed ahead of schedule'),
(6, 2, 2, 5, 1, 4,  4,  'COMPLETED',   'Completed and packed'),
(7, 6, 6, 14,3, 5,  5,  'COMPLETED',   'All 5 terracotta necklaces glazed and boxed');

-- 10. Production Tasks
INSERT INTO production_tasks (id, group_id, assigned_to, assigned_by, order_id, title, description, target_quantity, completed_quantity, status, due_date) VALUES
(1, 1, 4, 1, 1, 'Weave bamboo handle grips for Tote Order', 'Prepare 30 seasoned bamboo handle sets for Eco Jute Tote Bags', 30, 30, 'COMPLETED',   '2026-12-01'),
(2, 1, 5, 1, 1, 'Stitch main jute bag bodies (Batch B)',     'Cut and double-stitch 25 tote bodies with inner pocket',        25, 20, 'IN_PROGRESS', '2026-12-06'),
(3, 1, 6, 1, 1, 'Screen-print Pragati motif on bags',       'Print botanical leaf motif using eco-friendly ink',             25, 15, 'IN_PROGRESS', '2026-12-07'),
(4, 1, 7, 1, 1, 'Final QC & eco-wrapping of 20 bags',       'Inspect seams, attach care tags, and bundle in cotton wraps',   20, 0,  'ASSIGNED',    '2026-12-09'),
(5, 2, 9, 2, NULL, 'Dry & grind turmeric batch for winter stock', 'Process 15 kg organic turmeric roots for packaging',       15, 10, 'IN_PROGRESS', '2026-12-08'),
(6, 3, 12,3, NULL, 'Kiln-fire 40 terracotta planters',      'Prepare medium clay planters for December craft fair',          40, 28, 'IN_PROGRESS', '2026-12-10');

-- 11. Raw Materials (Surplus & Required)
INSERT INTO raw_materials (id, group_id, added_by, name, description, unit, quantity, listing_type, status) VALUES
(1, 1, 1, 'Treated Bamboo Strips',       'Seasoned split bamboo strips ready for basketry and handles.', 'kg',     45.00, 'SURPLUS',  'AVAILABLE'),
(2, 1, 4, 'Unbleached Jute Fabric Rolls','Heavy-duty woven jute fabric left over from bulk purchase.',   'meters', 80.00, 'SURPLUS',  'REQUESTED'),
(3, 2, 2, 'Cold-Pressed Sesame Oil',     'Pure wood-pressed sesame oil suitable for pickles & soaps.',   'liters', 30.00, 'SURPLUS',  'AVAILABLE'),
(4, 3, 3, 'Natural Indigo Dye Powder',   'Plant-derived indigo dye for cotton stoles and dupattas.',     'kg',     12.00, 'SURPLUS',  'AVAILABLE'),
(5, 3, 13,'Organic Cotton Packaging Twine','Strong natural twine needed for clay craft gift boxes.',     'rolls',  20.00, 'REQUIRED', 'AVAILABLE'),
(6, 2, 10,'Food-Grade Kraft Pouches',    'Stand-up zip pouches for millet laddoo & herbal tea packs.',   'packs',  50.00, 'REQUIRED', 'AVAILABLE');

-- 12. Material Requests
INSERT INTO material_requests (id, material_id, requesting_group_id, requested_by, requested_quantity, status, notes, responded_by) VALUES
(1, 2, 3, 13, 15.00, 'REQUESTED', 'Need 15 meters of jute fabric for gift hampers in Dharwad', NULL),
(2, 3, 1, 7,  5.00,  'APPROVED',  'Needed for natural oil finish on bamboo trays', 2),
(3, 1, 3, 12, 10.00, 'FULFILLED', 'Used for bamboo-terracotta fusion lamp frames', 1);

-- 13. Group Announcements
INSERT INTO group_announcements (id, group_id, author_id, title, content) VALUES
(1, 1, 1, 'Bulk Corporate Order Milestone', 'Great teamwork on ORD-2026-1001! We have completed 65 of 100 jute tote bags. Please update your allocation progress daily by 6 PM.'),
(2, 1, 1, 'Monthly Quality & Packaging Workshop', 'This Saturday at 10:30 AM at the Mysuru Community Hall we will review eco-packaging standards for upcoming holiday orders.'),
(3, 2, 2, 'FSSAI Hygiene Audit Completed', 'Congratulations to all Sahyadri members for passing our quarterly kitchen hygiene check with full marks!'),
(4, 3, 3, 'Dharwad Craft Fair Booth Confirmed', 'Our SHG has been allotted Stall #12 for the weekend Artisan Expo. Let us stock terracotta diyas and block-printed dupattas.');

-- 14. Notifications
INSERT INTO notifications (id, user_id, title, message, type, is_read) VALUES
(1, 1, 'Production Update on ORD-2026-1001', 'Bhavani Nair updated Eco Jute & Cotton Tote Bag (20/25). Overall order completion: 65%.', 'PRODUCTION', FALSE),
(2, 1, 'New Member Join Request', 'Esha Patel has requested to join Pragati Women SHG.', 'MEMBERSHIP', FALSE),
(3, 1, 'New Customer Order ORD-2026-1004', 'Rohan Deshmukh placed an order worth INR 1240.00 with Pragati Women SHG.', 'ORDER', FALSE),
(4, 5, 'New Order Allocation: ORD-2026-1001', 'You were assigned 25 units of Eco Jute & Cotton Tote Bag.', 'ALLOCATION', TRUE),
(5, 7, 'New Order Allocation: ORD-2026-1001', 'You were assigned 20 units of Eco Jute & Cotton Tote Bag.', 'ALLOCATION', FALSE),
(6, 15,'Order ORD-2026-1001 Updated', 'Your order status is now IN PRODUCTION.', 'ORDER', FALSE);

-- 15. Earnings Records (for Completed Orders)
INSERT INTO earnings_records (id, group_id, order_id, member_id, description, amount, recorded_date) VALUES
(1, 1, 2, NULL, 'Order ORD-2026-1002 completed (Bamboo Basket Sets)', 4800.00, '2026-10-28'),
(2, 1, 3, NULL, 'Order ORD-2026-1003 completed (Handloom Cotton Stoles)', 2750.00, '2026-11-18'),
(3, 1, NULL, NULL, 'Local Mysuru Handicraft Exhibition Sales', 6400.00, '2026-11-24'),
(4, 2, 5, NULL, 'Order ORD-2026-1005 completed (Wild Forest Raw Honey)', 1680.00, '2026-11-19');

-- 16. Expenses
INSERT INTO expenses (id, group_id, recorded_by, category, description, amount, expense_date) VALUES
(1, 1, 1, 'Raw Materials',   'Bulk raw jute yarn & natural indigo dye purchase', 2200.00, '2026-10-15'),
(2, 1, 1, 'Packaging',       'Recycled kraft boxes, tags, and cotton twine',     850.00,  '2026-11-05'),
(3, 1, 1, 'Logistics',       'Regional courier & local transport charges',       620.00,  '2026-11-20'),
(4, 2, 2, 'Packaging',       'Glass honey jars & tamper-proof seals',            540.00,  '2026-11-10');
