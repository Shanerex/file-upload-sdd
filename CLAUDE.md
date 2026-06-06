# file-upload-sdd — Claude Context

## What this project is
A Spring Boot 4.0.6 / Java 17 REST API demonstrating Spec-Driven Development (SDD).
It exposes five GCS (Google Cloud Storage) file-management features: upload, list, download/signed-URL, delete, and metadata retrieval.
Stage: feature 001 (file upload) SHIPPED at version 0.1.0 on 2026-06-06; features 002-005 pending.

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
├── pom.xml                                        Spring Boot 4.0.6, Java 17, Lombok, springdoc-openapi 3.0.2, google-cloud-storage 2.40.1 — version 0.1.0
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
│       │   ├── FileUploadSddApplication.java      Spring Boot entry point
│       │   ├── controller/
│       │   │   └── FileController.java            POST /api/v1/files — upload endpoint
│       │   ├── service/
│       │   │   └── GcsStorageService.java         All GCS SDK logic — uploadFile()
│       │   ├── model/
│       │   │   ├── UploadResponse.java            201 response shape
│       │   │   ├── ErrorResponse.java             Shared error envelope (all 5 features)
│       │   │   └── GcsProperties.java             @ConfigurationProperties(prefix = "gcs")
│       │   └── exception/
│       │       ├── GlobalExceptionHandler.java    @RestControllerAdvice (all 5 features)
│       │       ├── MissingFileException.java      400
│       │       ├── FileSizeExceededException.java 413
│       │       ├── UnsupportedMediaTypeException.java 415
│       │       └── GcsOperationException.java     500
│       └── resources/
│           └── application.properties             App config (GCS bucket, multipart limits)
└── src/test/
    └── java/com/example/file_upload_sdd/
        ├── FileUploadSddApplicationTests.java     Context-load smoke test
        ├── FileUploadControllerTest.java          @WebMvcTest — 5 controller tests
        └── GcsStorageServiceTest.java             Unit tests — collision-detection (no-collision + collision paths)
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
| 001 | File Upload | **SHIPPED** — all 5 phases approved; shipped 2026-06-06 at v0.1.0 |
| 002 | File Listing | requirements: approved, arch/design/impl/test: pending |
| 003 | File Download / Signed URL | requirements: approved, arch/design/impl/test: pending |
| 004 | File Deletion | requirements: approved, arch/design/impl/test: pending |
| 005 | File Metadata | requirements: approved, arch/design/impl/test: pending |

---

## TODOs (known gaps, not bugs)
- GCS credentials / service account not yet configured in application.properties (values provided at deploy time)
- SpringDoc OpenAPI UI not yet validated end-to-end
- JaCoCo coverage tooling not yet configured (waived for 001; add during feature 002 setup)

## JavaDoc status
All 12 source and test files for Feature 001 carry JavaDoc as of version 0.1.0:
class-level comments on every file; method-level `@param`/`@return`/`@throws` on all public
methods in `FileController` and `GcsStorageService`; scenario comments on every `@Test` method
in `FileUploadControllerTest` and `GcsStorageServiceTest`.

## Architecture decisions recorded (see DECISIONS.md)
- ADR-001: GCS SDK — `com.google.cloud:google-cloud-storage:2.40.1` added to pom.xml
- ADR-002: Error envelope — `{ status, message, timestamp }` used by all 5 features
- ADR-003: Object collision strategy — UUID suffix (first 8 hex chars) on filename before extension
- ADR-004: Java version baseline — Java 17 accepted as official LTS baseline (no Java 21 features in use)

## GCS service layer (established in 001 — binding for all features)
- `GcsStorageService` in `com.example.file_upload_sdd.service` is the SOLE class that imports GCS SDK types
- New GCS operations for features 002–005 are added as methods on this class — no new service classes
- Credential initialisation: non-empty `gcs.credentials-path` → ServiceAccountCredentials; absent/empty → ADC

## Response envelopes (locked in 001 — do not change)
- **Success (upload 201):** `{ objectName, publicUrl, contentType, sizeBytes, uploadedAt }`
- **Error (all features):** `{ status, message, timestamp }`
- Java classes: `model/UploadResponse.java`, `model/ErrorResponse.java`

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
