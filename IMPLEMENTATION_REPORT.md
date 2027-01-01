# Implementation Report — Independent Makers Marketplace (Lab 03)

## 1. Summary of Lab 03 Extensions

Extended the existing Lab 02 **Independent Makers Marketplace** Spring Boot application (`edu.sst.independentmakersmarketplace`, entry point `IndependentMakersMarketplaceApplication`) strictly within the 5-page Lab 03 specification while preserving both modules (`SellerProfile` and `Product`), entity structures, controller routes, and method names.

## 2. Request Validation Implementation

- **Dependency:** `spring-boot-starter-validation` (Jakarta Bean Validation) in `pom.xml`.
- **Custom Validators (`edu.sst.independentmakersmarketplace.validation`):**
  - `@TrimmedSize` / `TrimmedSizeValidator`: Enforces trimmed character bounds (so whitespace-padded strings such as `" A "` fail `min = 2` even though raw length is `3`).
  - `@ValidSellerProfilePatch` / `SellerProfilePatchValidator` and `@ValidProductPatch` / `ProductPatchValidator`: Use the existing `*Provided` flags on PATCH DTOs to reject explicit `null` or blank values for required details with field-level property nodes while preserving omitted fields and allowing `{}` (no-op) and `[]` (clear tags).
- **Updated Request DTOs (`edu.sst.independentmakersmarketplace.dto`):**
  - `SellerProfileCreateRequest`, `SellerProfileReplaceRequest`: `shopName` (`2`–`100` trimmed), `email` (`@NotBlank @Email @Size(max = 254)`), `shopDescription` (`5`–`1000` trimmed), `makerCategories` (`@NotNull @Size(max = 10)` with each tag `@NotBlank @TrimmedSize(min = 1, max = 40)`).
  - `ProductCreateRequest`, `ProductReplaceRequest`: `name` (`2`–`100` trimmed), `description` (`5`–`1000` trimmed), `categoryTags` (`@NotNull @Size(max = 10)` with each tag `@NotBlank @TrimmedSize(min = 1, max = 40)`), `ownerId` (`@NotNull @Positive`).
  - `SellerProfilePatchRequest`, `ProductPatchRequest`: Validate every supplied value and reject explicit `null` for required fields before changing stored data.
- **Controller Validation:** Added `@Valid` to `POST`, `PUT`, and `PATCH` bodies; `@Positive` to `id` and `ownerId` path variables; `@NotBlank @TrimmedSize(min = 1, max = 40)` to search `tag`; and `@Min(0)` / `@Min(1) @Max(100)` to `page` (default `0`) and `size` (default `10`).

## 3. Database-Backed Pagination

- **Page Response DTOs (`edu.sst.independentmakersmarketplace.dto`):**
  - `SellerProfilePageResponse` and `ProductPageResponse` wrap `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last` (both `first` and `last` set to `true` when `totalElements == 0`).
- **Repository Changes:**
  - `SellerProfileRepository`: `findAll(Pageable)`, `findDistinctByTag(String tag, Pageable)` with explicit `countQuery = "SELECT COUNT(DISTINCT s.id) ..."`, and `findByEmailIgnoreCase(String email)`.
  - `ProductRepository`: `findAll(Pageable)`, `findDistinctByTag(String tag, Pageable)` with explicit `countQuery = "SELECT COUNT(DISTINCT p.id) ..."`, and `findByOwner_Id(Long ownerId, Pageable)`.
- **Service & Controller Changes:**
  - `SellerProfileService.findAll(int, int)` and `searchByTag(String, int, int)` return `SellerProfilePageResponse` sorted by `id` ascending.
  - `ProductService.findAll(int, int)`, `searchByTag(String, int, int)`, and `findByOwnerId(Long, int, int)` return `ProductPageResponse` sorted by `id` ascending (preserving `404` when `ownerId` does not exist).
  - Updated all five collection routes in `SellerProfileController` and `ProductController` to return the page response DTOs.

## 4. Custom Exceptions, `ErrorResponse`, and `GlobalExceptionHandler`

- **Custom Exceptions (`edu.sst.independentmakersmarketplace.exception`):**
  - `SellerProfileNotFoundException` (`404`), `ProductNotFoundException` (`404`), `DuplicateSellerProfileEmailException` (`409`), `InvalidRequestException` (`400`).
- **Database Email Uniqueness:** Added explicit constraint `uk_seller_profiles_email` on `seller_profiles(email)` in `SellerProfile`; `SellerProfileService` catches `DataIntegrityViolationException`, inspects the SQLState/constraint cause, and translates only email unique constraint conflicts into `DuplicateSellerProfileEmailException`.
- **`ErrorResponse` (`edu.sst.independentmakersmarketplace.dto.ErrorResponse`):** Exposes `status`, `message`, `path`, and `errors`.
- **`GlobalExceptionHandler` (`@RestControllerAdvice`):** Implements public handlers `handleSellerProfileNotFound`, `handleProductNotFound`, `handleDuplicateSellerProfileEmail`, `handleInvalidRequest`, `handleBodyValidation`, `handleParameterValidation` (`ConstraintViolationException` and `HandlerMethodValidationException`), `handleMalformedRequest` (`HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `MissingPathVariableException`), specific framework handlers (`405`, `415`, `404`), and `catchAll` (`500` `"Internal server error"` with `errors: {}` and server-side logging).

## 5. Tests Executed & Actual Results

All tests run via `./mvnw clean test` (Java 21, Spring Boot 3.5.16, H2):

| Test Class | Scope | Run | Passed | Failed | Skipped |
|---|---|---:|---:|---:|---:|
| `SellerProfileApiIntegrationTest` | Lab 02 + Lab 03 profile CRUD, `PUT`/`PATCH`, duplicate email, search | 6 | 6 | 0 | 0 |
| `ProductApiIntegrationTest` | Lab 02 + Lab 03 product CRUD, `PUT`/`PATCH`, tag/owner lookups | 4 | 4 | 0 | 0 |
| `RepositoryPersistenceAndQueryTest` | `@DataJpaTest` paged tag/owner queries & distinct SQL counts | 1 | 1 | 0 | 0 |
| `SampleWorkflowAndRestartPersistenceTest` | End-to-end Clay Studio + Glazed tea mug restart persistence | 1 | 1 | 0 | 0 |
| `RequestValidationIntegrationTest` | Trimmed lengths, tags, PATCH rules, route IDs, paging bounds | 4 | 4 | 0 | 0 |
| `PaginationIntegrationTest` | All 5 paginated routes, empty/out-of-range pages, distinct counts | 3 | 3 | 0 | 0 |
| `GlobalExceptionHandlerIntegrationTest` | `400`/`404`/`409`/`405`/`415` responses, DB constraint translation | 3 | 3 | 0 | 0 |
| `GlobalExceptionHandlerUnexpectedErrorTest` | Controlled `InvalidRequestException` (`400`) & safe `500` `catchAll` | 1 | 1 | 0 | 0 |
| **Total** | | **23** | **23** | **0** | **0** |

## 6. Remaining Limitations

- Uses an embedded file-based H2 database (`./data/independent-makers-marketplace.mv.db`); migrating to PostgreSQL/MySQL only requires changing the driver dependency and datasource properties.
- Delete endpoints are omitted because only `create`, `findAll`, `findById`, `replace`, `patch`, `searchByTag`, and `findByOwnerId` are specified by Lab 02/Lab 03.
