# CrisisSim Project Alignment Implementation Plan

> **For agentic workers:** Implement each task in order using TDD. Do not commit; this workspace is not a Git repository.

**Goal:** Align the existing CrisisSim project with the relevant architecture, authentication, AI, coverage, and configuration requirements in `DESKRIPSI-PROYEK.html` without replacing its disaster-response domain.

**Architecture:** Keep the existing Clean Architecture boundaries and JDBC repositories. Use Java's PBKDF2 support for salted password hashes, retain verification of legacy SHA-256 hashes, and upgrade a legacy hash only after a successful login. Run AI work off the Vaadin request thread and marshal UI updates back through the UI access mechanism.

**Tech Stack:** Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JDBC, H2 tests, Maven Wrapper, JaCoCo 0.8.14.

**Spec:** `C:\Users\LENOVO\Downloads\DESKRIPSI-PROYEK.html` (attached by the user; apply common patterns to CrisisSim, not the P3K sample domain).

## Global Constraints

- Preserve the CrisisSim incident and response-unit domain.
- Keep dependencies unchanged unless a concrete build requirement proves otherwise.
- Do not read, edit, or expose the real `.env`; update only safe defaults and `.env.example`.
- Keep existing SHA-256 account hashes usable and upgrade them on successful login.
- AI tests must use the in-memory service; do not make real API calls.
- JaCoCo's existing view/auth exclusions remain unchanged.
- Do not initialize Git, push, deploy, or modify external Jenkins/Delcom settings.

## Review Focus

- Legacy SHA-256 digest: a valid old credential must authenticate and persist a new salted hash.
- Invalid or malformed password hash: login must fail without leaking internals.
- Existing database schema: the old 64-character password column must widen without losing users.
- Background AI completion: UI updates must be marshalled onto the owning UI and controls restored on both success and failure.
- Missing root credentials: the app must not silently create an admin with a known default password.

---

### Task 1: Secure Password Storage and Safe Startup Defaults

**Files:** `PasswordHasher.java`, `AuthUseCase.java`, `UserUseCase.java`, `SchemaInitializer.java`, `application.yaml`, `.env.example`, `RegisterView.java`, `ProfileView.java`; tests in `DomainTest.java`, `UseCaseTest.java`, `JdbcRepositoryTest.java`, and `AppConfigTest.java`.

- [x] Add failing tests for unique salted hashes, legacy SHA-256 verification, login-time rehash, 8-character minimums, and widening an existing H2 schema.
- [x] Run the focused tests and confirm they fail for the intended missing behavior.
- [x] Implement PBKDF2-HMAC-SHA256 with a random salt and at least 210,000 iterations; use constant-time comparison and clear the `PBEKeySpec` password copy.
- [x] Persist legacy hash upgrades through the existing user repository after successful login; widen `password_hash` to 255 characters idempotently.
- [x] Require 8 characters for registration and password changes; update corresponding UI labels.
- [x] Remove `admin/admin` application defaults, use `crisissim` as the default DB name, and leave the real `.env` untouched.
- [x] Run `./mvnw -Dtest=DomainTest,UseCaseTest,JdbcRepositoryTest,AppConfigTest test` and confirm all pass.

### Task 2: Asynchronous AI UI Work

**Files:** `App.java`, `CommandCenterView.java`, a focused background-task helper under `framework/view/`, and its unit test.

- [x] Add failing tests proving the AI task runs through the background executor and completion/error callbacks are marshalled through the owning UI.
- [x] Run the focused test and confirm it fails for the intended behavior.
- [x] Move AI preview, full-scenario generation, and tactical analysis off the request thread; restore progress/button state on success and failure, and ignore UI updates after detach.
- [x] Enable the Vaadin server-to-browser update mechanism needed for background completion.
- [x] Run the focused helper and existing view tests; ensure the in-memory AI path remains deterministic.

### Task 3: JaCoCo Class Gate and Final Verification

**Files:** `pom.xml` and focused configuration/build checks.

- [x] Add a failing build/config assertion that the JaCoCo bundle checks `CLASS` coverage at 100% alongside existing counters.
- [x] Add the `CLASS` counter limit without changing existing exclusions or thresholds.
- [x] Run `./mvnw clean verify` and confirm the complete test suite and JaCoCo gate pass.
- [x] Review the final diff and report external CI/deploy blockers separately; those require a Git remote and Jenkins/Delcom credentials unavailable in this workspace.