# Decisions

Architecture Decision Record (ADR) for file-upload-sdd.
Records the outcome of technical trade-offs — the "why" behind choices made.
Agents must read this before proposing architectural changes.

---

## Format

```
### ADR-NNN: [Title]
- **Date:** YYYY-MM-DD  |  **Feature:** NNN-name  |  **Status:** accepted | superseded by ADR-NNN
- **Context:** The specific problem or constraint that forced a decision
- **Options considered:**
  1. Option A — [brief description]
  2. Option B — [brief description]
- **Decision:** [Chosen option and the primary reason]
- **Consequences:** [Trade-offs accepted — what gets harder, what gets easier]
```

---

## Decisions

### ADR-001: GCS SDK version
- **Date:** 2026-05-31  |  **Feature:** 001-file-upload  |  **Status:** accepted
- **Context:** The project needs a Java client for Google Cloud Storage. The correct
  artifact group and version must be pinned before any implementation begins, so that
  all five features use the same client and no version drift occurs during the project.
- **Options considered:**
  1. `com.google.cloud:google-cloud-storage:2.40.1` — explicit single-artifact version pin
  2. `com.google.cloud:libraries-bom` (BOM import) — manages all Google Cloud library versions together
  3. `com.google.apis:google-api-services-storage` — lower-level REST client, no typed SDK
- **Decision:** Option 1 — `com.google.cloud:google-cloud-storage:2.40.1`. This is the
  latest stable release of the idiomatic Java client as of mid-2025. A single explicit
  dependency declaration is simpler than importing a BOM, avoids potential conflicts with
  Spring Boot's own dependency management, and is sufficient given that only the storage
  library is needed. The lower-level REST client (option 3) was rejected because it
  requires manual JSON parsing and does not provide the typed `BlobInfo`/`Storage` API.
- **Consequences:**
  - Version upgrade requires a single line change in pom.xml.
  - No BOM means transitive dependency versions for other Google Cloud libraries are not
    managed — acceptable because no other Google Cloud libraries are in scope.
  - The `StorageOptions`, `BlobInfo`, `BlobId`, and `Storage` types from this artifact
    are confined to `GcsStorageService` — upgrading the SDK version requires changes
    only in that one class.

---

### ADR-002: API error envelope shape
- **Date:** 2026-05-31  |  **Feature:** 001-file-upload  |  **Status:** accepted
- **Context:** All five features must return errors in a consistent JSON shape so that
  API consumers can parse errors uniformly. The shape must be decided in feature 001
  and never changed. The shape must also be simple enough to construct in a
  `@ControllerAdvice` without external libraries.
- **Options considered:**
  1. `{ status, message, timestamp }` — minimal, self-describing, timestamp for correlation
  2. `{ error, description, code }` — Spring Boot default-style shape
  3. `{ errors: [ { field, message } ] }` — validation-focused array shape (common in form APIs)
  4. RFC 7807 Problem Details `{ type, title, status, detail, instance }` — IETF standard
- **Decision:** Option 1 — `{ status, message, timestamp }`. This shape directly mirrors
  the requirements spec (FR-001-8 and AC-001-6 explicitly list these three fields).
  It is minimal, requires no external libraries, and is trivially parseable by any HTTP
  client. RFC 7807 (option 4) was considered but rejected because it introduces a
  `Content-Type: application/problem+json` header concern and additional fields that
  add complexity without benefit for a demo project.
- **Consequences:**
  - All five features use `model/ErrorResponse.java` with these exact three fields.
  - The shape is locked — adding fields later would be a breaking API change.
  - Error responses do not include a per-field validation array; if field-level validation
    is needed in future, the `message` field carries free-form text describing the problem.

---

### ADR-003: GCS object collision strategy (same filename)
- **Date:** 2026-05-31  |  **Feature:** 001-file-upload  |  **Status:** accepted
- **Context:** FR-001-6 and AC-001-5 require that uploading two files with the same
  name results in two distinct GCS objects — no silent overwrites. A strategy to
  generate unique names on collision must be chosen and applied consistently.
- **Options considered:**
  1. **Timestamp suffix** — append `-yyyyMMdd'T'HHmmss` before the file extension on collision
  2. **UUID suffix** — append first 8 hex chars of a random UUID on collision (e.g. `report-a3f2c1d4.pdf`)
  3. **Reject on collision** — return `409 Conflict` if an object with the same name exists
  4. **Sequential counter** — append `(1)`, `(2)` etc. (requires iterating GCS objects)
- **Decision:** Option 2 — UUID suffix. Human stakeholder selected UUID over timestamp
  after review because timestamp suffix has a same-second collision window where two
  uploads of the same file within one UTC second would produce identical names and the
  second would silently overwrite the first. UUID suffix uses `UUID.randomUUID()` first-8-chars,
  giving ~4 billion possible values per filename, making same-name collision negligible
  without requiring any clock synchronisation. Reject-on-collision (option 3) fails AC-001-5.
  Sequential counters (option 4) require listing objects and are expensive for large buckets.
- **Consequences:**
  - Object names on collision are not human-interpretable as upload times, but the
    `uploadedAt` field in the response carries that information anyway.
  - The collision check still requires one `Storage.get()` call before every upload (one
    extra network round-trip). Acceptable for a demo/SDD showcase.
  - `UUID.randomUUID()` is available in standard Java — no extra dependency required.
  - The `objectName` in the success response always reflects the actual GCS key used.

---

### ADR-004: Java version baseline
- **Date:** 2026-06-01  |  **Feature:** 001-file-upload  |  **Status:** accepted
- **Context:** `pom.xml` was initialised with `java.version=21`. During feature 001 implementation the dev environment only had JDK 17 available, requiring a version downgrade to run `./mvnw test`. The project was reviewed and no Java 21 language features are required.
- **Options considered:**
  1. **Accept Java 17** — lower `java.version` to 17, update ARCHITECTURE.md, proceed
  2. **Restore Java 21** — install JDK 21 on the dev machine, keep original intent
- **Decision:** Option 1 — Java 17. Human stakeholder explicitly accepted Java 17 as the official baseline. Java 17 is a current LTS release supported by Spring Boot 4.x. No Java 21-only features (virtual threads, record patterns, sequenced collections) are in use.
- **Consequences:**
  - All future features must target Java 17 compatibility.
  - Java 21 language features (virtual threads, unnamed patterns, etc.) are not available.
  - `pom.xml` `java.version` remains `17`.
