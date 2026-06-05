# Microservices Challenge — Productos e Inventario

## Descripción

Sistema de dos microservicios independientes desarrollados con **Java 21 + Spring Boot 4** que interactúan entre sí para gestionar productos y su inventario, incluyendo un flujo de compra.

---

## Arquitectura

```
┌──────────────────────────────────────────────────────────────┐
│                        Cliente / Postman                     │
└────────────────────┬──────────────────────┬──────────────────┘
                     │                      │
          X-API-KEY header              X-API-KEY header
                     │                      │
         ┌───────────▼────────┐   ┌─────────▼────────────────┐
         │  product-service   │   │   inventory-service      │
         │    (puerto 8081)   │◄──│     (puerto 8082)        │
         │                    │   │                          │
         │  POST /products    │   │  POST /inventory         │
         │  GET  /products    │   │  GET  /inventory/{id}    │
         │  GET  /products/id │   │  PUT  /inventory/{id}    │
         │                    │   │  POST /inventory/purchase│
         └────────────────────┘   └──────────────────────────┘
                  │                           │
         ┌────────▼───────┐         ┌─────────▼──────┐
         │  product_db    │         │  inventory_db  │
         │ (PostgreSQL)   │         │  (PostgreSQL)  │
         └────────────────┘         └────────────────┘
```

### Comunicación entre servicios

`inventory-service` consume `product-service` vía **HTTP con Feign Client**, enviando el header `X-API-KEY` en cada llamada. Ambos servicios validan este header con un `OncePerRequestFilter` antes de procesar cualquier request de negocio.

---

## Decisiones técnicas

### Base de datos: PostgreSQL
Se eligió **PostgreSQL** por:
- Soporte nativo de UUID como tipo de dato.
- Transacciones ACID que garantizan consistencia en el flujo de compra.
- Amplia integración con Spring Data JPA y Spring Boot.
- Es la elección estándar en entornos productivos, a diferencia de SQLite (solo local) o NoSQL (sin garantías relacionales).

### Dónde implementar el endpoint de compra: `inventory-service`
El endpoint `POST /api/inventory/purchase` se implementó en **inventory-service** porque:
1. **Responsabilidad única**: El inventario es el dueño del stock. La lógica de descuento pertenece al mismo servicio que gestiona la cantidad disponible.
2. **Bajo acoplamiento**: `product-service` permanece sin conocimiento del flujo de compra. Solo provee información del producto cuando se le consulta.
3. **Consistencia de datos**: La verificación de disponibilidad, el descuento y el registro de la compra se ejecutan dentro de una **transacción `@Transactional`**, garantizando atomicidad.
4. **Patrón Orquestador**: `inventory-service` orquesta la compra: consulta el producto, verifica y descuenta stock, registra el historial.

### Formato de respuestas: JSON API (https://jsonapi.org/)
Todas las respuestas siguen el estándar JSON API:
```json
{
  "data": {
    "type": "products",
    "id": "uuid",
    "attributes": { "name": "Laptop", "price": 999.99, "description": "..." }
  }
}
```
Los errores usan:
```json
{
  "errors": [{ "status": "404", "title": "Not Found", "detail": "Product not found..." }]
}
```

### Autenticación entre servicios: API Key
Se implementó un `ApiKeyFilter` (Spring `OncePerRequestFilter`) en `product-service` y `inventory-service` que valida el header `X-API-KEY` en todas las peticiones (excluyendo rutas de Swagger y endpoints de documentación). La clave se inyecta vía `@Value("${api.key}")` y se define por variable de entorno `API_KEY`.

---

## Requisitos previos

- Java 21
- Maven 3.9+
- Docker y Docker Compose
- PostgreSQL (si se ejecuta localmente sin Docker)

---

## Instalación y ejecución

### Opción 1: Con Docker Compose (recomendado)

```bash
# Desde la raíz del proyecto
docker-compose up --build
```

Esto levanta:
- PostgreSQL en el puerto `5432` (crea automáticamente `product_db` e `inventory_db`)
- `product-service` en el puerto `8081`
- `inventory-service` en el puerto `8082`

### Opción 2: Ejecución local

1. **Crear las bases de datos en PostgreSQL:**
```sql
CREATE DATABASE product_db;
CREATE DATABASE inventory_db;
```

2. **Configurar variables de entorno** antes de iniciar:
```bash
# product-service
export DB_PASSWORD=tu_password
export API_KEY=tu_api_key

# inventory-service
export DB_PASSWORD=tu_password
export API_KEY=tu_api_key
```

En PowerShell (Windows):
```powershell
$env:DB_PASSWORD = "tu_password"
$env:API_KEY = "tu_api_key"
```

3. **Levantar product-service:**
```bash
cd product-service/product-service
./mvnw spring-boot:run
```

4. **Levantar inventory-service:**
```bash
cd inventory-service
./mvnw spring-boot:run
```

### Perfiles Spring (dev/prod)

Ambos servicios usan perfiles para separar configuración local y productiva:

- `application-dev.properties`: `ddl-auto=update`, `show-sql=true`.
- `application-prod.properties`: `ddl-auto=validate`, `show-sql=false`.

Activación por variable de entorno:

```bash
export SPRING_PROFILES_ACTIVE=dev
```

En PowerShell (Windows):

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
```

### Variables de entorno requeridas

Variables mínimas para ejecución local de ambos servicios:

- `DB_PASSWORD`: contraseña de PostgreSQL.
- `API_KEY`: clave compartida para autenticación entre microservicios.
- `SPRING_PROFILES_ACTIVE`: perfil activo (`dev` o `prod`).

Variables opcionales:

- `DB_URL`, `DB_USERNAME` para sobrescribir valores por defecto.
- `PRODUCT_SERVICE_URL` en `inventory-service` para apuntar a otra URL de `product-service`.

---

## Documentación de endpoints (Swagger)

| Servicio           | URL                                              |
|--------------------|--------------------------------------------------|
| product-service    | http://localhost:8081/swagger-ui/index.html      |
| inventory-service  | http://localhost:8082/swagger-ui/index.html      |

> **Importante:** Todos los endpoints de `product-service` e `inventory-service` requieren el header `X-API-KEY: secret123`.

---

## Endpoints principales

### product-service (puerto 8081)

| Método | Ruta                | Descripción                  | Headers requeridos  |
|--------|---------------------|------------------------------|---------------------|
| POST   | `/api/products`     | Crear un producto            | `X-API-KEY`         |
| GET    | `/api/products`     | Listar todos los productos   | `X-API-KEY`         |
| GET    | `/api/products/{id}`| Obtener producto por ID      | `X-API-KEY`         |

**Body de creación:**
```json
{
  "name": "Laptop Gaming",
  "price": 1500.00,
  "description": "Laptop de alto rendimiento"
}
```

### inventory-service (puerto 8082)

| Método | Ruta                        | Descripción                              | Headers requeridos |
|--------|-----------------------------|------------------------------------------|--------------------|
| POST   | `/api/inventory`            | Registrar inventario de un producto      | `X-API-KEY`        |
| GET    | `/api/inventory/{productId}`| Consultar inventario + info del producto | `X-API-KEY`        |
| GET    | `/api/inventory/{productId}/purchases`| Historial de compras del producto | `X-API-KEY`        |
| PUT    | `/api/inventory/{productId}`| Actualizar cantidad en inventario        | `X-API-KEY`        |
| POST   | `/api/inventory/purchase`   | Realizar una compra                      | `X-API-KEY`        |

**Body de registro de inventario:**
```json
{ "productId": "uuid-del-producto", "quantity": 100 }
```

**Body de compra:**
```json
{ "productId": "uuid-del-producto", "quantity": 3 }
```

**Respuesta de compra exitosa:**
```json
{
  "data": {
    "type": "purchases",
    "id": "uuid-de-la-compra",
    "attributes": {
      "productId": "...",
      "productName": "Laptop Gaming",
      "productPrice": 1500.00,
      "quantity": 3,
      "totalAmount": 4500.00,
      "purchaseDate": "2026-06-03T10:30:00"
    }
  }
}
```

---

## Flujo de compra

```
Cliente → POST /api/inventory/purchase { productId, quantity }
    │
    ├─► inventory-service verifica producto en product-service (Feign + X-API-KEY)
    │       └─ 404 si no existe → responde error JSON API
    │
    ├─► Busca registro en tabla inventory por productId
    │       └─ 404 si no hay inventario registrado
    │
    ├─► Verifica quantity disponible >= quantity solicitada
    │       └─ 422 si inventario insuficiente
    │
    ├─► [Transacción @Transactional]
    │       ├─ Descuenta stock en tabla inventory
    │       └─ Guarda registro en tabla purchases
    │
    └─► Retorna PurchaseResponse con totalAmount calculado
```

---

## Manejo de errores

| Código | Escenario                                    |
|--------|----------------------------------------------|
| 400    | Campos faltantes o inválidos en el request   |
| 401    | API Key ausente o incorrecta                 |
| 404    | Producto o inventario no encontrado          |
| 422    | Inventario insuficiente para la compra       |
| 500    | Error interno del servidor                   |

---

## Testing

### Ejecutar tests de product-service
```bash
cd product-service/product-service
./mvnw test
```

### Ejecutar tests de inventory-service
```bash
cd inventory-service
./mvnw test
```

### Cobertura de tests

**product-service:**
- `ProductServiceImplTest` — Tests unitarios del servicio (crear, obtener por ID, listar, not found)
- `ProductControllerTest` — Tests de integración del controller (JSON API format, validación, API Key)

**inventory-service:**
- `InventoryServiceImplTest` — Tests unitarios del servicio (crear, consultar, actualizar, comprar, errores de stock)
- `InventoryControllerTest` — Tests de integración del controller (todos los endpoints, casos de error)

---

## Git Flow y buenas prácticas de versionamiento

Para esta prueba se utilizó una estrategia basada en Git Flow ligero:

1. `main` como rama estable de integración final.
2. Ramas de trabajo por alcance (`feature/*`) para implementar mejoras por microservicio.
3. Commits atómicos y descriptivos (ejemplo: `refactor(product-service): ...`, `feat(inventory): ...`).
4. Validación previa a merge con ejecución de tests (`./mvnw test`) en cada servicio.
5. Integración final en `main` solo con código compilando y pruebas exitosas.

Esta estrategia permitió mantener trazabilidad de cambios, reducir riesgo de regresiones y demostrar buenas prácticas de colaboración.

---

## Diagrama de interacción entre servicios

```
[Postman/Cliente]
      │
      │ POST /api/inventory/purchase
      │ { productId: X, quantity: 3 }
      ▼
[inventory-service :8082]
      │
      │ GET /api/products/{productId}
      │ Header: X-API-KEY: secret123
      ▼
[product-service :8081]
      │
      │ Valida API Key (ApiKeyFilter)
      │ Retorna { data: { type:"products", id:..., attributes:{...} } }
      ▼
[inventory-service :8082]
      │
      ├── Verifica disponibilidad en inventory_db
      ├── @Transactional: descuenta stock + guarda compra
      └── Retorna { data: { type:"purchases", ... , attributes:{ totalAmount:4500 } } }
```

---

## Uso de herramientas de IA

Durante el desarrollo de este proyecto se utilizó **GitHub Copilot** como asistente principal de desarrollo:

### Tareas asistidas con IA:
1. **Generación del esqueleto inicial de los microservicios** — Se generaron las estructuras de paquetes, entidades, DTOs y controllers con asistencia de IA, reduciendo el tiempo de configuración inicial.
2. **Implementación del estándar JSON API** — La IA ayudó a diseñar las clases genéricas `JsonApiResponse<T>`, `JsonApiResource<T>` y `JsonApiErrorResponse` para cumplir con la especificación jsonapi.org.
3. **Endpoint de compra con lógica transaccional** — Se generó la implementación del método `purchase()` con `@Transactional`, incluyendo los casos de error.
4. **Tests unitarios y de integración** — Todos los tests fueron generados con asistencia de IA y revisados manualmente para verificar que los casos de prueba sean correctos y completos.
5. **Configuración de Docker** — Los `Dockerfile` con build multi-etapa y el `docker-compose.yml` fueron generados y ajustados con IA.
6. **`ApiKeyFilter`** — Se generó el filtro de autenticación por API Key como `OncePerRequestFilter`.

### Verificación de calidad:
- Todo el código generado por IA fue revisado manualmente línea a línea.
- Se verificó que no haya credenciales hardcodeadas (se usan variables de entorno para `DB_PASSWORD` y `API_KEY`).
- Los tests fueron ejecutados para confirmar que pasan correctamente.
- Se revisó que la lógica transaccional del flujo de compra fuera atómica.
- Se verificó el cumplimiento del estándar JSON API en todas las respuestas.

---

## Estructura del proyecto

```
microservices/
├── docker-compose.yml
├── init-db.sql
├── product-service/
│   └── product-service/
│       ├── Dockerfile
│       └── src/main/java/com/challenge/product/
│           ├── config/          # ApiKeyFilter
│           ├── controller/      # ProductController
│           ├── dto/             # Request/Response DTOs
│           ├── entity/          # ProductEntity
│           ├── exception/       # GlobalExceptionHandler
│           ├── jsonapi/         # JSON API wrappers
│           ├── mapper/          # ProductMapper
│           ├── repository/      # ProductRepository
│           └── service/         # IProductService + ProductServiceImpl
└── inventory-service/
    ├── Dockerfile
    └── src/main/java/com/challenge/inventory/
        ├── client/              # ProductClient (Feign) + DTOs
        ├── controller/          # InventoryController
        ├── dto/                 # Request/Response DTOs (incl. PurchaseRequest/Response)
        ├── entity/              # InventoryEntity + PurchaseEntity
        ├── exception/           # GlobalExceptionHandler + exceptions
        ├── jsonapi/             # JSON API wrappers
        ├── repository/          # InventoryRepository + PurchaseRepository
        └── service/             # IInventoryService + InventoryServiceImpl
```
