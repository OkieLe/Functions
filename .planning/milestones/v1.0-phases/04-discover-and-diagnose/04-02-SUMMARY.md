---
phase: 04-discover-and-diagnose
plan: "02"
subsystem: invocation-audit
tags: [room, appfunctions, audit-history, robolectric, structured-persistence]
requires:
  - phase: 04-discover-and-diagnose
    plan: "01"
    provides: exhaustive six-function contract names and typed error semantics
provides:
  - Transactional Room aggregates for exact invocation inputs and complete Todo results
  - Provider-boundary auditing for all six decoded App Function methods
  - Typed success and failure history with deterministic newest-first observation
affects: [04-database-migration, 04-diagnostics-ui, 05-installed-agent-verification]
tech-stack:
  added: []
  patterns: [provider-boundary audit, transactional parent-child aggregate, closed invocation enums]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/data/local/InvocationEntities.kt
    - app/src/main/java/io/github/ole/todo/data/local/InvocationDao.kt
    - app/src/main/java/io/github/ole/todo/diagnostics/InvocationModels.kt
    - app/src/main/java/io/github/ole/todo/diagnostics/InvocationHistoryRepository.kt
    - app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt
    - app/schemas/io.github.ole.todo.data.local.TodoDatabase/2.json
  modified:
    - app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt
    - app/src/main/java/io/github/ole/todo/TodoApplication.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt
key-decisions:
  - "Capture an immutable invocation draft at typed provider-method entry, before validation or normalization."
  - "Keep Todo writes and audit writes as separate commits, while making each audit parent/input/result aggregate one Room transaction."
  - "Represent function, status, and error identities with closed enums while persisting stable names."
patterns-established:
  - "Provider attribution: only the six typed App Function methods create durable invocation history."
  - "Exact audit shape: ordered inputs and returned Todos carry explicit ordinals and map deterministically."
requirements-completed: [DIAG-01, DIAG-02, DIAG-06]
coverage:
  - id: D1
    description: "Every successful decoded call across all six functions stores exact ordered inputs, timestamp, complete returned fields, result count, and order."
    requirement: DIAG-01
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt#all six successful dispatches persist exact ordered inputs and complete results"
        status: pass
    human_judgment: false
  - id: D2
    description: "Every documented invalid-argument and not-found path stores the same typed category and actionable message returned to the caller."
    requirement: DIAG-02
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt#documented typed failures persist exact raw inputs category and thrown message"
        status: pass
    human_judgment: false
  - id: D3
    description: "Direct repository and UI-origin operations create no App Function invocation record."
    requirement: DIAG-06
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt#direct repository operations create no invocation records"
        status: pass
    human_judgment: false
duration: 21 min
completed: 2026-07-22
status: complete
---

# Phase 4 Plan 2: Callable Invocation Audit Summary

**All six decoded Todo App Functions now persist exact ordered inputs and complete success or typed-failure outcomes through one transactional Room audit boundary.**

## Performance

- **Duration:** 21 min
- **Started:** 2026-07-22T03:54:30Z
- **Completed:** 2026-07-22T04:14:59Z
- **Tasks:** 3
- **Files modified:** 9

## Accomplishments

- Added a structured Room parent/input/result aggregate with composite child keys, cascading foreign keys, abort-on-conflict inserts, and one transactional write.
- Audited every decoded create, complete, delete, reschedule, list-before, and search method before returning success or rethrowing a documented typed error.
- Proved exact pre-normalization inputs, complete ordered result snapshots/counts, typed error parity, and exclusion of direct repository operations through generated-service Robolectric tests.

## Task Commits

1. **Task 1: Establish the failing six-function audit matrix** - `1f42156` (test, RED)
2. **Task 2: Build the structured transactional invocation store** - `fbeb3d7` (feat)
3. **Task 3: Audit all six decoded provider methods** - `8b99523` (feat, GREEN)
4. **Task 3 refactor: Close invocation function identities** - `d405750` (refactor)

## Files Created/Modified

- `InvocationEntities.kt` - Room parent, ordered child, relation, and aggregate declarations.
- `InvocationDao.kt` - Atomic aggregate writes and deterministic newest-first observation.
- `InvocationModels.kt` - Closed function/status/error identities and exact domain snapshots.
- `InvocationHistoryRepository.kt` - Injectable ID/clock boundary and entity-domain mapping.
- `TodoDatabase.kt` and schema 2 JSON - Registered the invocation tables and DAO.
- `TodoApplication.kt` - Application-lifetime synchronized invocation repository.
- `BaseTodoAppFunctionService.kt` - Exact provider-entry capture and outcome persistence for six methods.
- `AppFunctionInvocationAuditTest.kt` - Generated-dispatch success/failure matrix and direct-call exclusion.

## Decisions Made

- Captured invocation IDs, entry timestamps, function identity, and raw ordered inputs before repository validation so whitespace and invalid values remain exact.
- Let unexpected audit-storage failures escape as infrastructure failures; only existing domain validation/not-found exceptions become documented App Function categories.
- Stored single-result functions as one ordered Todo child with no count, and query functions as every ordered Todo child plus the exact returned count.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical artifact] Committed exported Room schema 2**
- **Found during:** Task 3 database registration
- **Issue:** The generated schema was not listed in `files_modified`, but the following migration plan requires the exact exported v2 schema and production upgrades must be validated against it.
- **Fix:** Generated and committed `app/schemas/io.github.ole.todo.data.local.TodoDatabase/2.json` with the registered invocation tables.
- **Verification:** Debug KSP compilation and APK assembly passed.
- **Committed in:** `8b99523`

**2. [Rule 1 - Test harness] Made the generated-service success test return Unit**
- **Found during:** Task 3 GREEN verification
- **Issue:** The final `also` expression made the JUnit 4 test method return a Map, causing an initialization error rather than exercising behavior.
- **Fix:** Ended the coroutine test body explicitly with `Unit`.
- **Verification:** The focused 18-test audit/provider matrix passed.
- **Committed in:** `8b99523`

---

**Total deviations:** 2 auto-fixed (1 Rule 1, 1 Rule 2).
**Impact on plan:** Both changes were required for executable verification and safe schema follow-through; no product scope was added.

## Issues Encountered

- Task 2 production compilation passed while unit-test compilation remained intentionally RED on the Task 3 application/database wiring. Task 3 supplied that wiring and made the complete matrix green.

## TDD Gate Compliance

- RED: `1f42156` specified complete audit behavior and failed on the absent diagnostics/storage surface.
- GREEN: `fbeb3d7` added the durable boundary and `8b99523` completed provider/database wiring; the focused matrix and full debug build passed.
- REFACTOR: `d405750` replaced free-form function identities with one exhaustive enum while keeping the matrix green.

## Known Stubs

- Nullable error fields, nullable query count, and empty failure-result lists are intentional closed outcome representations, not UI placeholders.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 04-03 can add and validate the explicit schema 1→2 migration using the committed exported schemas, then prove close/reopen durability.
- Plan 04-04 can observe `InvocationHistoryRepository.observeNewestFirst()` and render complete ordered details without parsing summaries.
- Until Plan 04-03 lands, production opening of an existing schema-v1 database has no registered migration; this is the intentionally isolated next wave.

## Self-Check: PASSED

- All six created implementation/test/schema artifacts and all three modified production files exist.
- Commits `1f42156`, `fbeb3d7`, `8b99523`, and `d405750` exist with no tracked deletions.
- Focused audit/provider tests, the full debug unit suite, Android-test compilation, and debug APK assembly passed.
- Stub and threat-surface scans found no goal-blocking placeholder and no exported diagnostics, network, auth, file-sharing, retention, or clear-history surface.

---
*Phase: 04-discover-and-diagnose*
*Completed: 2026-07-22*
