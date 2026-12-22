# Campus Equipment Lending

Campus Equipment Lending is a Spring Boot and PostgreSQL application for managing lending desk profiles and physical equipment listings.

## Prerequisites

- Java 21
- Maven Wrapper (included)
- PostgreSQL
- Postman or another HTTP client

## Database setup

Create a PostgreSQL database and set these environment variables. Do not commit credentials.

Windows PowerShell:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/campus_equipment"
$env:DB_USERNAME="your_database_user"
$env:DB_PASSWORD="your_database_password"
```

macOS/Linux:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/campus_equipment"
export DB_USERNAME="your_database_user"
export DB_PASSWORD="your_database_password"
```

The application uses `spring.jpa.hibernate.ddl-auto=update`, so Hibernate creates or updates the mapped tables and collection tables while the application starts.

Expected tables:

- `lending_desk_profiles`
- `equipment_items`
- `lending_desk_profile_tags`
- `equipment_item_tags`

The `equipment_items.owner_id` column is the foreign key to `lending_desk_profiles.id`.

## Build and run

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Base URL:

```text
http://localhost:8080
```

PostgreSQL environment variables must be available when starting the application or running the database-backed Spring context test.

## API endpoints

### Lending desk profiles

| Method | Endpoint | Success |
|---|---|---|
| POST | `/api/profiles` | 201 |
| GET | `/api/profiles` | 200 |
| GET | `/api/profiles/{id}` | 200 |
| PUT | `/api/profiles/{id}` | 200 |
| PATCH | `/api/profiles/{id}` | 200 |
| GET | `/api/profiles/search?tag=media` | 200 |

Create profile:

```http
POST http://localhost:8080/api/profiles
Content-Type: application/json

{
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "tags": ["media"]
}
```

Replace profile:

```http
PUT http://localhost:8080/api/profiles/1
Content-Type: application/json

{
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera, audio and video equipment",
  "tags": ["media", "video"]
}
```

Patch profile:

```http
PATCH http://localhost:8080/api/profiles/1
Content-Type: application/json

{
  "equipmentSummary": "Camera, audio and video equipment"
}
```

Search profiles:

```http
GET http://localhost:8080/api/profiles/search?tag=media
```

### Equipment listings

| Method | Endpoint | Success |
|---|---|---|
| POST | `/api/listings` | 201 |
| GET | `/api/listings` | 200 |
| GET | `/api/listings/{id}` | 200 |
| PUT | `/api/listings/{id}` | 200 |
| PATCH | `/api/listings/{id}` | 200 |
| GET | `/api/listings/search?tag=camera` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | 200 |

Create listing:

```http
POST http://localhost:8080/api/listings
Content-Type: application/json

{
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "tags": ["camera"],
  "ownerId": 1
}
```

Replace listing:

```http
PUT http://localhost:8080/api/listings/1
Content-Type: application/json

{
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and updated accessories",
  "tags": ["camera", "video"],
  "ownerId": 1
}
```

Patch listing:

```http
PATCH http://localhost:8080/api/listings/1
Content-Type: application/json

{
  "description": "Updated mirrorless camera kit"
}
```

Search listings:

```http
GET http://localhost:8080/api/listings/search?tag=camera
```

Find listings by owner:

```http
GET http://localhost:8080/api/listings/by-owner/1
```

## HTTP error responses

- `400 Bad Request`: invalid or incomplete input
- `404 Not Found`: profile, equipment record, or owner does not exist
- `409 Conflict`: a profile email already exists

## DTO decisions

Create, replace, patch, and response DTOs keep generated IDs and JPA relationships outside write and response payloads:

- Create and replace request DTOs contain all required editable fields.
- PATCH request DTOs contain optional fields. A value of `null` is ignored and retains the existing value.
- PUT replaces all editable fields and preserves the generated ID.
- `EquipmentItemResponse.ownerId` exposes only the owner's generated ID rather than the complete owner entity.

## Repository queries

Tag searches use JPQL collection joins with complete, case-insensitive tag matching:

- `findDistinctByTag`
- `findByEmailIgnoreCase`
- `findByLendingDesk_Id`

## Verification status

The HTTP-layer verification suite at `src/test/java/edu/sst/campusequipmentlending/ApiVerificationTests.java` passed 8 tests with 8 passed and 0 failed.

The complete Maven suite executed 9 tests: 8 verification tests passed and the existing `CampusEquipmentLendingApplicationTests.contextLoads` test failed because PostgreSQL environment variables were unavailable in the test shell.

Live HTTP smoke verification was subsequently performed against the running Spring application and configured PostgreSQL database. Create, list, tag search, owner lookup, PUT, PATCH, explicit-null, duplicate-email, invalid-email, missing-record, and missing-owner requests were exercised successfully with the statuses documented above.

The application restart/persistence test was not performed because no application stop/restart was executed during this verification session.

Commands:

```powershell
.\mvnw.cmd -Dtest=ApiVerificationTests test
.\mvnw.cmd test
.\mvnw.cmd -DskipTests package
```

`-DskipTests package` produced a successful build.

