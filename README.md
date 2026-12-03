# Aplicación CRUD con Marcos de Trabajo

- [Cómo ejecutar la aplicación](#cómo-ejecutar-la-aplicación)
- [Enunciado de la actividad](#objetivo)

## Cómo ejecutar la aplicación

https://corvus-cafe.vercel.app/

- dashboard administrativo
- correo: admin@corvus.com
- contraseña: Corvus2026!
  
Para correrlo en local

La aplicación tiene tres partes que se levantan en este orden:

| Parte | Carpeta | Dirección |
|---|---|---|
| Base de datos MySQL | `corvus-backend/db/` | `127.0.0.1:3307` |
| Backend (Spring Boot) | `corvus-backend/` | `http://localhost:3000/api/v1` |
| Frontend (React + Vite) | `corvus-frontend/` | `http://localhost:5173` |

### Requisitos

- JDK 21 o superior (no hace falta instalar Maven: el proyecto incluye `mvnw`).
- Node.js 22.12 o superior.
- pnpm 10 (`npm install -g pnpm@10`).
- Docker Desktop, o bien un servidor MySQL 8.4 instalado.

Los comandos funcionan en PowerShell. En macOS o Linux, usa `./mvnw` en lugar de `.\mvnw.cmd`.

### 1. Base de datos

Elige una de las dos opciones. En ambas, el esquema está en `db/schema.sql` y los datos de prueba en `db/seed.sql`.

#### Opción A: Docker (recomendada)

La variable `DB_PASSWORD` debe tener el mismo valor que `spring.datasource.password` en `corvus-backend/src/main/resources/application.properties`.

```powershell
cd corvus-backend
$env:DB_PASSWORD = '<valor de spring.datasource.password>'
docker compose up -d --wait
```

En macOS o Linux:

```bash
cd corvus-backend
DB_PASSWORD='<valor de spring.datasource.password>' docker compose up -d --wait
```

La primera vez se crean la base `corvus_db`, el usuario, las tablas y los datos de prueba.

- Para detenerla: `docker stop corvus-mysql`. Para volver a encenderla: `docker start corvus-mysql`.
- Si aparece el error `The container name "/corvus-mysql" is already in use`, el contenedor ya existe: usa `docker start corvus-mysql`.
- Para borrar los datos y empezar de cero (con `DB_PASSWORD` definida): `docker compose down -v` y después `docker compose up -d --wait`.

#### Opción B: MySQL instalado en el equipo

Desde `corvus-backend/`, carga el esquema y los datos con el usuario `root`:

```powershell
mysql -u root -p --default-character-set=utf8mb4 -e "source db/schema.sql"
mysql -u root -p --default-character-set=utf8mb4 -e "source db/seed.sql"
```

Después crea el usuario del backend, con la contraseña de `spring.datasource.password`:

```sql
CREATE USER 'corvus_user_db'@'localhost' IDENTIFIED BY '<valor de spring.datasource.password>';
GRANT ALL PRIVILEGES ON corvus_db.* TO 'corvus_user_db'@'localhost';
```

El backend busca MySQL en el puerto **3307**. Si el tuyo usa el 3306, cambia el puerto en `spring.datasource.url` dentro de `application.properties`.

### 2. Backend

En una terminal, desde la raíz del proyecto:

```powershell
cd corvus-backend
.\mvnw.cmd spring-boot:run
```

La primera ejecución descarga las dependencias. Para comprobar que responde, abre `http://localhost:3000/api/v1/products`.

Las imágenes de los productos se guardan en `corvus-backend/uploads/`.

### 3. Frontend

En otra terminal, desde la raíz del proyecto:

```powershell
cd corvus-frontend
pnpm install
pnpm dev
```

Abre `http://localhost:5173`. El backend solo acepta peticiones de ese origen, así que si Vite elige otro puerto (porque el 5173 está ocupado), libéralo y vuelve a ejecutar `pnpm dev`.

### Acceso de administrador

El catálogo es público. Para administrar, pulsa **Iniciar Sesion** y usa la cuenta de prueba incluida en `db/seed.sql` (solo para desarrollo):

- Correo: `admin@corvus.com`
- Contraseña: `Corvus2026!`

### Pruebas y documentación del código

Desde `corvus-backend/`:

```powershell
.\mvnw.cmd test                          # pruebas; requiere la base de datos encendida
.\mvnw.cmd clean compile javadoc:javadoc # documentación Javadoc
```

La documentación se genera en `corvus-backend/target/reports/apidocs/index.html`.

### Problemas frecuentes

| Síntoma | Causa probable |
|---|---|
| El backend no arranca y menciona `Communications link failure` | La base de datos está apagada o en otro puerto |
| `Access denied for user 'corvus_user_db'` | La contraseña de la base no coincide con `application.properties`. Con Docker, recrea la base |
| `Port 3000 was already in use` | Otro programa usa el puerto 3000 |
| El catálogo muestra un error de red | El backend no está encendido, o el frontend no está en el puerto 5173 |

## Objetivo

Desarrollar una aplicación CRUD (Create, Read, Update, Delete) utilizando el framework presentado en la actividad "Marcos de trabajo".

Al iniciar, la aplicación debe mostrar el listado de registros de una tabla de una base de datos MySQL. La tabla debe tener al menos 3 campos:

- 1 identificador único.
- 1 campo de texto.
- 1 campo numérico.

Cada registro listado tendrá una casilla de verificación para indicar que es el registro seleccionado. Por cada registro, el usuario podrá editar sus valores o eliminarlo. En la parte superior de la tabla deben aparecer botones para crear un registro o borrar los registros seleccionados.

---

## Entregables

### Documento PDF

Realizar la documentación de cada uno de los componentes realizados. El documento deberá contener los siguientes elementos:

#### 1. Descripción de funcionalidades

- **Objetivo principal:** describir el objetivo del módulo.
- **Funcionalidades:** listar las funcionalidades que tiene el módulo realizado.

#### 2. Descripción de componentes

Se hará un listado de los componentes, detallando cada uno según las interfaces que requiera y provea. Formato:

- **Nombre:**
- **Descripción:**
- **Dependencias con otros componentes:** listar los servicios que ocupa de otros componentes.
- **Interfaces de salida:** enumerarlas y agregar el nombre y la descripción de cada una.
- **Interfaces de entrada:** enumerarlas y agregar el nombre y la descripción de cada una.
- **Artefactos:** archivos que deben utilizarse, así como bibliotecas (por ejemplo, archivo de configuración, biblioteca de MySQL).
- **Diagrama:** diagrama de componentes UML.

#### 3. Descripción de clases

Se hará un listado de las clases, detallando funciones y atributos. Formato:

- **Nombre de la clase:**
- **Descripción:**
- **Dependencias con otras clases:** listar las asociaciones, con nombre y descripción (¿para qué existe la asociación?).
- **Atributos:** enumerarlos y agregar nombre, tipo, visibilidad, valor por omisión y descripción.
- **Funciones:** enumerarlas y agregar:
  - Nombre.
  - Listado de argumentos con su tipo.
  - Valor de retorno.
  - Visibilidad.
  - Si es pública, el servicio que implementa (componente e interfaz de salida).
  - Descripción.
- **Diagrama de clases:** agregar el diagrama.

#### 4. Descripción de las secuencias

Describir los diagramas de secuencia realizados. Por cada diagrama se requiere:

- Nombre.
- Descripción.
- Diagrama UML.

#### 5. Descripción de casos de uso

- Enlace a un video de YouTube que muestre la ejecución de la aplicación.

### Código fuente

- Incluir el código fuente con comentarios en Javadoc.
- Incluir la documentación generada a partir de los comentarios.

---

## Forma de evaluación

La evaluación se compone de una **lista de cotejo** (15 puntos) y una **rúbrica** (5 puntos).

### Lista de cotejo (15 pts)

| Criterio | Puntos |
|---|---|
| Descripción de las funcionalidades incluida en el entregable | 4 |
| Descripción de los componentes con los elementos solicitados | 4 |
| Secuencias de los servicios que se proveen y su descripción | 4 |
| Ejemplo de uso | 3 |

### Rúbrica (5 pts)

| Criterio | Puntos |
|---|---|
| Cubrir las funcionalidades pactadas | 3 |
| Manejo de al menos una excepción en el componente | 2 |

**Puntos adicionales:** hasta 4 puntos extra agregando nuevas funcionalidades (2 pts c/u), por ejemplo: paginación, búsqueda, manejo de sesiones, ventanas flotantes, uso de componentes extra, etc.

---

## Requisitos adicionales

- Presentar la aplicación funcionando en una sesión destinada para tal fin.
- Entrega **grupal**.
- Formato del archivo: `Apellido1Apellido2Apellido3Apellido4.ZIP`
