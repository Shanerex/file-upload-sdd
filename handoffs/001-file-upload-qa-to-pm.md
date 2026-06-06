# Handoff: File Upload — QA to PM

| Field | Value |
|---|---|
| Feature # | 001 |
| From | QA |
| To | PM |
| Status | approved — ready for PM sign-off |
| Date | 2026-06-05 |
| Spec file | specs/001-file-upload/testing-spec.md |

## Summary

Feature 001 (File Upload) has passed QA review. All 6 acceptance criteria are covered by
automated tests. The build is clean: 8 tests, 0 failures, 0 errors, 0 compiler warnings.
`testing-spec.md` is set to `status: approved`.

## Test run result (Round 2)

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadControllerTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- GcsStorageServiceTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- FileUploadSddApplicationTests
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Deprecation check: `./mvnw clean compile test-compile -Dmaven.compiler.showDeprecation=true`
→ BUILD SUCCESS, zero warnings.

## Acceptance criteria verdict

| AC ID | Criterion | Verdict |
|-------|-----------|---------|
| AC-001-1 | POST /api/v1/files with valid file returns 201 with all 5 response fields | PASS |
| AC-001-2 | File >10 MB returns 413 | PASS |
| AC-001-3 | Unsupported MIME type returns 415 | PASS |
| AC-001-4 | Missing file field returns 400 | PASS |
| AC-001-5 | Same filename → two distinct GCS objects (UUID suffix on collision) | PASS |
| AC-001-6 | All error responses contain `status`, `message`, `timestamp` in body | PASS |

## Additional invariants confirmed

- Controller layer has zero GCS SDK imports (layer rule upheld)
- All GCS interactions mocked in tests — no real GCS calls
- Spring context loads with blank `gcs.bucket-name`
- All 7 exception-to-HTTP mappings present and correct in `GlobalExceptionHandler`
- MIME allowlist matches FR-001-4 (7 types)
- 10 MB max size constant correct
- UUID collision suffix is exactly 8 hex chars
- OpenAPI annotations present on the upload endpoint

## What changed since Round 1

Three coverage gaps from QA Round 1 were resolved by Dev:

1. **AC-001-1** — `uploadValidFile_returns201` now asserts all 5 response fields
   (`objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt`)
2. **AC-001-5** — New `GcsStorageServiceTest.java` added with two unit tests covering
   both the collision path (UUID suffix) and the no-collision path (original filename)
3. **AC-001-6** — All four error-path tests now assert `$.status`, `$.message`, and
   `$.timestamp` on the response body
4. **Deprecation** — `status().isPayloadTooLarge()` replaced with `status().isContentTooLarge()`
   (Spring 7.x / RFC 9110 alignment)

## PM action required

Review the completed feature against business requirements and approve or reject.
Reference documents:
- `specs/001-file-upload/requirements-spec.md` — accepted business requirements
- `specs/001-file-upload/testing-spec.md` — full QA verdict (status: approved)
- `handoffs/001-file-upload-dev-to-qa-round2.md` — Dev's changes summary

If approved, close Feature 001 and unblock Feature 002 planning.
