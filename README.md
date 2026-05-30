# file-upload-sdd

A Spring Boot REST API for managing files in Google Cloud Storage, built as a demonstration of **Spec-Driven Development (SDD)** — a methodology where every feature is fully specified before a single line of code is written.

---

## What this project demonstrates

| Without SDD                                    | With SDD                                                    |
|------------------------------------------------|-------------------------------------------------------------|
| Prompt → code, hope for the best              | Spec approved → code built against known criteria           |
| No record of why something was built           | Every decision in a spec file, permanently                  |
| Tests added if time permits                    | Tests are exit criteria — not optional                      |
| Sessions lose context between conversations    | Knowledge layer gives every session full project context    |

Every feature in this project passes through five gates — **Requirements → Architecture → Design → Implementation → Testing** — before it ships. See [`docs/AGENTIC_ENGINEERING_PLAYBOOK.md`](docs/AGENTIC_ENGINEERING_PLAYBOOK.md) for the full methodology.

---

## Features

| #   | Endpoint                                    | Description                                                     |
|-----|---------------------------------------------|-----------------------------------------------------------------|
| 001 | `POST /api/v1/files`                        | Upload a file to GCS (max 10 MB, allowlisted MIME types)        |
| 002 | `GET /api/v1/files`                         | List all files with optional `contentType` and `prefix` filters |
| 003 | `GET /api/v1/files/{objectName}/url`        | Generate a signed URL for temporary file access (1–60 min)      |
| 004 | `DELETE /api/v1/files/{objectName}`         | Delete a file from the bucket                                   |
| 005 | `GET /api/v1/files/{objectName}/metadata`   | Fetch metadata for a specific file                              |

**Accepted file types:** `image/jpeg`, `image/png`, `image/gif`, `image/webp`, `application/pdf`, `text/plain`, `text/csv`

---

## Tech stack

| Layer         | Technology            | Version      |
|---------------|-----------------------|--------------|
| Language      | Java                  | 21           |
| Framework     | Spring Boot (MVC)     | 4.0.6        |
| Storage       | Google Cloud Storage  | —            |
| API docs      | springdoc-openapi     | 3.0.2        |
| Observability | Micrometer + Brave    | Boot-managed |
| Build         | Maven wrapper         | —            |

---

## Getting started

### Prerequisites
- Java 21
- A GCS bucket and credentials (service account JSON or Application Default Credentials)

### Configuration

Copy the required properties into `src/main/resources/application.properties`:

```properties
gcs.bucket-name=your-bucket-name
gcs.credentials-path=/path/to/service-account.json   # omit to use ADC
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

### Run

```bash
./mvnw spring-boot:run
```

| URL                                                | Description           |
|----------------------------------------------------|-----------------------|
| `http://localhost:8080/swagger-ui/index.html`      | Interactive API docs  |
| `http://localhost:8080/actuator/health`            | Health check          |

### Test

```bash
./mvnw test
```

---

## API reference

### Upload a file
```
POST /api/v1/files
Content-Type: multipart/form-data

field: file  (the file to upload)
```
**201 response:**
```json
{
  "objectName": "report-20260131T103000.pdf",
  "publicUrl": "https://storage.googleapis.com/...",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-31T10:30:00Z"
}
```

### List files
```
GET /api/v1/files?contentType=application/pdf&prefix=report
```
**200 response:**
```json
{
  "files": [ { "objectName": "...", "contentType": "...", "sizeBytes": 0, "uploadedAt": "..." } ],
  "totalCount": 1
}
```

### Get a signed URL
```
GET /api/v1/files/{objectName}/url?expiryMinutes=30
```
**200 response:**
```json
{
  "objectName": "report.pdf",
  "signedUrl": "https://storage.googleapis.com/...",
  "expiresAt": "2026-01-31T11:00:00Z"
}
```

### Delete a file
```
DELETE /api/v1/files/{objectName}
```
**204** on success. **404** if the file does not exist.

### Get file metadata
```
GET /api/v1/files/{objectName}/metadata
```
**200 response:**
```json
{
  "objectName": "report.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-31T10:30:00Z",
  "md5Hash": "abc123",
  "customMetadata": {}
}
```

### Error envelope
All error responses use a consistent shape:
```json
{
  "status": 415,
  "message": "Unsupported file type: application/x-msdownload",
  "timestamp": "2026-01-31T10:30:00Z"
}
```

---

## Project structure

```
file-upload-sdd/
├── ARCHITECTURE.md          Stable technical truth — stack, layer rules, data models
├── DECISIONS.md             ADR log — why specific paths were chosen
├── LEARNINGS.md             Discovered quirks and workarounds
├── CLAUDE.md                Agent context and pipeline status
├── skills/                  Role definitions: orchestrator, pm, architect, dev, qa, business, reviewer
├── handoffs/                Role-transition files + PROTOCOL.md
├── specs/
│   ├── 001-file-upload/     requirements · architecture · design · implementation · testing
│   ├── 002-file-listing/
│   ├── 003-file-download/
│   ├── 004-file-deletion/
│   └── 005-file-metadata/
├── docs/
│   └── AGENTIC_ENGINEERING_PLAYBOOK.md
└── src/
    └── main/java/com/example/file_upload_sdd/
        ├── controller/      REST layer
        ├── service/         GCS logic (GcsStorageService)
        ├── model/           DTOs
        └── exception/       Global error handling
```

---

## Spec pipeline status

| Spec | Feature                    | Req | Arch | Design | Impl | Test |
|------|----------------------------|-----|------|--------|------|------|
| 001  | File Upload                | ✅  | ⬜   | ⬜     | ⬜   | ⬜   |
| 002  | File Listing               | ✅  | ⬜   | ⬜     | ⬜   | ⬜   |
| 003  | File Download / Signed URL | ✅  | ⬜   | ⬜     | ⬜   | ⬜   |
| 004  | File Deletion              | ✅  | ⬜   | ⬜     | ⬜   | ⬜   |
| 005  | File Metadata              | ✅  | ⬜   | ⬜     | ⬜   | ⬜   |

To advance the pipeline, start the orchestrator:
```
/orchestrator
Scan all folders in specs/ and build the status dashboard.
For each feature with a phase ready to advance, present the gate.
Wait for my approval before doing anything.
```
