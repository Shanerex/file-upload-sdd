# Handoff: File Upload — QA Blocked

| Field | Value |
|---|---|
| Feature # | 001 |
| From | QA |
| To | Dev |
| Status | blocked |
| Date | 2026-06-05 |
| Spec file | specs/001-file-upload/testing-spec.md |

## Context

QA has reviewed the Feature 001 (File Upload) implementation. The build passes (`./mvnw test`
exits 0, 6 tests green). All production code is structurally correct and matches the design
spec. However, three acceptance criteria are not adequately covered by automated tests.
Feature 001 cannot advance to PM sign-off until these gaps are closed.

## Test run result

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Blocking gaps (Dev must fix all three)

### Gap 1 — AC-001-1: 4 of 5 success-response fields not asserted (Medium)

**File:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`
**Test:** `uploadValidFile_returns201`

The test asserts HTTP 201 and `$.objectName` only. The mock response already includes all
five fields. Add four more `jsonPath` assertions:

```java
.andExpect(jsonPath("$.publicUrl").value("https://storage.googleapis.com/test-bucket/test-image.jpg"))
.andExpect(jsonPath("$.contentType").value("image/jpeg"))
.andExpect(jsonPath("$.sizeBytes").value(1024))
.andExpect(jsonPath("$.uploadedAt").value("2026-01-31T10:30:45Z"))
```

### Gap 2 — AC-001-5: Collision-detection logic in GcsStorageService not tested (High)

**No existing test file covers this.** A new test class is required:
`src/test/java/com/example/file_upload_sdd/GcsStorageServiceTest.java`

The collision branch in `GcsStorageService.uploadFile()` (lines 99–112) calls
`storage.get(bucketName, objectName)`. If it returns non-null, a UUID suffix is applied.
This path has zero coverage.

Required tests:
1. **Collision case:** Mock `Storage.get()` to return a non-null `Blob`. Call
   `uploadFile()` with a file named `report.pdf`. Assert the returned `objectName`
   matches the regex `report-[0-9a-f]{8}\.pdf`. Assert `storage.create()` is called
   with the suffixed name.
2. **No-collision case:** Mock `Storage.get()` to return `null`. Assert the returned
   `objectName` equals the original filename verbatim.

Note: `GcsStorageService` uses `@RequiredArgsConstructor` — inject a mock `GcsProperties`
and mock the `Storage` field directly (it is package-private in the current implementation).
You may need to use `ReflectionTestUtils.setField()` or add a package-private setter to
inject the mock `Storage` instance.

### Gap 3 — AC-001-6: Error envelope body fields not asserted in any error-path test (Medium)

**File:** `src/test/java/com/example/file_upload_sdd/FileUploadControllerTest.java`

All four error tests check only the HTTP status. Add `jsonPath` body assertions to each:

**`uploadMissingFilePart_returns400`:**
```java
.andExpect(jsonPath("$.status").value(400))
.andExpect(jsonPath("$.message").isNotEmpty())
.andExpect(jsonPath("$.timestamp").isNotEmpty())
```

**`uploadDisallowedMimeType_returns415`:**
```java
.andExpect(jsonPath("$.status").value(415))
.andExpect(jsonPath("$.message").isNotEmpty())
.andExpect(jsonPath("$.timestamp").isNotEmpty())
```

**`uploadFileTooLarge_returns413`:**
```java
.andExpect(jsonPath("$.status").value(413))
.andExpect(jsonPath("$.message").isNotEmpty())
.andExpect(jsonPath("$.timestamp").isNotEmpty())
```

**`uploadGcsFailure_returns500`:**
```java
.andExpect(jsonPath("$.status").value(500))
.andExpect(jsonPath("$.message").isNotEmpty())
.andExpect(jsonPath("$.timestamp").isNotEmpty())
```

## Additional non-blocking item (clean up when convenient)

**Compiler deprecation warning:** `FileUploadControllerTest.java uses or overrides a
deprecated API`. Run `./mvnw test` with `-Xlint:deprecation` compiler arg to identify
the offending call site and migrate to the non-deprecated alternative. Does not cause
test failure but should be resolved before feature ships.

## What QA will do after Dev fixes

1. Re-run `./mvnw test` — confirm all tests still pass and no regressions.
2. Confirm each of the three gaps is addressed with new/modified assertions.
3. Update `specs/001-file-upload/testing-spec.md` → `status: approved`.
4. Create `handoffs/001-file-upload-qa-to-pm.md`.

## Do not change

- Production source files — no bugs were found; all code is correct
- `GlobalExceptionHandler` HTTP status mappings
- `ErrorResponse` field names
- `UploadResponse` field names
- The MIME allowlist or 10 MB constant
