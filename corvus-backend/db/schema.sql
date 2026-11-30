-- Los scripts se leen como UTF-8 (sin esto el cliente mysql los toma como latin1 y rompe los acentos).
SET NAMES utf8mb4;
-- Esquema de corvus_db.
-- Es la fuente de verdad: el backend usa spring.jpa.hibernate.ddl-auto=validate,
-- así que Hibernate NO crea tablas, solo verifica que estas coincidan con las entidades.
-- Cada tabla indica la entidad JPA que la mapea (paquete com.corvus.corvus_backend.model).

CREATE DATABASE IF NOT EXISTS corvus_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE corvus_db;

-- Entidad: Admin
CREATE TABLE administrators (
  id            BIGINT          NOT NULL AUTO_INCREMENT,
  email         VARCHAR(100) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  created_at    DATETIME(6)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_administrators_email (email)
) ENGINE=InnoDB;

-- Entidad: Category
CREATE TABLE categories (
  id   BIGINT          NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_categories_name (name)
) ENGINE=InnoDB;

-- Entidad: Product. Tabla principal del CRUD:
-- id (identificador único), name (texto), price y stock (numéricos).
-- Eliminar = baja lógica (is_active = 0), ver ProductService.deactivate.
CREATE TABLE products (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  name        VARCHAR(150)  NOT NULL,
  description TEXT          NULL,
  price       DECIMAL(10,2) NOT NULL,
  stock       INT           NOT NULL,
  is_active   BOOLEAN       NOT NULL DEFAULT TRUE,
  category_id BIGINT           NOT NULL,
  created_at  DATETIME(6)   NOT NULL,
  updated_at  DATETIME(6)   NULL,
  PRIMARY KEY (id),
  KEY idx_products_active_category (is_active, category_id),
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
  CONSTRAINT chk_products_price CHECK (price >= 0),
  CONSTRAINT chk_products_stock CHECK (stock >= 0)
) ENGINE=InnoDB;

-- Entidad: ProductImage. Se borran junto con su producto (cascade + orphanRemoval en JPA).
CREATE TABLE product_images (
  id         BIGINT          NOT NULL AUTO_INCREMENT,
  product_id BIGINT          NOT NULL,
  position   TINYINT UNSIGNED NOT NULL,
  image_url  VARCHAR(500) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_images_position (product_id, position),
  CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Entidad: Event
CREATE TABLE events (
  id         BIGINT          NOT NULL AUTO_INCREMENT,
  title      VARCHAR(150) NOT NULL,
  place      VARCHAR(200) NOT NULL,
  event_date DATE         NOT NULL,
  start_time TIME         NOT NULL,
  end_time   TIME         NOT NULL,
  PRIMARY KEY (id),
  KEY idx_events_date (event_date),
  CONSTRAINT chk_events_time CHECK (end_time > start_time)
) ENGINE=InnoDB;
