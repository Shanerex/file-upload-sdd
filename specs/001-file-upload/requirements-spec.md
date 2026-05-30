---
feature: File Upload
spec_id: "001"
phase: requirements
owner: PM
status: approved
version: "1.0"
entry_criteria:
  - Business handoff 001-file-upload-business-to-pm.md exists
  - GCS bucket name is known
exit_criteria:
  - All functional requirements listed below are defined
  - All acceptance criteria are checkboxes with unambiguous pass/fail conditions
  - Out-of-scope boundaries are explicit
  - Handoff 001-file-upload-pm-to-architect.md created
---

# Requirements Spec — File Upload (001)

## Problem
Users need a single REST endpoint to upload a file to a GCS bucket and receive a
URL they can use to access or share that file.

## User stories
- **US-001-1**: As an API consumer, I can POST a file to the API and receive back the GCS object URL so that I can reference the file later.
- **US-001-2**: As an API consumer, I receive a clear error if my file exceeds 10 MB so that I understand why the upload was rejected.
- **US-001-3**: As an API consumer, I receive a clear error if my file's MIME type is not supported so that I understand why the upload was rejected.

## Functional requirements

| ID | Requirement |
|----|-------------|
| FR-001-1 | The API exposes `POST /api/v1/files` accepting `multipart/form-data` with a single field named `file`. |
| FR-001-2 | The API stores the uploaded file in the configured GCS bucket. |
| FR-001-3 | The API enforces a maximum file size of 10 MB; files exceeding this limit are rejected with HTTP 413. |
| FR-001-4 | The API enforces an allowed MIME type list: `image/jpeg`, `image/png`, `image/gif`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`. Files with other types are rejected with HTTP 415. |
| FR-001-5 | On success, the API returns HTTP 201 with a JSON body containing at minimum: `objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt`. |
| FR-001-6 | The GCS object name is derived from the original filename. If an object with the same name already exists, the API appends a timestamp to avoid collision. |
| FR-001-7 | The API returns HTTP 400 if the `file` field is missing from the request. |
| FR-001-8 | All upload failures return a consistent JSON error envelope with `status`, `message`, and `timestamp` fields. |

## Acceptance criteria
- [ ] AC-001-1: `POST /api/v1/files` with a valid JPEG under 10 MB returns HTTP 201 with `objectName`, `publicUrl`, `contentType`, `sizeBytes`, `uploadedAt` in the body.
- [ ] AC-001-2: `POST /api/v1/files` with a file larger than 10 MB returns HTTP 413.
- [ ] AC-001-3: `POST /api/v1/files` with a `.exe` file returns HTTP 415.
- [ ] AC-001-4: `POST /api/v1/files` with no `file` field returns HTTP 400.
- [ ] AC-001-5: Uploading two files with the same name results in two distinct GCS objects (no overwrite).
- [ ] AC-001-6: Error responses contain `status`, `message`, and `timestamp`.

## Out of scope
- User authentication / authorization
- Multi-file upload in a single request
- Progress tracking or resumable uploads
- Virus scanning
- Custom GCS object naming by the caller
