---
phase: 03-find-and-list
plan: "02"
subsystem: queries
tags: [android-icu, room, appfunctions, compose, unicode]
requires:
  - phase: 03-find-and-list
    provides: shared TodoQueryResult transport and sanitized replay-zero query feedback pipeline
provides:
  - Literal Unicode-aware partial-description search across pending and completed Todos
  - Generated searchTodos App Function with ordered full snapshots and typed blank-query errors
  - Accessible sequential input-free search feedback in the active UI
affects: [04-invocation-history, 05-agent-verification]
tech-stack:
  added: []
  patterns: [NFC-full-fold-NFC matching, fixed ordered candidate read, sanitized query events]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/domain/TodoSearchText.kt
    - app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt
    - app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
key-decisions:
  - "Normalize each description/query with NFC, Android ICU full default case fold, then NFC before literal contains matching."
  - "Read every candidate through one fixed due-date-then-ID Room query and preserve that order while filtering in process."
  - "Reuse the shared replay-zero query event/effect/snackbar path without carrying input text, IDs, or row presentation state."
patterns-established:
  - "Unicode literal search: NFC -> CaseMap.fold().apply -> NFC -> String.contains."
  - "Read-only App Functions validate before DAO access, return TodoQueryResult, and emit structurally sanitized outcomes."
requirements-completed: [QURY-05, QURY-06, QURY-07, QURY-08, QURY-09]
coverage:
  - id: D1
    description: "Literal partial matching is Unicode case-insensitive, canonically equivalent, accent-sensitive, locale-independent, and preserves wildcard characters and internal whitespace."
    requirement: QURY-05
    verification:
      - kind: unit
        ref: "app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Search includes pending and completed duplicate descriptions without mutating rows."
    requirement: QURY-06
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt#search includes both states duplicates and preserves canonical order"
        status: pass
    human_judgment: false
  - id: D3
    description: "Generated searchTodos returns complete stable-ID snapshots in due-date-then-ID order through the shared todos/count wrapper."
    requirement: QURY-07
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt#generated search returns both states in canonical full snapshots"
        status: pass
    human_judgment: false
  - id: D4
    description: "Blank normalized input is rejected before candidate reads and becomes typed invalid-argument without mutation."
    requirement: QURY-08
    verification:
      - kind: integration
        ref: "TodoQueryRepositoryTest and QueryTodoAppFunctionTest blank search cases"
        status: pass
    human_judgment: false
  - id: D5
    description: "No matches is a successful non-null empty list with count zero."
    requirement: QURY-09
    verification:
      - kind: integration
        ref: "QueryTodoAppFunctionTest#generated search returns empty wrapper and blank typed error without mutation"
        status: pass
    human_judgment: false
  - id: D6
    description: "An installed authorized search invocation produces sequential accessible input-free feedback without row effects or replay."
    verification:
      - kind: automated_ui
        ref: "TodoManagementScreenTest on Phone_API_36(AVD), 15/15 passed"
        status: pass
    human_judgment: true
    rationale: "Generated dispatch and active UI are automated separately; final installed external-caller-to-human perception remains an end-of-phase device UAT observation."
duration: 9 min
completed: 2026-07-22
status: complete
---

# Phase 3 Plan 2: Literal Unicode Todo Search Summary

**A generated `searchTodos` now performs deterministic NFC/full-fold literal matching across every Todo, returns ordered full snapshots, and shows sanitized replay-free proof in the active UI.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-22T01:56:30Z
- **Completed:** 2026-07-22T02:05:25Z
- **Tasks:** 2
- **Files modified:** 14

## Accomplishments

- Added Android ICU `NFC -> full default case fold -> NFC` keys with literal Kotlin substring matching, covering canonical equivalence, full-fold expansion, accent sensitivity, locale independence, and exact wildcard/whitespace behavior.
- Added one fixed all-row Room read and repository filtering that includes pending/completed duplicates while preserving due-date-then-ID order and rejecting blank input before DAO access.
- Added the generated `searchTodos` boundary using the shared full-snapshot wrapper and typed invalid-argument translation, plus accessible sequential input-free search snackbars with no persistence, replay, or row effects.
- Passed the complete focused matrix, full unit/compile/assembly wave gate, and all 28 connected API 36 UI tests.

## Task Commits

1. **Task 1: Establish the failing Unicode search end-to-end matrix** - `16f2b1e` (test, RED)
2. **Task 2: Deliver literal Unicode search with typed results and live proof** - `8d68e71` (feat, GREEN)
3. **Verification fix: Keep grouping fixture relative to device date** - `9178851` (fix)

## Files Created/Modified

- `TodoSearchText.kt`, `TodoRepository.kt`, and `TodoDao.kt` - ICU keys, blank validation, fixed ordered candidate reads, filtering, and sanitized outcomes.
- `BaseTodoAppFunctionService.kt` and `Todo.kt` - Generated provider declaration, typed search validation, and reuse of closed query operation/outcome values.
- `TodoScreen.kt` and `strings.xml` - Count/actionable-error search messages through the existing polite live-region snackbar.
- `TodoSearchTextTest.kt` and `TodoQueryRepositoryTest.kt` - Unicode/literal matrix, real Room both-state ordering, duplicates, empty success, and before-read blank rejection.
- `QueryTodoAppFunctionTest.kt` and `TodoQueryReactiveTest.kt` - Generated metadata/dispatch wrappers, typed errors, sanitized sequencing, and replay-zero proof.
- `TodoManagementScreenTest.kt`, `TodoScreenTest.kt`, and `CreateTodoAppFunctionTest.kt` - Connected search feedback, DAO compatibility, stable full inventory, and calendar-stable phase gates.

## Decisions Made

- Kept caller text entirely out of SQL: Room returns canonically ordered candidates and the repository applies Android ICU literal matching in memory.
- Applied NFC both before and after full default case folding so composed/decomposed descriptions match without compatibility normalization or accent stripping.
- Reused `TodoQueryResult` and the query event/effect path from Plan 03-01; search outcomes cannot structurally expose raw queries or stable IDs and never enter row highlight state.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test fixture] Ran Android ICU matcher tests under Robolectric API 36**
- **Found during:** Task 2 focused GREEN verification
- **Issue:** A plain host JUnit runner reached Android ICU method stubs and failed during matcher initialization.
- **Fix:** Added `RobolectricTestRunner` with SDK 36 to the matcher suite, exercising the actual platform ICU implementation required by the plan.
- **Files modified:** `app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt`
- **Verification:** All 21 focused host tests passed.
- **Committed in:** `8d68e71`

**2. [Rule 3 - Blocking] Extended complete-inventory and secondary DAO fixtures**
- **Found during:** Task 2 compile and full-suite compatibility review
- **Issue:** The exact generated-function inventory and `TodoScreenTest` DAO fake needed the new provider/DAO members to compile and remain exhaustive.
- **Fix:** Added `searchTodos` to the six-function inventory and implemented `listAllOrdered` in the secondary fake.
- **Files modified:** `CreateTodoAppFunctionTest.kt`, `TodoScreenTest.kt`
- **Verification:** Full unit suite and Android-test compilation passed.
- **Committed in:** `8d68e71`

**3. [Rule 1 - Connected test fixture] Scoped raw-query absence to exact snackbar text**
- **Found during:** Task 2 focused connected verification
- **Issue:** The original substring absence assertion also matched the intentionally visible Todo description containing the search term.
- **Fix:** Asserted the raw query is not rendered as its own message while retaining explicit row-neutral and count-message checks.
- **Files modified:** `TodoManagementScreenTest.kt`
- **Verification:** All 15 focused management-screen tests passed on API 36.
- **Committed in:** `8d68e71`

**4. [Rule 3 - Blocking] Made the pre-existing Today grouping fixture calendar-relative**
- **Found during:** Final full connected phase gate
- **Issue:** `TodoScreenTest` hard-coded 2026-07-21 as Today and failed after the API 36 device advanced to 2026-07-22.
- **Fix:** Derived the test boundary from `LocalDate.now()`, matching the production grouping clock and preventing calendar-rollover failures.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt`
- **Verification:** Focused 4/4 screen tests and final 28/28 connected tests passed.
- **Committed in:** `9178851`

---

**Total deviations:** 4 auto-fixed (2 Rule 1 test fixtures, 2 Rule 3 blocking compatibility/gate issues).
**Impact on plan:** The fixes preserve the locked query behavior and make verification exercise SDK 36 deterministically; no dependency, schema, permission, alternate provider, persisted diagnostics, fuzzy search, or pagination surface was added.

## Issues Encountered

- The sandbox intermittently denied the Gradle wrapper user-cache lock; the required wave and phase gates were rerun with approved Gradle cache/device access and passed.
- The first full connected gate exposed the date-relative fixture defect above; after the focused correction, the complete 28-test gate passed.

## TDD Gate Compliance

- RED: `16f2b1e` encoded domain, Room, generated dispatch, event, and connected UI behavior and failed on the intentionally absent matcher/DAO/repository/provider contracts.
- GREEN: `8d68e71` made all 21 focused host tests and all 15 focused connected tests pass.
- REFACTOR: No behavior-neutral refactor was needed; `9178851` is a separate blocking verification fix.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 3 now exposes both deterministic stable-ID recovery functions through the production generated provider with direct automated coverage for QURY-01 through QURY-09.
- Phase 4 can record query invocations using the established structured operations/results without changing search semantics or transient UI proof.
- Installed external Agent invocation remains the end-of-phase/manual environment observation; the repository, generated dispatcher, and active UI paths are automated independently.

## Self-Check: PASSED

- Both created files and all 14 modified production/test/resource files exist.
- Commits `16f2b1e`, `8d68e71`, and `9178851` exist in git history with no tracked deletions.
- Focused host tests, focused connected tests, full debug unit suite, Android-test compilation, debug assembly, and all 28 API 36 connected tests passed.
- Stub and threat-surface scans found no goal-blocking placeholders and no new dependency, network, file, auth, schema, manifest, permission, or alternate exported-component surface.

---
*Phase: 03-find-and-list*
*Completed: 2026-07-22*
