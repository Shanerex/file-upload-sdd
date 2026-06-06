# Learnings

Historical reference of technical discoveries, quirks, and constraints encountered
during execution. Update this file whenever a non-obvious problem is solved or a
workaround is introduced. Agents should read this before implementing a feature.

---

## Format

Each entry follows this structure:

```
### [Short title]
- **Discovered:** YYYY-MM-DD  |  **Feature:** NNN-name
- **Problem:** What broke or surprised us
- **Cause:** Why it happened
- **Workaround / fix:** What was done
- **Watch out for:** What to check if this area is touched again
```

---

## Entries

### Spring Boot 4.x: @WebMvcTest moved to new module
- **Discovered:** 2026-06-01  |  **Feature:** 001-file-upload
- **Problem:** `@WebMvcTest` import from `org.springframework.boot.test.autoconfigure.web.servlet` did not resolve — package does not exist in Spring Boot 4.0.6's `spring-boot-test-autoconfigure` jar.
- **Cause:** Spring Boot 4.x restructured test slices. `@WebMvcTest` moved to a new artifact (`spring-boot-webmvc-test`) and a new package (`org.springframework.boot.webmvc.test.autoconfigure`).
- **Workaround / fix:** Added `spring-boot-webmvc-test` as a `test`-scoped dependency in `pom.xml` (no version needed — managed by Boot BOM). Updated import in `FileUploadControllerTest.java`.
- **Watch out for:** All future features using `@WebMvcTest` must use the new import path: `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`. The dependency is already in pom.xml.

### Spring Boot 4.x: MissingServletRequestPartException not auto-mapped to 400
- **Discovered:** 2026-06-01  |  **Feature:** 001-file-upload
- **Problem:** When the multipart `file` part is absent, Spring throws `MissingServletRequestPartException`. Without an explicit handler, the `catch-all Exception` handler in `GlobalExceptionHandler` returned 500 instead of 400.
- **Cause:** `MissingServletRequestPartException` is not handled by Spring's default MVC error resolution when using `@RestControllerAdvice` in Boot 4.x.
- **Workaround / fix:** Added an explicit `@ExceptionHandler(MissingServletRequestPartException.class)` handler to `GlobalExceptionHandler` returning 400 with the standard error envelope.
- **Watch out for:** If any future feature introduces new multipart fields, check that their "missing part" case is covered by this handler or a dedicated handler.

### Dev environment: Java 17 only — pom.xml lowered from 21 to 17
- **Discovered:** 2026-06-01  |  **Feature:** 001-file-upload
- **Problem:** `./mvnw test` failed immediately with `error: release version 21 not supported`. Only Java 17 is installed on the dev machine.
- **Cause:** pom.xml had `<java.version>21</java.version>`. The available JDK is 17.0.3.1.
- **Workaround / fix:** Changed `java.version` to `17` in pom.xml. No Java 21 language features were used in feature 001's implementation.
- **Watch out for:** If any future feature requires Java 21 language features (records, sealed classes, pattern matching, virtual threads), the Architect must upgrade the JDK on the dev machine and restore `java.version` to 21.

### QA: error-path tests asserting HTTP status only — body fields left unchecked
- **Discovered:** 2026-06-05  |  **Feature:** 001-file-upload
- **Problem:** All four error-path controller tests (`400`, `413`, `415`, `500`) asserted only the HTTP status code. The `status`, `message`, and `timestamp` fields of `ErrorResponse` were never verified by any test, leaving AC-001-6 uncovered.
- **Cause:** Dev wrote minimal assertions sufficient to confirm the correct exception-to-HTTP mapping but did not add `jsonPath` body assertions.
- **Workaround / fix:** Dev must extend each error-path test with `jsonPath("$.status")`, `jsonPath("$.message").isNotEmpty()`, and `jsonPath("$.timestamp").isNotEmpty()` assertions.
- **Watch out for:** Every future feature that introduces new error paths should assert the full error envelope in its controller tests, not just the HTTP status code.

### QA: service-layer collision logic has no test coverage
- **Discovered:** 2026-06-05  |  **Feature:** 001-file-upload
- **Problem:** `GcsStorageService.uploadFile()` contains a collision-detection branch (`storage.get()` → UUID suffix) that was never exercised by any test. AC-001-5 (two distinct GCS objects for the same filename) had zero test coverage.
- **Cause:** The existing `FileUploadControllerTest` is a `@WebMvcTest` slice that mocks the entire `GcsStorageService`. The collision logic lives inside the service and is therefore invisible to controller-slice tests.
- **Workaround / fix:** A dedicated `GcsStorageServiceTest` unit test is needed that mocks the `Storage` client bean and exercises both the collision (non-null `storage.get()` return) and no-collision paths.
- **Watch out for:** Any service-layer logic that branches on GCS state (e.g. object existence, bucket presence) cannot be covered by `@WebMvcTest` alone. A separate service unit test is required for those branches.

### QA: compiler deprecation warning in FileUploadControllerTest — not yet resolved
- **Discovered:** 2026-06-05  |  **Feature:** 001-file-upload
- **Problem:** `./mvnw test` emits `FileUploadControllerTest.java uses or overrides a deprecated API` at compile time. The specific call site is not identified without `-Xlint:deprecation`.
- **Cause:** Unknown — likely `@MockitoBean` or a `MockMvc` API changed in Spring Boot 4.x. Does not cause test failure.
- **Workaround / fix:** Dev should run `./mvnw test -Xlint:deprecation` (via `<compilerArg>` in `pom.xml`) to identify the offending call site and migrate to the non-deprecated alternative.
- **Watch out for:** Leaving deprecation warnings unresolved accumulates technical debt. Future Spring Boot upgrades may remove the deprecated API and break the build without warning.

### Dev: StatusResultMatchers.isPayloadTooLarge() removed in Spring 7.x — use isContentTooLarge()
- **Discovered:** 2026-06-05  |  **Feature:** 001-file-upload
- **Problem:** `status().isPayloadTooLarge()` in `FileUploadControllerTest` produced a compiler deprecation warning (`deprecated since 7.0`). Running `./mvnw clean compile test-compile -Dmaven.compiler.showDeprecation=true` was needed to surface the exact call site.
- **Cause:** Spring Framework 7.0 renamed the 413 status matcher from `isPayloadTooLarge()` to `isContentTooLarge()` (aligned with RFC 9110 renaming of "Payload Too Large" to "Content Too Large").
- **Workaround / fix:** Replaced `status().isPayloadTooLarge()` with `status().isContentTooLarge()` in `FileUploadControllerTest.uploadFileTooLarge_returns413`. No functional change — both match HTTP 413.
- **Watch out for:** Any test written against Spring 6.x that uses `isPayloadTooLarge()` will emit a deprecation warning on Spring Boot 4.x (Spring 7.x). Always use `isContentTooLarge()` for 413 assertions going forward.

### Dev: GcsStorageService unit test — @PostConstruct not called when instantiating directly
- **Discovered:** 2026-06-05  |  **Feature:** 001-file-upload
- **Problem:** `GcsStorageService` has a `@PostConstruct initStorageClient()` method that builds a real GCS `Storage` client. Running it in a unit test would require real GCS credentials or result in an error.
- **Cause:** The `@PostConstruct` annotation is only processed by the Spring container. Direct instantiation with `new GcsStorageService(mockProps)` skips it entirely.
- **Workaround / fix:** In `GcsStorageServiceTest`, manually construct the service with `new GcsStorageService(mockGcsProperties)` (no Spring context) and inject the mock `Storage` via `ReflectionTestUtils.setField(service, "storage", mockStorage)`. The `@PostConstruct` never runs, so no real GCS client is built.
- **Watch out for:** If the `storage` field is ever refactored to be final or constructor-injected, `ReflectionTestUtils` injection will break. The mock `Storage` must also be injected before any test method that exercises GCS logic.
