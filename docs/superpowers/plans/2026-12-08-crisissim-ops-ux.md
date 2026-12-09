# CrisisSim Operations UX and Incident History Implementation Plan

> **For agentic workers:** Implement each task in order using TDD. Execute inline; this workspace is not a Git repository, so do not commit or initialize Git.

**Goal:** Make CrisisSim easier for new operators to use and add a persistent, access-controlled incident timeline with operator notes.

**Architecture:** Keep Vaadin views as presentation only. Derive a visible next-action queue from current incident/unit state; record history through a new domain port and JDBC/in-memory adapters, with ownership and admin authorization in `CrisisUseCase`. Preserve existing domain behavior and use the shared background-task helper for every AI call in `UnitManagementView`.

**Tech Stack:** Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JDBC PostgreSQL, H2 tests, Maven Wrapper, JaCoCo 0.8.14.

**Spec:** `docs/superpowers/designs/2026-12-08-crisissim-ops-ux.md`.

## Global Constraints

- Preserve the existing disaster incident and response-unit domain.
- Keep Clean Architecture boundaries; no ORM or new dependencies.
- Keep `.env` untouched; do not initialize Git, push, or deploy.
- Maintain user ownership checks for operators and role checks for admin history access.
- Historical events are ordered newest first in the UI and cascade with their incident.
- New note text is required and limited to 500 characters.
- AI tests use only the in-memory service.
- `clean verify -Pproduction` must pass all JaCoCo counters at 100%; keep the existing view/auth exclusions.

## Review Focus

- Cross-user event reads/writes: must reject an operator who does not own the incident.
- Admin history read: must reject non-admin callers and remain read-only.
- Empty/long notes: reject blank text and notes longer than 500 characters.
- Incident deletion: remove associated history in both JDBC and in-memory repositories.
- Mixed incident readiness: any open incident without a deployed unit must keep the queue on the assignment step.

---

### Task 1: Incident Event Model and Persistence

**Files:** Create `domain/entity/IncidentEvent.java`, `domain/entity/IncidentEventType.java`, `domain/repository/IIncidentEventRepository.java`, `adapter/repository/IncidentEventRepository.java`, and `adapter/repository/JdbcIncidentEventRepository.java`; modify `SchemaInitializer.java`, `AppConfig.java`; test `DomainTest.java`, `AdapterTest.java`, `JdbcRepositoryTest.java`, and `AppConfigTest.java`.

**Interface:** `IncidentEvent` carries `id`, `incidentId`, `actorUserId`, `type`, `summary`, and `occurredAt`. `IIncidentEventRepository` extends `IRepository<IncidentEvent, String>` and adds `findByIncidentId(String)` and `deleteByIncidentId(String)`.

- [x] Add failing tests for event validation, in-memory/JDBC ordering, owner-linked schema, and cascade/explicit deletion.
- [x] Run `./mvnw -Dtest=DomainTest,AdapterTest,JdbcRepositoryTest,AppConfigTest test`; confirm the new cases fail.
- [x] Implement the event model and repository adapters using UUID/Instant and parameterized JDBC; add an idempotent `incident_events` table and index.
- [x] Wire in-memory and JDBC beans in `AppConfig`.
- [x] Rerun the same focused suite; all tests pass.

### Task 2: Record Events and Protect History Access

**Files:** Modify `CrisisUseCase.java`, `DeploymentUseCase.java`, `AppConfig.java`; tests in `UseCaseTest.java`.

**Interface:** Add `listIncidentEvents(String userId, String incidentId)`, `listIncidentEventsForAdmin(User requester, String incidentId)`, and `addIncidentNote(String userId, String incidentId, String note)` to `CrisisUseCase`. Inject `IIncidentEventRepository` into both use cases.

- [x] Add failing tests for report/update/status/assignment/recall/simulation events, operator notes, owner restrictions, admin read-only access, and delete cleanup.
- [x] Run `./mvnw -Dtest=UseCaseTest test`; confirm the new cases fail.
- [x] Record event summaries only after successful domain/repository operations; log simulation results per affected incident.
- [x] Enforce ownership before reads/writes, require note text, and cap it at 500 characters.
- [x] Rerun `UseCaseTest`; all cases pass.

### Task 3: Guided Operations and Incident Timeline UI

**Files:** Modify `CommandCenterView.java`, `UnitManagementView.java`, `UserIncidentsView.java`, `CommandCenterViewTest.java`, and `styles.css`; create `IncidentHistoryDialog.java`.

- [x] Add a failing workflow test for multiple open incidents where at least one has no deployed unit; next action must remain assignment.
- [x] Run `./mvnw -Dtest=CommandCenterViewTest test`; confirm the case fails.
- [x] Keep summary and incident list visible by default, prioritize the incident needing action, align help text/buttons with exact UI wording, and reduce prominence of destructive/AI secondary actions.
- [x] Add owner-editable notes and newest-first event history to the incident detail dialog; add a read-only history action to admin monitoring.
- [x] Move both unit AI fill and unit preview generation to `UiBackgroundTask`; keep progress, error, and completion states understandable.
- [x] Apply responsive layout changes using existing CSS tokens and IBM Plex Sans; preserve visible focus and text labels for status.
- [x] Rerun focused tests and inspect the app at desktop and mobile widths.

### Task 4: Full Verification and Runtime Check

- [x] Run `./mvnw clean verify -Pproduction`; expect all tests and all JaCoCo limits to pass.
- [ ] Start the local app only after diagnosing the prior `spring-boot:run` failure; verify the operator workflow, note submission, and admin read-only history in the browser. (App startup against PostgreSQL verified on port 8080; live browser UI walkthrough blocked until Chrome remote debugging / `DevToolsActivePort` is enabled.)
- [x] Do not claim Jenkins/Delcom deployment is verified; this folder has no `.git` and external credentials are unavailable.
