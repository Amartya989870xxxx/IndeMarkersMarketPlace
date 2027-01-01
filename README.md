# Independent Makers Marketplace

Spring Boot Lab 02 & Lab 03 REST API implementing a seller directory (`SellerProfile`) and product catalog (`Product`) backed by Spring Data JPA, Jakarta Bean Validation, database-level pagination, centralized error handling, and a persisted H2 relational database.

## Overview

- **Application Name:** `Independent Makers Marketplace`
- **Base Package:** `edu.sst.independentmakersmarketplace`
- **Entry Point:** `IndependentMakersMarketplaceApplication`
- **Technology Stack:** Java 21, Spring Boot 3.5.16 (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`), Hibernate ORM 6, H2 Database, JUnit 5 & MockMvc
- **Modules:**
  - `SellerProfile` (`/api/profiles`): manages maker shop profiles, unique contact emails, descriptions, and maker category tags.
  - `Product` (`/api/listings`): manages product listings owned by an existing `SellerProfile`, with descriptions, category tags, and owner-based lookups.

## Database Setup

The application uses an embedded file-based **H2 relational database** configured in `src/main/resources/application.properties`:

```properties
spring.application.name=Independent Makers Marketplace

spring.datasource.url=jdbc:h2:file:./data/independent-makers-marketplace
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

- No external database server installation is required.
- On startup, Hibernate automatically creates or updates the relational tables (`seller_profiles`, `seller_profile_maker_categories`, `products`, `product_category_tags`) in `./data/independent-makers-marketplace.mv.db`.
- Email uniqueness is enforced at the database level via constraint `uk_seller_profiles_email` on `seller_profiles(email)` and checked case-insensitively (`findByEmailIgnoreCase`).
- Because `ddl-auto=update` is paired with a file-based H2 URL, created records survive application restarts.
- Tests use an isolated in-memory database configured in `src/test/resources/application.properties` (`jdbc:h2:mem:marketplace_test;DB_CLOSE_DELAY=-1` with `create-drop`), while `SampleWorkflowAndRestartPersistenceTest` verifies restart durability against a temporary file-based H2 database.

## Application Setup and Run Instructions

### Prerequisites

- Java 21
- Maven Wrapper (`./mvnw`, included) or Maven 3.9+

### Build and Test

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21) # on macOS if multiple JDKs exist
./mvnw clean test
```

### Run the Application

```bash
./mvnw spring-boot:run
```

Or build and run the executable JAR:

```bash
./mvnw clean package
java -jar target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

The server starts on `http://localhost:8080` by default.

## API Endpoints

### SellerProfileController (`/api/profiles`)

| HTTP | Endpoint | Java Method | Description | Success Status |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | Create a new seller profile | `201 Created` |
| `GET` | `/api/profiles?page=0&size=10` | `findAll` | Paginated list of seller profiles (ID ascending) | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | Get a seller profile by positive ID | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace full editable state | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partially update supplied fields | `200 OK` |
| `GET` | `/api/profiles/search?tag=...&page=0&size=10` | `searchByTag` | Paginated exact tag search (case-insensitive, distinct) | `200 OK` |

### ProductController (`/api/listings`)

| HTTP | Endpoint | Java Method | Description | Success Status |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | Create a product under an existing owner | `201 Created` |
| `GET` | `/api/listings?page=0&size=10` | `findAll` | Paginated list of products (ID ascending) | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | Get a product by positive ID | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | Replace full editable state | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | Partially update supplied fields | `200 OK` |
| `GET` | `/api/listings/search?tag=...&page=0&size=10` | `searchByTag` | Paginated exact tag search (case-insensitive, distinct) | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `findByOwnerId` | Paginated products belonging to an existing owner | `200 OK` |

## Request Validation Rules

All `POST`, `PUT`, and `PATCH` bodies use `@Valid`, and path/query parameters are validated before reaching services:

- **Shop name / Product name:** Required, nonblank, `2`–`100` characters **after trimming** (`@TrimmedSize(min = 2, max = 100)`).
- **Contact email:** Required, valid email format (`@Email`), at most `254` characters.
- **Shop description / Product description:** Required, nonblank, `5`–`1000` characters **after trimming** (`@TrimmedSize(min = 5, max = 1000)`).
- **Maker categories / Category tags:** Required array (`@NotNull`), `0`–`10` tags (`@Size(max = 10)`), each tag nonblank and `1`–`40` characters **after trimming**.
- **Owner ID (`Product`):** Required and positive (`@Positive`) on create and replace.
- **`PATCH` rules:** Omitted fields are preserved unchanged (`{}` is a valid no-op); explicit `null` for any required detail (`shopName`, `email`, `shopDescription`, `makerCategories`, `name`, `description`, `categoryTags`, `ownerId`) is rejected with `400 Bad Request`; `[]` clears category tags; any supplied value is validated before updating stored data.
- **Route & query parameters:** `id` and `ownerId` must be `@Positive`; search `tag` is required, nonblank, and `1`–`40` characters after trimming.

## Pagination Query Parameters & Response Format

All five collection routes (`GET /api/profiles`, `GET /api/profiles/search`, `GET /api/listings`, `GET /api/listings/search`, `GET /api/listings/by-owner/{ownerId}`) execute pagination in the database using Spring Data `Pageable` sorted by `id` ascending:

- `page`: zero-based page index (`default = 0`, minimum `0`).
- `size`: page size (`default = 10`, range `1`–`100`).

Returned page DTOs (`SellerProfilePageResponse` / `ProductPageResponse`):

```json
{
  "content": [
    {
      "id": 1,
      "shopName": "Clay Studio",
      "email": "clay@example.test",
      "shopDescription": "Makes ceramic kitchenware",
      "makerCategories": ["ceramics"]
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

- When no records match: HTTP `200`, `content: []`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`.
- When `page` exceeds available pages while records exist: HTTP `200`, `content: []`, accurate `totalElements` and `totalPages`, `first` and `last` matching page metadata.

## Centralized Error Handling & Custom Exceptions

All errors are formatted consistently via `GlobalExceptionHandler` (`@RestControllerAdvice`) into `ErrorResponse`:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "shopName": "Shop name is required"
  }
}
```

Custom exceptions in `edu.sst.independentmakersmarketplace.exception`:
- `SellerProfileNotFoundException` → `404 Not Found` (`errors: {}`)
- `ProductNotFoundException` → `404 Not Found` (`errors: {}`)
- `DuplicateSellerProfileEmailException` → `409 Conflict` (`errors: {}`, also translated from DB unique email constraint violations)
- `InvalidRequestException` → `400 Bad Request` (`errors: {}`)

Framework errors handled consistently:
- `MethodArgumentNotValidException` / `ConstraintViolationException` / `HandlerMethodValidationException` → `400 Bad Request` with field/parameter entries in `errors`
- Malformed JSON, wrong parameter type, missing mandatory query parameter → `400 Bad Request`
- Unsupported HTTP method → `405 Method Not Allowed`
- Unsupported media type → `415 Unsupported Media Type`
- Unhandled server errors (`catchAll`) → `500 Internal Server Error` with `"Internal server error"` and `errors: {}` (no stack traces or internal details leaked)

## Example API Requests (Sample Walkthrough)

### 1. Create SellerProfile (`Clay Studio`)

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "shopDescription": "Makes ceramic kitchenware",
    "makerCategories": ["ceramics"]
  }'
```

### 2. Create Product (`Glazed tea mug`)

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "categoryTags": ["drinkware"],
    "ownerId": 1
  }'
```

### 3. Retrieve Records & Paginated Lookups

```bash
curl -i "http://localhost:8080/api/profiles?page=0&size=10"
curl -i "http://localhost:8080/api/profiles/search?tag=ceramics&page=0&size=10"
curl -i "http://localhost:8080/api/listings?page=0&size=10"
curl -i "http://localhost:8080/api/listings/search?tag=drinkware&page=0&size=10"
curl -i "http://localhost:8080/api/listings/by-owner/1?page=0&size=10"
```

### 4. Replace (`PUT`) vs Partial Update (`PATCH`)

```bash
# PUT replaces all editable fields while preserving ID 1
curl -i -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio Collective",
    "email": "clay@example.test",
    "shopDescription": "Hand-thrown stoneware",
    "makerCategories": ["ceramics", "stoneware"]
  }'

# PATCH updates only shopName; email, shopDescription, and makerCategories remain unchanged
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"shopName": "Clay Studio North"}'

# PATCH with empty array clears makerCategories while preserving other fields
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"makerCategories": []}'

# PATCH with explicit null on a required field returns 400 Bad Request
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"shopDescription": null}'
```

## Postman Collection

An updated Postman collection covering all CRUD operations, all five paginated routes, tag/owner lookups, `PUT`/`PATCH` rules, validation failures, invalid pagination, missing resources, duplicate email conflicts, malformed JSON, `405`, and `415` is included at:

- `postman/independent-makers-marketplace.postman_collection.json`
