# Implementation Report — Independent Makers Marketplace (Lab 02)

## 1. Summary of What Was Implemented

Implemented the **Independent Makers Marketplace** Spring Boot application strictly within the scope of the Lab 02 specification (`lab-02-independent-makers-marketplace.pdf`):

- **Base Package:** `edu.sst.independentmakersmarketplace`
- **Main Application Class:** `IndependentMakersMarketplaceApplication`
- **Application Name:** `Independent Makers Marketplace` (`spring.application.name`)
- **Modules:** `SellerProfile` and `Product`
- **Packages:** `entity`, `repository`, `dto`, `service`, `controller`
- **Excluded Out-of-Scope Features:** Authentication/JWT, Spring Security, user accounts/login, carts, checkout, payments, orders, prices, inventory, image uploads, pagination, global exception handler (`@ControllerAdvice`), and extra endpoints.

## 2. Entities and JPA Relationships

### `SellerProfile` (`edu.sst.independentmakersmarketplace.entity.SellerProfile`)
Mapped to table `seller_profiles`:
- `id` (`Long`): `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- `shopName` (`String`): `@Column(nullable = false)`
- `email` (`String`): `@Column(nullable = false, unique = true)`
- `shopDescription` (`String`): `@Column(length = 2000)` (nullable)
- `makerCategories` (`Set<String>`): `@ElementCollection` stored in `seller_profile_maker_categories` (`seller_profile_id` FK, `category` column), initialized as `LinkedHashSet`

### `Product` (`edu.sst.independentmakersmarketplace.entity.Product`)
Mapped to table `products`:
- `id` (`Long`): `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- `name` (`String`): `@Column(nullable = false)`
- `description` (`String`): `@Column(length = 2000)` (nullable)
- `categoryTags` (`Set<String>`): `@ElementCollection` stored in `product_category_tags` (`product_id` FK, `tag` column), initialized as `LinkedHashSet`
- `owner` (`SellerProfile`): `@ManyToOne(fetch = FetchType.LAZY, optional = false)` with `@JoinColumn(name = "owner_id", nullable = false)`

Each `Product` references an existing `SellerProfile` via `owner_id`, and one `SellerProfile` can own multiple `Product` records.

## 3. Controllers and Endpoints

### `SellerProfileController` (`/api/profiles`)
- `POST /api/profiles` → `create` (`201 Created`)
- `GET /api/profiles` → `findAll` (`200 OK`)
- `GET /api/profiles/{id}` → `findById` (`200 OK`)
- `PUT /api/profiles/{id}` → `replace` (`200 OK`)
- `PATCH /api/profiles/{id}` → `patch` (`200 OK`)
- `GET /api/profiles/search` → `searchByTag` (`200 OK`)

### `ProductController` (`/api/listings`)
- `POST /api/listings` → `create` (`201 Created`)
- `GET /api/listings` → `findAll` (`200 OK`)
- `GET /api/listings/{id}` → `findById` (`200 OK`)
- `PUT /api/listings/{id}` → `replace` (`200 OK`)
- `PATCH /api/listings/{id}` → `patch` (`200 OK`)
- `GET /api/listings/search` → `searchByTag` (`200 OK`)
- `GET /api/listings/by-owner/{ownerId}` → `findByOwnerId` (`200 OK`)

## 4. Services and Required Methods

### `SellerProfileService`
- `create(SellerProfileCreateRequest)` → `SellerProfileResponse`
- `findAll()` → `List<SellerProfileResponse>`
- `findById(Long)` → `SellerProfileResponse`
- `replace(Long, SellerProfileReplaceRequest)` → `SellerProfileResponse`
- `patch(Long, SellerProfilePatchRequest)` → `SellerProfileResponse`
- `searchByTag(String)` → `List<SellerProfileResponse>`

### `ProductService`
- `create(ProductCreateRequest)` → `ProductResponse`
- `findAll()` → `List<ProductResponse>`
- `findById(Long)` → `ProductResponse`
- `replace(Long, ProductReplaceRequest)` → `ProductResponse`
- `patch(Long, ProductPatchRequest)` → `ProductResponse`
- `searchByTag(String)` → `List<ProductResponse>`
- `findByOwnerId(Long)` → `List<ProductResponse>`

Package-private `ServiceInputUtils` centralizes text trimming, tag normalization/case-insensitive deduplication, and blank tag query validation inside the `service` package.

## 5. DTOs

All 8 DTOs live in `edu.sst.independentmakersmarketplace.dto`:
- `SellerProfileCreateRequest`, `SellerProfileReplaceRequest`, `SellerProfilePatchRequest`, `SellerProfileResponse`
- `ProductCreateRequest`, `ProductReplaceRequest`, `ProductPatchRequest`, `ProductResponse`

Controllers accept only request DTOs and return only response DTOs. JPA entities remain strictly inside the persistence and service layers.

## 6. Repository Methods and Tag Search Implementation

### `SellerProfileRepository` (`extends JpaRepository<SellerProfile, Long>`)
- `Optional<SellerProfile> findByEmailIgnoreCase(String email)`
- `@Query("SELECT DISTINCT s FROM SellerProfile s JOIN s.makerCategories c WHERE LOWER(c) = LOWER(:tag)") List<SellerProfile> findDistinctByTag(@Param("tag") String tag)`

### `ProductRepository` (`extends JpaRepository<Product, Long>`)
- `@Query("SELECT DISTINCT p FROM Product p JOIN p.categoryTags t WHERE LOWER(t) = LOWER(:tag)") List<Product> findDistinctByTag(@Param("tag") String tag)`
- `List<Product> findByOwner_Id(Long ownerId)`

Tag queries use bound JPQL parameters (`:tag`), match complete tags (`=`, not `LIKE`), ignore case (`LOWER(...)`), and use `SELECT DISTINCT` so each entity is returned at most once. Owner lookups (`ProductService.findByOwnerId`) check `sellerProfileRepository.existsById(ownerId)` first and throw `404 Not Found` if the owner does not exist.

## 7. Database Persistence

- Runtime configuration (`src/main/resources/application.properties`) connects to a file-based H2 relational database (`jdbc:h2:file:./data/independent-makers-marketplace`) with `spring.jpa.hibernate.ddl-auto=update`.
- `spring.jpa.open-in-view=false` is enabled; all service methods are `@Transactional` so lazy `@ElementCollection` and `@ManyToOne` associations are mapped cleanly inside the transaction boundary.

## 8. `PUT` and `PATCH` Behaviour

- **`PUT`:** Replaces the entire editable state (`shopName`, `email`, `shopDescription`, `makerCategories` for `SellerProfile`; `name`, `description`, `categoryTags`, `owner` for `Product`) while preserving the generated `id`.
- **`PATCH`:** Uses `*Provided` boolean flags set inside each DTO setter so Jackson deserialization distinguishes omitted fields (`*Provided == false`, existing value preserved) from explicitly supplied `null` (`*Provided == true` with `null` value):
  - Optional fields (`shopDescription`, `makerCategories`, `description`, `categoryTags`): explicit `null` clears descriptions to `null` or clears tag sets to empty `[]`.
  - Required fields (`shopName`, `email`, `name`, `ownerId`): explicit `null` is rejected with `400 Bad Request`.

## 9. HTTP Status Code Handling

No `@ControllerAdvice` / global exception handler is used. Status codes are produced by Jakarta Bean Validation (`@Valid` → `400`), Spring MVC parameter/type resolution (`400`), and `ResponseStatusException` in the service layer:
- `201 Created`: resource creation (`POST`)
- `200 OK`: reads, searches (including empty `[]`), and updates (`GET`, `PUT`, `PATCH`)
- `400 Bad Request`: invalid input, blank tag query, missing `tag` parameter, or explicit `null` on required fields in `PATCH`
- `404 Not Found`: missing `SellerProfile`, missing `Product`, or missing `ownerId`
- `409 Conflict`: duplicate contact email (case-insensitive)

## 10. Testing Performed & Actual Results

All tests were executed via Maven (`mvn clean test`) against Spring Boot 3.5.16 and Java 21:

| Test Class | Scope | Tests Run | Passed | Failed | Skipped |
|---|---|---:|---:|---:|---:|
| `SellerProfileApiIntegrationTest` | Create, findAll, findById, duplicate email (`409`), PUT replace, PATCH partial + explicit null, tag search (mixed-case, partial non-match, empty, blank/missing `tag`), `400`/`404` errors | 6 | 6 | 0 | 0 |
| `ProductApiIntegrationTest` | Create with valid/missing owner (`201`/`404`), findAll, findById, PUT replace, PATCH partial + explicit null + owner change, tag search, owner lookup (with results, empty `[]`, unknown `404`), `400` errors | 4 | 4 | 0 | 0 |
| `RepositoryPersistenceAndQueryTest` | `@DataJpaTest` verification of `findByEmailIgnoreCase`, `findDistinctByTag`, `findByOwner_Id`, and relational FK persistence | 1 | 1 | 0 | 0 |
| `SampleWorkflowAndRestartPersistenceTest` | End-to-end Clay Studio + Glazed tea mug sample workflow across two separate `SpringApplication` runs sharing a persisted file-based H2 DB | 1 | 1 | 0 | 0 |
| **Total** | | **12** | **12** | **0** | **0** |

Additionally, the packaged JAR (`target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar`) was launched locally, exercised via `curl` with the Clay Studio sample data, stopped, and restarted against `./data/independent-makers-marketplace.mv.db` to confirm records survived an actual process restart.

## 11. Remaining Limitations

- Uses an embedded file-based H2 relational database (`./data/independent-makers-marketplace.mv.db`) rather than a multi-node external RDBMS such as PostgreSQL; switching to PostgreSQL/MySQL only requires changing the JDBC driver dependency and `spring.datasource.*` properties.
- Delete endpoints are not implemented because only `create`, `findAll`, `findById`, `replace`, `patch`, `searchByTag`, and `findByOwnerId` were specified in the Lab 02 assignment.
