# Handoff: File Deletion

| Field | Value |
|---|---|
| Feature # | 004 |
| From | PM |
| To | Architect |
| Status | ready |
| Date | 2026-05-31 |
| Spec file | specs/004-file-deletion/requirements-spec.md |

## Context
Simple destructive operation — remove a GCS object by name. Idempotency is important:
a second delete must return 404, not 500.

## What was done
- requirements-spec.md written and approved

## What the receiving role must do
1. Read `specs/004-file-deletion/requirements-spec.md`
2. Write `architecture-spec.md` and `design-spec.md` for `DELETE /api/v1/files/{objectName}`
3. Document how idempotency is achieved (GCS delete behaviour on missing objects)
4. Create handoff `004-file-deletion-architect-to-dev.md`

## Acceptance criteria
- [ ] design-spec.md defines the DELETE contract and idempotency handling
- [ ] No new service class — extends existing GcsStorageService

## Files to read first
- `specs/004-file-deletion/requirements-spec.md`
- `specs/001-file-upload/architecture-spec.md` (when available)

## Do not change
- requirements-spec.md
