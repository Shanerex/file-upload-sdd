# Architecture

Long-term, stable technical truth of the file-upload-sdd application.
Load this file at the start of any agent session to ensure new work respects established patterns.

---

## Tech stack

| Layer | Choice | Version | Notes |
|---|---|---|---|
| Language | Java | 17 | LTS baseline; no Java 21 features in use (see ADR-004) |
| Framework | Spring Boot | 4.0.6 | Uses Spring MVC (not WebFlux) |
| Build | Maven | wrapper (mvnw) | Do not switch to Gradle |
| Storage | Google Cloud Storage | 2.40.1 (`com.google.cloud:google-cloud-storage`) | Only storage layer; no database |
| API docs | springdoc-openapi | 3.0.2 | Swagger UI at `/swagger-ui/index.html` |
| Observability | Micrometer + Brave | Boot-managed | Tracing already wired |
| Boilerplate | Lombok | Boot-managed | Use `@Data`, `@Builder`, `@RequiredArgsConstructor` |

### Prohibited
- No Gradle
- No reactive stack (WebFlux, R2DBC)
- No database (no JPA, no JDBC, no Flyway)
- No authentication libraries (no Spring Security, no OAuth)
- No GCS SDK versions outside the one approved in DECISIONS.md (once recorded)

---

## System layout

```
src/main/java/com/example/file_upload_sdd/
├── FileUploadSddApplication.java          Entry point — do not modify
├── controller/                            REST layer — HTTP in, DTO out, no business logic
├── service/                               Business + GCS logic — one primary: GcsStorageService
├── model/                                 Request/response DTOs and domain objects
└── exception/                             @ControllerAdvice global handler + custom exceptions

src/main/resources/
└── application.properties                 All config — no hardcoded values in source

src/test/java/com/example/file_upload_sdd/
└── [NNN]-[feature]/                       One test class per feature
```

### Layer rules
- **Controllers** call service methods only — zero GCS imports allowed
- **GcsStorageService** is the single point of contact with the GCS SDK
- All new GCS operations are added as methods on `GcsStorageService` — no parallel service classes
- **DTOs** live in `model/` — controllers accept and return DTOs, never raw GCS types
- **Exceptions** are thrown from the service layer and caught by `@ControllerAdvice` — controllers do not catch exceptions

---

## Data models

### API response envelope (upload — 001)
Locked in 001-file-upload design phase. Upload success response (HTTP 201):
```json
{
  "objectName": "report-20260131T103045.pdf",
  "publicUrl": "https://storage.googleapis.com/{bucket}/{objectName}",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-31T10:30:45Z"
}
```
Java class: `model/UploadResponse.java` (Lombok `@Data @Builder`)

### API error envelope (all error responses)
```json
{
  "status": 400,
  "message": "Human-readable reason",
  "timestamp": "ISO-8601"
}
```

### File object shape (list + metadata responses)
```json
{
  "objectName": "report-2026-01-15T103000.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-15T10:30:00Z"
}
```

### Upload response shape
```json
{
  "objectName": "report-2026-01-15T103000.pdf",
  "publicUrl": "https://storage.googleapis.com/...",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-15T10:30:00Z"
}
```

---

## Communication flow

```
Client
  │
  ▼
Controller  (validates HTTP shape, delegates to service)
  │
  ▼
GcsStorageService  (all GCS SDK calls live here)
  │
  ▼
Google Cloud Storage  (single external dependency)
  │
  ▼
Controller  (maps service result → DTO → HTTP response)
  │
  ▼
Client
```

Error path:
```
GcsStorageService  throws FileNotFoundException / GcsOperationException
  │
  ▼
GlobalExceptionHandler (@ControllerAdvice)  maps to HTTP status + error envelope
  │
  ▼
Client
```

---

## API surface (planned)

| Method | Path | Feature | Spec |
|---|---|---|---|
| POST | `/api/v1/files` | Upload | 001 |
| GET | `/api/v1/files` | List | 002 |
| GET | `/api/v1/files/{objectName}/url` | Signed URL | 003 |
| DELETE | `/api/v1/files/{objectName}` | Delete | 004 |
| GET | `/api/v1/files/{objectName}/metadata` | Metadata | 005 |

All paths are prefixed `/api/v1/` — do not deviate.

---

## Configuration properties

```properties
gcs.bucket-name=
gcs.credentials-path=          # optional; falls back to ADC
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

**No credentials, keys, or bucket names may appear in source code.**
