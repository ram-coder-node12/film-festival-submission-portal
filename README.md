# Film Festival Submission Portal

Spring Boot / Lab 02 REST API for managing filmmaker profiles and draft film entries backed by a persistent relational database (H2 file database by default, PostgreSQL supported via environment variables) and Spring Data JPA.

## Tech Stack

- **Java**: 17
- **Spring Boot**: 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Database**: H2 file-based relational database by default (`./data/film_festival_portal.mv.db`); PostgreSQL JDBC driver also included
- **Build Tool**: Maven (with JUnit 5, Mockito, and Spring Boot MockMvc tests)

## Project Structure

Base package: `edu.sst.filmfestivalsubmissionportal`

```text
src/main/java/edu/sst/filmfestivalsubmissionportal/
├── FilmFestivalSubmissionPortalApplication.java
├── controller/
│   ├── FilmmakerProfileController.java   (/api/profiles)
│   └── FilmEntryController.java          (/api/listings)
├── dto/
│   ├── FilmmakerProfileCreateRequest.java
│   ├── FilmmakerProfileReplaceRequest.java
│   ├── FilmmakerProfilePatchRequest.java
│   ├── FilmmakerProfileResponse.java
│   ├── FilmEntryCreateRequest.java
│   ├── FilmEntryReplaceRequest.java
│   ├── FilmEntryPatchRequest.java
│   └── FilmEntryResponse.java
├── entity/
│   ├── FilmmakerProfile.java
│   └── FilmEntry.java
├── repository/
│   ├── FilmmakerProfileRepository.java
│   └── FilmEntryRepository.java
└── service/
    ├── FilmmakerProfileService.java
    └── FilmEntryService.java
```

## Setup & Database Instructions

By default, the app uses a **persistent file-based H2 relational database** stored at `./data/film_festival_portal.mv.db` (ignored by Git). No separate database server or password is needed, and records survive restarts.

### Optional: Switch to PostgreSQL

If you prefer PostgreSQL (for example, on Linux/WSL or a local PostgreSQL server), create the database:

```sql
CREATE DATABASE film_festival_portal;
```

Then configure the environment variables before running the app:

| Variable | Default (H2 file DB) | PostgreSQL Example |
| --- | --- | --- |
| `DB_URL` | `jdbc:h2:file:./data/film_festival_portal;WRITE_DELAY=0` | `jdbc:postgresql://localhost:5432/film_festival_portal` |
| `DB_USERNAME` | `sa` | `postgres` |
| `DB_PASSWORD` | *(empty)* | `<your-postgres-password>` |
| `DB_DRIVER` | `org.h2.Driver` | `org.postgresql.Driver` |
| `JPA_DDL_AUTO` | `update` | `update` |
| `JPA_SHOW_SQL` | `false` | `false` |
| `SERVER_PORT` | `8080` | `8080` |

On PowerShell (for PostgreSQL):

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/film_festival_portal"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-postgres-password>"
$env:DB_DRIVER = "org.postgresql.Driver"
```

### Build, test, and run

```powershell
mvn test
mvn spring-boot:run
```

> **Restart persistence**: Because Hibernate uses `ddl-auto=update` with a file-backed database (`./data/film_festival_portal.mv.db`), created profiles and film entries persist across application restarts. Stop the app with `Ctrl+C`, restart with `mvn spring-boot:run`, and re-run `GET /api/profiles` and `GET /api/listings` to confirm records remain stored.

## REST API Endpoints

### FilmmakerProfile (`/api/profiles`)

| Method | Path | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` |

### FilmEntry (`/api/listings`)

| Method | Path | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Status Codes

- `201 Created`: Resource created (`POST`)
- `200 OK`: Reads (`GET`) and updates (`PUT`, `PATCH`); empty search/list returns `[]`
- `400 Bad Request`: Invalid input (missing/blank required field, malformed email, blank tag, missing/blank `tag` query parameter, non-numeric ID, or invalid explicit `null` in `PATCH`)
- `404 Not Found`: Missing profile, missing film entry, or unknown `ownerId` (checked on create, replace, patch, and `GET /api/listings/by-owner/{ownerId}`)
- `409 Conflict`: Duplicate contact email (checked case-insensitively and backed by a database unique constraint)

Authentication, pagination, and a global error handler (`@RestControllerAdvice`) are intentionally omitted as outside Lab 02 scope; errors use Spring Boot's default error handling with `ResponseStatusException` and `server.error.include-message=always`.

## Sample Walkthrough (Mira Sen & Night Market)

### 1. Create Mira Sen (`201 Created`)

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mira Sen",
    "email": "mira@example.test",
    "bio": "Independent documentary filmmaker",
    "tags": ["documentary"]
  }'
```

Response:

```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

### 2. Create Night Market under Mira Sen (`201 Created`)

```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Night Market",
    "synopsis": "Short documentary about an evening market",
    "tags": ["short-film"],
    "ownerId": 1
  }'
```

Response:

```json
{
  "id": 1,
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

### 3. Search by tag (case-insensitive, complete tag, distinct records)

```bash
curl "http://localhost:8080/api/profiles/search?tag=DocuMentary"
curl "http://localhost:8080/api/listings/search?tag=SHORT-FILM"
```

### 4. Retrieve listings through owner

```bash
curl http://localhost:8080/api/listings/by-owner/1
```

## DTO & Update Design Decisions

- **Layer separation**: JPA entities (`FilmmakerProfile`, `FilmEntry`) stay in the persistence and service layers. Controllers accept request DTOs and return response DTOs only (`id`, `ownerId`, and primitive/collection fields).
- **Separate DTOs per operation**: Each resource uses dedicated `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs in `edu.sst.filmfestivalsubmissionportal.dto`.
- **Normalization**:
  - `email` is trimmed and lowercased so both `findByEmailIgnoreCase` and the unique constraint `uk_filmmaker_profiles_email` enforce case-insensitive uniqueness.
  - `tags` are trimmed, lowercased, deduplicated, and returned sorted alphabetically for deterministic responses. Blank or `null` tag entries are rejected with `400 Bad Request`.
  - Required text fields (`name`, `title`) are trimmed and must be non-blank.
  - Optional text fields (`bio`, `synopsis`) are trimmed, with empty/whitespace strings stored as `null`.
- **`PUT` (full replacement)**: Supplies the full editable state. Omitting `bio`/`synopsis` or passing `null` clears it; omitting `tags` or passing `null` replaces tags with `[]`.
- **`PATCH` (partial update & explicit `null` policy)**: Both `PatchRequest` classes track field presence via setter flags (`hasName()`, `hasEmail()`, `hasBio()`, `hasTags()`, `hasTitle()`, `hasSynopsis()`, `hasOwnerId()`). When Jackson deserializes a JSON payload, setters are only invoked for keys present in the JSON body—distinguishing an omitted field from an explicit `null`:

| Field | Omitted in JSON | Explicit `null` in JSON |
| --- | --- | --- |
| `name` (Profile) | Preserved unchanged | `400 Bad Request` |
| `email` (Profile) | Preserved unchanged | `400 Bad Request` |
| `bio` (Profile) | Preserved unchanged | Cleared to `null` |
| `tags` (Profile) | Preserved unchanged | `400 Bad Request` (pass `[]` to clear) |
| `title` (Entry) | Preserved unchanged | `400 Bad Request` |
| `synopsis` (Entry) | Preserved unchanged | Cleared to `null` |
| `tags` (Entry) | Preserved unchanged | `400 Bad Request` (pass `[]` to clear) |
| `ownerId` (Entry) | Preserved unchanged | `400 Bad Request` |

- **Owner preservation & reassignment**: Generated `id` values are never editable and have no public setter. Keeping a profile's own existing email (even with different case) during `PUT`/`PATCH` does not conflict. Changing an entry's `ownerId` verifies the target profile exists and returns `404 Not Found` if it does not.

## Verification Checklist & Results

Import the included Postman collection:
[film-festival-submission-portal.postman_collection.json](postman/film-festival-submission-portal.postman_collection.json)

### Checklist

- [x] Both modules create, list, retrieve, replace (`PUT`), patch (`PATCH`), and search by tag
- [x] `GET` responses return DTO fields only (`id`, `name`, `email`, `bio`, `tags` / `id`, `title`, `synopsis`, `tags`, `ownerId`)
- [x] `PATCH` single field preserves all other fields
- [x] `PATCH` explicit `null` clears optional `bio`/`synopsis` and rejects required fields and `tags` with `400`
- [x] Mixed-case tag search matches complete tags once (`DocuMentary`, `SHORT-FILM`)
- [x] Partial tag (`doc`, `short`) or unknown tag returns `[]` with `200 OK`
- [x] Invalid input, blank search tag, and non-numeric ID return `400 Bad Request`
- [x] Missing profile/listing returns `404 Not Found`
- [x] Duplicate email (including different case) returns `409 Conflict`
- [x] `GET /api/listings/by-owner/{ownerId}` returns `[]` for existing owner with no listings and `404` for unknown owner
- [x] Records survive an application restart against the persistent database

### Live Verification Summary (H2 file database)

- `POST /api/profiles` (Mira Sen) → `201 Created`, `POST /api/listings` (Night Market) → `201 Created`
- `GET /api/profiles/search?tag=DocuMentary` → `200 OK` (1 match); `?tag=doc` → `200 OK` (`[]`)
- `GET /api/listings/search?tag=SHORT-FILM` → `200 OK` (1 match); `?tag=short` → `200 OK` (`[]`)
- `GET /api/listings/by-owner/1` → `200 OK` (Night Market); existing owner with no entries → `200 OK` (`[]`); unknown owner `99999` → `404 Not Found`
- Duplicate email (`MIRA@EXAMPLE.TEST`) → `409 Conflict`; invalid payload / blank search tag / non-numeric ID → `400 Bad Request`; missing record / unknown owner on create → `404 Not Found`
- `PATCH` single field (`name`) preserved `email`, `bio`, and `tags`; `PATCH` `{"bio": null}` cleared `bio` (`200 OK`); `PATCH` `{"name": null}` and `{"tags": null}` returned `400 Bad Request`
- `PUT` full replacement restored Mira Sen and persisted across an immediate server force-stop and restart (verified with `WRITE_DELAY=0`)

### Automated Tests

Latest `mvn test` run: **33 tests run, 0 failures, 0 errors, 0 skipped** (`BUILD SUCCESS`).

- `FilmmakerProfileServiceTest` (11 tests): normalization, duplicate email (`409`), `DataIntegrityViolationException` mapping (`409`), invalid email/blank tags (`400`), missing ID (`404`), `PUT` self-email allowed, `PUT` conflict with another profile (`409`), `PATCH` preserve others, `PATCH` explicit `null` rules, tag search trimming & blank rejection.
- `FilmEntryServiceTest` (7 tests): create with existing owner, missing owner (`404`), `PUT` full replace & owner reassignment, `PATCH` preserve others & explicit `null` rules, `findByOwnerId` checks owner exists before querying, empty list for owner with no entries, tag search delegation & blank rejection.
- `FilmmakerProfileControllerTest` (8 tests, `@WebMvcTest`): `201`/`200`/`400`/`404`/`409` status codes, DTO JSON structure, empty array responses, Jackson explicit `null` vs omitted field tracking on `PATCH`, missing `tag` query param (`400`).
- `FilmEntryControllerTest` (7 tests, `@WebMvcTest`): `201`/`200`/`400`/`404` status codes, DTO JSON structure, `by-owner` `200` and `404`, Jackson explicit `null` vs omitted field tracking on `PATCH`, missing `tag` param (`400`), non-numeric ID (`400`).

*(All live API checks above passed against the packaged jar and H2 file database; PostgreSQL remains supported via environment variables.)*

## Submission Checklist

1. Verify `git status` and push your final commit to your GitHub repository.
2. Confirm the instructor has access to the repository.
3. Get the full commit hash with `git rev-parse HEAD`.
4. Submit the Lab 02 form with your full name, SST email address, SST roll number, GitHub repository URL, and full pushed commit hash.
