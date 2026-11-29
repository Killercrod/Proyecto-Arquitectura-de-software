-- Los scripts se leen como UTF-8 (sin esto el cliente mysql los toma como latin1 y rompe los acentos).
SET NAMES utf8mb4;
-- Datos de prueba (solo desarrollo).
USE corvus_db;

-- Administrador de prueba: admin@corvus.com / Corvus2026!
-- Hash BCrypt de costo 12, el mismo que usa SecurityConfig.passwordEncoder().
INSERT INTO administrators (email, password_hash, created_at) VALUES
  ('admin@corvus.com', '$2a$12$IvDD8gaNbsyzCCeFBS7clOWFPDS6f4PErz/0ixzU7KjuNOCGTjvyi', NOW(6));

INSERT INTO categories (name) VALUES
  ('Café caliente'), ('Café frío'), ('Postres'), ('Panadería');

INSERT INTO products (name, description, price, stock, is_active, category_id, created_at) VALUES
  ('Americano',        'Espresso con agua caliente.',             35.00, 100, TRUE, 1, NOW(6)),
  ('Capuchino',        'Espresso, leche vaporizada y espuma.',    48.00,  80, TRUE, 1, NOW(6)),
  ('Latte de vainilla','Espresso, leche y jarabe de vainilla.',   55.00,  60, TRUE, 1, NOW(6)),
  ('Cold brew',        'Café extraído en frío durante 18 horas.', 58.00,  40, TRUE, 2, NOW(6)),
  ('Frappé moka',      'Café, chocolate, leche y hielo.',         62.00,  45, TRUE, 2, NOW(6)),
  ('Cheesecake',       'Rebanada de cheesecake de frutos rojos.', 65.00,  20, TRUE, 3, NOW(6)),
  ('Brownie',          'Brownie de chocolate con nuez.',          40.00,  30, TRUE, 3, NOW(6)),
  ('Croissant',        'Croissant de mantequilla.',               32.00,  50, TRUE, 4, NOW(6)),
  ('Concha',           'Pan dulce tradicional.',                  18.00,  70, TRUE, 4, NOW(6)),
  ('Rol de canela',    'Rol de canela con glaseado.',             38.00,  25, TRUE, 4, NOW(6)),
  ('Espresso doble',   'Producto dado de baja (prueba de baja lógica).', 30.00, 0, FALSE, 1, NOW(6));

INSERT INTO events (title, place, event_date, start_time, end_time) VALUES
  ('Cata de café de Chiapas', 'Corvus Café, salón principal', '2026-12-05', '17:00:00', '19:00:00'),
  ('Taller de arte latte',    'Corvus Café, barra',           '2026-12-12', '10:00:00', '12:00:00');
