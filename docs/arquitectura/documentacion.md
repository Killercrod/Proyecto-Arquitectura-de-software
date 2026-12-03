# Documentación de arquitectura: Aplicación CRUD de productos (Corvus Café)

> Estructura según el README del proyecto (secciones 1 a 5). Cada decisión cita el archivo del código o la prueba que la respalda. Los diagramas están en `diagramas/` (código PlantUML).

---

## 1. Descripción de funcionalidades

### Objetivo principal

Permitir que un administrador gestione el catálogo de productos de la cafetería Corvus: consultar, crear, editar y dar de baja productos guardados en una tabla MySQL. Los mismos datos alimentan el catálogo público que ven los clientes.

La tabla principal es `products` y cumple el requisito del README de tener al menos un identificador único, un campo de texto y un campo numérico:

| Requisito | Columna |
|---|---|
| Identificador único | `id INT AUTO_INCREMENT` |
| Texto | `name VARCHAR(150)`, `description TEXT` |
| Numérico | `price DECIMAL(10,2)`, `stock INT` |

### Funcionalidades

| # | Funcionalidad | Estado | Evidencia |
|---|---|---|---|
| F1 | Al iniciar la vista se listan los registros de la tabla | ✅ | `AdministrativeProducts.tsx` usa `useApi(getProducts, { autoFetch: true })` |
| F2 | Crear un registro (botón arriba de la tabla) | ✅ | Botón "Nuevo producto" → `ProductModal` → `POST /api/v1/products` |
| F3 | Editar los valores de un registro | ✅ | Botón "Editar" en `ProductRow` → `PATCH /api/v1/products/{id}` |
| F4 | Eliminar un registro | ✅ | Botón "Eliminar" en `ProductRow` → `handleDelete` pide confirmación con `window.confirm` → `DELETE /api/v1/products/{id}` |
| F5 | Casilla de verificación por registro | ✅ | Casilla en cada `ProductRow`; `AdministrativeProducts` guarda los ids marcados en un `Set` |
| F6 | Borrar los registros seleccionados (botón arriba de la tabla) | ✅ | Botón "Borrar seleccionados (n)" junto a "Nuevo producto" → `window.confirm` → `DELETE /api/v1/products` con `{ ids }` (probado en §4) |
| F7 | Manejo de excepciones | ✅ | `GlobalExceptionHandler` (ver §2.6) |

Funcionalidades adicionales (puntos extra del README):

| # | Funcionalidad | Evidencia |
|---|---|---|
| E1 | Paginación | `GET /api/v1/products?page=&limit=` devuelve `pagination { page, limit, total, totalPages }`; componente `Pagination` |
| E2 | Búsqueda por nombre y filtro por categoría | Parámetros `search` y `categoryId`; componente `SearchBar` |
| E3 | Manejo de sesiones | Login con JWT, `ProtectedRoute` en `/admin`, token en `localStorage` |
| E4 | Ventanas flotantes | `Modal`, `ProductModal`, `LoginModal` |
| E5 | Imágenes de producto (hasta 4) | `FileStorageService` |

---

## 2. Descripción de componentes

![Diagrama de componentes](diagramas/componentes.png)

Fuente: `diagramas/componentes.puml`. Usa la notación UML de interfaces: el componente que ofrece una interfaz se une a su círculo (*provided*, lollipop) y el que la usa se une con un semicírculo (*required*, socket).

### Decisión de arquitectura: cliente-servidor con un backend en capas

La aplicación se divide en dos procesos que se comunican por HTTP/JSON: un frontend SPA en el navegador y un backend REST. A su vez, el backend se organiza en capas (controlador → servicio → repositorio).

**Por qué:**
- **Separación de responsabilidades verificable en el código.** Ningún controlador accede a la base: `ProductController` solo llama a `ProductService`, y solo los repositorios hablan con MySQL. Así un cambio en la base no toca el frontend, y un cambio en la interfaz no toca la base.
- **El frontend no puede saltarse las reglas.** Toda la validación que protege los datos se repite en el backend (`@Valid` en los DTO) y en la base (restricciones `CHECK`, `FOREIGN KEY` y `UNIQUE`; ver ADR-001). La validación con zod del frontend solo mejora la experiencia del usuario.
- **Cada parte se puede probar por separado.** El backend se probó con `curl`, sin abrir el frontend (ver las pruebas en §4).

**Alternativa descartada:** una aplicación monolítica con vistas generadas en el servidor (por ejemplo, Thymeleaf). Mezclaría presentación y lógica en un mismo proceso, y el equipo ya tenía el frontend construido en React.

### 2.1 Frontend SPA (vista de productos)

- **Nombre:** Frontend SPA, módulo de productos.
- **Descripción:** interfaz web donde el administrador consulta y gestiona los productos. Valida los formularios antes de enviarlos y muestra los errores que devuelve la API.
- **Dependencias con otros componentes:** API de productos (`IProductosREST`).
- **Interfaces de salida (lo que ofrece al usuario):**
  1. *Vista de lista de productos:* tabla con estados de carga, error y vacío.
  2. *Formulario de producto:* modal de creación o edición, con validación por campo.
  3. *Confirmación de borrado:* diálogo `window.confirm` del navegador.
- **Interfaces de entrada (lo que consume):**
  1. `IProductosREST`: `GET`, `POST`, `PATCH` y `DELETE` sobre `/api/v1/products`.
- **Interfaz interna:** la vista usa los clientes HTTP a través de `IServiciosProductos`, las funciones de `ProductService.ts` (`getProducts`, `getProductById`, `createProduct`, `updateProduct`, `deleteProduct`).
- **Artefactos:** `corvus-frontend/package.json` (React 19, axios, react-hook-form, zod, react-router-dom), `src/services/ProductService.ts`, `src/services/AxiosService.ts` (URL base e interceptor que agrega el token), `src/schemas/productSchema.ts`.

### 2.2 Seguridad (SecurityConfig)

- **Descripción:** filtro que deja pasar sin token el login, las lecturas públicas (`GET /api/v1/products/**`, `/api/v1/categories/**`, `/api/v1/events/**`) y las imágenes (`GET /uploads/**`), y exige un JWT válido para crear, editar y eliminar.
- **Dependencias:** ninguna de negocio; usa Spring Security y OAuth2 Resource Server.
- **Interfaces de salida:**
  1. *Filtro de autorización:* responde `401 { success:false, message }` si el token falta o venció.
  2. *PasswordEncoder:* BCrypt con costo 12.
  3. *JwtEncoder/JwtDecoder:* HMAC-SHA256.
- **Interfaces de entrada:** cabecera `Authorization: Bearer <token>`.
- **Artefactos:** `config/SecurityConfig.java`, `application.properties` (`app.jwt.secret`, `app.cors.allowed-origin`).
- **Por qué sesiones sin estado (STATELESS) con JWT:** el servidor no guarda sesiones en memoria, así que se puede reiniciar o replicar sin desconectar a nadie. **Prueba:** `DELETE /api/v1/products/1` sin token responde `401`.

### 2.3 API de productos (ProductController)

- **Descripción:** punto de entrada HTTP del módulo. Convierte las peticiones en llamadas al servicio y las respuestas al formato estándar `ApiResponse`.
- **Dependencias:** Lógica de productos (`IGestionProductos`).
- **Interfaces de salida (`IProductosREST`):**

| Nombre | Método y ruta | Descripción |
|---|---|---|
| listar | `GET /api/v1/products?page&limit&categoryId&search` | Lista paginada de productos activos |
| obtener | `GET /api/v1/products/{id}` | Un producto activo |
| crear | `POST /api/v1/products` (multipart) | Crea un producto con 0 a 4 imágenes (opcionales); responde 201 |
| actualizar | `PATCH /api/v1/products/{id}` (multipart) | Actualización parcial |
| eliminar | `DELETE /api/v1/products/{id}` | Baja lógica |
| eliminar varios | `DELETE /api/v1/products` con cuerpo `{ "ids": [...] }` | Baja lógica de 1 a 100 productos; responde qué ids se dieron de baja (`deleted`) y cuáles no se encontraron (`notFound`) |

- **Interfaces de entrada:** `IGestionProductos`.
- **Artefactos:** `controller/ProductController.java`, `dto/ApiResponse.java`, `dto/Product*Dto*.java`.
- **Por qué el prefijo `/v1`:** versionar la API permite publicar cambios incompatibles en `/v2` sin romper a los clientes que usan `/v1`.
- **Por qué `PATCH` y no `PUT` para editar:** el formulario de edición solo envía los campos que cambiaron (`buildProductFormData` descarta los vacíos), y `PATCH` es el método HTTP para actualizaciones parciales.
- **Por qué un formato único `{ success, message, data, pagination }`:** el frontend lee siempre `response.data.message` para mostrar errores (`ProductModal.getProductErrorMessage`), sin importar qué falló.

### 2.4 Lógica de productos (ProductService)

- **Descripción:** reglas de negocio: validar filtros y cantidad de imágenes, verificar que la categoría exista, aplicar la baja lógica y mantener consistentes la base y los archivos.
- **Dependencias:** Acceso a datos (`IRepositorioProductos`) y Almacenamiento de imágenes (`IAlmacenImagenes`).
- **Interfaces de salida (`IGestionProductos`):** `findAll`, `findById`, `create`, `update`, `deactivate`, `deactivateAll` (detalle en §3).
- **Interfaces de entrada:** `IRepositorioProductos`, `IAlmacenImagenes`.
- **Artefactos:** `service/ProductService.java`.
- **Por qué las operaciones son transaccionales (`@Transactional`):** crear un producto escribe en dos tablas (`products` y `product_images`), así que se guardan ambas o ninguna.
- **Por qué `registerFileCleanup`:** las imágenes viven en disco, fuera de la transacción de MySQL. Si el `INSERT` falla, se borran las imágenes recién subidas; si la edición se confirma, se borran las imágenes reemplazadas. Así no quedan archivos huérfanos ni productos que apunten a imágenes borradas.

### 2.5 Almacenamiento de imágenes (FileStorageService)

- **Descripción:** guarda y borra las imágenes de los productos en `uploads/products`. `WebConfig` publica esa carpeta en `GET /uploads/**` para que el navegador pueda descargarlas.
- **Interfaces de salida (`IAlmacenImagenes`):** `storeAll(files) → URLs`, `delete(url)`.
- **Artefactos:** `service/FileStorageService.java`, `config/WebConfig.java`; `application.properties` (`app.upload-dir`, límite de 5 MB por archivo y 21 MB por petición).
- **Por qué valida los primeros bytes del archivo y no su extensión:** la extensión y el `Content-Type` los controla el cliente y se pueden falsificar. La firma binaria (JPEG `FF D8 FF`, PNG `89 50 4E 47`, WebP `RIFF....WEBP`) es la del contenido real.
- **Por qué nombra los archivos con UUID:** evita choques de nombres y que un nombre malicioso (`../../x`) escriba fuera de la carpeta.

### 2.6 Manejo de errores (GlobalExceptionHandler)

- **Descripción:** convierte cualquier excepción en una respuesta `{ success:false, message }` con el código HTTP correcto. Cubre el criterio "manejo de al menos una excepción en el componente" de la rúbrica.
- **Interfaces de salida:**

| Excepción | HTTP | Mensaje | Dónde se origina | Prueba ejecutada |
|---|---|---|---|---|
| `ResponseStatusException` (registro no encontrado) | 404 | "Producto no encontrado", "Categoría no encontrada", "Evento no encontrado", "Administrador no encontrado" | `ProductService`, `CategoryService`, `EventService`, `AdminService` | Producto, categoría, evento y administrador inexistentes → 404 (`/api/v1/products/99999`, `/categories/99999`, `/events/99999`, `/admins/me`) |
| `ResponseStatusException` (reglas de negocio) | 400, 401, 409 | El de la regla (filtros, imágenes, horario, contraseña, nombre o correo repetido) | Los mismos servicios y `FileStorageService` | Página fuera de rango → 400; login con correo inexistente → 401; categoría repetida → 409; `GlobalExceptionHandlerTest` (contraseña de más de 72 bytes → 400) |
| `ResponseStatusException` (fallo al guardar imagen) | 500 | "No se pudo guardar la imagen" (la causa va al log) | `FileStorageService.storeAll` | Alta de producto sin la carpeta de imágenes → 500 |
| `CannotCreateTransactionException`, `DataAccessResourceFailureException` | 500 | "No se pudo conectar con la base de datos. Intenta más tarde" | Cualquier acceso a MySQL | MySQL detenido: productos, categorías, eventos y login → 500 en unos 5 s |
| `BindException` (validación de DTO) | 400 | Mensajes de cada campo | `@Valid` en los controladores | `ProductControllerTest` (campos inválidos, lista de ids vacía); categoría con nombre vacío o de 101 caracteres → 400; producto con `name=" "` → 400 "El nombre es obligatorio" y con `stock=abc` → 400 "El campo 'stock' no es válido" |
| `MethodArgumentTypeMismatchException` | 400 | "Parámetro inválido: id" | Parámetros de ruta y de consulta | `GET /api/v1/products/abc` → 400 |
| `HttpMessageNotReadableException` | 400 | "Cuerpo de la petición inválido" | Lectura del JSON | `POST /api/v1/categories` con JSON incompleto → 400 |
| `MultipartException` | 400 | "El formulario enviado no es válido" | Lectura del formulario con imágenes | Multipart sin `boundary` o truncado → 400 |
| `DataIntegrityViolationException` | 409 | "...datos relacionados o repetidos" | Restricciones de MySQL | 8 altas simultáneas de la misma categoría: las que MySQL rechazó por duplicado → 409. También se observó antes de la corrección del PR #20 al reemplazar dos veces las imágenes (`Duplicate entry '1-1'`) |
| `MaxUploadSizeExceededException` | 413 | "Cada imagen puede pesar máximo 5 MB" | Límites de `application.properties` | Producto con una imagen de 6 MB → 413 |
| `HttpMediaTypeNotSupportedException` | 415 | "Tipo de contenido no soportado" | Spring MVC | `POST /api/v1/categories` con `Content-Type: text/plain` → 415 |
| `NoResourceFoundException` | 404 | "Ruta no encontrada" | Spring MVC | `GET /uploads/products/no-existe.jpg` → 404; `GET /api/v1/nada` con token → 404 (sin token responde 401, porque Spring Security exige token en toda ruta no pública antes de buscarla) |
| `HttpRequestMethodNotSupportedException` | 405 | "Método no permitido" | Spring MVC | `PUT /api/v1/products/1` con token → 405 (editar es `PATCH`) |
| Otras de Spring con código propio (`ErrorResponse`) | El que traiga | "La petición no es válida" | Spring MVC | `Accept: application/xml` → 406 |
| `Exception` (cualquier otra) | 500 | "Error interno del servidor" (el detalle solo va al log) | Cualquier capa | `GET /api/v1/admins/me` con un token firmado cuyo `sub` no es un número → 500 |

Fuera del manejador: una petición sin token o con token inválido recibe 401 "Sesión no válida o expirada. Inicia sesión nuevamente" desde `SecurityConfig`, porque el filtro de seguridad actúa antes de llegar a los controladores. Probado con `DELETE /api/v1/products/1` sin token → 401.

Si MySQL no responde, la espera máxima por una conexión es de 5 s (`spring.datasource.hikari.connection-timeout`).

- **Artefactos:** `exception/GlobalExceptionHandler.java`.
- **Por qué centralizarlo:** sin él, cada controlador tendría que repetir sus `try/catch`, y un error no previsto devolvería al cliente la traza de Java, que expone detalles internos.

### 2.7 Acceso a datos (ProductRepository, CategoryRepository)

- **Descripción:** consultas a MySQL mediante Spring Data JPA.
- **Interfaces de salida (`IRepositorioProductos`):** `search(categoryId, search, pageable)`, `findByIdAndActiveTrue(id)`, `existsByCategoryId(id)`, más las heredadas de `JpaRepository` (`save`, `findById`, ...).
- **Interfaces de entrada:** JDBC (`mysql-connector-j`).
- **Artefactos:** `repository/*.java`, `pom.xml` (`spring-boot-starter-data-jpa`, `mysql-connector-j`), `application.properties` (`spring.datasource.*`).
- **Por qué JPA con consultas con parámetros:** `:search` y `:categoryId` se envían como parámetros, nunca concatenados al SQL, lo que impide la inyección SQL.

### 2.8 Base de datos MySQL

- **Descripción:** persistencia. Las decisiones y sus pruebas están en `docs/decisiones/ADR-001-esquema-base-de-datos.md`.
- **Artefactos:** `corvus-backend/db/schema.sql`, `db/seed.sql`, `docker-compose.yml`.
- **Tablas y relaciones:** `categories` 1 → N `products` (cada producto tiene una categoría obligatoria) y `products` 1 → N `product_images` (de 0 a 4, se borran con su producto). `administrators` y `events` no tienen llaves foráneas.

![Diagrama entidad-relación](diagramas/entidad-relacion.png)

Fuente: `diagramas/entidad-relacion.puml`, hecho a partir de `corvus-backend/db/schema.sql`.

---

## 3. Descripción de clases

![Diagrama de clases](diagramas/clases.png)

Fuente: `diagramas/clases.puml`. Se describen las clases del módulo de productos del backend.

### 3.1 ProductController

- **Descripción:** controlador REST del recurso `/api/v1/products`.
- **Dependencias:**
  - `ProductService` (composición, inyectada por constructor): le delega toda la lógica.
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| productService | ProductService | private final | inyectado | Servicio de productos |

- **Funciones:**

| Nombre | Argumentos | Retorno | Visib. | Servicio que implementa | Descripción |
|---|---|---|---|---|---|
| findAll | page:int=1, limit:int=12, categoryId:Integer, search:String="" | ApiResponse&lt;List&lt;ProductDtoResponse>> | public | API de productos / listar | Lista paginada |
| findById | id:Integer | ApiResponse&lt;ProductDtoResponse> | public | API de productos / obtener | Un producto activo |
| create | request:ProductDtoRequest | ApiResponse&lt;ProductDtoResponse> | public | API de productos / crear | Crea; HTTP 201 |
| update | id:Integer, request:ProductUpdateDtoRequest | ApiResponse&lt;ProductDtoResponse> | public | API de productos / actualizar | Edición parcial |
| delete | id:Integer | ApiResponse&lt;Void> | public | API de productos / eliminar | Baja lógica |
| deleteMany | request:ProductBulkDeleteDtoRequest | ApiResponse&lt;ProductBulkDeleteDtoResponse> | public | API de productos / eliminar varios | Baja lógica de varios productos |

### 3.2 ProductService

- **Descripción:** reglas de negocio de los productos.
- **Dependencias:**
  - `ProductRepository`: leer y guardar productos.
  - `CategoryRepository`: verificar que la categoría exista.
  - `FileStorageService`: guardar y borrar imágenes.
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| MAX_IMAGES | int (static final) | private | 4 | Máximo de imágenes por producto |
| productRepository | ProductRepository | private final | inyectado | |
| categoryRepository | CategoryRepository | private final | inyectado | |
| fileStorageService | FileStorageService | private final | inyectado | |

- **Funciones:**

| Nombre | Argumentos | Retorno | Visib. | Servicio que implementa | Descripción |
|---|---|---|---|---|---|
| findAll | page:int, limit:int, categoryId:Integer, search:String | Page&lt;ProductDtoResponse> | public | Lógica de productos / IGestionProductos | Valida filtros (page ≥ 1, 1 ≤ limit ≤ 100) y busca activos, del más reciente al más antiguo |
| findById | id:Integer | ProductDtoResponse | public | IGestionProductos | 404 si no existe o está inactivo |
| create | request:ProductDtoRequest | ProductDtoResponse | public | IGestionProductos | Valida imágenes y categoría, guarda archivos y producto |
| update | id:Integer, request:ProductUpdateDtoRequest | ProductDtoResponse | public | IGestionProductos | Aplica solo los campos enviados; 400 si no hay cambios |
| deactivate | id:Integer | void | public | IGestionProductos | `active = false` |
| deactivateAll | ids:List&lt;Integer> | ProductBulkDeleteDtoResponse | public | IGestionProductos | Quita repetidos, da de baja los activos y reporta los que no encontró; no falla por un id inexistente |
| getActiveOrThrow | id:Integer | Product | private | — | Busca un producto activo o lanza 404 |
| getCategoryOrThrow | id:Integer | Category | private | — | Busca la categoría o lanza 400 |
| validateImageCount | count:int | void | private | — | Lanza 400 si hay más de 4 |
| replaceImages | product:Product, urls:List&lt;String> | void | private | — | Reemplaza las imágenes con su posición; hace `flush()` antes de insertar para que las nuevas no choquen con `uk_product_images_position` |
| registerFileCleanup | newUrls, oldUrls: List&lt;String> | void | private | — | Borra archivos según commit o rollback |
| toResponse | product:Product | ProductDtoResponse | private | — | Entidad → DTO |

### 3.3 FileStorageService

- **Descripción:** guarda en disco las imágenes de los productos y las borra. Comprueba que cada archivo sea de verdad una imagen antes de escribirlo.
- **Dependencias:** ninguna clase propia. Recibe la carpeta base de `application.properties` (`app.upload-dir`) por el constructor. La usan:
  - `ProductService` (asociación): le pide guardar las imágenes nuevas y borrar las reemplazadas.
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| log | Logger (static final) | private | `LoggerFactory.getLogger(FileStorageService.class)` | Registra los archivos que no se pudieron borrar |
| productsDir | Path | private final | `<app.upload-dir>/products`, ruta absoluta; se crea al iniciar | Carpeta donde se guardan las imágenes |

- **Funciones:**

| Nombre | Argumentos | Retorno | Visib. | Servicio | Descripción |
|---|---|---|---|---|---|
| storeAll | files:List&lt;MultipartFile> | List&lt;String> | public | Almacenamiento / IAlmacenImagenes | Valida todas las imágenes antes de escribir y las guarda con nombre UUID; devuelve sus URLs (`/uploads/products/...`). Si una no se puede escribir, borra las ya guardadas y lanza 500 "No se pudo guardar la imagen" |
| delete | url:String | void | public | IAlmacenImagenes | Borra el archivo; si no existe, no hace nada |
| detectExtension | file:MultipartFile | String | private | — | Lee 12 bytes y devuelve .jpg, .png o .webp, o lanza 400 |
| invalidImage | — | ResponseStatusException | private | — | Crea el error 400 "Solo se permiten imágenes JPEG, PNG o WebP" |

### 3.4 ProductRepository (interfaz)

- **Descripción:** acceso a la tabla `products`. Es una interfaz que extiende `JpaRepository<Product, Integer>`; Spring Data genera la implementación al iniciar, a partir de los nombres de los métodos y de la consulta `@Query` de `search`.
- **Dependencias:**
  - `Product` (dependencia): es la entidad que consulta y guarda.
  - La usan `ProductService` (leer, guardar y dar de baja productos) y `CategoryService` (`existsByCategoryId`, para no borrar una categoría con productos).
- **Atributos:** no tiene; es una interfaz.
- **Funciones:** además de las heredadas de `JpaRepository` (`save`, `findById`, `flush`...), declara:

| Nombre | Argumentos | Retorno | Visib. | Servicio que implementa | Descripción |
|---|---|---|---|---|---|
| search | categoryId:Integer, search:String, pageable:Pageable | Page&lt;Product> | public | Acceso a datos / IRepositorioProductos | Activos, filtrados por categoría (opcional) y por nombre (sin distinguir mayúsculas) |
| findByIdAndActiveTrue | id:Integer | Optional&lt;Product> | public | Acceso a datos / IRepositorioProductos | Un producto activo |
| findAllByIdInAndActiveTrue | ids:Collection&lt;Integer> | List&lt;Product> | public | Acceso a datos / IRepositorioProductos | Los productos activos de una lista de ids (borrado múltiple) |
| existsByCategoryId | categoryId:Integer | boolean | public | Acceso a datos / IRepositorioProductos | Impide borrar una categoría que tiene productos |

### 3.5 Product (entidad)

- **Descripción:** producto de la cafetería; cada objeto es una fila de la tabla `products`. "Eliminar" no lo borra: cambia `active` a `false` (baja lógica).
- **Dependencias:**
  - `Category` (muchos a uno, obligatoria): clasifica el producto.
  - `ProductImage` (composición uno a muchos, de 0 a 4): sus imágenes, que se borran con él (`cascade = ALL`, `orphanRemoval = true`).
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| id | Integer | private | autoincremental | Identificador |
| name | String | private | — | Nombre (máx. 150) |
| description | String | private | — | Descripción (TEXT) |
| price | BigDecimal | private | — | Precio exacto, 2 decimales |
| stock | int | private | — | Existencias |
| active | boolean | private | true | `false` = dado de baja |
| category | Category | private | — | Categoría |
| images | List&lt;ProductImage> | private | lista vacía | Ordenadas por `position` |
| createdAt | LocalDateTime | private | fecha de inserción (`@PrePersist`) | No se modifica |
| updatedAt | LocalDateTime | private | null | Se actualiza en cada `UPDATE` (`@PreUpdate`) |

- **Funciones:** getters, setters de los campos editables (`id` y las fechas no tienen setter) y `addProductImage(image)`, que mantiene la relación en ambos sentidos.

### 3.6 Category (entidad)

- **Descripción:** categoría que agrupa los productos (por ejemplo, "Café caliente"); cada objeto es una fila de la tabla `categories`.
- **Dependencias:** no conoce a `Product`. La relación es de un solo sentido: cada `Product` apunta a su `Category` (muchos a uno).
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| id | Integer | private | autoincremental | Identificador |
| name | String | private | — | Nombre, único y de máximo 100 caracteres |

- **Funciones:**

| Nombre | Argumentos | Retorno | Visib. | Descripción |
|---|---|---|---|---|
| Category | — | — | protected | Constructor vacío que exige JPA |
| Category | name:String | — | public | Crea una categoría con su nombre |
| getId | — | Integer | public | Devuelve el id |
| getName / setName | name:String | String / void | public | Lee o cambia el nombre |

### 3.7 ProductImage (entidad)

- **Descripción:** una imagen de un producto; cada objeto es una fila de la tabla `product_images`. Guarda la URL del archivo, no la imagen.
- **Dependencias:**
  - `Product` (composición, muchos a uno, obligatoria): el producto dueño. Si el producto se borra o la imagen sale de su lista, la fila se borra (`orphanRemoval`).
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| id | Integer | private | autoincremental | Identificador |
| product | Product | private | — | Producto al que pertenece (carga perezosa) |
| position | Short | private | — | Orden de 1 a 4 (columna `TINYINT UNSIGNED`); no se repite dentro del mismo producto |
| imageUrl | String | private | — | URL del archivo (`/uploads/products/...`), máximo 500 caracteres |

- **Funciones:**

| Nombre | Argumentos | Retorno | Visib. | Descripción |
|---|---|---|---|---|
| ProductImage | — | — | protected | Constructor vacío que exige JPA |
| ProductImage | product:Product, position:Short, imageUrl:String | — | public | Crea la imagen ya ligada a su producto |
| setProduct | product:Product | void | public | Cambia el producto dueño; lo usa `Product.addProductImage` |
| getId, getProduct, getPosition, getImageUrl | — | Integer, Product, Short, String | public | Lectura de cada atributo |

### 3.8 DTO

Son `record` de Java: todos sus atributos son públicos de solo lectura, sin valor por omisión, y no tienen más funciones que las que genera el compilador, salvo las indicadas. Su dependencia es de uso: `ProductController` los recibe o devuelve y `ProductService` los crea.

| Clase | Atributos (tipo) | Uso | Por qué existe |
|---|---|---|---|
| ProductDtoRequest | categoryId:Integer, name:String, description:String, price:BigDecimal, stock:Integer, images:List&lt;MultipartFile> | Cuerpo de *crear*; obligatorios `categoryId`, `name`, `description`, `price` y `stock`; `images` es opcional (0 a 4) | Las reglas de validación (`@NotBlank`, `@DecimalMin`, `@Digits`...) se declaran una sola vez |
| ProductUpdateDtoRequest | Los mismos que ProductDtoRequest | Cuerpo de *actualizar*; todos opcionales. Función `hasChanges() : boolean` | Permite la edición parcial |
| ProductDtoResponse | id:Integer, categoryId:Integer, categoryName:String, name:String, description:String, price:BigDecimal, stock:int, images:List&lt;ProductImageDtoResponse>, createdAt:LocalDateTime, updatedAt:LocalDateTime | Respuesta; `updatedAt` es null si nunca se editó | No expone la entidad JPA (evita ciclos `Product ↔ ProductImage` y la carga perezosa fuera de la transacción) |
| ProductImageDtoResponse | id:Integer, position:Short, url:String | Cada imagen del producto | El frontend arma la dirección de la imagen con `url` |
| ProductBulkDeleteDtoRequest | ids:List&lt;Integer> | Cuerpo de *eliminar varios*: 1 a 100 ids positivos | Valida la lista antes de llegar al servicio |
| ProductBulkDeleteDtoResponse | deleted:List&lt;Integer>, notFound:List&lt;Integer> | Respuesta de *eliminar varios* | Indica qué ids se dieron de baja (issue #3) |
| ApiResponse&lt;T> | success:boolean, message:String, data:T, pagination:PaginationDto | Envoltorio de todas las respuestas. Funciones estáticas `ok`, `paged`, `message` y `error` | Formato único para éxito y error (ver §2.3) |
| PaginationDto | page:int, limit:int, total:long, totalPages:int | Datos de paginación del listado | Lo necesita el componente `Pagination` |

### 3.9 GlobalExceptionHandler

- **Descripción:** atrapa las excepciones que salen de cualquier controlador y las convierte en una respuesta `{ success:false, message }` con su código HTTP (anotación `@RestControllerAdvice`). La tabla completa de excepciones y sus pruebas está en §2.6.
- **Dependencias:**
  - `ApiResponse` (dependencia): arma el cuerpo de cada error con `ApiResponse.error(message)`.
  - Los controladores no lo llaman: Spring lo invoca cuando una petición termina en excepción.
- **Atributos:**

| Nombre | Tipo | Visibilidad | Por omisión | Descripción |
|---|---|---|---|---|
| log | Logger (static final) | private | `LoggerFactory.getLogger(GlobalExceptionHandler.class)` | Registra los errores 5xx con su causa, que no se envía al cliente |

- **Funciones:** todas devuelven `ResponseEntity<ApiResponse<Void>>`. Las públicas implementan el componente Manejo de errores (§2.6).

| Nombre | Argumentos | Visib. | Descripción |
|---|---|---|---|
| handleStatus | ex:ResponseStatusException | public | Responde el código y el motivo de la excepción; si es 5xx, lo registra en el log |
| handleValidation | ex:BindException | public | 400 con los mensajes de validación de cada campo |
| handleUnreadable | ex:HttpMessageNotReadableException | public | 400 "Cuerpo de la petición inválido" |
| handleMediaType | ex:HttpMediaTypeNotSupportedException | public | 415 "Tipo de contenido no soportado" |
| handleTypeMismatch | ex:MethodArgumentTypeMismatchException | public | 400 "Parámetro inválido: " + nombre del parámetro |
| handleIntegrity | ex:DataIntegrityViolationException | public | 409 "...datos relacionados o repetidos" |
| handleTooLarge | ex:MaxUploadSizeExceededException | public | 413 "Cada imagen puede pesar máximo 5 MB" |
| handleMultipart | ex:MultipartException | public | 400 "El formulario enviado no es válido" |
| handleDatabaseDown | ex:Exception (`CannotCreateTransactionException` o `DataAccessResourceFailureException`) | public | 500 "No se pudo conectar con la base de datos. Intenta más tarde"; registra la causa |
| handleNotFound | ex:NoResourceFoundException | public | 404 "Ruta no encontrada" |
| handleMethod | ex:HttpRequestMethodNotSupportedException | public | 405 "Método no permitido" |
| handleUnexpected | ex:Exception | public | Si Spring ya le asignó un código, lo responde con "La petición no es válida"; si no, 500 "Error interno del servidor" y registra la causa |
| error | status:HttpStatusCode, message:String | private | Arma la respuesta siempre en JSON, aunque el cliente pida otro formato |

---

## 4. Descripción de las secuencias

| Diagrama | Archivo | Descripción |
|---|---|---|
| Listar productos | `diagramas/secuencia-listar.puml` | Al abrir la vista, `useApi` pide la primera página; el servicio valida los filtros y el repositorio consulta solo los productos activos. |
| Crear producto | `diagramas/secuencia-crear.puml` | Se valida en tres niveles: zod en el navegador, Bean Validation en el DTO y reglas de negocio en el servicio. Las imágenes se guardan antes del `INSERT` y se borran si la transacción se revierte. |
| Editar producto | `diagramas/secuencia-editar.puml` | Solo se envían y aplican los campos modificados. Si cambian las imágenes, las viejas se borran únicamente después del commit. |
| Eliminar producto | `diagramas/secuencia-eliminar.puml` | Confirmación con `window.confirm` y baja lógica (`is_active = 0`); la fila se conserva. |
| Eliminar seleccionados | `diagramas/secuencia-eliminar-seleccionados.puml` | El administrador marca las casillas y pulsa "Borrar seleccionados". Varias bajas en una sola petición: da de baja los ids activos y responde cuáles se borraron (`deleted`) y cuáles no se encontraron (`notFound`). |

![Secuencia: listar productos](diagramas/secuencia-listar.png)

![Secuencia: crear producto](diagramas/secuencia-crear.png)

![Secuencia: editar producto](diagramas/secuencia-editar.png)

![Secuencia: eliminar producto](diagramas/secuencia-eliminar.png)

![Secuencia: eliminar seleccionados](diagramas/secuencia-eliminar-seleccionados.png)

### Pruebas que respaldan los diagramas

Se ejecutaron el 29/11/2026 contra el backend de `main` (commit 3689869) y una base nueva creada con `db/schema.sql` y `db/seed.sql`:

| Petición | Resultado obtenido |
|---|---|
| `POST /api/v1/admins/login` con contraseña correcta | 200 "Sesión iniciada correctamente"; devuelve un JWT |
| `POST /api/v1/admins/login` con contraseña incorrecta | 401 "Correo o contraseña incorrectos" |
| `POST /api/v1/products` con token e imagen PNG | 201 "Producto creado correctamente"; producto id 12 con su imagen (`id`, `position`, `url`) |
| `POST /api/v1/products` sin imágenes | 201 "Producto creado correctamente"; producto id 13 sin imágenes |
| `POST /api/v1/products` con un archivo de texto renombrado a `.png` | 400 "Solo se permiten imágenes JPEG, PNG o WebP" |
| `POST /api/v1/products` con `price=-1` | 400 "El precio no puede ser negativo" |
| `GET /uploads/products/<archivo>.png` (la `url` del producto 12), sin token | 200 `image/png` |
| `PATCH /api/v1/products/12` con `price=55` | 200 "Producto actualizado correctamente"; solo cambió el precio |
| `PATCH /api/v1/products/12` sin campos | 400 "Debes proporcionar al menos un campo para actualizar" |
| `DELETE /api/v1/products/12` | 200 "Producto desactivado correctamente"; en MySQL la fila sigue con `is_active = 0` |
| `GET /api/v1/products/12` después de eliminar | 404 "Producto no encontrado" |
| `GET /api/v1/products?search=capu&limit=2` | 200; un resultado ("Capuchino") con `pagination { page:1, limit:2, total:1, totalPages:1 }` |
| `GET /api/v1/products/11` (producto dado de baja) | 404 "Producto no encontrado" |
| `GET /api/v1/products/999` | 404 "Producto no encontrado" |
| `GET /api/v1/products?page=0` | 400 "Los filtros de búsqueda no son válidos" |
| `GET /api/v1/products/abc` | 400 "Parámetro inválido: id" |
| `DELETE /api/v1/products/1` sin token | 401 "Sesión no válida o expirada. Inicia sesión nuevamente" |
| `DELETE /api/v1/products` con `{ "ids": [1, 2, 99, 2] }` | 200 "Productos desactivados correctamente"; `deleted: [1, 2]`, `notFound: [99]`; en MySQL los productos 1 y 2 quedan con `is_active = 0` |
| `DELETE /api/v1/products` con `{ "ids": [] }` | 400 "Debes seleccionar al menos un producto" |
| `DELETE /api/v1/products` sin token | 401 "Sesión no válida o expirada. Inicia sesión nuevamente" |

---

## 5. Descripción de casos de uso

- Video de la aplicación en ejecución: **[pendiente: enlace de YouTube]** (issue #17).

---

## Anexo: problemas conocidos al 29/11/2026

Se documentan porque afectan el funcionamiento descrito arriba. Cada uno se verificó contra el código de `main` o con una prueba.

| # | Problema | Evidencia | Impacto |
|---|---|---|---|
| P1 | Secretos en el repositorio | `application.properties`: contraseña de `corvus_user_db` y `app.jwt.secret` | Quien tenga acceso al repo puede fabricar un token de administrador |
| P2 | `ddl-auto` está declarado dos veces | `application.properties`, líneas 17 (`none`) y 22 (`validate`). Gana la última (probado, ver ADR-001) | Confunde a quien lea el archivo; conviene dejar solo una |

Problemas que ya se corrigieron en `main`:

- La ruta pública del login no coincidía con la del controlador, el frontend apuntaba a `localhost:3000/api/v1` y el botón de eliminar no estaba conectado (commits a53b79f y b6d0169).
- El backend enviaba la URL de la imagen como `umageUrl` y el frontend leía `url`; ahora `ProductImageDtoResponse` usa `url` (PR #21).
- Las imágenes respondían 404 porque nadie publicaba la carpeta `uploads/`; ahora `WebConfig` la sirve en `GET /uploads/**` (PR #21). Probado: 200 `image/png`.
- Al reemplazar las imágenes de un producto por segunda vez, la edición fallaba con `Duplicate entry` en `uk_product_images_position`; ahora `replaceImages` hace `flush()` antes de insertar (PR #20).
