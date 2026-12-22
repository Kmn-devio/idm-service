# idm-service

Microservicio reactivo para gestionar productos (CRUD), hecho con Spring WebFlux y Spring Data R2DBC sobre una base de datos H2 en memoria.

## Tecnologías

- Java 17
- Spring Boot 3.5 (WebFlux, Data R2DBC y Validation)
- H2 con driver R2DBC
- JUnit 5, Mockito y Reactor Test
- JaCoCo
- Docker y Docker Compose

## Ejecutar con Docker

```bash
docker compose up --build
```

La API queda disponible en `http://localhost:8080/api/products`. Para detenerla:

```bash
docker compose down
```

## Ejecutar en local

Requiere JDK 17 o superior. No hace falta instalar Maven: el proyecto incluye Maven Wrapper.

```bash
./mvnw spring-boot:run
```

En Windows: `.\mvnw.cmd spring-boot:run`.

## Pruebas y cobertura

```bash
./mvnw verify
```

Ejecuta las pruebas del servicio, del controlador y de integración, y genera el reporte de cobertura en `target/site/jacoco/index.html`. El build falla si la cobertura de la capa de servicios baja del 70 %.

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/products` | Lista los productos. Acepta `?name=` para filtrar por nombre. |
| GET | `/api/products/{id}` | Obtiene un producto. |
| POST | `/api/products` | Crea un producto. |
| PUT | `/api/products/{id}` | Actualiza un producto. |
| DELETE | `/api/products/{id}` | Elimina un producto. |

POST responde 201 con la cabecera `Location`, y DELETE responde 204.

Cuerpo para POST y PUT (`name`, `price` y `stock` son obligatorios):

```json
{
  "name": "Laptop",
  "description": "Gaming laptop",
  "price": 1500.00,
  "stock": 10
}
```

## Ejemplos con cURL

Con sintaxis de bash (Linux, macOS o Git Bash):

```bash
# Crear
curl -i -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"Gaming laptop","price":1500.00,"stock":10}'

# Listar
curl http://localhost:8080/api/products

# Buscar por nombre
curl "http://localhost:8080/api/products?name=lap"

# Obtener por id
curl http://localhost:8080/api/products/1

# Actualizar
curl -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop Pro","description":"Gaming laptop","price":1700.00,"stock":8}'

# Eliminar
curl -i -X DELETE http://localhost:8080/api/products/1
```

## Errores

Todos los errores responden con el mismo formato:

```json
{
  "timestamp": "2026-12-22T00:58:07.740507399Z",
  "status": 404,
  "error": "Not Found",
  "message": "Product with id 99 not found",
  "path": "/api/products/99"
}
```

Códigos de error: 400 (datos inválidos), 404 (no existe), 409 (nombre repetido) y 500 (error inesperado).

## Postman

La colección está en `postman/idm-service.postman_collection.json`. Ejecuta primero "Create product": guarda el id creado para las demás peticiones.

## Notas

- La base de datos es H2 en memoria: la tabla se crea al arrancar con `schema.sql` y los datos se pierden al reiniciar.
