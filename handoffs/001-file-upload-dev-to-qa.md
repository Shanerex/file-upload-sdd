# Handoff: File Upload

| Field | Value |
|---|---|
| Feature # | 001 |
| From | Dev |
| To | QA |
| Status | ready |
| Date | 2026-06-01 |
| Spec file | specs/001-file-upload/implementation-spec.md |

## Context

Feature 001 (File Upload) is the first deliverable in the five-feature pipeline.
It establishes the foundational infrastructure reused by all features:
`GcsStorageService`, `GlobalExceptionHandler`, and both response envelopes
(`UploadResponse`, `ErrorResponse`). All code is new — there is no existing feature
code to regress.

## What was built

- `POST /api/v1/files` endpoint accepting `multipart/form-data` with a `file` field
- `GcsStorageService.uploadFile()` with full validation, collision handling, and GCS upload
- `GlobalExceptionHandler` with 7 exception-to-HTTP mappings covering all documented error cases
- All model, service, controller, and exception classes as specified in architecture-spec.md
- `application.properties` updated with `gcs.*` and multipart config
- `pom.xml` updated: `java.version` lowered to 17 (see note below); `spring-boot-webmvc-test` added as test dependency

## Test results (`./mvnw test`)

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0  — FileUploadControllerTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0  — FileUploadSddApplicationTests
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Files created or modified

**New production files:**
- `src/main/java/com/example/file_upload_sdd/model/UploadResponse.java`
- `src/main/java/com/example/file_upload_sdd/model/ErrorResponse.java`
- `src/main/java/com/example/file_upload_sdd/model/GcsProperties.java`
- `src/main/java/com/example/file_upload_sdd/exception/MissingFileException.java`
- `src/main/java/com/example/file_upload_sdd/exception/FileSizeExceededException.java`
- `src/main/java/com/example/file_upload_sdd/exception/UnsupportedMediaTypeException.java`
- `src/main/java/com/example/file_upload_sdd/exception/GcsOperationException.java`
- `src/main/java/com/example/file_upload_sdd/exception/GlobalExceptionHandler.java`
- `src/main/java/com/example/file_upload_sdd/service/GcsStorageService.java`
- `src/main/java/com/example/file_upload_sdd/controller/FileController.java`

**New test file:**
- `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`

**Modified files:**
- `src/main/resources/application.properties` — added `gcs.*` and multipart properties
- `pom.xml` — `java.version` changed 21→17; `spring-boot-webmvc-test` dependency added

**New spec and handoff files:**
- `specs/001-file-upload/implementation-spec.md`
- `CLAUDE.md` — updated spec status, file tree, TODOs

## What QA must verify

1. **AC-001-1:** `POST /api/v1/files` with a valid JPEG < 10 MB returns HTTP 201 with
   all five fields: `objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt`.

2. **AC-001-2:** `POST /api/v1/files` with a file > 10 MB returns HTTP 413 with
   `{ status: 413, message: "...", timestamp: "..." }`.

3. **AC-001-3:** `POST /api/v1/files` with a `.exe` file (MIME `application/x-msdownload`)
   returns HTTP 415 with the error envelope.

4. **AC-001-4:** `POST /api/v1/files` with no `file` field returns HTTP 400 with
   the error envelope.

5. **AC-001-5:** Two uploads of the same filename produce two distinct GCS objects — the
   second response `objectName` includes an 8-char UUID suffix.

6. **AC-001-6:** All error responses contain `status`, `message`, and `timestamp`.

7. **Layer invariant:** Confirm `FileController.java` has zero imports from `com.google.cloud.storage.*`.

8. **OpenAPI:** Swagger UI at `/swagger-ui/index.html` shows `POST /api/v1/files` with
   all 5 documented response codes.

## Important notes for QA

- The controller test suite uses `@WebMvcTest` + `@MockitoBean` — it mocks `GcsStorageService`.
  QA's `testing-spec.md` may specify additional integration tests against a real or stubbed
  GCS bucket, but that requires credentials to be configured.
- The `@PostConstruct` in `GcsStorageService` is guarded: if `gcs.bucket-name` is blank,
  the storage client is not initialised. Any full end-to-end test requires a real or
  emulated GCS bucket and credentials.
- The `handleGeneral(Exception.class)` catch-all handler in `GlobalExceptionHandler` will
  capture any exception not explicitly mapped. QA should note whether the catch-all fires
  unexpectedly in any test scenario.

## Do not change

- `GlobalExceptionHandler` HTTP status mappings
- `ErrorResponse` field names (`status`, `message`, `timestamp`) — locked by ADR-002
- `UploadResponse` field names — locked by design-spec.md
- The MIME allowlist in `GcsStorageService`
- The 10 MB constant in `GcsStorageService`
- `FileUploadSddApplication.java`
