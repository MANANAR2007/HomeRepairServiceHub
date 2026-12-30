# Home Repair Service Hub (Lab 03)

## 1. Project Overview

**Home Repair Service Hub** is a RESTful backend service built with Java 21, Spring Boot 4.2.1, Spring Data JPA, Jakarta Bean Validation, and PostgreSQL for **Lab 03** at Scaler School of Technology (extending the Lab 02 repository in place).

It implements two core modules under `edu.sst.homerepairservicehub`:
- **CustomerProfile** (`/api/profiles`): stores customer profiles with a generated ID, name, case-insensitively unique contact email, general service-area description, and area tags.
- **RepairRequest** (`/api/listings`): stores repair request listings with a generated ID, title, problem description, repair category tags, and a `@ManyToOne` reference to an existing `CustomerProfile` owner.

Lab 03 adds:
- Strict Jakarta Bean Validation (including trimmed-length validation via `@TrimmedSize`) on all 6 request DTOs, path variables, and query parameters.
- Explicit-`null` rejection and property-presence tracking on `PATCH` DTOs (Jackson 3 `@JsonCreator` + `@JsonSetter(nulls = Nulls.SET)`), while allowing `{}` as a valid no-op and `[]` to clear tags.
- Database-level pagination (`Pageable` + `Sort.by(Sort.Direction.ASC, "id")`) on all 5 collection endpoints with accurate distinct tag counts.
- Standard pagination DTOs (`CustomerProfilePageResponse`, `RepairRequestPageResponse`).
- Custom runtime exceptions, a unified `ErrorResponse` contract, and a centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) with safe `500` handling and preserved framework HTTP statuses (e.g., `405` and `415`).
- Database-level case-insensitive email uniqueness (`LOWER(email)` unique index via `schema.sql`) and `DataIntegrityViolationException` translation to HTTP `409`.

---

## 2. Technology Stack

- **Language:** Java 21
- **Framework:** Spring Boot 4.2.1 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **JSON:** Jackson 3 (`tools.jackson.databind.*`) with `com.fasterxml.jackson.annotation.*` annotations
- **Build Tool:** Maven (via Maven Wrapper `./mvnw`)
- **ORM / Persistence:** Hibernate 7.4 / Spring Data JPA
- **Database:** PostgreSQL 17 (`org.postgresql:postgresql`)
- **Validation:** Jakarta Bean Validation / Hibernate Validator 9
- **Testing:** JUnit 5, Spring Boot Test (`MockMvc`, `@WebMvcTest`, `@MockitoBean`)

---

## 3. PostgreSQL Setup & Environment Variables

Credentials are never hardcoded in `application.properties`. The application reads:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/home_repair_hub`)
- `TEST_DB_URL` (test default: `jdbc:postgresql://localhost:5432/home_repair_hub_test`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (default: empty)

Copy `.env.example` to `.env` (gitignored) and configure your local credentials:

```bash
cp .env.example .env
```

### Option A: Local PostgreSQL (e.g., Homebrew on macOS)

```bash
pg_isready
psql -d postgres -c "CREATE DATABASE home_repair_hub;"
psql -d postgres -c "CREATE DATABASE home_repair_hub_test;"

export DB_URL=jdbc:postgresql://localhost:5432/home_repair_hub
export DB_USERNAME=$(whoami)
export DB_PASSWORD=
```

### Option B: Docker Compose

```bash
export DB_PASSWORD=your_local_password
docker compose up -d
```

On startup, Hibernate updates/creates the tables (`customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`) and `src/main/resources/schema.sql` runs (deferred after Hibernate DDL via `spring.jpa.defer-datasource-initialization=true`) to ensure the case-insensitive unique index exists:

```sql
CREATE UNIQUE INDEX IF NOT EXISTS uk_customer_profiles_email_lower
    ON customer_profiles (LOWER(email));
```

> **Note for existing Lab 02 databases:** Hibernate 7.4 (`ddl-auto=update`) preserves existing rows and updates the column lengths to the Lab 03 constraints (`name`/`title`: `100`, `email`: `254`, `description`: `1000`, `tag`: `40`) automatically when existing values fit within those bounds.

---

## 4. Startup & Test Instructions

Start the application:

```bash
DB_USERNAME=$(whoami) DB_PASSWORD= ./mvnw spring-boot:run
```

The server listens on `http://localhost:8080`.

Run the automated test suite (against `home_repair_hub_test`):

```bash
DB_USERNAME=$(whoami) DB_PASSWORD= ./mvnw test
```

Run a clean build including all tests:

```bash
DB_USERNAME=$(whoami) DB_PASSWORD= ./mvnw clean package
```

---

## 5. All API Endpoints (13 Routes)

### CustomerProfileController (`/api/profiles`)

| HTTP | Endpoint | Java Method | Query / Path Validation | Response DTO |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `@Valid` `CustomerProfileCreateRequest` | `CustomerProfileResponse` (`201`) |
| `GET` | `/api/profiles` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, range `1`–`100`) | `CustomerProfilePageResponse` (`200`) |
| `GET` | `/api/profiles/{id}` | `findById` | `{id}` positive integer | `CustomerProfileResponse` (`200`) |
| `PUT` | `/api/profiles/{id}` | `replace` | `{id}` positive + `@Valid` `CustomerProfileReplaceRequest` | `CustomerProfileResponse` (`200`) |
| `PATCH` | `/api/profiles/{id}` | `patch` | `{id}` positive + `@Valid` `CustomerProfilePatchRequest` | `CustomerProfileResponse` (`200`) |
| `GET` | `/api/profiles/search` | `searchByTag` | `tag` (required, trimmed, 1–40 chars), `page`, `size` | `CustomerProfilePageResponse` (`200`) |

### RepairRequestController (`/api/listings`)

| HTTP | Endpoint | Java Method | Query / Path Validation | Response DTO |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `@Valid` `RepairRequestCreateRequest` | `RepairRequestResponse` (`201`) |
| `GET` | `/api/listings` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, range `1`–`100`) | `RepairRequestPageResponse` (`200`) |
| `GET` | `/api/listings/{id}` | `findById` | `{id}` positive integer | `RepairRequestResponse` (`200`) |
| `PUT` | `/api/listings/{id}` | `replace` | `{id}` positive + `@Valid` `RepairRequestReplaceRequest` | `RepairRequestResponse` (`200`) |
| `PATCH` | `/api/listings/{id}` | `patch` | `{id}` positive + `@Valid` `RepairRequestPatchRequest` | `RepairRequestResponse` (`200`) |
| `GET` | `/api/listings/search` | `searchByTag` | `tag` (required, trimmed, 1–40 chars), `page`, `size` | `RepairRequestPageResponse` (`200`) |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `{ownerId}` positive integer (404 if missing), `page`, `size` | `RepairRequestPageResponse` (`200`) |

All 5 collection endpoints paginate directly in PostgreSQL using `Pageable` and sort consistently by `id ASC`. Out-of-range pages return `200 OK` with empty `content` and accurate totals. For zero matches, `totalElements` is `0`, `totalPages` is `0`, `first` is `true`, and `last` is `true`.

---

## 6. Validation Rules & PATCH Semantics

### Field Rules

| Field | Rule |
|---|---|
| `name` / `title` | Required (create/replace), nonblank, 2–100 characters **after trimming** |
| `email` | Required (create/replace), trimmed, nonblank, valid email format, at most 254 characters |
| `description` | Required (create/replace), nonblank, 5–1000 characters **after trimming** |
| `tags` | Required array (`@NotNull`), 0–10 elements (`[]` allowed to represent/clear empty tags) |
| Each tag | Nonblank, 1–40 characters **after trimming** |
| `ownerId` | Required (listing create/replace), positive integer (`@Positive`), must exist in DB (`404` otherwise) |
| Path `{id}` / `{ownerId}` | Positive integer (`400` if `0`, negative, or non-numeric) |
| Search `tag` | Required, nonblank, 1–40 characters **after trimming** |
| `page` / `size` | `page`: default `0`, min `0`; `size`: default `10`, min `1`, max `100` |

### PATCH Semantics

- **Omitted field:** existing stored value is preserved.
- **Explicit `null` for a required field (e.g., `{"tags": null}` or `{"name": null}`):** rejected with HTTP `400` and field-level `errors`.
- **Empty JSON object `{}`:** valid no-op (`200 OK`, resource unchanged).
- **Empty array `{"tags": []}`:** valid; clears all existing tags.
- **Invalid supplied value:** rejected with HTTP `400`; all supplied fields and business checks are validated **before** mutating the entity.
- **Implementation detail:** `CustomerProfilePatchRequest` and `RepairRequestPatchRequest` mark the no-arg constructor with `@JsonCreator` and setters with `@JsonSetter(nulls = Nulls.SET)` to track property presence reliably under Jackson 3.

---

## 7. Example JSON Requests & Responses

### Paginated Profiles (`GET /api/profiles?page=0&size=2`)

```json
{
  "content": [
    {
      "id": 1,
      "name": "Aarav Sharma",
      "email": "aarav.sharma@example.com",
      "description": "Indiranagar and Domlur apartment areas",
      "tags": ["Indiranagar", "Domlur"]
    },
    {
      "id": 2,
      "name": "Priya Nair",
      "email": "priya@example.com",
      "description": "Whitefield villas and apartments",
      "tags": ["Whitefield", "Plumbing"]
    }
  ],
  "page": 0,
  "size": 2,
  "totalElements": 3,
  "totalPages": 2,
  "first": true,
  "last": false
}
```

### Empty Search Result (`GET /api/listings/search?tag=roofing`)

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

### Patch Request — Clear Tags (`PATCH /api/profiles/1`)

Request:
```json
{
  "tags": []
}
```

Response (`200 OK`):
```json
{
  "id": 1,
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "Indiranagar and Domlur apartment areas",
  "tags": []
}
```

### Validation Error (`400 Bad Request`)

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles/1",
  "errors": {
    "name": "Name must be between 2 and 100 characters after trimming",
    "tags": "Tags must not be null"
  }
}
```

### Missing Resource Error (`404 Not Found`)

```json
{
  "status": 404,
  "message": "Customer profile not found with id: 999999",
  "path": "/api/profiles/999999",
  "errors": {}
}
```

### Safe Internal Server Error (`500 Internal Server Error`)

```json
{
  "status": 500,
  "message": "Internal server error",
  "path": "/api/profiles/42",
  "errors": {}
}
```

---

## 8. Custom Exceptions & Global Error Handling

All custom exceptions live in `edu.sst.homerepairservicehub.exception` and extend `RuntimeException`:
- `CustomerProfileNotFoundException` (`404`)
- `RepairRequestNotFoundException` (`404`)
- `DuplicateCustomerProfileEmailException` (`409`)
- `InvalidRequestException` (`400`)

`GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ResponseEntity<ErrorResponse>` with exact fields `status`, `message`, `path`, and `errors` (`{}` for non-field errors):

| Handler Method | Handles | HTTP |
|---|---|---|
| `handleCustomerProfileNotFound` | `CustomerProfileNotFoundException` | `404` |
| `handleRepairRequestNotFound` | `RepairRequestNotFoundException` | `404` |
| `handleDuplicateCustomerProfileEmail` | `DuplicateCustomerProfileEmailException` | `409` |
| `handleInvalidRequest` | `InvalidRequestException` | `400` |
| `handleBodyValidation` | `MethodArgumentNotValidException` | `400` |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` (unwraps `ParameterErrors` for field details) | `400` |
| `handleMalformedRequest` | `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `MissingPathVariableException` | `400` |
| `handleMethodNotAllowed` | `HttpRequestMethodNotSupportedException` | `405` |
| `handleUnsupportedMediaType` | `HttpMediaTypeNotSupportedException` | `415` |
| `handleNotAcceptable` | `HttpMediaTypeNotAcceptableException` | `406` |
| `handleNoResourceFound` | `NoResourceFoundException` | `404` |
| `catchAll` | `Exception` (logs cause server-side, returns `"Internal server error"` with `{}`) | `500` |

`server.error.include-message`, `server.error.include-binding-errors`, and `server.error.include-stacktrace` are set to `never` in both main and test properties.

---

## 9. Postman Collection & Tests

An updated importable Postman collection is at [`postman/HomeRepairServiceHub.postman_collection.json`](postman/HomeRepairServiceHub.postman_collection.json). It covers all 13 routes, pagination examples, valid/invalid `POST`, `PUT`, and `PATCH` (including explicit `null`, `{}`, and `[]`), missing resources, invalid IDs/paging/tags, case-insensitive duplicate email, malformed JSON, `405`/`415`, and `ErrorResponse` schema checks.

Automated test suites:
- `HomeRepairServiceHubApplicationTests` (1 test): Spring context loads cleanly.
- `HomeRepairServiceHubIntegrationTest` (3 tests): full Lab 02/03 CRUD, email conflict checks across `POST`/`PUT`/`PATCH`, owner relationship, tag search, paginated responses, and error contracts.
- `Lab03ValidationPaginationAndErrorTest` (5 tests): trimmed boundaries, 0–10 tags & 1–40 chars, `[]` create/replace/PATCH clearing, explicit-`null` rejection, `{}` no-op, partial-update rollback integrity, all 5 paginated routes, empty & out-of-range pages, ascending ID order, distinct tag counts, parameter validation, malformed JSON, `405`/`415`, and DB-level case-insensitive unique email constraint.
- `GlobalExceptionHandlerCatchAllTest` (2 tests): `@WebMvcTest` with `@MockitoBean` simulating unexpected runtime/SQL exceptions to verify the safe `500` response.
