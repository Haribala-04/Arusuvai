-- =============================================================================
-- ARUSUVAI - Restaurant Discovery & Table Reservation System
-- MySQL 8.0+ schema.   Run with:   mysql -u root -p < database/schema.sql
--
-- The Spring Boot app can also create these tables itself (spring.jpa.hibernate.ddl-auto=update),
-- but running this script FIRST is recommended because it adds the DB-level double-booking
-- safeguard (uk_res_active_slot) that Hibernate cannot generate on its own.
-- Roles, accounts and demo data are inserted by the application on first start (DataSeeder),
-- because passwords must be hashed with BCrypt by the app and never stored in SQL scripts.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS arusuvai_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE arusuvai_db;

-- ---------------------------------------------------------------- roles
CREATE TABLE IF NOT EXISTS roles (
    id    BIGINT       NOT NULL AUTO_INCREMENT,
    name  VARCHAR(30)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- users
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(100)  NOT NULL,
    email       VARCHAR(150)  NOT NULL,
    password    VARCHAR(100)  NOT NULL,              -- BCrypt hash
    phone       VARCHAR(20)   NULL,
    active      BIT(1)        NOT NULL DEFAULT 1,
    role_id     BIGINT        NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id),
    INDEX idx_users_created_at (created_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- contact_messages
CREATE TABLE IF NOT EXISTS contact_messages (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100)   NOT NULL,
    email       VARCHAR(150)   NOT NULL,
    message     VARCHAR(2000)  NOT NULL,
    created_at  DATETIME(6)    NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- restaurants
CREATE TABLE IF NOT EXISTS restaurants (
    id                            BIGINT         NOT NULL AUTO_INCREMENT,
    name                          VARCHAR(150)   NOT NULL,
    description                   VARCHAR(2000)  NULL,
    address                       VARCHAR(255)   NOT NULL,
    city                          VARCHAR(100)   NOT NULL,
    cuisine                       VARCHAR(100)   NOT NULL,
    price_level                   INT            NOT NULL DEFAULT 2,
    rating                        DOUBLE         NOT NULL DEFAULT 0,
    phone                         VARCHAR(20)    NULL,
    email                         VARCHAR(150)   NULL,
    facilities                    VARCHAR(500)   NULL,
    active                        BIT(1)         NOT NULL DEFAULT 1,
    reservation_duration_minutes  INT            NOT NULL DEFAULT 90,
    slot_interval_minutes         INT            NOT NULL DEFAULT 60,
    owner_id                      BIGINT         NOT NULL,
    created_at                    DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_restaurants_owner UNIQUE (owner_id),             -- one restaurant per owner account
    CONSTRAINT fk_restaurants_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT chk_restaurants_price CHECK (price_level BETWEEN 1 AND 4),
    INDEX idx_restaurants_city (city),
    INDEX idx_restaurants_cuisine (cuisine),
    INDEX idx_restaurants_active (active)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- restaurant_images
CREATE TABLE IF NOT EXISTS restaurant_images (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    restaurant_id  BIGINT        NOT NULL,
    url            VARCHAR(500)  NOT NULL,
    is_primary     BIT(1)        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_restaurant_images_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id),
    INDEX idx_restaurant_images_restaurant (restaurant_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- restaurant_opening_hours
CREATE TABLE IF NOT EXISTS restaurant_opening_hours (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    restaurant_id  BIGINT       NOT NULL,
    day_of_week    VARCHAR(10)  NOT NULL,                 -- MONDAY ... SUNDAY
    open_time      TIME         NULL,
    close_time     TIME         NULL,
    closed         BIT(1)       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_opening_hours_day UNIQUE (restaurant_id, day_of_week),
    CONSTRAINT fk_opening_hours_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- food_categories
CREATE TABLE IF NOT EXISTS food_categories (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    restaurant_id  BIGINT       NOT NULL,
    name           VARCHAR(80)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_food_categories_name UNIQUE (restaurant_id, name),
    CONSTRAINT fk_food_categories_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- menu_items
CREATE TABLE IF NOT EXISTS menu_items (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    restaurant_id  BIGINT         NOT NULL,
    category_id    BIGINT         NOT NULL,
    name           VARCHAR(120)   NOT NULL,
    description    VARCHAR(500)   NULL,
    image_url      VARCHAR(500)   NULL,
    price          DECIMAL(10, 2) NOT NULL,
    available      BIT(1)         NOT NULL DEFAULT 1,
    popular        BIT(1)         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_menu_items_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id),
    CONSTRAINT fk_menu_items_category FOREIGN KEY (category_id) REFERENCES food_categories (id),
    CONSTRAINT chk_menu_items_price CHECK (price >= 0),
    INDEX idx_menu_items_restaurant (restaurant_id),
    INDEX idx_menu_items_category (category_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- dining_tables
CREATE TABLE IF NOT EXISTS dining_tables (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    restaurant_id  BIGINT       NOT NULL,
    label          VARCHAR(30)  NOT NULL,
    capacity       INT          NOT NULL,
    active         BIT(1)       NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    CONSTRAINT uk_dining_tables_label UNIQUE (restaurant_id, label),
    CONSTRAINT fk_dining_tables_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id),
    CONSTRAINT chk_dining_tables_capacity CHECK (capacity > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- reservations
CREATE TABLE IF NOT EXISTS reservations (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    customer_id       BIGINT        NOT NULL,
    restaurant_id     BIGINT        NOT NULL,
    table_id          BIGINT        NOT NULL,
    reservation_date  DATE          NOT NULL,
    start_time        TIME          NOT NULL,
    end_time          TIME          NOT NULL,
    guests            INT           NOT NULL,
    status            VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    special_request   VARCHAR(300)  NULL,
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_res_customer   FOREIGN KEY (customer_id)   REFERENCES users (id),
    CONSTRAINT fk_res_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id),
    CONSTRAINT fk_res_table      FOREIGN KEY (table_id)      REFERENCES dining_tables (id),
    CONSTRAINT chk_res_guests CHECK (guests > 0),
    CONSTRAINT chk_res_times  CHECK (end_time > start_time),
    CONSTRAINT chk_res_status CHECK (status IN ('PENDING','CONFIRMED','REJECTED','CANCELLED','COMPLETED')),
    INDEX idx_res_table_date (table_id, reservation_date),
    INDEX idx_res_restaurant_date (restaurant_id, reservation_date),
    INDEX idx_res_customer (customer_id),
    INDEX idx_res_status (status),

    -- DB-level safeguard against double booking. For PENDING/CONFIRMED rows this column holds
    -- "<table>-<date>-<start>", for all other statuses it is NULL (and NULLs never collide in a
    -- unique index). So the same table can never hold two live reservations that start at the
    -- same time, even if application-level checks were bypassed. Partially overlapping bookings
    -- are prevented by the service layer, which locks the table row (SELECT ... FOR UPDATE)
    -- and runs an overlap query inside one transaction.
    active_slot_key VARCHAR(64) GENERATED ALWAYS AS (
        CASE WHEN status IN ('PENDING', 'CONFIRMED')
             THEN CONCAT(table_id, '-', CAST(reservation_date AS CHAR), '-', CAST(start_time AS CHAR))
             ELSE NULL END
    ) STORED,
    CONSTRAINT uk_res_active_slot UNIQUE (active_slot_key)
) ENGINE = InnoDB;
