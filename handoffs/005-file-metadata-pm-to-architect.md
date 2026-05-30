# Handoff: File Metadata

| Field | Value |
|---|---|
| Feature # | 005 |
| From | PM |
| To | Architect |
| Status | ready |
| Date | 2026-05-31 |
| Spec file | specs/005-file-metadata/requirements-spec.md |

## Context
Read-only metadata retrieval from GCS. Uses GCS `BlobInfo` / `Blob` object properties.
No mutations. Simplest feature in the set.

## What was done
- requirements-spec.md written and approved

## What the receiving role must do
1. Read `specs/005-file-metadata/requirements-spec.md`
2. Write `architecture-spec.md` and `design-spec.md` for `GET /api/v1/files/{objectName}/metadata`
3. Create handoff `005-file-metadata-architect-to-dev.md`

## Acceptance criteria
- [ ] design-spec.md defines response shape including `customMetadata` as a map
- [ ] No new service class — extends existing GcsStorageService

## Files to read first
- `specs/005-file-metadata/requirements-spec.md`
- `specs/001-file-upload/architecture-spec.md` (when available)

## Do not change
- requirements-spec.md
