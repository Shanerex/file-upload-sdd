# file-upload-sdd — Claude Context

## What this project is
A Spring Boot 4.0.6 / Java 21 REST API demonstrating Spec-Driven Development (SDD).
It exposes five GCS (Google Cloud Storage) file-management features: upload, list, download/signed-URL, delete, and metadata retrieval.
Stage: greenfield — skeleton only, no features implemented yet.

## What this project is NOT
- Not a frontend or UI application
- Not a multi-tenant or auth-gated service (no user authentication in scope)
- Not a database-backed application (GCS is the sole persistence layer)
- Not a production system (demo / SDD showcase)

---

## Knowledge layer

Three files that every agent session must read before starting work:

| File | When to read | Purpose |
|---|---|---|
| `ARCHITECTURE.md` | Always — read at session start | Stable technical truth: stack, layer rules, data models, prohibited choices, API surface |
| `DECISIONS.md` | Before any architectural or design work | ADR log: why specific paths were chosen over alternatives; do not re-litigate closed decisions |
| `LEARNINGS.md` | Before implementing or testing a feature | Discovered quirks, workarounds, and environment gotchas from previous work |

**Update rules:**
- `ARCHITECTURE.md` — Architect updates when a structural decision changes the system layout, data models, or communication flow
- `DECISIONS.md` — Architect updates when a significant trade-off is made (GCS SDK choice, envelope shape, credential strategy, etc.)
- `LEARNINGS.md` — Dev or QA updates when a non-obvious problem is solved or a workaround is introduced

---

## File tree

```
file-upload-sdd/
├── CLAUDE.md                                      This file
├── ARCHITECTURE.md                                Stable technical truth — read at every session start
├── DECISIONS.md                                   ADR log — read before architectural/design work
├── LEARNINGS.md                                   Discovered quirks and workarounds — read before implementing
├── pom.xml                                        Spring Boot 4.0.6, Java 21, Lombok, springdoc-openapi 3.0.2
├── .claude/commands/                              Claude Code skills: /pm /qa /business /reviewer (+ /orchestrator /architect /dev once unblocked)
├── skills/                                        Source-of-truth role definitions (mirrored as .claude/commands/)
├── handoffs/                                      Role-transition handoff files + PROTOCOL.md
├── specs/                                         One folder per feature, five spec files each
├── docs/
│   ├── AGENTIC_ENGINEERING_PLAYBOOK.md            SDD methodology reference
│   └── adr/                                       Architecture Decision Records (linked from DECISIONS.md)
├── src/
│   └── main/
│       ├── java/com/example/file_upload_sdd/
│       │   └── FileUploadSddApplication.java      Spring Boot entry point
│       └── resources/
│           └── application.properties             App config (GCS bucket, size limits)
└── src/test/
    └── java/com/example/file_upload_sdd/
        └── FileUploadSddApplicationTests.java     Context-load smoke test
```

## Agentic engineering structure
This project uses a spec-driven, role-based pipeline. Roles are available as skills (e.g. `/orchestrator`, `/pm`).

To start the orchestrator:
```
/orchestrator
Scan all folders in specs/ and build the status dashboard.
For each feature with a phase ready to advance, present the gate.
Wait for my approval before doing anything.
```

---

## Key invariants — do not break these
1. No feature may be implemented before its `requirements-spec.md`, `architecture-spec.md`, and `design-spec.md` are all `status: approved`.
2. No feature ships without a passing test suite and an approved `testing-spec.md`.
3. Max upload size is 10 MB — enforced at the API boundary, not just in config.
4. Only these MIME types are accepted: `image/jpeg`, `image/png`, `image/gif`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`.
5. Every GCS operation is wrapped in a service layer — controllers must not call GCS directly.
6. `CLAUDE.md` must be updated at the close of every pipeline phase.

---

## Implemented specs

| Spec ID | Feature | Status |
|---------|---------|--------|
| 001 | File Upload | requirements: approved, arch/design/impl/test: pending |
| 002 | File Listing | requirements: approved, arch/design/impl/test: pending |
| 003 | File Download / Signed URL | requirements: approved, arch/design/impl/test: pending |
| 004 | File Deletion | requirements: approved, arch/design/impl/test: pending |
| 005 | File Metadata | requirements: approved, arch/design/impl/test: pending |

---

## TODOs (known gaps, not bugs)
- GCS credentials / service account not yet configured in application.properties
- `google-cloud-storage` Maven dependency not yet added to pom.xml (Architect to decide version)
- SpringDoc OpenAPI UI not yet validated end-to-end
- No global exception handler yet — needed before any feature ships

---

## Running locally
```bash
./mvnw spring-boot:run
# Swagger UI: http://localhost:8080/swagger-ui/index.html
# Actuator:   http://localhost:8080/actuator/health
```

## Environment variables / properties
| Variable | Required | Default | Notes |
|---|---|---|---|
| `gcs.bucket-name` | Yes | — | GCS bucket to read/write |
| `gcs.credentials-path` | No | ADC | Path to service account JSON; falls back to Application Default Credentials |
| `spring.servlet.multipart.max-file-size` | Yes | 10MB | Enforced by Spring multipart |
| `spring.servlet.multipart.max-request-size` | Yes | 10MB | Enforced by Spring multipart |
