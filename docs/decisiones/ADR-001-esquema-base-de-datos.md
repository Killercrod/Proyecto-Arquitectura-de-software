# ADR-001: Esquema de la base de datos MySQL

- **Estado:** aceptada
- **Fecha:** 2026-11-29
- **Issue:** #2
- **Archivos:** `corvus-backend/db/schema.sql`, `corvus-backend/db/seed.sql`, `corvus-backend/docker-compose.yml`

## Contexto

El README pide que, al iniciar, la aplicación muestre los registros de una tabla MySQL con al menos un identificador único, un campo de texto y un campo numérico.

El backend (Spring Boot 4.2, Java 21, Spring Data JPA y `mysql-connector-j`) ya define sus entidades en `model/`. En la configuración encontramos tres hechos que condicionan el diseño:

| Hecho | Evidencia |
|---|---|
| Hibernate no crea las tablas: solo valida que existan y coincidan con las entidades. Si falta una tabla o una columna, la aplicación no arranca. | `application.properties:21` → `spring.jpa.hibernate.ddl-auto=validate` |
| La base es `corvus_db` en el puerto 3307. | `application.properties:15` |
| "Eliminar" un producto no borra la fila: la marca como inactiva. | `ProductService.java:126-127` → `deactivate()` llama a `setActive(false)`; `ProductController.java:68` |

## Decisión

### D1. El esquema se escribe a mano en `schema.sql` y es la fuente de verdad

Con `validate`, el esquema tiene que existir antes de arrancar el backend. Por eso lo escribimos como script versionado en el repositorio, en lugar de usar `ddl-auto=update` para que Hibernate lo genere.

**Por qué:** `update` cambia la base de forma implícita al arrancar, nunca borra columnas viejas y el resultado depende del orden en que cada integrante ejecutó la app. Con un script versionado, los cuatro integrantes, el evaluador y la demo usan exactamente la misma base, y cada cambio queda registrado en git.

**Prueba:** el backend arrancó contra la base creada con `schema.sql` y la validación de Hibernate pasó sobre las 5 tablas (`Started CorvusBackendApplication in 2.692 seconds`).

### D2. La tabla principal del CRUD es `products`

| Requisito del README | Columna |
|---|---|
| Identificador único | `id BIGINT AUTO_INCREMENT PRIMARY KEY` |
| Campo de texto | `name VARCHAR(150)` y `description TEXT` |
| Campo numérico | `price DECIMAL(10,2)` y `stock INT` |

**Por qué `DECIMAL` y no `FLOAT` en el precio:** `FLOAT` guarda aproximaciones binarias (por ejemplo, 0.1 + 0.2 ≠ 0.3), algo inaceptable con dinero. `DECIMAL(10,2)` guarda el valor exacto y coincide con el `BigDecimal` de la entidad (`Product.java:39-40`).

### D3. Baja lógica con `is_active` en lugar de `DELETE`

La columna `is_active BOOLEAN NOT NULL DEFAULT TRUE` existe porque el servicio ya implementa la eliminación como baja lógica (`ProductService.java:126`).

**Por qué:** un producto borrado físicamente desaparecería del historial y dejaría huérfanas sus imágenes y cualquier referencia futura (por ejemplo, pedidos). Con la baja lógica, el registro se puede recuperar y las consultas públicas lo ocultan (`ProductRepository.search` filtra `p.active = true`).

**Prueba:** `seed.sql` incluye un producto inactivo (id 11). `GET /api/products/11` responde `"Producto no encontrado"`, igual que un id que no existe (999).

**Consecuencia:** el índice `idx_products_active_category (is_active, category_id)` cubre el filtro que usan la búsqueda paginada y el conteo por categoría (`CategoryRepository.findAllWithProductCount`).

### D4. Las reglas de integridad también viven en la base, no solo en Java

| Restricción | Qué protege | Prueba ejecutada |
|---|---|---|
| `fk_products_category` | Ningún producto apunta a una categoría inexistente | Insertar con `category_id = 99` → `ERROR 1452` |
| `uk_categories_name` | No hay categorías duplicadas | Insertar "Postres" otra vez → `ERROR 1062` |
| `chk_products_price`, `chk_products_stock` | Precio y existencias nunca negativos | Insertar `price = -5` → `ERROR 3819` |
| `chk_events_time` | Un evento no termina antes de empezar | `end_time < start_time` → `ERROR 3819` |
| `uk_product_images_position` | Cada producto tiene una sola imagen por posición | — |
| `uk_administrators_email` | Un correo, un administrador | — |

**Por qué:** las validaciones de los DTO (`spring-boot-starter-validation`) solo protegen las peticiones que pasan por la API. Un script, una herramienta de administración de MySQL o un error en el código las saltan. La base es la última línea de defensa. Además, en un `INSERT` concurrente la restricción `UNIQUE` es la única garantía real: la verificación previa en Java (`existsByNameIgnoreCase`) puede pasar en dos peticiones simultáneas.

### D5. `utf8mb4` en la base, las tablas y los scripts

**Por qué:** los datos están en español (acentos, ñ). `utf8mb4` es el UTF-8 completo de MySQL; el `utf8` antiguo de MySQL (`utf8mb3`) no admite caracteres de 4 bytes, como los emojis.

**Prueba (error que encontramos):** en la primera carga, la API devolvía `"PanaderÃ­a"` en lugar de `"Panadería"`. El cliente `mysql` del contenedor leía los scripts como latin1. Lo corregimos agregando `SET NAMES utf8mb4;` al inicio de cada script y, después de recrear la base, la API devuelve `"Panadería"`.

### D6. MySQL en Docker para desarrollo

`docker-compose.yml` levanta MySQL 8.4 en el puerto 3307 y ejecuta `schema.sql` y `seed.sql` la primera vez.

**Por qué:** con un solo comando, cualquier integrante obtiene la misma versión de MySQL con el esquema y los datos cargados, sin instalar MySQL ni ejecutar scripts a mano. Usamos el puerto 3307, el que ya espera `application.properties`, para no chocar con un MySQL local en el 3306. MySQL 8.4 es la versión LTS, y desde la 8.0.16 MySQL respeta las restricciones `CHECK` de D4; las versiones anteriores las ignoraban.

### D7. El administrador no se carga en `seed.sql`

**Por qué:** la contraseña tiene que quedar cifrada con el mismo `PasswordEncoder` que usa el login. Eso ya lo hace `AdminSeeder` al arrancar si la tabla está vacía, y repetirlo en SQL duplicaría la lógica.

## Alternativas descartadas

| Alternativa | Por qué no |
|---|---|
| `ddl-auto=update` o `create` | Cambios implícitos y no reproducibles, sin control de versiones (ver D1) |
| Flyway o Liquibase | Resuelven bien las migraciones, pero agregan una dependencia y un proceso que el proyecto no necesita: hay un solo esquema inicial y no hay datos en producción que migrar. Conviene reconsiderarlo si el esquema empieza a cambiar después de la entrega. |
| Borrado físico (`DELETE`) | Pierde el historial y contradice la implementación actual del servicio (ver D3) |
| `FLOAT` o `DOUBLE` en el precio | Errores de redondeo con dinero (ver D2) |

## Consecuencias

- Cualquier cambio en una entidad JPA exige el mismo cambio en `schema.sql`; si no, el backend no arranca. Es intencional: hace evidente cuando el código y la base se desalinean.
- Los scripts de `db/` solo se ejecutan con el volumen vacío. Para aplicar un cambio de esquema: `docker compose down -v && docker compose up -d` (borra los datos de desarrollo).

## Cómo reproducir

```bash
cd corvus-backend
DB_PASSWORD=<valor de spring.datasource.password> docker compose up -d
sh mvnw spring-boot:run
curl http://localhost:8080/api/categories
```
