---
feature: File Upload
spec_id: "001"
phase: testing
owner: QA
status: approved
version: "2.0"
entry_criteria:
  - implementation-spec.md status is approved
  - handoffs/001-file-upload-dev-to-qa.md exists
  - ./mvnw test exits 0
exit_criteria:
  - All acceptance criteria evaluated with pass/fail verdict
  - Coverage gaps documented
  - testing-spec.md status set to approved (requires gaps resolved by Dev)
  - handoffs/001-file-upload-qa-to-pm.md created (only when status: approved)
---

# Testing Spec — File Upload (001)

## 1. Test execution summary

### Round 1 (2026-06-05) — DRAFT / Blocked

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Blocked on 3 coverage gaps (AC-001-1 partial, AC-001-5 not covered, AC-001-6 not covered).
One compiler deprecation warning was also present.

### Round 2 (2026-06-05) — APPROVED

**Command:** `./mvnw test`
**Result:** BUILD SUCCESS

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- GcsStorageServiceTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

**Deprecation check:** `./mvnw clean compile test-compile -Dmaven.compiler.showDeprecation=true`
Result: BUILD SUCCESS — zero compiler deprecation warnings.

The ERROR-level log line emitted during `uploadGcsFailure_returns500` is expected behaviour:
`GlobalExceptionHandler` logs `GcsOperationException` cause at ERROR before returning 500.
This is correct per design-spec.md section 3.4.

---

## 2. Acceptance criteria pass/fail table

| AC ID | Criterion | Covered by test(s) | Verdict | Notes |
|-------|-----------|-------------------|---------|-------|
| AC-001-1 | `POST /api/v1/files` with valid JPEG <10 MB returns HTTP 201 with `objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt` in body | `uploadValidFile_returns201` | **PASS** | HTTP 201 asserted. All 5 response fields asserted via `jsonPath`: `objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt`. |
| AC-001-2 | `POST /api/v1/files` with file >10 MB returns HTTP 413 | `uploadFileTooLarge_returns413` | **PASS** | HTTP 413 asserted via `status().isContentTooLarge()` (RFC 9110 aligned). Service-layer exception mock used. No deprecation warnings. |
| AC-001-3 | `POST /api/v1/files` with `.exe` file returns HTTP 415 | `uploadDisallowedMimeType_returns415` | **PASS** | HTTP 415 asserted correctly via `UnsupportedMediaTypeException` mock. |
| AC-001-4 | `POST /api/v1/files` with no `file` field returns HTTP 400 | `uploadMissingFilePart_returns400` | **PASS** | HTTP 400 asserted. Spring's `MissingServletRequestPartException` path exercised. |
| AC-001-5 | Uploading two files with the same name results in two distinct GCS objects (no overwrite) | `uploadFile_noCollision_usesOriginalFilename`, `uploadFile_collision_insertsuuidSuffixBeforeExtension` | **PASS** | Both collision and no-collision branches in `GcsStorageService.uploadFile()` are exercised by `GcsStorageServiceTest`. No-collision: `objectName` equals `"report.pdf"` and `storage.create()` called with original name. Collision: `objectName` matches `report-[0-9a-f]{8}\.pdf` and `storage.create()` called with suffixed name. No real GCS calls — `Storage` client mocked via `@Mock` + `ReflectionTestUtils.setField()`. |
| AC-001-6 | Error responses contain `status`, `message`, and `timestamp` | `uploadMissingFilePart_returns400`, `uploadDisallowedMimeType_returns415`, `uploadFileTooLarge_returns413`, `uploadGcsFailure_returns500` | **PASS** | All four error-path tests assert `$.status` (exact integer value), `$.message` (isNotEmpty), and `$.timestamp` (isNotEmpty) on the response body. |

---

## 3. Additional invariant checks

| Check | Result | Evidence |
|-------|--------|----------|
| `FileController.java` has zero imports from `com.google.cloud.storage.*` | **PASS** | `grep -n "com.google.cloud" FileController.java` returns no output. Layer rule upheld. |
| `exception/` package has zero imports from `com.google.cloud.storage.*` | **PASS** | `grep -rn "com.google.cloud" exception/ model/` returns no output. |
| `model/` package has zero imports from `com.google.cloud.storage.*` | **PASS** | Same grep as above. |
| GCS interactions mocked in controller tests — no real GCS calls | **PASS** | `@MockitoBean GcsStorageService` in `FileUploadControllerTest` mocks all service calls. |
| GCS interactions mocked in service tests — no real GCS calls | **PASS** | `GcsStorageServiceTest` injects mock `Storage` via `ReflectionTestUtils.setField()`. `@PostConstruct` skipped (no Spring context). |
| Spring context loads with blank `gcs.bucket-name` | **PASS** | `FileUploadSddApplicationTests.contextLoads()` passes. |
| All 7 exception-to-HTTP mappings present in `GlobalExceptionHandler` | **PASS** | `MissingFileException` → 400, `MissingServletRequestPartException` → 400, `FileSizeExceededException` → 413, `MaxUploadSizeExceededException` → 413, `UnsupportedMediaTypeException` → 415, `GcsOperationException` → 500, `Exception` (catch-all) → 500. |
| `UploadResponse` fields match design-spec.md | **PASS** | `objectName`, `publicUrl`, `contentType`, `sizeBytes` (long), `uploadedAt` (String ISO-8601) confirmed in `UploadResponse.java`. |
| `ErrorResponse` fields match design-spec.md | **PASS** | `status` (int), `message` (String), `timestamp` (String) confirmed in `ErrorResponse.java`. |
| MIME allowlist matches design-spec.md / FR-001-4 | **PASS** | `ALLOWED_MIME_TYPES` in `GcsStorageService` contains exactly: `image/jpeg`, `image/png`, `image/gif`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`. |
| 10 MB constant correct | **PASS** | `MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024`. |
| UUID collision suffix is 8 hex chars | **PASS** | `UUID.randomUUID().toString().replace("-", "").substring(0, 8)` confirmed in `GcsStorageService.uploadFile()`. |
| `publicUrl` pattern matches design-spec.md | **PASS** | `"https://storage.googleapis.com/" + bucketName + "/" + objectName` confirmed. |
| OpenAPI annotations present on `uploadFile` endpoint | **PASS** | `@Operation` + 5 × `@ApiResponse` (201, 400, 413, 415, 500) confirmed in `FileController.java`. |
| No compiler deprecation warnings | **PASS** | `./mvnw clean compile test-compile -Dmaven.compiler.showDeprecation=true` exits with BUILD SUCCESS and zero warnings. `status().isPayloadTooLarge()` replaced with `status().isContentTooLarge()` (Spring 7.x / RFC 9110). |

---

## 4. Coverage gaps — resolved

All three gaps identified in Round 1 have been closed by Dev in Round 2.

| Gap | Description | Resolution |
|-----|-------------|------------|
| Gap 1 (AC-001-1) | Only `objectName` asserted on 201 response; 4 fields left unchecked | `uploadValidFile_returns201` extended with `jsonPath` assertions for all 5 fields |
| Gap 2 (AC-001-5) | Collision-detection branch in `GcsStorageService` had zero test coverage | New `GcsStorageServiceTest.java` added with two unit tests covering collision and no-collision paths |
| Gap 3 (AC-001-6) | Error body fields `status`, `message`, `timestamp` asserted in no error-path test | All four error-path tests extended with `jsonPath` body assertions |

---

## 5. QA verdict

**Status: APPROVED**

All 6 acceptance criteria pass. 8 tests, 0 failures, 0 errors. No compiler deprecation warnings.
All GCS interactions are mocked — no real GCS calls in the test suite. Production code is
structurally correct and matches the design spec.

Feature 001 (File Upload) is ready for PM sign-off. Handoff created at
`handoffs/001-file-upload-qa-to-pm.md`.
