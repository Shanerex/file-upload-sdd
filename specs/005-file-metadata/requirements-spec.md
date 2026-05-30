---
feature: File Metadata
spec_id: "005"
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
  - Handoff 005-file-metadata-pm-to-architect.md created
---

# Requirements Spec — File Metadata (005)

## Problem
Users need to retrieve detailed metadata for a specific file without downloading it or
generating a signed URL — useful for checking properties before performing further operations.

## User stories
- **US-005-1**: As an API consumer, I can GET the metadata for a specific file so that I can inspect its properties without downloading it.
- **US-005-2**: As an API consumer, I receive a clear error if the file I request metadata for does not exist.

## Functional requirements

| ID | Requirement |
|----|-------------|
| FR-005-1 | The API exposes `GET /api/v1/files/{objectName}/metadata` returning metadata for the specified GCS object. |
| FR-005-2 | The response body contains: `objectName`, `contentType`, `sizeBytes`, `uploadedAt`, `md5Hash` (if available from GCS), `customMetadata` (map of custom GCS object metadata, may be empty). |
| FR-005-3 | If the object does not exist, the API returns HTTP 404 with an error envelope. |
| FR-005-4 | The API returns HTTP 500 with an error envelope if the GCS metadata fetch fails. |

## Acceptance criteria
- [ ] AC-005-1: `GET /api/v1/files/{objectName}/metadata` for an existing object returns HTTP 200 with all required fields.
- [ ] AC-005-2: The `sizeBytes` value matches the actual size of the uploaded file.
- [ ] AC-005-3: `GET /api/v1/files/nonexistent.txt/metadata` returns HTTP 404 with an error envelope.
- [ ] AC-005-4: `customMetadata` is present in the response (empty map `{}` is acceptable if no custom metadata was set).

## Out of scope
- Writing / updating custom metadata via this endpoint
- Returning EXIF data for images
- Checksum algorithms beyond MD5 (GCS native)
