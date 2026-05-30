# Handoff: File Download / Signed URL

| Field | Value |
|---|---|
| Feature # | 003 |
| From | PM |
| To | Architect |
| Status | ready |
| Date | 2026-05-31 |
| Spec file | specs/003-file-download/requirements-spec.md |

## Context
Files are in a private GCS bucket. This feature generates signed URLs for temporary access.
The GCS Java SDK `Storage.signUrl()` method should be the implementation path —
Architect to confirm and document in architecture-spec.md.

## What was done
- requirements-spec.md written and approved
- 15-minute default expiry, 1–60 minute range for the optional override

## What the receiving role must do
1. Read `specs/003-file-download/requirements-spec.md`
2. Write `architecture-spec.md` and `design-spec.md` for `GET /api/v1/files/{objectName}/url`
3. Document the signed-URL approach in an ADR if it involves a non-obvious credential setup
4. Create handoff `003-file-download-architect-to-dev.md`

## Acceptance criteria
- [ ] design-spec.md defines the URL endpoint, `expiryMinutes` query param, and response shape
- [ ] architecture-spec.md notes credential requirements for GCS signed URLs

## Files to read first
- `specs/003-file-download/requirements-spec.md`
- `specs/001-file-upload/architecture-spec.md` (when available)
- `CLAUDE.md`

## Do not change
- requirements-spec.md
