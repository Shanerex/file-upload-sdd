---
feature: File Upload
spec_id: "001"
phase: design
owner: Architect
status: approved
version: "1.0"
entry_criteria:
  - architecture-spec.md status is approved
exit_criteria:
  - POST /api/v1/files contract fully specified
  - Error envelope shape locked
  - Success response shape locked
  - GCS object naming strategy defined
  - All edge cases documented
---

# Design Spec — File Upload (001)

## 1. API contract — POST /api/v1/files

### Overview

| Property | Value |
|---|---|
| HTTP method | `POST` |
| Path | `/api/v1/files` |
| Content-Type | `multipart/form-data` |
| Multipart field name | `file` |
| Success status | `201 Created` |
| Auth required | No |

### Request

```
POST /api/v1/files HTTP/1.1
Content-Type: multipart/form-data; boundary=----FormBoundary

------FormBoundary
Content-Disposition: form-data; name="file"; filename="report.pdf"
Content-Type: application/pdf

<binary file content>
------FormBoundary--
```

- The multipart field name is **`file`** (case-sensitive). Any other field name is ignored.
- The `filename` attribute of the Content-Disposition header is used as the base for the GCS object name.
- If `filename` is absent or empty, the API returns `400 Bad Request`.
- Only one file per request is accepted. Additional parts are ignored.

### Success response — HTTP 201

Content-Type: `application/json`

```json
{
  "objectName": "report-a3f2c1d4.pdf",
  "publicUrl": "https://storage.googleapis.com/{bucket}/{objectName}",
  "contentType": "application/pdf",
  "sizeBytes": 204800,
  "uploadedAt": "2026-01-31T10:30:45Z"
}
```

#### Field definitions

| Field | Type | Description |
|---|---|---|
| `objectName` | string | Final GCS object name (may include UUID suffix — see section 4) |
| `publicUrl` | string | GCS public URL: `https://storage.googleapis.com/{bucket}/{objectName}` |
| `contentType` | string | MIME type as declared in the request (validated against allowlist) |
| `sizeBytes` | long | File size in bytes |
| `uploadedAt` | string (ISO-8601) | UTC timestamp of when the upload completed |

### Java model

```java
// model/UploadResponse.java
@Data
@Builder
public class UploadResponse {
    private String objectName;
    private String publicUrl;
    private String contentType;
    private long sizeBytes;
    private String uploadedAt;   // ISO-8601 UTC string e.g. "2026-01-31T10:30:45Z"
}
```

---

## 2. Error envelope — locked for all 5 features

All error responses across all five features use this shape. It must not be changed
once feature 001 ships.

```json
{
  "status": 400,
  "message": "Human-readable explanation of what went wrong",
  "timestamp": "2026-01-31T10:30:45Z"
}
```

#### Field definitions

| Field | Type | Description |
|---|---|---|
| `status` | int | HTTP status code (mirrors the HTTP response status) |
| `message` | string | Human-readable, non-sensitive explanation. Never exposes stack traces or internal IDs. |
| `timestamp` | string (ISO-8601) | UTC timestamp of when the error occurred |

### Java model

```java
// model/ErrorResponse.java
@Data
@Builder
public class ErrorResponse {
    private int status;
    private String message;
    private String timestamp;   // ISO-8601 UTC string
}
```

---

## 3. Error cases

### 3.1 — File field missing (HTTP 400)

**Trigger:** The `file` multipart field is absent from the request, or the
filename within the field is null/empty.

```json
{
  "status": 400,
  "message": "Required part 'file' is missing or has an empty filename.",
  "timestamp": "2026-01-31T10:30:45Z"
}
```

**Exception class:** `MissingFileException` (unchecked)
**Handler method:** `GlobalExceptionHandler.handleMissingFile()`

### 3.2 — File too large (HTTP 413)

**Trigger:** File size exceeds 10 MB. May be thrown by either the Spring
`MaxUploadSizeExceededException` (config guard) or `FileSizeExceededException`
(service-layer guard).

```json
{
  "status": 413,
  "message": "File size exceeds the maximum allowed limit of 10 MB.",
  "timestamp": "2026-01-31T10:30:45Z"
}
```

**Exception classes:** `FileSizeExceededException`, `MaxUploadSizeExceededException`
**Handler methods:** `GlobalExceptionHandler.handleFileSizeTooLarge()`,
`GlobalExceptionHandler.handleSpringMultipartLimit()`

### 3.3 — Unsupported MIME type (HTTP 415)

**Trigger:** The file's declared Content-Type is not in the allowlist.

Allowed MIME types:
- `image/jpeg`
- `image/png`
- `image/gif`
- `image/webp`
- `application/pdf`
- `text/plain`
- `text/csv`

```json
{
  "status": 415,
  "message": "Unsupported media type 'application/x-msdownload'. Allowed types: image/jpeg, image/png, image/gif, image/webp, application/pdf, text/plain, text/csv.",
  "timestamp": "2026-01-31T10:30:45Z"
}
```

**Exception class:** `UnsupportedMediaTypeException` (unchecked; note: do NOT
extend `org.springframework.web.server.UnsupportedMediaTypeStatusException` —
create a custom class in the `exception/` package)
**Handler method:** `GlobalExceptionHandler.handleUnsupportedType()`

### 3.4 — GCS unavailable (HTTP 500)

**Trigger:** Any `StorageException` from the GCS SDK, or any other unrecoverable
error during the upload operation.

```json
{
  "status": 500,
  "message": "Storage operation failed. Please try again later.",
  "timestamp": "2026-01-31T10:30:45Z"
}
```

The actual underlying error message must be logged at ERROR level but must NOT
be included in the response body.

**Exception class:** `GcsOperationException` (wraps `StorageException`)
**Handler method:** `GlobalExceptionHandler.handleGcsError()`

---

## 4. GCS object naming strategy

### Normal case

Use the original filename verbatim:

```
report.pdf  →  report.pdf
```

### Collision case

If an object with that name already exists in the bucket, insert an 8-character
UUID prefix (first segment of a random UUID) between the base name and extension:

```
Pattern: {basename}-{uuid8}{extension}

report.pdf        →  report-a3f2c1d4.pdf
photo.jpg         →  photo-550e8400.jpg
notes.txt         →  notes-e29b41d4.txt
archive           →  archive-446655440000        (no extension)
```

- The suffix is the first 8 hex characters of a randomly generated `UUID.randomUUID()`,
  giving 4 billion possible values — no same-second collision risk.
- Collision detection: call `Storage.get(bucketName, objectName)` before uploading;
  if the result is non-null, generate the UUID suffix and use it unconditionally
  (no second check — the probability of a second collision is negligible for a demo).
- The response `objectName` always reflects the actual GCS key used.

### No extension

If the original filename has no extension (no `.`), the UUID suffix is appended directly:

```
datafile  →  datafile-a3f2c1d4
```

### Name sanitisation

- Strip path separators (`/`, `\`) from the filename to prevent path traversal in GCS.
- If the sanitised name is empty after stripping, return `400 Bad Request` (same as
  empty filename).

---

## 5. Edge cases

| Case | Behaviour |
|---|---|
| `file` field absent | `400` — `MissingFileException` |
| `filename` is null or empty string | `400` — `MissingFileException` |
| `filename` contains only path separators | `400` — `MissingFileException` (sanitised name becomes empty) |
| File size = 0 bytes | Accepted — zero-byte files are valid |
| File size = exactly 10 MB | Accepted — limit is exclusive (> 10 MB is rejected) |
| File size > 10 MB | `413` — `FileSizeExceededException` |
| Content-Type header missing or null | `415` — treat null as unsupported |
| Content-Type in allowlist but with charset param (e.g. `text/plain; charset=UTF-8`) | Strip parameters and validate base type only; accept if base type is in allowlist |
| Same filename uploaded simultaneously | Both proceed; both collision checks may see no object and both use the original name — negligible risk with UUID suffix strategy |
| GCS not reachable | `500` — `GcsOperationException` |
| GCS bucket does not exist | `500` — `GcsOperationException` with log |
| `gcs.bucket-name` not configured | Application fails to start (`@PostConstruct` guard in `GcsStorageService`) |

---

## 6. Data flow diagram

```
Client
  │
  │  POST /api/v1/files
  │  Content-Type: multipart/form-data
  │  Body: file=<bytes>
  │
  ▼
FileController.uploadFile(MultipartFile file)
  │
  ├── Check: file == null || file.isEmpty() filename?
  │         └─ yes → throw MissingFileException
  │
  ▼
GcsStorageService.uploadFile(MultipartFile file)
  │
  ├── Validate MIME type (allowlist check)
  │         └─ fail → throw UnsupportedMediaTypeException
  │
  ├── Validate file size (<= 10 MB)
  │         └─ fail → throw FileSizeExceededException
  │
  ├── Sanitise filename (strip path separators)
  │         └─ empty → throw MissingFileException
  │
  ├── Check GCS for existing object with same name
  │         └─ exists → apply UUID suffix to name
  │
  ├── Storage.create(BlobInfo, InputStream)
  │         └─ StorageException → throw GcsOperationException
  │
  └── Build UploadResponse(objectName, publicUrl, contentType, sizeBytes, uploadedAt)
        │
        ▼
FileController  →  ResponseEntity<UploadResponse>(HTTP 201)
        │
        ▼
      Client


Error path:
GcsStorageService / FileController  throws custom exception
        │
        ▼
GlobalExceptionHandler (@RestControllerAdvice)
        │
        ├── MissingFileException           → 400
        ├── FileSizeExceededException      → 413
        ├── MaxUploadSizeExceededException → 413
        ├── UnsupportedMediaTypeException  → 415
        ├── GcsOperationException          → 500
        └── Exception (catch-all)          → 500
        │
        ▼
ResponseEntity<ErrorResponse>
        │
        ▼
      Client
```

---

## 7. OpenAPI annotations (FileController)

```java
@Operation(
    summary = "Upload a file",
    description = "Uploads a single file to GCS. Accepted types: image/jpeg, image/png, " +
                  "image/gif, image/webp, application/pdf, text/plain, text/csv. Max size: 10 MB."
)
@ApiResponse(responseCode = "201", description = "File uploaded successfully")
@ApiResponse(responseCode = "400", description = "Missing or empty file field")
@ApiResponse(responseCode = "413", description = "File exceeds 10 MB limit")
@ApiResponse(responseCode = "415", description = "Unsupported MIME type")
@ApiResponse(responseCode = "500", description = "GCS storage error")
```

---

## 8. Constants (to be defined in GcsStorageService or a companion class)

```java
// Allowed MIME types — never hardcode inline strings
private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
    "image/jpeg",
    "image/png",
    "image/gif",
    "image/webp",
    "application/pdf",
    "text/plain",
    "text/csv"
);

private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10 MB
```

---

## 9. `publicUrl` construction

The `publicUrl` field in `UploadResponse` is constructed by the service:

```
https://storage.googleapis.com/{bucketName}/{objectName}
```

This is a standard GCS public URL pattern. The bucket must be configured for
public access separately (outside this application's scope). The URL is returned
regardless of the bucket's actual access policy — it is the canonical GCS object URL.
