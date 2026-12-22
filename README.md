# Independent Makers Marketplace

Spring Boot Lab 02 REST API implementing a seller directory (`SellerProfile`) and product catalog (`Product`) backed by Spring Data JPA and a persisted relational database.

## Overview

- **Application Name:** `Independent Makers Marketplace`
- **Base Package:** `edu.sst.independentmakersmarketplace`
- **Entry Point:** `IndependentMakersMarketplaceApplication`
- **Modules:**
  - `SellerProfile` (`/api/profiles`): manages maker shop profiles, unique contact emails, and maker category tags.
  - `Product` (`/api/listings`): manages product listings owned by an existing `SellerProfile`, with category tags and owner-based lookups.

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
- Because `ddl-auto=update` is paired with a file-based H2 URL, created records survive application restarts.
- Tests use an isolated in-memory database configured in `src/test/resources/application.properties` (`jdbc:h2:mem:marketplace_test;DB_CLOSE_DELAY=-1` with `create-drop`), while `SampleWorkflowAndRestartPersistenceTest` verifies restart durability against a temporary file-based H2 database.

## Application Setup and Run Instructions

### Prerequisites

- Java 21
- Maven 3.9+

### Build and Test

```bash
mvn clean test
```

### Run the Application

```bash
mvn spring-boot:run
```

Or build and run the executable JAR:

```bash
mvn package
java -jar target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

The server starts on `http://localhost:8080` by default.

## API Endpoints

### SellerProfileController (`/api/profiles`)

| HTTP | Endpoint | Java Method | Description | Success Status |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | Create a new seller profile | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | List all seller profiles (`[]` if none) | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | Get a seller profile by ID | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace full editable state | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partially update supplied fields | `200 OK` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | Search profiles by exact tag (case-insensitive) | `200 OK` |

### ProductController (`/api/listings`)

| HTTP | Endpoint | Java Method | Description | Success Status |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | Create a product under an existing owner | `201 Created` |
| `GET` | `/api/listings` | `findAll` | List all products (`[]` if none) | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | Get a product by ID | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | Replace full editable state | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | Partially update supplied fields | `200 OK` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | Search products by exact tag (case-insensitive) | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | List products belonging to an existing owner | `200 OK` |

### Error Status Codes

- `400 Bad Request`: invalid DTO fields (`@Valid`), blank/missing `tag` query parameter, blank `shopName`/`name`, invalid `email`, blank tag elements, or explicit `null` for required fields in `PATCH`.
- `404 Not Found`: missing `SellerProfile` ID, missing `Product` ID, missing `ownerId` when creating/updating a `Product`, or unknown `ownerId` on `/api/listings/by-owner/{ownerId}`.
- `409 Conflict`: duplicate contact email (checked case-insensitively via `findByEmailIgnoreCase`).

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

### 3. Retrieve Records and Search by Tag / Owner

```bash
curl -i http://localhost:8080/api/profiles/1
curl -i http://localhost:8080/api/listings/1
curl -i "http://localhost:8080/api/profiles/search?tag=ceramics"
curl -i "http://localhost:8080/api/listings/search?tag=drinkware"
curl -i http://localhost:8080/api/listings/by-owner/1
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

# PATCH with explicit null clears optional shopDescription while preserving other fields
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"shopDescription": null}'
```

## DTO Decisions

- Separate DTOs are defined in `edu.sst.independentmakersmarketplace.dto` for each operation (`CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response`) for both `SellerProfile` and `Product`.
- Controllers never accept or return JPA entities directly; mapping occurs exclusively in `SellerProfileService` and `ProductService`.
- `ProductCreateRequest`, `ProductReplaceRequest`, `ProductPatchRequest`, and `ProductResponse` represent the owner relationship via `ownerId` (`Long`) rather than embedding a `SellerProfile` entity or nested profile DTO, keeping the payload flat and ensuring the service resolves and verifies the `SellerProfile` entity.
- Generated `id` is excluded from all request DTOs and returned only in `SellerProfileResponse` and `ProductResponse`.

## PUT and PATCH Behaviour & Explicit `null` Handling

- **`PUT` (`SellerProfileReplaceRequest`, `ProductReplaceRequest`):** Supplies the complete editable state. Required fields (`shopName`, `email` for `SellerProfile`; `name`, `ownerId` for `Product`) are validated with Jakarta Bean Validation. Optional fields (`shopDescription`, `makerCategories`, `description`, `categoryTags`) replace the existing state completely (if omitted or `null`, descriptions become `null` and tag sets become empty). The generated `id` is always preserved.
- **`PATCH` (`SellerProfilePatchRequest`, `ProductPatchRequest`):** Each setter in the patch DTO records a boolean `*Provided` flag (`shopNameProvided`, `emailProvided`, `shopDescriptionProvided`, `makerCategoriesProvided`, and `nameProvided`, `descriptionProvided`, `categoryTagsProvided`, `ownerIdProvided`).
  - **Omitted JSON fields:** Jackson never invokes the setter, so the `*Provided` flag stays `false` and the existing field value in the database is preserved untouched.
  - **Explicit `null` on optional fields (`shopDescription`, `makerCategories`, `description`, `categoryTags`):** Jackson invokes the setter with `null` (`*Provided = true`). The service clears `shopDescription`/`description` to `null`, or clears `makerCategories`/`categoryTags` to an empty collection `[]`.
  - **Explicit `null` on required fields (`shopName`, `email`, `name`, `ownerId`):** Jackson invokes the setter with `null` (`*Provided = true`). Because these fields are mandatory, the service rejects the request with `400 Bad Request` and leaves the stored record unchanged.

## Postman Collection

A Postman collection covering all endpoints, the sample walkthrough, PUT/PATCH behavior, explicit `null` handling, and error cases is included at:

- `postman/independent-makers-marketplace.postman_collection.json`

## Verification Results

- **Automated Maven Test Suite (`mvn clean test`):** 12/12 tests passed (`0` failures, `0` errors, `0` skipped) across:
  - `SellerProfileApiIntegrationTest` (6 tests)
  - `ProductApiIntegrationTest` (4 tests)
  - `RepositoryPersistenceAndQueryTest` (1 test)
  - `SampleWorkflowAndRestartPersistenceTest` (1 test verifying full application restart persistence)
- **Live Server & Restart Verification:** Verified against the packaged JAR with `curl` using the persisted H2 database `./data/independent-makers-marketplace.mv.db`. Created `Clay Studio` (`201`), created `Glazed tea mug` (`201`), verified duplicate email (`409`) and missing owner (`404`), stopped the server, restarted it, and confirmed `GET /api/profiles`, `GET /api/listings`, mixed-case tag searches (`CeRaMiCs`, `DrInKwArE`), and `GET /api/listings/by-owner/1` all returned the persisted records with `200 OK`.
