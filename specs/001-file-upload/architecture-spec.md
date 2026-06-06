---
feature: File Upload
spec_id: "001"
phase: architecture
owner: Architect
status: approved
version: "1.0"
entry_criteria:
  - requirements-spec.md status is approved
  - PM handoff 001-file-upload-pm-to-architect.md exists
exit_criteria:
  - Package structure defined
  - GcsStorageService designed for all 5 features
  - SDK version recorded in DECISIONS.md
  - GlobalExceptionHandler designed
  - Validation layers identified
  - design-spec.md written
  - Handoff 001-file-upload-architect-to-dev.md created
---

# Architecture Spec — File Upload (001)

## 1. Context and fit

Feature 001 is the first deliverable and establishes foundational infrastructure
reused by all five features (001–005). Three system-level components introduced
here — `GcsStorageService`, `GlobalExceptionHandler`, and the response envelopes —
are binding for the lifetime of the project. All subsequent features extend, not
replace, these components.

The feature fits within the existing Spring Boot 4.0.6 skeleton. The entry point
(`FileUploadSddApplication.java`) and `application.properties` require no structural
changes — only new properties are appended.

---

## 2. Package structure

All new Java source lives under `com.example.file_upload_sdd`. The four sub-packages
introduced in feature 001 are used by all subsequent features.

```
com.example.file_upload_sdd/
├── FileUploadSddApplication.java          (existing — do not modify)
│
├── controller/
│   └── FileController.java                Upload endpoint + future list/download/delete/metadata
│
├── service/
│   └── GcsStorageService.java             SOLE class that touches the GCS SDK
│
├── model/
│   ├── UploadResponse.java                201 response body for POST /api/v1/files
│   ├── ErrorResponse.java                 Shared error envelope for all 5 features
│   └── GcsProperties.java                 @ConfigurationProperties binding for gcs.*
│
└── exception/
    ├── GlobalExceptionHandler.java        @ControllerAdvice — maps all exceptions to HTTP
    ├── FileSizeExceededException.java     Thrown when file > 10 MB
    ├── UnsupportedMediaTypeException.java Thrown when MIME type not in allowlist
    ├── MissingFileException.java          Thrown when "file" field absent from multipart
    └── GcsOperationException.java         Wraps all GCS SDK errors
```

### Layer rules (non-negotiable)

| Layer | Allowed imports | Forbidden |
|---|---|---|
| `controller/` | `service/`, `model/`, Spring MVC, OpenAPI annotations | GCS SDK, exception constructors other than rethrowing |
| `service/` | GCS SDK, `model/`, `exception/`, Spring `@Value` / `@ConfigurationProperties` | Spring MVC types, `MultipartFile` from controller |
| `model/` | Java stdlib, Lombok | Everything else |
| `exception/` | Spring MVC (`@ControllerAdvice`), `model/ErrorResponse` | GCS SDK |

> Note: `MultipartFile` is a Spring type shared by MVC and service layers. The
> controller passes the `MultipartFile` to the service; the service reads
> `getOriginalFilename()`, `getContentType()`, `getSize()`, and `getInputStream()`.
> This is the only Spring MVC type permitted in the service layer.

---

## 3. GcsStorageService — design for extension

`GcsStorageService` is designed once here and extended method-by-method as features
002–005 are implemented. A new service class must never be created.

### Construction

```
@Service
@RequiredArgsConstructor
public class GcsStorageService {

    // Injected via @ConfigurationProperties or @Value
    private final String bucketName;          // gcs.bucket-name
    private final String credentialsPath;     // gcs.credentials-path (may be null → ADC)

    private Storage storageClient;            // com.google.cloud.storage.Storage

    @PostConstruct
    void initStorageClient()                  // builds Storage via StorageOptions
}
```

### Methods (001 scope — others are stubs for 002–005)

| Method | Signature | Feature |
|---|---|---|
| Upload | `UploadResponse uploadFile(MultipartFile file)` | 001 |
| List | *(added in 002)* | 002 |
| Signed URL | *(added in 003)* | 003 |
| Delete | *(added in 004)* | 004 |
| Metadata | *(added in 005)* | 005 |

#### `uploadFile` responsibilities (service layer only)

1. Validate content type against the MIME allowlist — throw `UnsupportedMediaTypeException` if not in list.
2. Validate file size <= 10 MB — throw `FileSizeExceededException` if exceeded.
   (Spring multipart config provides a first-pass size guard; service provides
   a second, definitive guard so business logic is not config-dependent.)
3. Resolve the GCS object name: use `file.getOriginalFilename()`; if an object
   with that name already exists in the bucket, apply the timestamp-suffix strategy
   defined in the design spec.
4. Upload the file bytes to GCS via `BlobInfo` + `Storage.create()`.
5. Build and return an `UploadResponse` with `objectName`, `publicUrl`,
   `contentType`, `sizeBytes`, and `uploadedAt`.
6. Catch all `StorageException` from the SDK and rethrow as `GcsOperationException`.

### Credential initialisation strategy

`StorageOptions` builder is used:

- If `credentialsPath` is non-null and non-empty → load
  `ServiceAccountCredentials.fromStream(FileInputStream(credentialsPath))`.
- If `credentialsPath` is null or empty → call
  `StorageOptions.getDefaultInstance()` (Application Default Credentials).

This keeps credentials out of source code and supports both local dev (ADC via
`gcloud auth application-default login`) and production (service account JSON
mounted via env/secret).

---

## 4. GCS SDK — chosen artifact and version

**Artifact:** `com.google.cloud:google-cloud-storage`
**Version:** `2.40.1`

Rationale recorded in DECISIONS.md (ADR-001). The BOM (`libraries-bom`) approach
was considered but rejected to avoid overriding Spring Boot's dependency management.
A single explicit version declaration is simpler and sufficient for this project.

---

## 5. GlobalExceptionHandler

A single `@ControllerAdvice` class in the `exception/` package intercepts all
unhandled exceptions and maps them to the locked error envelope.

```
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MissingFileException.class)
    ResponseEntity<ErrorResponse> handleMissingFile(...)        → HTTP 400

    @ExceptionHandler(FileSizeExceededException.class)
    ResponseEntity<ErrorResponse> handleFileSizeTooLarge(...)   → HTTP 413

    @ExceptionHandler(UnsupportedMediaTypeException.class)
    ResponseEntity<ErrorResponse> handleUnsupportedType(...)    → HTTP 415

    @ExceptionHandler(GcsOperationException.class)
    ResponseEntity<ErrorResponse> handleGcsError(...)           → HTTP 500

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorResponse> handleSpringMultipartLimit(...)→ HTTP 413
    // Spring throws this before the controller is reached when the
    // multipart limit is exceeded; must be caught here to return a
    // consistent envelope rather than Spring's default error page.

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> handleUnexpected(...)         → HTTP 500
}
```

The `ErrorResponse` model is defined in `model/ErrorResponse.java` and is the
only error shape used by all five features (locked in design-spec.md).

---

## 6. Validation layers

Validation is applied in two layers to provide defence-in-depth and clear separation
of concerns:

| Layer | Mechanism | What it catches |
|---|---|---|
| Spring multipart config | `spring.servlet.multipart.max-file-size=10MB` | Files >10MB before the controller is reached; Spring throws `MaxUploadSizeExceededException` |
| Service layer | Explicit checks in `GcsStorageService.uploadFile()` | File size > 10MB (safety net), MIME type not in allowlist |

MIME type validation lives in the service layer, not in a Spring `@Valid` annotation
or Spring filter, because the allowed-type list is a business rule, not a framework
concern. This also makes it testable in unit tests without an HTTP context.

File size is checked in both layers intentionally:
- Config layer: rejects very large requests efficiently before business code runs.
- Service layer: enforces the business rule programmatically so it cannot be
  accidentally disabled by a config change.

---

## 7. OpenAPI / Springdoc

Every controller method must carry:
- `@Operation(summary = "...", description = "...")`
- `@ApiResponse` for each documented HTTP status code

No changes to `springdoc-openapi-starter-webmvc-ui` version (3.0.2 — already in pom.xml).

---

## 8. application.properties additions

The following properties must be added by Dev (values are placeholders):

```properties
# GCS configuration
gcs.bucket-name=
gcs.credentials-path=

# Multipart limits
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

---

## 9. Test structure (informational — QA owns testing-spec.md)

Unit tests for the service live in
`src/test/java/com/example/file_upload_sdd/001-file-upload/FileUploadServiceTest.java`.
Integration tests targeting the controller live in
`src/test/java/com/example/file_upload_sdd/001-file-upload/FileUploadControllerTest.java`.
These are named here so Dev can create the correct directories; QA specifies what
to test.
