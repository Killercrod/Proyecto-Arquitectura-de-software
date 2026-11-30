# ADR-001: Esquema de la base de datos MySQL

- **Estado:** aceptada
- **Fecha:** 2026-11-29
- **Issue:** #2
- **Archivos:** `corvus-backend/db/schema.sql`, `corvus-backend/db/seed.sql`, `corvus-backend/docker-compose.yml`, `corvus-backend/src/main/resources/application.properties` (conexión)

## Contexto

El README pide que, al iniciar, la aplicación muestre los registros de una tabla MySQL con al menos un identificador único, un campo de texto y un campo numérico.

El backend (Spring Boot 4.2, Java 21, Spring Data JPA y `mysql-connector-j`) ya define sus entidades en `model/`. En la configuración encontramos tres hechos que condicionan el diseño:

| Hecho | Evidencia |
|---|---|
| Hibernate no crea las tablas: solo valida que existan y coincidan con las entidades. Si falta una tabla, la aplicación no arranca. | `application.properties:22` → `spring.jpa.hibernate.ddl-auto=validate`. La línea 17 dice `none`, pero en Spring gana la última. **Prueba:** al renombrar la tabla `events`, el backend no arrancó: `Schema validation: missing table [events]` |
| La base es `corvus_db` en el puerto 3307, con el usuario `corvus_user_db`. | `application.properties:14-16` |
| Los identificadores son `Integer` (commit a53b79f) y la posición de la imagen es `Short`. El equipo decidió mantener `Integer`. | `model/*.java` |
| "Eliminar" un producto no borra la fila: la marca como inactiva. | `ProductService.java:179-180` → `deactivate()` llama a `setActive(false)`; `ProductController.java:121` |

## Decisión

### D1. El esquema se escribe a mano en `schema.sql` y es la fuente de verdad

Con `validate`, el esquema tiene que existir antes de arrancar el backend. Por eso lo escribimos como script versionado en el repositorio, en lugar de usar `ddl-auto=update` para que Hibernate lo genere.

**Por qué:** `update` cambia la base de forma implícita al arrancar, nunca borra columnas viejas y el resultado depende del orden en que cada integrante ejecutó la app. Con un script versionado, los cuatro integrantes, el evaluador y la demo usan exactamente la misma base, y cada cambio queda registrado en git.

**Prueba:** el backend arrancó contra la base creada con `schema.sql` y la validación de Hibernate pasó sobre las 5 tablas (`Started CorvusBackendApplication in 2.692 seconds`).

### D2. La tabla principal del CRUD es `products`

| Requisito del README | Columna |
|---|---|
| Identificador único | `id INT AUTO_INCREMENT PRIMARY KEY` (coincide con el `Integer` de la entidad) |
| Campo de texto | `name VARCHAR(150)` y `description TEXT` |
| Campo numérico | `price DECIMAL(10,2)` y `stock INT` |

**Por qué `DECIMAL` y no `FLOAT` en el precio:** `FLOAT` guarda aproximaciones binarias (por ejemplo, 0.1 + 0.2 ≠ 0.3), algo inaceptable con dinero. `DECIMAL(10,2)` guarda el valor exacto y coincide con el `BigDecimal` de la entidad (`Product.java:42-43`).

### D3. Baja lógica con `is_active` en lugar de `DELETE`

La columna `is_active BOOLEAN NOT NULL DEFAULT TRUE` existe porque el servicio ya implementa la eliminación como baja lógica (`ProductService.java:179`).

**Por qué:** un producto borrado físicamente desaparecería del historial y dejaría huérfanas sus imágenes y cualquier referencia futura (por ejemplo, pedidos). Con la baja lógica, el registro se puede recuperar y las consultas públicas lo ocultan (`ProductRepository.search` filtra `p.active = true`).

**Prueba:** `seed.sql` incluye un producto inactivo (id 11). `GET /api/v1/products/11` responde `"Producto no encontrado"`, igual que un id que no existe (999).

**Consecuencia:** el índice `idx_products_active_category (is_active, category_id)` cubre el filtro que usan la búsqueda paginada y el conteo por categoría (`CategoryRepository.findAllWithProductCount`).

### D4. Las reglas de integridad también viven en la base, no solo en Java

| Restricción | Qué protege | Prueba ejecutada |
|---|---|---|
| `fk_products_category` | Ningún producto apunta a una categoría inexistente | Insertar con `category_id = 99` → `ERROR 1452` |
| `uk_categories_name` | No hay categorías duplicadas | Insertar "Postres" otra vez → `ERROR 1062` |
| `chk_products_price`, `chk_products_stock` | Precio y existencias nunca negativos | Insertar `price = -5` → `ERROR 3819` |
| `chk_events_time` | Un evento no termina antes de empezar | `end_time < start_time` → `ERROR 3819` |
| `uk_product_images_position` | Cada producto tiene una sola imagen por posición | Reemplazar imágenes dos veces fallaba con `Duplicate entry '1-1'`: Hibernate inserta antes de borrar. Se corrigió con `productRepository.flush()` en `ProductService.replaceImages`; después, tres reemplazos seguidos funcionaron |
| `uk_administrators_email` | Un correo, un administrador | — |

**Por qué:** las validaciones de los DTO (`spring-boot-starter-validation`) solo protegen las peticiones que pasan por la API. Un script, una herramienta de administración de MySQL o un error en el código las saltan. La base es la última línea de defensa. Además, en un `INSERT` concurrente la restricción `UNIQUE` es la única garantía real: la verificación previa en Java (`existsByNameIgnoreCase`) puede pasar en dos peticiones simultáneas.

### D5. `utf8mb4` en la base, las tablas y los scripts

**Por qué:** los datos están en español (acentos, ñ). `utf8mb4` es el UTF-8 completo de MySQL; el `utf8` antiguo de MySQL (`utf8mb3`) no admite caracteres de 4 bytes, como los emojis.

**Prueba (error que encontramos):** en la primera carga, la API devolvía `"PanaderÃ­a"` en lugar de `"Panadería"`. El cliente `mysql` del contenedor leía los scripts como latin1. Lo corregimos agregando `SET NAMES utf8mb4;` al inicio de cada script y, después de recrear la base, la API devuelve `"Panadería"`.

### D6. MySQL en Docker para desarrollo

`docker-compose.yml` levanta MySQL 8.4 en el puerto 3307, publicado solo en `127.0.0.1` para no exponer la base a la red, crea el usuario `corvus_user_db` con permisos solo sobre `corvus_db` y ejecuta `schema.sql` y `seed.sql` la primera vez. La contraseña de `root` es aleatoria y nadie la usa. El healthcheck hace una consulta autenticada por TCP a `corvus_db` (`mysqladmin ping` devolvía éxito aunque las credenciales fueran incorrectas, y en el formato `CMD` las variables no se expandían).

**Por qué:** con un solo comando, cualquier integrante obtiene la misma versión de MySQL con el esquema y los datos cargados, sin instalar MySQL ni ejecutar scripts a mano. Usamos el puerto 3307, el que ya espera `application.properties`, para no chocar con un MySQL local en el 3306. MySQL 8.4 es la versión LTS, y desde la 8.0.16 MySQL respeta las restricciones `CHECK` de D4; las versiones anteriores las ignoraban.

### D7. El administrador de prueba se carga en `seed.sql`, ya cifrado

El commit a53b79f eliminó `AdminSeeder`, la clase que creaba al administrador al arrancar. Sin un administrador en la base no hay login, y sin login no se puede crear, editar ni eliminar.

`seed.sql` inserta `admin@corvus.com` con un hash BCrypt de costo 12, el mismo algoritmo y costo que `SecurityConfig.passwordEncoder()`. La base nunca guarda la contraseña en texto plano.

**Prueba:** `POST /api/v1/admins/login` con la contraseña correcta devuelve un JWT; con una incorrecta, `401 "Correo o contraseña incorrectos"`.

**Límite:** es un dato de desarrollo; la contraseña está escrita en el comentario de `seed.sql`. En un despliegue real el administrador se crearía con una contraseña que no esté en el repositorio.

### D8. Artefacto de conexión: `application.properties`

El backend se conecta a la base con estas propiedades de `corvus-backend/src/main/resources/application.properties`:

| Propiedad | Valor | Para qué sirve |
|---|---|---|
| `spring.datasource.url` | `jdbc:mysql://127.0.0.1:3307/corvus_db?useSSL=false&serverTimezone=America/Mexico_City&allowPublicKeyRetrieval=true` | Servidor, puerto y base. El puerto 3307 es el que publica `docker-compose.yml` (D6) |
| `spring.datasource.username` | `corvus_user_db` | El usuario que crea `docker-compose.yml`, con permisos solo sobre `corvus_db` |
| `spring.datasource.password` | (ver el archivo) | Debe ser igual a `DB_PASSWORD` al levantar el contenedor |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Hibernate comprueba el esquema, pero no lo crea (D1) |

El controlador JDBC es `mysql-connector-j`, declarado en `pom.xml`.

**Parámetros de la URL:** `useSSL=false` y `allowPublicKeyRetrieval=true` permiten la conexión sin certificados a un MySQL 8 local. `serverTimezone` hace que las fechas (`created_at`, `event_date`) se lean en la hora de México.

**Límite:** la contraseña está escrita en el archivo versionado. En un despliegue real se leería de una variable de entorno (`spring.datasource.password=${DB_PASSWORD}`).

## Alternativas descartadas

| Alternativa | Por qué no |
|---|---|
| `ddl-auto=update` o `create` | Cambios implícitos y no reproducibles, sin control de versiones (ver D1) |
| Flyway o Liquibase | Resuelven bien las migraciones, pero agregan una dependencia y un proceso que el proyecto no necesita: hay un solo esquema inicial y no hay datos en producción que migrar. Conviene reconsiderarlo si el esquema empieza a cambiar después de la entrega. |
| Borrado físico (`DELETE`) | Pierde el historial y contradice la implementación actual del servicio (ver D3) |
| `FLOAT` o `DOUBLE` en el precio | Errores de redondeo con dinero (ver D2) |

## Consecuencias

- Cualquier cambio en una entidad JPA exige el mismo cambio en `schema.sql`. Si falta una tabla o una columna, el backend no arranca (probado). Ojo: la validación **no** detecta diferencias de tamaño entre tipos numéricos; con columnas `BIGINT` y entidades `Integer` el backend arrancó igual (probado). Al revés no funciona: con columnas `INT` y entidades `Long` falla (`found [int], but expecting [bigint]`, reportado en la revisión del PR #20). Durante la revisión se probó `BIGINT` para admitir ambos tipos, pero el equipo decidió mantener `Integer` en todo el backend, así que las llaves son `INT`: Java y MySQL usan el mismo tipo. Si algún día se cambia a `Long`, hay que cambiar el esquema a `BIGINT` en el mismo PR.
- Los scripts de `db/` solo se ejecutan con el volumen vacío. Para aplicar un cambio de esquema: `docker compose down -v && docker compose up -d` (borra los datos de desarrollo).

## Cómo reproducir

```bash
cd corvus-backend
DB_PASSWORD='<valor de spring.datasource.password>' docker compose up -d
sh mvnw spring-boot:run
curl http://localhost:3000/api/v1/categories
curl -X POST http://localhost:3000/api/v1/admins/login -H 'Content-Type: application/json' \
     -d '{"email":"admin@corvus.com","password":"Corvus2026!"}'
```
