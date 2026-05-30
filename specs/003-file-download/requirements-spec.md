---
feature: File Download / Signed URL
spec_id: "003"
phase: requirements
owner: PM
status: approved
version: "1.0"
entry_criteria:
  - 001-file-upload requirements-spec.md is approved
exit_criteria:
  - All functional requirements are defined
  - All acceptance criteria have unambiguous pass/fail conditions
  - Out-of-scope boundaries are explicit
  - Handoff 003-file-download-pm-to-architect.md created
---

# Requirements Spec — File Download / Signed URL (003)

## Problem
Uploaded files live in a private GCS bucket. Users need a secure, time-limited URL
to access or share a specific file without making the bucket public.

## User stories
- **US-003-1**: As an API consumer, I can GET a signed URL for a specific file so that I can share or access it temporarily.
- **US-003-2**: As an API consumer, I receive a clear error if the requested file does not exist in the bucket.

## Functional requirements

| ID | Requirement |
|----|-------------|
| FR-003-1 | The API exposes `GET /api/v1/files/{objectName}/url` returning a signed URL for the specified GCS object. |
| FR-003-2 | The signed URL is valid for 15 minutes from the time of generation. |
| FR-003-3 | The response body contains: `objectName`, `signedUrl`, `expiresAt` (ISO-8601 timestamp). |
| FR-003-4 | If the object does not exist in the bucket, the API returns HTTP 404 with an error envelope. |
| FR-003-5 | The endpoint accepts an optional query parameter `expiryMinutes` (integer, 1–60) to override the default 15-minute expiry. Values outside the range are rejected with HTTP 400. |
| FR-003-6 | The API returns HTTP 500 with an error envelope if the GCS signed-URL generation fails. |

## Acceptance criteria
- [ ] AC-003-1: `GET /api/v1/files/{objectName}/url` for an existing object returns HTTP 200 with `signedUrl` and `expiresAt`.
- [ ] AC-003-2: The `expiresAt` timestamp is approximately 15 minutes after the request time.
- [ ] AC-003-3: `GET /api/v1/files/nonexistent.txt/url` returns HTTP 404.
- [ ] AC-003-4: `GET /api/v1/files/{objectName}/url?expiryMinutes=30` returns a URL expiring in ~30 minutes.
- [ ] AC-003-5: `GET /api/v1/files/{objectName}/url?expiryMinutes=0` returns HTTP 400.
- [ ] AC-003-6: `GET /api/v1/files/{objectName}/url?expiryMinutes=61` returns HTTP 400.

## Out of scope
- Serving the file content directly through the API (streaming/proxy)
- Download count tracking
- Revocation of signed URLs before expiry
