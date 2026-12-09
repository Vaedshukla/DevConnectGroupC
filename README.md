# DevConnect API — Lab 01 (Group C)

Spring Boot REST API for the **Developer** and **Project** modules, built on the Group C starter repository (`github.com/ayushsharmasst/DevConnectGroupC`) with DTO boundaries, JPA persistence, and PostgreSQL.

---

## Group & Project Structure

- **Group:** Group C
- **Package root:** `com.devconnect.DevConnect`
- **Layers:**
  - `controller` — REST controllers (`DeveloperController`, `ProjectController`, `HealthController`) using DTOs only
  - `dto` — Request and response DTO contracts (`dto.common`, `dto.developer`, `dto.project`)
  - `model` — JPA entities (`Developer`, `Project`, `ProjectMember`, `ProjectMemberRole`, `Skill`)
  - `repository` — Spring Data JPA repositories (`DeveloperRepository`, `ProjectRepository`, `SkillRepository`)
  - `service` / `service.impl` — Business logic, validation, conflict detection, and DTO mapping (`DtoMapper`, `DeveloperServiceImpl`, `ProjectServiceImpl`)

---

## Database & Local Setup

1. **Prerequisites:** Java 17+, Maven Wrapper (`./mvnw`), and PostgreSQL.
2. **Create the local database and user** (example using `psql`):
   ```sql
   CREATE USER devconnect_c WITH PASSWORD 'your_local_password';
   CREATE DATABASE devconnectc OWNER devconnect_c;
   ```
3. **Configure credentials without committing secrets:**
   `src/main/resources/application.properties` reads connection settings from environment variables with sensible defaults:
   - `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnectc`)
   - `DB_USERNAME` (default: `devconnect_c`)
   - `DB_PASSWORD` (default: empty)

   Run with environment variables:
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectc
   export DB_USERNAME=devconnect_c
   export DB_PASSWORD=your_local_password
   ./mvnw spring-boot:run
   ```
   Alternatively, create a gitignored `src/main/resources/application-local.properties` with your local `spring.datasource.*` values and run `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`.

---

## API Endpoints

### Health
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `GET` | `/health` | Basic liveness message | `200 OK` |
| `GET` | `/api/v1/status` | Service metadata JSON | `200 OK` |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer profile | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill=...&name=...` | Search developers by skill (case-insensitive) and optional name | `200 OK`, `400 Bad Request` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project with owner, tech stack, and members | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{projectId}` | Get project by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill=...` | Search projects by tech stack skill (case-insensitive) | `200 OK`, `400 Bad Request` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Get all projects owned by or joined by a developer | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{projectId}` | Full replacement of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

---

## DTO Contracts & Update Semantics

### Developer DTOs
- **`CreateDeveloperRequest` (`POST`) & `UpdateDeveloperRequest` (`PUT`):**
  - `name` (`String`, required)
  - `email` (`String`, required, unique)
  - `phoneNumber` (`String`, required, unique)
  - `bio` (`String`, required)
  - `city` (`String`, optional)
  - `yearsOfExperience` (`Double`, optional)
  - `githubUrl` (`String`, optional; also accepts `githubInURL`)
  - `linkedInUrl` (`String`, optional; also accepts `linkedInURL`)
  - `skills` (`List<String>`, optional skill names resolved via `SkillRepository`)
- **`PatchDeveloperRequest` (`PATCH`):**
  - Same fields, all optional.
- **`DeveloperResponse`:**
  - `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`
  - `skills`: `List<SkillSummaryResponse>` (`id`, `name`, `category`)
  - `ownedProjectIds`: `List<Long>`
  - `joinedProjectIds`: `List<Long>`
  - `createdAt`, `updatedAt` (server-controlled)

### Project DTOs
- **`CreateProjectRequest` (`POST`) & `UpdateProjectRequest` (`PUT`):**
  - `projectTitle` (`String`, required; unique per owner)
  - `projectDescription` (`String`, required)
  - `githubUrl` (`String`, optional; also accepts `gitHubUrl`)
  - `ownerId` (`Long`, required; resolved via `DeveloperRepository`)
  - `techStack` (`List<String>`, optional skill names; also accepts `skills`)
  - `members` (`List<ProjectMemberRequest>`, optional items of `{ developerId, role }` where `role` defaults to `MEMBER` and `developerId` must be unique within the project)
- **`PatchProjectRequest` (`PATCH`):**
  - Same fields, all optional.
- **`ProjectResponse`:**
  - `projectId`, `projectTitle`, `projectDescription`, `githubUrl`, `projectCreatedAt` (server-controlled)
  - `owner`: `DeveloperSummaryResponse` (`id`, `name`, `email`)
  - `techStack`: `List<SkillSummaryResponse>` (`id`, `name`, `category`)
  - `members`: `List<ProjectMemberResponse>` (`id`, `developerId`, `developerName`, `role`, `joinedAt`)

### `PUT` vs `PATCH` and Null Handling
- **`PUT` (Full Update):** Replaces the mutable resource state. Required fields must be non-blank; omitted or `null` optional fields reset/clear those optional values (`city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills`, `techStack`, `members`). Server-controlled fields (`id`, `projectId`, `createdAt`, `projectCreatedAt`, `joinedAt`) are preserved.
- **`PATCH` (Partial Update):** Uses explicit partial-update DTOs (`PatchDeveloperRequest`, `PatchProjectRequest`). Any field that is omitted or explicitly `null` leaves the existing stored value unchanged. Non-null fields update only those properties (passing an empty string `""` for optional text fields like `city`, `githubUrl`, or `linkedInUrl` clears them to `null`; passing a non-null `skills`, `techStack`, or `members` list replaces that collection).

---

## Verification & Postman Collection

A ready-to-import Postman collection is included at:
- [`postman/DevConnect_GroupC_Lab01.postman_collection.json`](postman/DevConnect_GroupC_Lab01.postman_collection.json)

### Checks Performed
- Compiled and ran automated integration tests (`./mvnw test`) against PostgreSQL.
- Verified live HTTP endpoints on `http://localhost:8080`:
  - Created and retrieved Developers and Projects (`201 Created`, `200 OK`)
  - Listed all records (`GET /api/v1/developers`, `GET /api/v1/projects`)
  - Verified full updates (`PUT`) and partial updates (`PATCH`) preserving untouched fields and server-managed timestamps/IDs
  - Tested skill-based search with matching and non-matching skills (`GET .../search?skill=...`)
  - Tested projects-by-developer lookup for both project owner and project member (`GET /api/v1/projects/developer/{developerId}`)
  - Tested unknown IDs (`404 Not Found`) and duplicate email / phoneNumber / project title conflicts (`409 Conflict`)
  - Restarted the Spring Boot application and verified all persisted Developers, Projects, Skills, and ProjectMembers survived the restart and serialized cleanly with no recursive entity graphs.
