# Home Repair Service Hub (Lab 02)

## 1. Project Overview

**Home Repair Service Hub** is a RESTful backend service built with Java 21, Spring Boot, Spring Data JPA, and PostgreSQL for **Lab 02** at Scaler School of Technology.

It implements two core modules:
- **CustomerProfile** (`/api/profiles`): stores customer profiles with a generated ID, name, unique contact email, general service-area description, and area tags.
- **RepairRequest** (`/api/listings`): stores repair request listings with a generated ID, title, problem description, repair category tags, and a `@ManyToOne` reference to an existing `CustomerProfile` owner.

Each module follows a clean layered architecture (`controller` → `service` → `repository` → `entity`) with dedicated request and response DTOs and constructor-based dependency injection.

---

## 2. Technology Stack

- **Language:** Java 21
- **Framework:** Spring Boot 4.2.1 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Build Tool:** Maven (via Maven Wrapper `./mvnw`)
- **ORM / Persistence:** Hibernate / Spring Data JPA
- **Database:** PostgreSQL (`org.postgresql:postgresql`)
- **Validation:** Jakarta Bean Validation (`jakarta.validation.constraints.*`)
- **Testing:** JUnit 5 & Spring Boot Test (`MockMvc`)

---

## 3. Project Folder Structure

```text
HomeRepairServiceHub/
├── .env.example
├── .gitignore
├── compose.yaml
├── mvnw
├── mvnw.cmd
├── pom.xml
├── README.md
├── postman/
│   └── HomeRepairServiceHub.postman_collection.json
└── src/
    ├── main/
    │   ├── java/edu/sst/homerepairservicehub/
    │   │   ├── HomeRepairServiceHubApplication.java
    │   │   ├── controller/
    │   │   │   ├── CustomerProfileController.java
    │   │   │   └── RepairRequestController.java
    │   │   ├── dto/
    │   │   │   ├── CustomerProfileCreateRequest.java
    │   │   │   ├── CustomerProfilePatchRequest.java
    │   │   │   ├── CustomerProfileReplaceRequest.java
    │   │   │   ├── CustomerProfileResponse.java
    │   │   │   ├── RepairRequestCreateRequest.java
    │   │   │   ├── RepairRequestPatchRequest.java
    │   │   │   ├── RepairRequestReplaceRequest.java
    │   │   │   └── RepairRequestResponse.java
    │   │   ├── entity/
    │   │   │   ├── CustomerProfile.java
    │   │   │   └── RepairRequest.java
    │   │   ├── repository/
    │   │   │   ├── CustomerProfileRepository.java
    │   │   │   └── RepairRequestRepository.java
    │   │   └── service/
    │   │       ├── CustomerProfileService.java
    │   │       ├── RepairRequestService.java
    │   │       └── ServiceInputHelper.java
    │   └── resources/
    │       └── application.properties
    └── test/
        ├── java/edu/sst/homerepairservicehub/
        │   ├── HomeRepairServiceHubApplicationTests.java
        │   └── HomeRepairServiceHubIntegrationTest.java
        └── resources/
            └── application.properties
```

---

## 4. Database Setup Instructions

Database credentials are never hardcoded in `application.properties`. Instead, the application reads:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/home_repair_hub`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (default: empty)

Copy `.env.example` to `.env` (already ignored by `.gitignore`) and set your local credentials:

```bash
cp .env.example .env
```

### Option A: Local PostgreSQL (e.g., Homebrew on macOS)

1. Ensure PostgreSQL is running:
   ```bash
   pg_isready
   ```
2. Create the application database (and test database if running tests):
   ```bash
   psql -d postgres -c "CREATE DATABASE home_repair_hub;"
   psql -d postgres -c "CREATE DATABASE home_repair_hub_test;"
   ```
3. Export environment variables in your shell (on macOS Homebrew PostgreSQL, your OS username is typically the superuser role):
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/home_repair_hub
   export DB_USERNAME=$(whoami)
   export DB_PASSWORD=
   ```

### Option B: Docker Compose

If you have Docker installed:

```bash
export DB_PASSWORD=your_local_password
docker compose up -d
```

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, so the tables (`customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`) are created automatically on startup and all records persist across application restarts.

---

## 5. How to Run the Spring Boot Application

Use the Maven Wrapper (`./mvnw`) so no global Maven installation is required:

```bash
./mvnw spring-boot:run
```

The server starts on `http://localhost:8080`.

To run the automated test suite (ensure `home_repair_hub_test` exists and `DB_USERNAME` / `DB_PASSWORD` are exported):

```bash
./mvnw test
```

---

## 6. All API Endpoints

### CustomerProfileController (`/api/profiles`)

| HTTP | Endpoint | Controller Method | Description |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | Create a new customer profile |
| `GET` | `/api/profiles` | `findAll` | List all customer profiles |
| `GET` | `/api/profiles/{id}` | `findById` | Retrieve a customer profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace all editable fields of a profile |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partially update non-null fields of a profile |
| `GET` | `/api/profiles/search?tag=value` | `searchByTag` | Exact, case-insensitive tag search |

### RepairRequestController (`/api/listings`)

| HTTP | Endpoint | Controller Method | Description |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | Create a repair request for an existing owner |
| `GET` | `/api/listings` | `findAll` | List all repair requests |
| `GET` | `/api/listings/{id}` | `findById` | Retrieve a repair request by ID |
| `PUT` | `/api/listings/{id}` | `replace` | Replace all editable fields of a repair request |
| `PATCH` | `/api/listings/{id}` | `patch` | Partially update non-null fields of a repair request |
| `GET` | `/api/listings/search?tag=value` | `searchByTag` | Exact, case-insensitive tag search |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | List all repair requests belonging to an owner |

An importable Postman collection is included at [`postman/HomeRepairServiceHub.postman_collection.json`](postman/HomeRepairServiceHub.postman_collection.json).

---

## 7. Example JSON Request and Response Bodies

### Create Customer Profile (`POST /api/profiles`)

Request:
```json
{
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "Indiranagar and Domlur apartment areas",
  "tags": ["Indiranagar", "Domlur"]
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "Indiranagar and Domlur apartment areas",
  "tags": ["Indiranagar", "Domlur"]
}
```

### Replace Customer Profile (`PUT /api/profiles/1`)

Request:
```json
{
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "HSR Layout Sector 2 and Bellandur",
  "tags": ["HSR-Layout", "Bellandur"]
}
```

Response (`200 OK`):
```json
{
  "id": 1,
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "HSR Layout Sector 2 and Bellandur",
  "tags": ["HSR-Layout", "Bellandur"]
}
```

### Patch Customer Profile (`PATCH /api/profiles/1`)

Request (explicit `null` and omitted fields are both preserved):
```json
{
  "description": "Updated: HSR Layout Sector 1 & 2",
  "tags": null
}
```

Response (`200 OK`):
```json
{
  "id": 1,
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "description": "Updated: HSR Layout Sector 1 & 2",
  "tags": ["HSR-Layout", "Bellandur"]
}
```

### Create Repair Request (`POST /api/listings`)

Request:
```json
{
  "title": "Kitchen Sink Leak",
  "description": "Water is dripping continuously from the pipe under the kitchen sink",
  "tags": ["Plumbing", "Urgent"],
  "ownerId": 1
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "title": "Kitchen Sink Leak",
  "description": "Water is dripping continuously from the pipe under the kitchen sink",
  "tags": ["Plumbing", "Urgent"],
  "ownerId": 1
}
```

### Patch Repair Request (`PATCH /api/listings/1`)

Request:
```json
{
  "title": "Urgent Kitchen Sink Pipe Leak"
}
```

Response (`200 OK`):
```json
{
  "id": 1,
  "title": "Urgent Kitchen Sink Pipe Leak",
  "description": "Water is dripping continuously from the pipe under the kitchen sink",
  "tags": ["Plumbing", "Urgent"],
  "ownerId": 1
}
```

---

## 8. DTO Design Decisions

1. **Entities stay inside the backend**: JPA entities (`CustomerProfile` and `RepairRequest`) are never returned from or accepted by controllers. Keeping entities hidden prevents leaking database internals, avoids lazy-loading serialization issues (`owner` is `FetchType.LAZY`), and decouples the API contract from the database schema.
2. **Dedicated DTOs per operation**:
   - `CreateRequest` and `ReplaceRequest` enforce required fields using Jakarta Bean Validation (`@NotBlank`, `@Email`, `@NotEmpty`, `@NotNull`).
   - `PatchRequest` leaves all fields optional/nullable so partial updates work cleanly.
   - `Response` DTOs expose only the clean API representation (for example, `RepairRequestResponse` exposes `ownerId` rather than a nested entity graph).
3. **Service-layer mapping**: `CustomerProfileService` and `RepairRequestService` convert between DTOs and entities manually using plain Java getters, setters, and constructors—no Lombok or MapStruct—so every transformation is explicit and easy to trace.
4. **Owner lookup by ID**: `RepairRequestCreateRequest`, `RepairRequestReplaceRequest`, and `RepairRequestPatchRequest` accept `ownerId`. The service fetches the real `CustomerProfile` from `CustomerProfileRepository` (returning `404 Not Found` if missing) before persisting the `@ManyToOne` relationship.

---

## 9. PUT and PATCH Behaviour

- **`PUT` (Full Replacement)**: Requires all editable fields (`name`, `email`, `description`, `tags` for profiles; `title`, `description`, `tags`, `ownerId` for listings). It overwrites the entire editable state of the resource while preserving the database-generated `id`.
- **`PATCH` (Partial Update)**: Inspects each field on the `PatchRequest` DTO and updates **only** fields that are non-null.
  - **Null handling rule**: Explicit `null` values in the JSON payload (e.g., `"tags": null`) are intentionally treated the **same as omitted fields**—meaning the existing stored value is preserved and not erased.
  - If a non-null string field is blank (`""` or `"   "`), or a non-null `tags` array is empty (`[]`), or a non-null `email` fails `@Email`, the API rejects the update with `400 Bad Request`.

---

## 10. HTTP Status Codes

| Status Code | Meaning | When Returned |
|---|---|---|
| `201 Created` | Resource created | Successful `POST /api/profiles` or `POST /api/listings` |
| `200 OK` | Request succeeded | Successful `GET`, `PUT`, and `PATCH` operations (including tag searches returning `[]` when nothing matches) |
| `400 Bad Request` | Invalid client input | Jakarta validation failures (`@Valid`), blank non-null `PATCH` fields, empty `tags` list, blank `tag` query param, or malformed request |
| `404 Not Found` | Resource missing | Profile ID, listing ID, or `ownerId` does not exist in PostgreSQL |
| `409 Conflict` | Duplicate email | Creating or updating a profile with an email that already belongs to another profile (checked case-insensitively) |

---

## 11. Verification and Testing Results

All checks were executed locally against Java 21 and PostgreSQL 17:

1. **Automated JUnit 5 Integration Tests (`./mvnw test`)**:
   - `HomeRepairServiceHubApplicationTests` (1 test): Spring Boot context loads cleanly with PostgreSQL.
   - `HomeRepairServiceHubIntegrationTest` (3 end-to-end test suites via `MockMvc` + PostgreSQL):
     - Full `CustomerProfile` CRUD (`POST`, `GET` all, `GET` by ID, `PUT`, `PATCH` preserving null/omitted fields).
     - Case-insensitive duplicate email check returning `409 Conflict` on `POST`, `PUT`, and `PATCH` (while allowing a profile to keep its own email with changed casing).
     - Full `RepairRequest` CRUD (`POST`, `GET` all, `GET` by ID, `PUT`, `PATCH`) with `@ManyToOne` owner verification.
     - Exact, case-insensitive `searchByTag` queries returning distinct matches, non-matching partial tags returning `[]`, and unknown tags returning `[]`.
     - `GET /api/listings/by-owner/{ownerId}` returning `200 OK` for existing owners (including `[]` for owners with 0 listings) and `404 Not Found` for unknown owners.
     - Invalid payloads returning `400 Bad Request` and missing IDs returning `404 Not Found`.
   - **Result:** `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0`.
2. **Live Application & Restart Persistence Verification (`./mvnw spring-boot:run`)**:
   - Created a profile and repair request via live HTTP calls, verified `409`, `400`, `404`, `PUT`, `PATCH`, mixed-case tag search, empty search results, and owner listing lookup.
   - Stopped and restarted the Spring Boot process, then queried `GET /api/profiles/1` and `GET /api/listings/1` to confirm records persisted in PostgreSQL across restart.
