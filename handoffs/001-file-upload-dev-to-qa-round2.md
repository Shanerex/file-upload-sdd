# Handoff: File Upload — Dev to QA (Round 2)

| Field | Value |
|---|---|
| Feature # | 001 |
| From | Dev |
| To | QA |
| Status | ready for re-review |
| Date | 2026-06-05 |
| Spec file | specs/001-file-upload/testing-spec.md |

## Context

All three coverage gaps identified in `handoffs/001-file-upload-qa-to-dev-blocked.md` have
been resolved. No production source files were modified. The build passes with 8 tests
(up from 6), 0 failures, 0 errors, and no compiler deprecation warnings.

## Changes made

### Gap 1 — AC-001-1 (resolved)
**File:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`
**Test:** `uploadValidFile_returns201`

Added four `jsonPath` assertions alongside the existing `objectName` check:
- `$.publicUrl` → `"https://storage.googleapis.com/test-bucket/test-image.jpg"`
- `$.contentType` → `"image/jpeg"`
- `$.sizeBytes` → `1024`
- `$.uploadedAt` → `"2026-01-31T10:30:45Z"`

### Gap 2 — AC-001-5 (resolved)
**New file:** `src/test/java/com/example/file_upload_sdd/GcsStorageServiceTest.java`

Two unit tests using `@ExtendWith(MockitoExtension.class)` — no Spring context, no real GCS calls:

1. **`uploadFile_noCollision_usesOriginalFilename`** — mocks `storage.get()` to return `null`; asserts `objectName` equals `"report.pdf"` verbatim and that `storage.create()` is called with that exact name.
2. **`uploadFile_collision_insertsuuidSuffixBeforeExtension`** — mocks `storage.get()` to return a non-null `Blob`; asserts `objectName` matches regex `report-[0-9a-f]{8}\.pdf` and that `storage.create()` is called with the suffixed name.

Injection strategy: `GcsStorageService` is manually constructed (`new GcsStorageService(mockProps)`), which skips `@PostConstruct`. The private `storage` field is injected via `ReflectionTestUtils.setField()`.

### Gap 3 — AC-001-6 (resolved)
**File:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`

Added `jsonPath` body assertions (`$.status`, `$.message`, `$.timestamp`) to all four error-path tests:
- `uploadMissingFilePart_returns400` — asserts `$.status = 400`
- `uploadDisallowedMimeType_returns415` — asserts `$.status = 415`
- `uploadFileTooLarge_returns413` — asserts `$.status = 413`
- `uploadGcsFailure_returns500` — asserts `$.status = 500`

### Deprecation fix (non-blocking, resolved)
**File:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`

Replaced `status().isPayloadTooLarge()` with `status().isContentTooLarge()` in
`uploadFileTooLarge_returns413`. The old method was deprecated since Spring 7.0 (which
ships with Spring Boot 4.x) in favour of the RFC 9110-aligned name. Zero functional change.

## Test run result

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- GcsStorageServiceTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

No compiler deprecation warnings (verified with `-Dmaven.compiler.showDeprecation=true`).

## What QA should do

1. Run `./mvnw test` — confirm 8 tests pass, 0 failures.
2. Confirm Gap 1, 2, and 3 are each addressed with new/modified assertions (see above).
3. Confirm no compiler deprecation warnings via `./mvnw clean compile test-compile -Dmaven.compiler.showDeprecation=true`.
4. Update `specs/001-file-upload/testing-spec.md` → `status: approved`.
5. Create `handoffs/001-file-upload-qa-to-pm.md` to advance to PM sign-off.

## Do not change

- Production source files — no bugs were found; all code is correct
- `GlobalExceptionHandler` HTTP status mappings
- `ErrorResponse` field names
- `UploadResponse` field names
- The MIME allowlist or 10 MB constant
