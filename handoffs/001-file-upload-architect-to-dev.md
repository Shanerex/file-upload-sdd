# Handoff: File Upload

| Field | Value |
|---|---|
| Feature # | 001 |
| From | Architect |
| To | Dev |
| Status | ready |
| Date | 2026-05-31 |
| Spec file | specs/001-file-upload/architecture-spec.md, specs/001-file-upload/design-spec.md |

## Context

Feature 001 establishes the foundational infrastructure for all five features:
- `GcsStorageService` — the single GCS-touching class, extended by 002–005
- `GlobalExceptionHandler` — the single error-mapping class, used by all features
- `ErrorResponse` — the locked error envelope shape used by all features
- `UploadResponse` — the success response shape for the upload endpoint

Nothing in this feature is throwaway. Every class, interface, and response shape
you write will be reused or extended for features 002 through 005.

## What was designed

1. **Package structure** — four sub-packages created under `com.example.file_upload_sdd`:
   `controller/`, `service/`, `model/`, `exception/`

2. **`GcsStorageService`** — one service class for all GCS operations. Feature 001
   implements `uploadFile(MultipartFile)`; features 002–005 add methods. Never create
   a second service class for GCS.

3. **`GlobalExceptionHandler`** — `@RestControllerAdvice` that maps all custom
   exceptions to HTTP responses using `ErrorResponse`. Must be implemented before
   any endpoint is testable.

4. **API contract** — `POST /api/v1/files` with `multipart/form-data`, field name
   `file`, returns 201 `UploadResponse` on success.

5. **Error envelope** — `{ status, message, timestamp }` — locked forever.

6. **GCS SDK** — `com.google.cloud:google-cloud-storage:2.40.1` already added to
   `pom.xml`.

## What the Dev must do

1. Read these files in this order before writing a single line:
   - `specs/001-file-upload/requirements-spec.md`
   - `specs/001-file-upload/architecture-spec.md`
   - `specs/001-file-upload/design-spec.md`
   - `ARCHITECTURE.md`
   - `DECISIONS.md`
   - `CLAUDE.md`

2. Create the following Java source files (class names, method signatures, and
   field names are specified in architecture-spec.md and design-spec.md — follow
   them exactly):

   **model/**
   - `model/UploadResponse.java` — Lombok `@Data @Builder`, fields: `objectName`,
     `publicUrl`, `contentType`, `sizeBytes` (long), `uploadedAt` (String ISO-8601)
   - `model/ErrorResponse.java` — Lombok `@Data @Builder`, fields: `status` (int),
     `message` (String), `timestamp` (String ISO-8601)
   - `model/GcsProperties.java` — `@ConfigurationProperties(prefix = "gcs")`,
     fields: `bucketName` (String), `credentialsPath` (String)

   **exception/**
   - `exception/MissingFileException.java` — unchecked, message constructor
   - `exception/FileSizeExceededException.java` — unchecked, message constructor
   - `exception/UnsupportedMediaTypeException.java` — unchecked, message constructor
     (do NOT extend Spring's `UnsupportedMediaTypeStatusException`)
   - `exception/GcsOperationException.java` — unchecked, wraps `StorageException`;
     constructor: `(String message, Throwable cause)`
   - `exception/GlobalExceptionHandler.java` — `@RestControllerAdvice`, six handler
     methods as specified in architecture-spec.md section 5

   **service/**
   - `service/GcsStorageService.java` — `@Service @RequiredArgsConstructor`,
     `@PostConstruct initStorageClient()`, method `uploadFile(MultipartFile file)`.
     Full responsibilities listed in architecture-spec.md section 3.

   **controller/**
   - `controller/FileController.java` — `@RestController @RequestMapping("/api/v1/files")`,
     one method `uploadFile(@RequestParam("file") MultipartFile file)` mapped to
     `@PostMapping`. Must carry `@Operation` and all five `@ApiResponse` annotations
     as specified in design-spec.md section 7.

3. Add these properties to `src/main/resources/application.properties`:

   ```properties
   gcs.bucket-name=
   gcs.credentials-path=
   spring.servlet.multipart.max-file-size=10MB
   spring.servlet.multipart.max-request-size=10MB
   ```

4. No LEARNINGS.md entry needed for collision — UUID suffix eliminates the same-second
   collision risk that existed with the timestamp approach.

5. Do NOT implement list, download, delete, or metadata operations — those belong
   to features 002–005.

## What Dev must NOT change

- `src/main/java/com/example/file_upload_sdd/FileUploadSddApplication.java`
- `specs/001-file-upload/requirements-spec.md`
- `specs/001-file-upload/architecture-spec.md`
- `specs/001-file-upload/design-spec.md`
- The `ErrorResponse` field names (`status`, `message`, `timestamp`) — they are locked
- The `UploadResponse` field names — they are locked
- The `GlobalExceptionHandler` HTTP status mappings
- The MIME allowlist (defined in requirements-spec.md FR-001-4)
- The 10MB limit constant

## Acceptance criteria

- [ ] Application starts with `./mvnw spring-boot:run` (GCS client init may fail at runtime
      without credentials, but the Spring context must load)
- [ ] `POST /api/v1/files` with a valid file returns HTTP 201 and a well-formed `UploadResponse`
- [ ] `POST /api/v1/files` with no `file` field returns HTTP 400 with `ErrorResponse`
- [ ] `POST /api/v1/files` with a disallowed MIME type returns HTTP 415 with `ErrorResponse`
- [ ] `POST /api/v1/files` with a >10MB file returns HTTP 413 with `ErrorResponse`
- [ ] Two uploads of the same filename produce two distinct GCS object names
- [ ] No controller class imports any GCS SDK type
- [ ] Swagger UI at `/swagger-ui/index.html` shows the POST /api/v1/files endpoint

## Files to read first

- `specs/001-file-upload/requirements-spec.md`
- `specs/001-file-upload/architecture-spec.md`
- `specs/001-file-upload/design-spec.md`
- `ARCHITECTURE.md`
- `DECISIONS.md`
- `CLAUDE.md`
- `pom.xml` (confirm google-cloud-storage:2.40.1 is present)
