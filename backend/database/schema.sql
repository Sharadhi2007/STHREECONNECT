-- ============================================================================
-- SthreeConnect Database Schema (MySQL 8.x / MariaDB Compatible)
-- Tagline: Together We Grow. Together We Succeed.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS sthreeconnect_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sthreeconnect_db;

-- Drop tables in reverse dependency order for clean re-creation
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS expenses;
DROP TABLE IF EXISTS earnings_records;
DROP TABLE IF EXISTS group_announcements;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS material_requests;
DROP TABLE IF EXISTS raw_materials;
DROP TABLE IF EXISTS order_allocations;
DROP TABLE IF EXISTS production_tasks;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS carts;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS product_categories;
DROP TABLE IF EXISTS group_members;
DROP TABLE IF EXISTS shg_groups;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Users
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_users_role CHECK (role IN ('CUSTOMER', 'SHG_MEMBER', 'GROUP_LEADER'))
) ENGINE=InnoDB;

CREATE INDEX idx_users_role ON users(role);

-- 2. SHG Groups
CREATE TABLE shg_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    description TEXT,
    location VARCHAR(150) NOT NULL,
    registration_code VARCHAR(40) NOT NULL UNIQUE,
    leader_id BIGINT NOT NULL,
    contact_phone VARCHAR(20),
    contact_email VARCHAR(160),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_shg_groups_leader FOREIGN KEY (leader_id) REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_shg_groups_leader ON shg_groups(leader_id);

-- 3. Group Members
CREATE TABLE group_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    specialty VARCHAR(120),
    daily_capacity INT NOT NULL DEFAULT 10,
    joined_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_group_members_user UNIQUE (user_id),
    CONSTRAINT fk_group_members_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_group_members_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_group_members_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_group_members_capacity CHECK (daily_capacity >= 1)
) ENGINE=InnoDB;

CREATE INDEX idx_group_members_group_status ON group_members(group_id, status);

-- 4. Product Categories
CREATE TABLE product_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 5. Products
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    available_quantity INT NOT NULL DEFAULT 0,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    image_url VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_products_creator FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES product_categories(id) ON DELETE RESTRICT,
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_qty CHECK (available_quantity >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_products_group ON products(group_id);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_available ON products(is_available);

-- 6. Carts
CREATE TABLE carts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_carts_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. Cart Items
CREATE TABLE cart_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_cart_items_product UNIQUE (cart_id, product_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT chk_cart_items_qty CHECK (quantity >= 1)
) ENGINE=InnoDB;

-- 8. Orders
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW_ORDER',
    shipping_address VARCHAR(300) NOT NULL,
    contact_phone VARCHAR(20) NOT NULL,
    notes VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_orders_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE RESTRICT,
    CONSTRAINT chk_orders_total CHECK (total_amount >= 0),
    CONSTRAINT chk_orders_status CHECK (status IN (
        'NEW_ORDER', 'CONFIRMED', 'IN_PRODUCTION', 'READY_FOR_DELIVERY', 'COMPLETED', 'CANCELLED'
    ))
) ENGINE=InnoDB;

CREATE INDEX idx_orders_customer ON orders(customer_id);
CREATE INDEX idx_orders_group_status ON orders(group_id, status);

-- 9. Order Items
CREATE TABLE order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT chk_order_items_qty CHECK (quantity >= 1),
    CONSTRAINT chk_order_items_price CHECK (unit_price >= 0),
    CONSTRAINT chk_order_items_subtotal CHECK (subtotal >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_order_items_order ON order_items(order_id);

-- 10. Production Tasks
CREATE TABLE production_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    assigned_to BIGINT NOT NULL,
    assigned_by BIGINT NOT NULL,
    order_id BIGINT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT,
    target_quantity INT NOT NULL DEFAULT 1,
    completed_quantity INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    due_date DATE NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tasks_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_assignee FOREIGN KEY (assigned_to) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_assigner FOREIGN KEY (assigned_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_tasks_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
    CONSTRAINT chk_tasks_target CHECK (target_quantity >= 1),
    CONSTRAINT chk_tasks_completed CHECK (completed_quantity >= 0 AND completed_quantity <= target_quantity),
    CONSTRAINT chk_tasks_status CHECK (status IN ('ASSIGNED', 'IN_PROGRESS', 'COMPLETED'))
) ENGINE=InnoDB;

CREATE INDEX idx_tasks_group ON production_tasks(group_id);
CREATE INDEX idx_tasks_assignee ON production_tasks(assigned_to);

-- 11. Collaborative Order Allocations
CREATE TABLE order_allocations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    order_item_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    assigned_by BIGINT NOT NULL,
    assigned_quantity INT NOT NULL,
    completed_quantity INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    notes VARCHAR(300),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_alloc_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_order_item FOREIGN KEY (order_item_id) REFERENCES order_items(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_member FOREIGN KEY (member_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_alloc_assigner FOREIGN KEY (assigned_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_alloc_assigned CHECK (assigned_quantity >= 1),
    CONSTRAINT chk_alloc_completed CHECK (completed_quantity >= 0 AND completed_quantity <= assigned_quantity),
    CONSTRAINT chk_alloc_status CHECK (status IN ('ASSIGNED', 'IN_PROGRESS', 'COMPLETED'))
) ENGINE=InnoDB;

CREATE INDEX idx_alloc_order ON order_allocations(order_id);
CREATE INDEX idx_alloc_member ON order_allocations(member_id);

-- 12. Raw Materials
CREATE TABLE raw_materials (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    added_by BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(400),
    unit VARCHAR(40) NOT NULL,
    quantity DECIMAL(10, 2) NOT NULL,
    listing_type VARCHAR(20) NOT NULL DEFAULT 'SURPLUS',
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_raw_materials_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_raw_materials_user FOREIGN KEY (added_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_raw_materials_qty CHECK (quantity >= 0),
    CONSTRAINT chk_raw_materials_type CHECK (listing_type IN ('SURPLUS', 'REQUIRED')),
    CONSTRAINT chk_raw_materials_status CHECK (status IN ('AVAILABLE', 'REQUESTED', 'APPROVED', 'REJECTED', 'FULFILLED'))
) ENGINE=InnoDB;

CREATE INDEX idx_raw_materials_group ON raw_materials(group_id);
CREATE INDEX idx_raw_materials_status ON raw_materials(status);

-- 13. Material Requests
CREATE TABLE material_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    material_id BIGINT NOT NULL,
    requesting_group_id BIGINT NOT NULL,
    requested_by BIGINT NOT NULL,
    requested_quantity DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    notes VARCHAR(400),
    responded_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_mat_req_material FOREIGN KEY (material_id) REFERENCES raw_materials(id) ON DELETE CASCADE,
    CONSTRAINT fk_mat_req_group FOREIGN KEY (requesting_group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_mat_req_user FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_mat_req_responder FOREIGN KEY (responded_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_mat_req_qty CHECK (requested_quantity > 0),
    CONSTRAINT chk_mat_req_status CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'FULFILLED'))
) ENGINE=InnoDB;

CREATE INDEX idx_mat_req_material ON material_requests(material_id);
CREATE INDEX idx_mat_req_group ON material_requests(requesting_group_id);

-- 14. Notifications
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(40) NOT NULL DEFAULT 'INFO',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read);

-- 15. Group Announcements
CREATE TABLE group_announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    content TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_announcements_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_announcements_author FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_announcements_group ON group_announcements(group_id);

-- 16. Earnings Records
CREATE TABLE earnings_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    member_id BIGINT NULL,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    recorded_date DATE NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_earnings_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_earnings_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
    CONSTRAINT fk_earnings_member FOREIGN KEY (member_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_earnings_amount CHECK (amount >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_earnings_group_date ON earnings_records(group_id, recorded_date);

-- 17. Expenses
CREATE TABLE expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    recorded_by BIGINT NOT NULL,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    expense_date DATE NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_expenses_group FOREIGN KEY (group_id) REFERENCES shg_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_expenses_user FOREIGN KEY (recorded_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_expenses_amount CHECK (amount >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_expenses_group_date ON expenses(group_id, expense_date);
