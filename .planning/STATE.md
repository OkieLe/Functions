---
gsd_state_version: 1.0
milestone: v1.0
milestone_name: milestone
current_phase: 05.1
status: verifying
stopped_at: Completed 05.1-05-PLAN.md
last_updated: "2026-07-23T07:21:48Z"
last_activity: 2026-07-23
last_activity_desc: "Completed quick task 260723-l0l: Replace the custom Contract expansion indicator drawing with Material expand icons"
progress:
  total_phases: 6
  completed_phases: 6
  total_plans: 28
  completed_plans: 28
  percent: 100
current_phase_name: Address milestone audit tech debt
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-07-22)

**Core value:** An external AI Agent can reliably discover and invoke every advertised Todo function, and a human can clearly verify the resulting behavior in the app.
**Current focus:** Phase 05.1 — Address milestone audit tech debt

## Current Position

Phase: 05.1
Plan: Not started
Status: Phase complete — ready for verification
Last activity: 2026-07-23 — Completed quick task 260723-l0l: Replace the custom Contract expansion indicator drawing with Material expand icons

Progress: [████████████████████] 28/28 plans (100%)

## Performance Metrics

**Velocity:**

- Total plans completed: 28
- Average duration: -
- Total execution time: 0.0 hours

**By Phase:**

| Phase | Plans | Total | Avg/Plan |
|-------|-------|-------|----------|
| 01 | 7 | - | - |
| 02 | 4 | - | - |
| 03 | 2 | - | - |
| 04 | 5 | - | - |
| 05 | 4 | - | - |
| 05.1 | 6 | - | - |

**Recent Trend:**

- Last 5 plans: -
- Trend: No data

*Updated after each plan completion*
| Phase 01 P01 | 18 min | 2 tasks | 14 files |
| Phase 01 P02 | 9 min | 3 tasks | 9 files |
| Phase 01 P03 | 14 min | 3 tasks | 9 files |
| Phase 01 P04 | 24 min | 2 tasks | 4 files |
| Phase 01 P05 | 45 min | 2 tasks | 2 files |
| Phase 01 P06 | 18 min | 3 tasks | 7 files |
| Phase 01 P07 | 18 min | 2 tasks | 5 files |
| Phase 02 P01 | 17 min | 3 tasks | 9 files |
| Phase 02 P02 | 6 min | 3 tasks | 10 files |
| Phase 02 P03 | 10 min | 3 tasks | 9 files |
| Phase 03 P01 | 29 min | 3 tasks | 14 files |
| Phase 03 P02 | 9 min | 2 tasks | 14 files |
| Phase 04 P01 | 7 min | 2 tasks | 5 files |
| Phase 04 P02 | 21 min | 3 tasks | 9 files |
| Phase 04 P03 | 8 min | 2 tasks | 4 files |
| Phase 04 P04 | 50 min | 3 tasks | 8 files |
| Phase 04 P05 | 11min | 2 tasks | 4 files |
| Phase 05 P01 | 10min | 2 tasks | 6 files |
| Phase 05 P02 | 31min | 2 tasks | 4 files |
| Phase 05 P03 | 4min | 1 tasks | 3 files |
| Phase 05 P04 | 8min | 1 tasks | 3 files |
| Phase 05.1 P01 | 13 min | 3 tasks | 7 files |
| Phase 05.1 P02 | 17 min | 3 tasks | 6 files |
| Phase 05.1 P03 | 12 min | 2 tasks | 6 files |
| Phase 05.1 P06 | 12 min | 2 tasks | 12 files |
| Phase 05.1 P04 | 2h 21m | 2 tasks | 4 files |
| Phase 05.1 P05 | 10 min | 3 tasks | 9 files |

## Accumulated Context

### Decisions

Decisions are logged in PROJECT.md Key Decisions table.
Recent decisions affecting current work:

- Initialization: Use vertical MVP phases that deliver working end-to-end slices.
- Initialization: Pin implementation research to current AppFunctions alpha10 APIs and verify installed discovery early.
- Initialization: Use stable IDs and ISO calendar dates at the Agent boundary.
- [Phase 01]: Compile against SDK 37 while retaining minSdk and targetSdk 36. — App Functions alpha10 and Lifecycle 2.11 require the API 37 compile surface; the Android 16 runtime boundary remains unchanged.
- [Phase 01]: Use the main App Functions alpha10 artifact for provider APIs. — Google Maven does not publish a separate appfunctions-service alpha10 artifact.
- [Phase 01]: Represent validated due dates as a TodoDate value class over LocalDate and persist only canonical YYYY-MM-DD text. — This rejects invalid text before storage while keeping transport and persistence deterministic.
- [Phase 01]: Generate UUID identity only after validation, then insert once through the transactional DAO boundary. — Invalid requests cannot consume identity or create partial rows.
- [Phase 01]: Keep durable rows in Room Flow and creation origin in a separate no-replay event stream. — Persistence survives process recreation without replaying transient Agent UI effects.
- [Phase 01]: Own the Room database and TodoRepository at Application lifetime, then inject that same repository into the UI ViewModel with a small factory. — The UI and App Functions provider must share one durable source of truth without adding a DI framework.
- [Phase 01]: Convert Material DatePicker UTC epoch values to LocalDate at UTC before repository submission. — Calendar-only semantics must not shift with the device time zone.
- [Phase 01]: Test the real generated TodoAppFunctionService directly because alpha10 AppFunctionTestRule produced an empty same-pass aggregate inventory. — The generated-service harness exercises the production dispatcher and avoids a duplicate test-only provider.
- [Phase 01]: Treat resources/assets/todo_app_functions.xml as the authoritative packaged alpha10 metadata output. — This is the exact compiler output and APK asset path observed from alpha10.
- [Phase 01]: Treat installed shell discovery/execution as provider proof only; external AI Agent visibility and privilege remain a Phase 5 environment precondition. — This phase verifies the provider through authorized platform shell tooling without claiming the separate Agent application has trusted execution privilege.
- [Phase 01]: Classify Todos using the device calendar while preserving repository order within each group. — Keeps calendar grouping presentation-only and deterministic.
- [Phase 01]: Keep responsive width, localized copy, accessibility semantics, and visual tokens in their owning UI/resource layers. — Prevents one-off screen values and keeps the UI contract maintainable.
- [Phase 01]: Keep successful creation origin in a replay-0 process event emitted only after Room insertion. — Durable rows must survive recreation while transient Agent presentation must never replay.
- [Phase 01]: Correlate Agent insertion feedback by stable ID and consume it after the matching card returns to neutral. — This prevents race conditions, cross-row styling, and presentation state leaking into storage.
- [Phase 02]: Complete by bound primary-key ID inside one Room transaction with exactly-one-row enforcement. — Provides exact-row atomicity and idempotent committed snapshots.
- [Phase 02]: Keep mutation snapshots in a replay-0 event stream while Room remains durable truth. — Separates transient Agent presentation from persisted Todo state.
- [Phase 02]: Render pending and Completed from one flattened stable-key list. — Keeps grouping, animation, and scroll indices consistent.
- [Phase 02]: Validate and canonicalize reschedule dates before entering the DAO transaction, then return the transaction's authoritative snapshot. — Invalid calendar input cannot touch storage and successful calls expose committed truth.
- [Phase 02]: Retain the selected Todo snapshot in screen state across menu, picker, dialog, and sheet interactions. — Duplicate descriptions never affect stable-ID targeting.
- [Phase 02]: Use LocalClipboard from a coroutine and the screen's single polite-live-region SnackbarHostState. — Copy remains exact, transient, and accessible without dismissing the ID sheet.
- [Phase 02]: Keep the generated provider thin: pass APP_FUNCTION origin to the shared exact-ID repository and translate only TodoNotFound or due-date validation failures.
- [Phase 02]: Process mutation effects with sequential collect and keep each effect active until its snackbar proof completes, preventing later calls from replacing earlier visible evidence.
- [Phase 02]: Expand Completed before deriving the rendered flattened-list index for completed Agent mutations, then leave the group expanded.
- [Phase 03]: Validate and canonicalize the exclusive deadline before invoking one fixed bound Room query, preserving storage-owned due-date-then-ID order.
- [Phase 03]: Represent live query proof as closed operation/outcome values that cannot carry caller input or Todo IDs.
- [Phase 03]: Queue query feedback independently from mutation feedback and acknowledge it only after the existing polite snackbar finishes.
- [Phase 03]: Normalize search text with NFC, Android ICU full default case fold, then NFC before literal contains matching.
- [Phase 03]: Read all search candidates through one fixed due-date-then-ID Room query and preserve storage order during in-process filtering.
- [Phase 03]: Reuse the replay-zero sanitized query event and snackbar pipeline without carrying raw input, IDs, or row presentation state.
- [Phase 04]: Order the authoritative catalog and generated inventory as create, complete, delete, change due date, list before, then search. — One deterministic order serves discovery tests and the human Contract reference.
- [Phase 04]: Keep all Agent-visible semantics in compile-time constants that also populate immutable UI descriptors. — The generated metadata and in-app reference cannot silently diverge.
- [Phase 04]: Capture immutable invocation drafts at typed provider entry before validation or normalization. — Exact raw values and entry timestamps must be fixed before repository canonicalization.
- [Phase 04]: Keep Todo writes and audit writes separate while making each audit aggregate one Room transaction. — Preserves established event timing while preventing partial audit children.
- [Phase 04]: Use closed function, status, and error identities while persisting stable names. — Makes provider coverage exhaustive and durable values human-readable.
- [Phase 04]: Mirror exported schema 2 exactly in one explicit MIGRATION_1_2 and register it on every production open. — Existing user data must cross the upgrade without destructive fallback or schema drift.
- [Phase 04]: Package committed Room schemas as androidTest assets so MigrationTestHelper validates the real upgrade contract. — The helper must create schema 1 and compare migrated schema 2 from authoritative exported JSON.
- [Phase 04]: Align kotlinx-serialization-core to 1.8.1 for Room 2.8.4 migration tests. — Room's migration JSON serializer uses the 1.8.1 interface and otherwise fails at runtime on device.
- [Phase 04]: Use Android ICU relative-time formatting and a localized exact formatter with injected locale, zone, and now for deterministic tests. — Platform-localized wording remains deterministic under fixed test context.
- [Phase 04]: Keep navigation as an activity-owned closed Todo/Diagnostics state and recreate Diagnostics on entry so History is always selected. — The app has exactly two destinations and must reset tab state on every entry.
- [Phase 04]: Render every persisted input and outcome field directly, deriving only the collapsed row summary from exact structured values. — Complete detail evidence must never depend on lossy summary text.
- [Phase 04]: Render Contract cards directly from TodoFunctionContract.functions and localize only presentation headings, so Agent-visible semantics retain one source of truth.
- [Phase 04]: Keep six bounded cards in one scrollable column with entry-local expansion state and stable semantics tags for complete connected proof.
- [Phase 05]: Keep installed, human visual, and deferred external-Agent evidence as distinct matrix dispositions. — Evidence types have different authorities and must not satisfy one another's gates.
- [Phase 05]: Authorized adb on API 36 is Phase 5 provider proof; intended external-Agent UAT remains deferred. — This preserves truthful milestone evidence while retaining the future integration obligation.
- [Phase 05]: Reuse the focused VERI-01 through VERI-03 assertions because the behavior-level audit found no test gap. — Focused existing tests provide exact proof without adding a duplicate monolithic suite.
- [Phase 05]: Treat nonzero installed shell exits as expected typed-failure transport only when exact documented category or platform code is present. — This preserves fail-closed infrastructure behavior while validating Android shell's typed-error contract.
- [Phase 05]: Verify fresh installation by checking package absence after uninstall. — Device uninstall prose varies, while package state is the authoritative precondition.
- [Phase 05]: Preserve the earlier development-attempt disclosure in normalized evidence. — A passing fresh-install sequence must not be presented as the only development attempt.
- [Phase 05]: Reuse the fixed Plan 05-02 lifecycle fixture and D-06 order while requiring a separate fresh installation for visual UAT. — Machine and human evidence tell the same auditable story without sharing state.
- [Phase 05]: Keep all five human observations pending until Plan 05-04 and preserve intended external-Agent proof as deferred. — Checklist preparation cannot substitute for human judgment or external-Agent integration.
- [Phase 05]: Do not mark VERI-08 complete when preparing its checklist. — Only explicit Plan 05-04 human passes may close the requirement.
- [Phase 05]: Close VERI-07 and VERI-08 at the approved authorized-adb boundary only; intended external-Agent UAT remains deferred. — All installed assertions and five human-visible checkpoints passed, but authorized adb does not prove privileges or behavior of the separate intended Agent application.
- [Phase 05.1]: Use the shared TodoDatabase transaction as the sole commit authority for candidate success and its invocation audit.
- [Phase 05.1]: Publish sanitized replay-zero success effects only after the outer Room transaction returns normally.
- [Phase 05.1]: Guard only failure-audit persistence so the already-constructed typed domain exception remains caller-visible.
- [Phase 05.1]: Read the production calendar once per TodoScreen composition and reuse that date for grouping and due-date presentation. — One value prevents grouping and overdue presentation from crossing a calendar boundary independently.
- [Phase 05.1]: Use generic repeated semantics while retaining stable IDs only in lazy keys, callbacks, storage assertions, and deliberate detail/copy surfaces. — Privacy-safe compact rows still preserve exact mutation proof.
- [Phase 05.1]: Exercise only explicit light and dark variants in automation. — Orientation, font scale, keyboard, and real TalkBack remain separate human evidence without a configuration cross-product.
- [Phase 05.1]: Persist only synthetic stable IDs and prepared target metadata in temporary host state. — Separate one-call subcommands need exact handoff state without retaining raw App Function logs or unrelated device data.
- [Phase 05.1]: Keep all human observations pending and both residual boundaries unresolved until their owning evidence runs. — Automation prepares deterministic calls but cannot certify perception, intended external-Agent behavior, or real TalkBack behavior.
- [Phase 05.1]: Retain HARD-02 and HARD-03 as complete while HARD-01 and HARD-04 remain pending after preparation. — Plans 01 and 02 already completed the atomic-audit and deterministic-UI requirements; preparation must not roll them back or prematurely close later human/audit work.
- [Phase 05.1]: Use closed replay-zero mutation failure effects with sequential snackbar acknowledgement and exact APK hash binding. — Preserves typed caller errors and privacy while making the corrected human rerun auditable.
- [Phase 05.1]: Accept only observations from the fresh APK whose SHA-256 matches the verified Plan 06 manifest; retain the failed pre-fix attempt as immutable history. — Pre-fix passes cannot establish corrected-build behavior.
- [Phase 05.1]: Close HARD-01 at the authorized-adb foreground provider boundary while leaving intended external-Agent execution and real TalkBack behavior unresolved. — Those residuals require their own caller and assistive-technology evidence.
- [Phase 05.1]: Treat every Phase 1-4 validation status change as a dated later reconciliation linked through the closed retained-source allowlist. — Preserves historical chronology while allowing current evidence-linked metadata.
- [Phase 05.1]: Close HARD requirements only at their owning evidence stage while preserving the original 48 v1 mappings. — Prevents premature closure and avoids reopening completed milestone scope.
- [Phase 05.1]: Carry the exact Phase 5 PASS WITH EXECUTION-HISTORY CAVEAT label and report hash forward without reinterpretation. — A clean addendum cannot erase immutable earlier execution history.
- [Phase 05.1]: Retain intended external-Agent execution and real TalkBack behavior as unresolved proof obligations. — Authorized adb and Compose semantics do not establish those separate evidence boundaries.

### Pending Todos

None yet.

### Blockers/Concerns

- [Phase 5] App Functions remains an experimental preview; pin installed verification to the implemented alpha10 contract.
- [Phase 5] Authorized `adb shell cmd app_function` on API 36 is the approved milestone caller boundary; it does not certify the intended external AI Agent application.

### Quick Tasks Completed

| # | Description | Date | Commit | Directory |
|---|-------------|------|--------|-----------|
| 260723-k0o | Remove the duplicate dark system title bar above the Todo app bar while keeping the in-app bar with the info icon | 2026-07-23 | fc1610e | [260723-k0o-remove-the-duplicate-dark-system-title-b](./quick/260723-k0o-remove-the-duplicate-dark-system-title-b/) |
| 260723-ka7 | Generate a new Todo AI launcher icon and replace the current Android launcher icon resources | 2026-07-23 | 61b0781 | [260723-ka7-generate-a-new-todo-ai-launcher-icon-and](./quick/260723-ka7-generate-a-new-todo-ai-launcher-icon-and/) |
| 260723-kpt | Increase the width of the expandable indicator icon in the Contract list | 2026-07-23 | ecb4971 | [260723-kpt-increase-the-width-of-the-expandable-ind](./quick/260723-kpt-increase-the-width-of-the-expandable-ind/) |
| 260723-l0l | Replace the custom Contract expansion indicator drawing with Material expand icons | 2026-07-23 | 680457f | [260723-l0l-replace-the-custom-contract-expansion-in](./quick/260723-l0l-replace-the-custom-contract-expansion-in/) |

### Roadmap Evolution

- Phase 05.1 inserted after Phase 5: Address milestone audit tech debt (URGENT)

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Verification controls | Runtime enable/disable, self-check, diagnostics export | v2 | Initialization |
| Safety and scale | Delete confirmation, history retention, query pagination | v2 | Initialization |
| External integration proof | End-to-end discovery and invocation through the intended external AI Agent application | Deferred beyond v1 | Phase 5 |

## Session Continuity

Last session: 2026-07-23T06:09:36.967Z
Stopped at: Completed 05.1-05-PLAN.md
Resume file: None
