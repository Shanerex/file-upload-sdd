---
feature: File Listing
spec_id: "002"
phase: requirements
owner: PM
status: approved
version: "1.0"
entry_criteria:
  - 001-file-upload requirements-spec.md is approved (listing depends on upload existing)
exit_criteria:
  - All functional requirements are defined
  - All acceptance criteria are checkboxes with unambiguous pass/fail conditions
  - Out-of-scope boundaries are explicit
  - Handoff 002-file-listing-pm-to-architect.md created
---

# Requirements Spec — File Listing (002)

## Problem
Users need a way to discover what files are stored in the bucket, including metadata
like name, size, upload time, and content type, without downloading the files.

## User stories
- **US-002-1**: As an API consumer, I can GET a list of all files in the bucket so that I can see what has been uploaded.
- **US-002-2**: As an API consumer, I can filter the list by content type so that I can find files of a specific kind.
- **US-002-3**: As an API consumer, I can filter the list by a name prefix so that I can narrow results by filename pattern.

## Functional requirements

| ID | Requirement |
|----|-------------|
| FR-002-1 | The API exposes `GET /api/v1/files` returning a paginated JSON list of all objects in the configured GCS bucket. |
| FR-002-2 | Each item in the list contains: `objectName`, `contentType`, `sizeBytes`, `uploadedAt`. |
| FR-002-3 | The endpoint accepts an optional query parameter `contentType` to filter results to a specific MIME type. |
| FR-002-4 | The endpoint accepts an optional query parameter `prefix` to filter results to objects whose name starts with the given string. |
| FR-002-5 | The response includes a `totalCount` field reflecting the number of items returned (after filtering). |
| FR-002-6 | If the bucket is empty (or no objects match the filter), the API returns HTTP 200 with an empty `files` array and `totalCount: 0`. |
| FR-002-7 | The API returns HTTP 500 with an error envelope if the GCS listing call fails. |

## Acceptance criteria
- [ ] AC-002-1: `GET /api/v1/files` returns HTTP 200 with a `files` array and `totalCount`.
- [ ] AC-002-2: `GET /api/v1/files` on an empty bucket returns `files: []` and `totalCount: 0`.
- [ ] AC-002-3: `GET /api/v1/files?contentType=image/jpeg` returns only JPEG objects.
- [ ] AC-002-4: `GET /api/v1/files?prefix=invoice` returns only objects whose name starts with `invoice`.
- [ ] AC-002-5: Both filters can be combined in the same request.

## Out of scope
- Pagination (page/size parameters) — list all objects up to a reasonable maximum (1000)
- Sorting
- Returning signed/public URLs in the list (use 003-file-download for that)
- Recursive prefix search
