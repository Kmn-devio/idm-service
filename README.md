# idm-service

Microservicio reactivo para la gestión de **productos**. Expone un CRUD REST construido con Spring WebFlux y Spring Data R2DBC sobre una base de datos H2 en memoria. Todo el flujo es no bloqueante: el controlador, el servicio y el repositorio trabajan con `Mono` (cero o un elemento) y `Flux` (cero o muchos elementos).

## Stack

| Tecnología | Uso |
|---|---|
| Java 17 | Records, lambdas, Streams y `Optional`. Compila con cualquier JDK 17 o superior. |
| Spring Boot 3.5.16 | Configuración y arranque de la aplicación. |
| Spring WebFlux | API REST reactiva sobre Netty. |
| Spring Data R2DBC | Acceso reactivo a datos con `ReactiveCrudRepository`. |
| H2 con `r2dbc-h2` | Base de datos en memoria con driver R2DBC. |
| Jakarta Bean Validation | Validación del cuerpo de las peticiones. |
| JUnit 5, Mockito y Reactor Test | Pruebas del servicio (`StepVerifier`), del controlador y de integración (`WebTestClient`). |
| JaCoCo 0.8.16 | Reporte de cobertura y regla mínima del 70 % en la capa de servicios. |
| Maven 3.9.16 | Incluido mediante Maven Wrapper (`mvnw` y `mvnw.cmd`). |
| Docker y Docker Compose | Imagen en dos etapas y arranque con un solo comando. |

## Estructura

```text
idm-service
├── .mvn/wrapper/maven-wrapper.properties
├── Dockerfile
├── docker-compose.yml
├── mvnw, mvnw.cmd
├── pom.xml
├── postman
│   └── idm-service.postman_collection.json
└── src
    ├── main
    │   ├── java/com/example/idm
    │   │   ├── IdmServiceApplication.java
    │   │   ├── controller/ProductController.java
    │   │   ├── dto/ProductRequest.java, ProductResponse.java
    │   │   ├── exception/ProductNotFoundException.java, ProductAlreadyExistsException.java,
    │   │   │             ErrorResponse.java, GlobalExceptionHandler.java
    │   │   ├── mapper/ProductMapper.java
    │   │   ├── model/Product.java
    │   │   ├── repository/ProductRepository.java
    │   │   └── service/ProductService.java, ProductServiceImpl.java
    │   └── resources
    │       ├── application.yml
    │       └── schema.sql
    └── test/java/com/example/idm
        ├── IdmServiceApplicationTests.java
        ├── ProductApiIntegrationTest.java
        ├── controller/ProductControllerTest.java
        └── service/ProductServiceImplTest.java
```

| Paquete | Responsabilidad |
|---|---|
| `controller` | Recibe las peticiones HTTP, valida el cuerpo con `@Valid` y delega en el servicio. Depende de la interfaz `ProductService`, no de su implementación. |
| `service` | Reglas de negocio: producto inexistente (404) y nombre duplicado (409). |
| `repository` | Acceso a datos reactivo. Spring Data genera la implementación, incluida la búsqueda por nombre. |
| `model` | Entidad `Product` (record) mapeada a la tabla `products`. |
| `dto` | Contratos de entrada (`ProductRequest`, con las validaciones) y de salida (`ProductResponse`). |
| `mapper` | Conversión entre entidad y DTO con métodos estáticos. |
| `exception` | Excepciones de negocio, el formato `ErrorResponse` y el manejador global de errores. |

## Decisiones de diseño

- **SOLID:** cada clase tiene una sola responsabilidad (controlador, servicio, repositorio, mapper y manejador de errores); el controlador depende de la abstracción `ProductService` y el servicio recibe el repositorio por constructor, lo que permite probar cada capa con dobles de prueba.
- **Reactivo de extremo a extremo:** no hay llamadas bloqueantes (`block()`) en el código de la aplicación.
- **Nombre único:** la restricción `UNIQUE` de la tabla detecta los duplicados; el servicio traduce la `DuplicateKeyException` a `ProductAlreadyExistsException` con `onErrorResume`. Así no hace falta una consulta previa, que además no evitaría el duplicado si llegan dos peticiones a la vez.
- **Errores estandarizados:** un `@RestControllerAdvice` devuelve siempre el mismo JSON de error, también para los errores del framework (JSON mal formado, id no numérico, ruta inexistente).
- **Mensajes de validación propios en inglés,** para que no dependan del idioma del sistema operativo.

## Requisitos previos

- Docker Desktop (o Docker Engine con el plugin Compose) para ejecutar con contenedores.
- JDK 17 o superior para compilar, ejecutar las pruebas o correr en local. No hace falta instalar Maven: el wrapper descarga Maven 3.9.16 la primera vez y verifica su huella SHA-256.

## Levantar con Docker

```bash
docker compose up --build
```

El comando construye la imagen `idm-service:1.0.0` y levanta el servicio en `http://localhost:8080`. Para dejarlo en segundo plano agrega `-d`. Para detenerlo y eliminar el contenedor:

```bash
docker compose down
```

El `Dockerfile` tiene dos etapas:

1. **Compilación:** imagen oficial `maven:3.9.16-eclipse-temurin-21`. Primero copia el `pom.xml` y descarga las dependencias (esa capa se reutiliza mientras el `pom.xml` no cambie); después copia `src` y empaqueta el JAR sin ejecutar las pruebas.
2. **Ejecución:** imagen `eclipse-temurin:21-jre` con el JAR, ejecutado por un usuario sin privilegios (`spring`).

Las dos imágenes base están fijadas por etiqueta y huella `sha256`, de modo que cada construcción usa exactamente la misma base.

## Ejecutar en local

En Linux, macOS o Git Bash:

```bash
./mvnw spring-boot:run
```

En Windows (CMD o PowerShell):

```bat
.\mvnw.cmd spring-boot:run
```

También se puede generar el JAR y ejecutarlo:

```bash
./mvnw package
java -jar target/idm-service.jar
```

## Pruebas y cobertura

```bash
./mvnw verify
```

En Windows: `.\mvnw.cmd verify`. Este comando:

- ejecuta las pruebas unitarias del servicio (`ProductServiceImplTest`, con Mockito y `StepVerifier`);
- ejecuta las pruebas del controlador (`ProductControllerTest`, con `@WebFluxTest`, `@MockitoBean` y `WebTestClient`);
- ejecuta la prueba de integración (`ProductApiIntegrationTest`), que levanta la aplicación en un puerto aleatorio y recorre el CRUD completo contra H2, incluido el nombre duplicado;
- genera el reporte de JaCoCo en `target/site/jacoco/index.html` (además de `jacoco.xml` y `jacoco.csv`);
- aplica la regla de cobertura: el build **falla** si la cobertura de líneas del paquete `com.example.idm.service` es menor al 70 %.

Para correr solo las pruebas, sin el reporte ni la regla: `./mvnw test`.

## Endpoints

Ruta base: `http://localhost:8080/api/products`

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| `GET` | `/api/products` | Lista todos los productos. Con `?name=` filtra los que contienen ese texto en el nombre, sin distinguir mayúsculas. | 200 |
| `GET` | `/api/products/{id}` | Obtiene un producto por id. | 200, 404 |
| `POST` | `/api/products` | Crea un producto y devuelve la cabecera `Location` con su ruta. | 201, 400, 409 |
| `PUT` | `/api/products/{id}` | Actualiza todos los campos de un producto. | 200, 400, 404, 409 |
| `DELETE` | `/api/products/{id}` | Elimina un producto. | 204, 404 |

Validaciones del cuerpo en `POST` y `PUT`:

| Campo | Tipo | Regla |
|---|---|---|
| `name` | texto | Obligatorio, máximo 100 caracteres y único. |
| `description` | texto | Opcional, máximo 255 caracteres. |
| `price` | número | Obligatorio, mayor que 0, hasta 8 enteros y 2 decimales. |
| `stock` | entero | Obligatorio, 0 o mayor. |

## Ejemplos con cURL

Los ejemplos usan la sintaxis de bash (Linux, macOS o Git Bash). En PowerShell usa `curl.exe` y ajusta las comillas del JSON.

**Crear un producto** (201):

```bash
curl -i -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"Gaming laptop","price":1500.00,"stock":10}'
```

```text
HTTP/1.1 201 Created
Location: /api/products/1
Content-Type: application/json
Content-Length: 81

{"id":1,"name":"Laptop","description":"Gaming laptop","price":1500.00,"stock":10}
```

**Listar todos los productos** (200):

```bash
curl http://localhost:8080/api/products
```

```json
[{"id":1,"name":"Laptop","description":"Gaming laptop","price":1500.00,"stock":10}]
```

**Buscar por nombre** (200):

```bash
curl "http://localhost:8080/api/products?name=lap"
```

**Obtener un producto por id** (200 o 404):

```bash
curl http://localhost:8080/api/products/1
```

**Actualizar un producto** (200):

```bash
curl -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop Pro","description":"Gaming laptop with 32 GB of RAM","price":1700.00,"stock":8}'
```

```json
{"id":1,"name":"Laptop Pro","description":"Gaming laptop with 32 GB of RAM","price":1700.00,"stock":8}
```

**Eliminar un producto** (204, sin cuerpo):

```bash
curl -i -X DELETE http://localhost:8080/api/products/1
```

**Errores frecuentes:**

```bash
# 409: el segundo POST con el mismo nombre falla porque el nombre ya existe
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Mouse","price":25.50,"stock":50}'
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Mouse","price":25.50,"stock":50}'

# 400: datos inválidos
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"","price":-1,"stock":-1}'

# 404: el producto no existe
curl http://localhost:8080/api/products/99
```

## Formato de error

Todos los errores responden con el mismo JSON:

```json
{
  "timestamp": "2026-12-22T00:58:07.740507399Z",
  "status": 404,
  "error": "Not Found",
  "message": "Product with id 99 not found",
  "path": "/api/products/99"
}
```

| Código | Cuándo | Ejemplo de `message` |
|---|---|---|
| 400 | Algún campo no cumple las validaciones (los mensajes se unen con comas, en orden alfabético). | `name is required, price must be greater than 0, stock must be 0 or greater` |
| 400 | El JSON está mal formado o el id no es un número. | `Failed to read HTTP message` o `Type mismatch.` |
| 404 | El producto no existe o la ruta no existe. | `Product with id 99 not found` |
| 409 | Ya existe otro producto con ese nombre. | `Product with name Laptop already exists` |
| 500 | Error inesperado. El detalle queda en el log y no se expone al cliente. | `Unexpected error` |

## Colección de Postman

Importa `postman/idm-service.postman_collection.json` en Postman (**File > Import**). La colección usa dos variables:

- `baseUrl`: `http://localhost:8080` por defecto;
- `productId`: la petición **Create product** la actualiza con el id del producto creado.

Incluye las peticiones para crear, listar, buscar por nombre, obtener por id, actualizar y eliminar. Ejecutadas en orden (por ejemplo, con el Collection Runner) recorren el CRUD completo.

## Base de datos

H2 funciona **en memoria**: el esquema se crea al arrancar con `src/main/resources/schema.sql` (`CREATE TABLE IF NOT EXISTS`) y **los datos se pierden cada vez que se reinicia la aplicación o el contenedor**. La opción `DB_CLOSE_DELAY=-1` de la URL mantiene la base viva mientras la aplicación está en marcha, aunque el pool cierre todas sus conexiones.
