---
feature: File Upload
spec_id: "001"
phase: implementation
owner: Dev
status: approved
version: "1.0"
entry_criteria:
  - requirements-spec.md status is approved
  - architecture-spec.md status is approved
  - design-spec.md status is approved
  - Architect handoff 001-file-upload-architect-to-dev.md exists
exit_criteria:
  - All source files created per design-spec.md and architecture-spec.md
  - ./mvnw test exits 0
  - implementation-spec.md status set to approved
  - CLAUDE.md updated with new endpoints, classes, and spec status
  - handoffs/001-file-upload-dev-to-qa.md created
---

# Implementation Spec — File Upload (001)

## Files created or modified

### New source files

| File | Package | Purpose |
|---|---|---|
| `src/main/java/com/example/file_upload_sdd/model/UploadResponse.java` | `model` | Lombok `@Data @Builder` — 201 response shape |
| `src/main/java/com/example/file_upload_sdd/model/ErrorResponse.java` | `model` | Lombok `@Data @Builder` — shared error envelope |
| `src/main/java/com/example/file_upload_sdd/model/GcsProperties.java` | `model` | `@Component @ConfigurationProperties(prefix = "gcs")` |
| `src/main/java/com/example/file_upload_sdd/exception/MissingFileException.java` | `exception` | Unchecked — missing/empty file field |
| `src/main/java/com/example/file_upload_sdd/exception/FileSizeExceededException.java` | `exception` | Unchecked — file exceeds 10 MB |
| `src/main/java/com/example/file_upload_sdd/exception/UnsupportedMediaTypeException.java` | `exception` | Unchecked — MIME type not in allowlist |
| `src/main/java/com/example/file_upload_sdd/exception/GcsOperationException.java` | `exception` | Unchecked — wraps GCS SDK errors |
| `src/main/java/com/example/file_upload_sdd/exception/GlobalExceptionHandler.java` | `exception` | `@RestControllerAdvice` — 7 handler methods |
| `src/main/java/com/example/file_upload_sdd/service/GcsStorageService.java` | `service` | `@Service` — all GCS logic, `uploadFile()` method |
| `src/main/java/com/example/file_upload_sdd/controller/FileController.java` | `controller` | `@RestController` — `POST /api/v1/files` |

### New test file

| File | Test count | Description |
|---|---|---|
| `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java` | 5 | `@WebMvcTest` slice — controller + exception handler |

### Modified files

| File | Change |
|---|---|
| `src/main/resources/application.properties` | Added `gcs.bucket-name`, `gcs.credentials-path`, multipart size limits |
| `pom.xml` | Changed `java.version` to 17 (see env note); added `spring-boot-webmvc-test` test dependency |

---

## Key implementation decisions

### 1. @PostConstruct graceful init for missing bucket

`GcsStorageService.initStorageClient()` checks `StringUtils.hasText(bucketName)` before
attempting to build a `Storage` instance. If `bucketName` is blank (as in the default
`application.properties`), the method returns without setting `storage`, allowing the
Spring context to load successfully in test environments. Any call to `uploadFile()` in
that state would fail at runtime on the `storage.get(...)` call — acceptable behaviour
for a demo project where credentials must be explicitly configured before use.

### 2. Java version — 17 vs 21

The dev environment has only Java 17 installed. The Architect specified Java 21 in
`pom.xml`. `java.version` was lowered to 17 to make `./mvnw test` executable. No Java 21
language features (records, sealed classes, pattern matching) were used in this feature's
code, so the change is backward-compatible. The Architect should note this in DECISIONS.md
if Java 21 is required for a future feature.

### 3. Spring Boot 4.x @WebMvcTest relocation

In Spring Boot 4.x, `@WebMvcTest` moved from `org.springframework.boot.test.autoconfigure.web.servlet`
to `org.springframework.boot.webmvc.test.autoconfigure` in a new module:
`spring-boot-webmvc-test`. This module is in the BOM but was not in the original pom.xml.
It was added as a test-scoped dependency to enable the controller slice test.

### 4. MissingServletRequestPartException handler

When the `file` multipart part is absent from the request, Spring MVC throws
`MissingServletRequestPartException` before the controller method is reached.
A dedicated handler was added to `GlobalExceptionHandler` to catch this and return 400
with the standard error envelope — consistent with the `MissingFileException` handler.
This is the same error surface specified in AC-001-4.

### 5. MIME type charset stripping

The service strips `;`-delimited parameters from the Content-Type before checking the
allowlist. Example: `text/plain; charset=UTF-8` → `text/plain`. This satisfies the edge
case defined in design-spec.md section 5.

### 6. UUID collision suffix

`UUID.randomUUID().toString().replace("-", "").substring(0, 8)` — 8 hex chars, ~4 billion
possibilities. Matches ADR-003 and design-spec.md section 4.

---

## Test file

**Location:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`

**Framework:** `@WebMvcTest(FileController.class)` with `@MockitoBean GcsStorageService`

**Test methods (5):**

| Method | Scenario | Expected status |
|---|---|---|
| `uploadValidFile_returns201` | Valid JPEG mock response | 201, objectName in JSON |
| `uploadMissingFilePart_returns400` | No multipart part sent | 400 |
| `uploadDisallowedMimeType_returns415` | Service throws `UnsupportedMediaTypeException` | 415 |
| `uploadFileTooLarge_returns413` | Service throws `FileSizeExceededException` | 413 |
| `uploadGcsFailure_returns500` | Service throws `GcsOperationException` | 500 |

**Also passing:** `FileUploadSddApplicationTests.contextLoads()` — full Spring context load
with blank `gcs.bucket-name` — 1 test method.

**Total test count:** 6 (5 controller slice + 1 context load)

---

## ./mvnw test result

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```
