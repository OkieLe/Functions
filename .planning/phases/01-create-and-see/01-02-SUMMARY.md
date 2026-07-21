---
phase: 01-create-and-see
plan: "02"
subsystem: database
tags: [room, kotlin-flow, uuid, localdate, instrumentation]
requires:
  - phase: 01-create-and-see
    plan: "01"
    provides: Android build baseline with Room/KSP and JDK 17 verification
provides:
  - Strict calendar-only Todo date validation with typed failures
  - Room-backed Todo repository with stable UUID identity and deterministic ordering
  - Device-tested file reopen, duplicate, rejection, and field persistence proof
affects: [01-03, 01-04, 01-05, todo-domain, appfunctions]
tech-stack:
  added: []
  patterns: [repository-owned validation, Room Flow source of truth, canonical ISO date storage, no-replay creation events]
key-files:
  created: [app/src/main/java/io/github/ole/todo/domain/TodoDate.kt, app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt, app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt, app/src/androidTest/java/io/github/ole/todo/data/TodoPersistenceTest.kt]
  modified: []
key-decisions:
  - "Represent validated due dates as a TodoDate value class over LocalDate and persist only its canonical YYYY-MM-DD form."
  - "Generate UUID identity only after all input validation succeeds, then insert exactly once through a transactional DAO boundary."
  - "Keep durable rows in Room Flow and creation origin in a separate no-replay process-local event stream."
patterns-established:
  - "Repository boundary: trim and validate all caller input before ID allocation or database access."
  - "Database ordering: ORDER BY dueDate ASC, id ASC is the canonical order consumed by all adapters."
requirements-completed: [TODO-01, TODO-02, TODO-03, TODO-04, TODO-05, UI-01]
coverage:
  - id: D1
    description: "Exact YYYY-MM-DD calendar values are accepted while malformed, non-padded, and impossible dates fail deterministically."
    requirement: TODO-05
    verification:
      - kind: unit
        ref: "app/src/test/java/io/github/ole/todo/domain/TodoDateTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "The shared repository creates false-completion Todos with opaque lifetime IDs and streams them in due-date-then-ID order."
    requirement: TODO-01
    verification:
      - kind: integration
        ref: "JAVA_HOME=JDK17 ./gradlew :app:assembleDebug"
        status: pass
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/TodoPersistenceTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "Duplicate descriptions remain independently addressable, invalid attempts are atomic, and file-backed rows survive close/reopen with all fields intact."
    requirement: TODO-03
    verification:
      - kind: e2e
        ref: "Phone_API_36(AVD): io.github.ole.todo.data.TodoPersistenceTest (3 tests)"
        status: pass
    human_judgment: false
duration: 9 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 2: Durable Todo Core Summary

**Strict calendar validation and a Room-backed UUID Todo repository now provide one durable, deterministically ordered source of truth for UI and App Functions.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-21T01:59:00Z
- **Completed:** 2026-07-21T02:08:38Z
- **Tasks:** 3
- **Files modified:** 9

## Accomplishments

- Added an exact-width, strict-resolver calendar date value with typed domain validation failures and a focused accepted/rejected matrix.
- Added a Room schema, DAO, mappings, and repository that validate before allocating a UUID, persist `completed=false`, and expose canonical SQL order through `Flow`.
- Proved duplicate identity, atomic invalid-input rejection, complete field persistence, deterministic ordering, and real file close/reopen on an API 36 emulator.

## Task Commits

Each task was committed atomically:

1. **Task 1: Lock exact calendar validation (RED)** - `dbff174` (test)
2. **Task 1: Lock exact calendar validation (GREEN)** - `d3e5b9d` (feat)
3. **Task 2: Implement the Room-backed stable Todo contract** - `e043af4` (feat)
4. **Task 3: Prove identity, duplicates, ordering, atomic rejection, and file reopen** - `1b72c7b` (test)

## Files Created/Modified

- `TodoDate.kt` and `TodoDateTest.kt` - Strict calendar-only value and deterministic grammar/calendar tests.
- `Todo.kt` - Durable domain model, validation type, and creation-origin contracts.
- `TodoEntity.kt`, `TodoDao.kt`, and `TodoDatabase.kt` - Indexed Room schema, parameterized operations, transactional creation, and ordered observable query.
- `TodoRepository.kt` - Shared validated creation/read boundary with UUID identity and no-replay origin events.
- `TodoPersistenceTest.kt` - File-backed API 36 instrumentation coverage for identity, rejection, ordering, and reopen behavior.
- `app/schemas/io.github.ole.todo.data.local.TodoDatabase/1.json` - Version 1 Room schema history.

## Decisions Made

- Used a `TodoDate` value class around `LocalDate` so invalid text cannot enter the domain and canonical persistence remains explicit.
- Kept ordering in the DAO rather than sorting in adapters, preserving D-16 for UI and App Function consumers.
- Added a no-replay `SharedFlow` for successful creation origin while keeping Room as the only durable source of truth.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected an unavailable test iterator helper**
- **Found during:** Task 3 connected-test compilation
- **Issue:** The initial instrumentation test used `iteratorOf`, which is not available in the selected Kotlin standard library surface.
- **Fix:** Constructed the deterministic ID iterator with `listOf(...).iterator()`.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/data/TodoPersistenceTest.kt`
- **Verification:** All three `TodoPersistenceTest` cases passed on `Phone_API_36(AVD)`.
- **Committed in:** `1b72c7b`

**Total deviations:** 1 auto-fixed bug.
**Impact on plan:** Test-only correction; production architecture and scope are unchanged.

## Issues Encountered

- Gradle required approved access to the existing user cache outside the workspace sandbox; all JDK 17 gates passed after access was granted.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 01-03 can construct the application container and Compose walking skeleton over `TodoDatabase` and `TodoRepository`.
- Plan 01-04 can translate the shared typed validation failures at the App Functions adapter boundary.
- No blocker remains for the next plan.

## Self-Check: PASSED

- All declared domain, Room, schema, test, and summary files exist.
- Task commits `dbff174`, `d3e5b9d`, `e043af4`, and `1b72c7b` are present in git history.
- `TodoDateTest`, all three `TodoPersistenceTest` cases, `:app:assembleDebug`, and `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
