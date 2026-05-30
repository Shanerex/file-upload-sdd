---
feature: File Deletion
spec_id: "004"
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
  - Handoff 004-file-deletion-pm-to-architect.md created
---

# Requirements Spec — File Deletion (004)

## Problem
Users need to remove files from the GCS bucket when they are no longer needed.

## User stories
- **US-004-1**: As an API consumer, I can DELETE a specific file from the bucket by its object name so that I can manage storage.
- **US-004-2**: As an API consumer, I receive a clear error if the file I try to delete does not exist.

## Functional requirements

| ID | Requirement |
|----|-------------|
| FR-004-1 | The API exposes `DELETE /api/v1/files/{objectName}` to remove the specified GCS object. |
| FR-004-2 | On successful deletion, the API returns HTTP 204 with no body. |
| FR-004-3 | If the object does not exist, the API returns HTTP 404 with an error envelope. |
| FR-004-4 | The operation is idempotent in the sense that a second DELETE on a previously deleted object returns HTTP 404, not a server error. |
| FR-004-5 | The API returns HTTP 500 with an error envelope if the GCS delete call fails for a reason other than the object not existing. |

## Acceptance criteria
- [ ] AC-004-1: `DELETE /api/v1/files/{objectName}` for an existing object returns HTTP 204.
- [ ] AC-004-2: After deletion, `GET /api/v1/files/{objectName}/url` returns HTTP 404.
- [ ] AC-004-3: `DELETE /api/v1/files/nonexistent.txt` returns HTTP 404 with an error envelope.
- [ ] AC-004-4: Calling DELETE twice on the same object returns 204 then 404 (not 500 on second call).

## Out of scope
- Soft delete / trash / recovery
- Bulk deletion
- Deleting by prefix or content type
