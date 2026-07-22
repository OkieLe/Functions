---
phase: 04-discover-and-diagnose
plan: "03"
subsystem: database
tags: [room, migration, instrumented-tests, persistence, audit-history]
requires:
  - phase: 04-discover-and-diagnose
    plan: "02"
    provides: schema-v2 invocation aggregates and deterministic history mapping
provides:
  - Explicit production Room migration from schema 1 to schema 2
  - Seeded Todo preservation proof across the 1-to-2 upgrade
  - Complete invocation aggregate persistence proof across close and reopen
affects: [04-diagnostics-ui, 05-installed-agent-verification]
tech-stack:
  added: [kotlinx-serialization-core 1.8.1 runtime alignment]
  patterns: [explicit non-destructive Room migration, exported-schema device validation, named-database reopen proof]
key-files:
  created:
    - app/src/androidTest/java/io/github/ole/todo/data/TodoDatabaseMigrationTest.kt
    - app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt
    - app/build.gradle.kts
key-decisions:
  - "Mirror exported schema 2 exactly in one explicit MIGRATION_1_2 and register it on every production open."
  - "Package committed Room schemas as androidTest assets so MigrationTestHelper validates the real upgrade contract."
  - "Align kotlinx-serialization-core to 1.8.1 because Room 2.8.4 migration bundles execute with the 1.8.1 JSON serializer on device."
patterns-established:
  - "Migration proof: seed the committed prior schema, validate the explicit migration, then reopen through production wiring."
  - "Durability proof: write complete parent and ordered children, close the file, then observe through a fresh repository."
requirements-completed: [DIAG-01, DIAG-02, DIAG-03]
coverage:
  - id: D1
    description: "A schema-1 installation upgrades through production MIGRATION_1_2 without changing its existing Todo and begins with empty invocation history."
    requirement: DIAG-03
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/TodoDatabaseMigrationTest.kt#schemaOneTodoSurvivesProductionMigrationWithEmptyHistory"
        status: pass
    human_judgment: false
  - id: D2
    description: "Successful query history preserves exact inputs, count, every returned Todo field, and child ordinal order across database close and reopen."
    requirement: DIAG-01
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt#completeAggregatesSurviveCloseAndReopenInDeterministicOrder"
        status: pass
    human_judgment: false
  - id: D3
    description: "Typed failure history preserves exact inputs, category, actionable message, and deterministic equal-timestamp ordering across reopen."
    requirement: DIAG-02
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt#completeAggregatesSurviveCloseAndReopenInDeterministicOrder"
        status: pass
    human_judgment: false
duration: 8 min
completed: 2026-07-22
status: complete
---

# Phase 4 Plan 3: Migration and Reopen Proof Summary

**Existing Todo databases now upgrade through an explicit non-destructive Room migration while complete success and typed-failure audit aggregates survive close and reopen in deterministic order.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-07-22T04:18:52Z
- **Completed:** 2026-07-22T04:26:46Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Added and registered `MIGRATION_1_2` SQL matching the committed schema-2 tables, foreign keys, primary keys, and indexes without destructive fallback.
- Proved a Todo seeded into a real schema-1 database survives migration unchanged and that newly added history starts empty.
- Proved complete query-success and typed-failure aggregates survive close/reopen with timestamp-plus-ID parent ordering and explicit child ordinal ordering.

## Task Commits

1. **Task 1: Establish failing upgrade and reopen proofs** - `afbc250` (test, RED)
2. **Task 2: Finalize schema v2 migration and persistent aggregate integrity** - `e723901` (feat, GREEN)

## Files Created/Modified

- `TodoDatabaseMigrationTest.kt` - Seeds committed schema 1, validates migration 1→2, and reopens via production database wiring.
- `InvocationPersistenceTest.kt` - Persists representative success/failure aggregates and checks every field and ordering rule after reopen.
- `TodoDatabase.kt` - Defines and registers the explicit schema-2 migration.
- `app/build.gradle.kts` - Packages exported schemas for device tests and aligns Room migration serialization runtime compatibility.
- `2.json` - Existing exported schema-2 authority; regeneration remained byte-identical to the committed artifact.

## Decisions Made

- Kept every migration statement additive and matched to Room's exported schema instead of recreating any existing table.
- Reopened migrated and persistence databases through `TodoDatabase.open` so tests cover the same migration registration used by the app and service.
- Used equal timestamps with IDs `invocation-z` and `invocation-a` to prove the declared invocation-ID descending tie-breaker rather than incidental insertion order.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking test configuration] Packaged exported Room schemas for instrumented tests**
- **Found during:** Task 2 focused connected verification
- **Issue:** `MigrationTestHelper` could not find the committed schema JSON files in the Android-test APK assets.
- **Fix:** Added the schema directory to the `androidTest` asset source set.
- **Files modified:** `app/build.gradle.kts`
- **Verification:** The helper created schema 1, validated schema 2, and the focused connected suite passed.
- **Committed in:** `e723901`

**2. [Rule 3 - Blocking dependency compatibility] Aligned the migration serializer runtime**
- **Found during:** Task 2 focused connected verification
- **Issue:** Runtime resolution selected serialization core 1.7.3 while Room 2.8.4's migration bundle used serialization JSON 1.8.1, causing `AbstractMethodError` during schema loading.
- **Fix:** Declared serialization core 1.8.1 so the on-device serializer interfaces match.
- **Files modified:** `app/build.gradle.kts`
- **Verification:** Both focused connected tests and the complete debug unit/build regression gate passed.
- **Committed in:** `e723901`

---

**Total deviations:** 2 auto-fixed (2 Rule 3 blocking issues).
**Impact on plan:** Both changes enable the planned authoritative migration test; product behavior and phase scope are unchanged.

## Issues Encountered

- The RED compile failed specifically because `TodoDatabase.MIGRATION_1_2` did not exist, confirming the intended missing production behavior before implementation.
- The first two focused device runs exposed test packaging and runtime-linkage prerequisites; both were corrected and the same two-test command then passed.

## TDD Gate Compliance

- RED: `afbc250` added the migration/reopen specifications, and Android-test compilation failed on the absent migration symbol.
- GREEN: `e723901` supplied the explicit production migration and test runtime wiring; focused connected tests and the full regression build passed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 04-04 can safely render long-lived audit data through `InvocationHistoryRepository` knowing every aggregate survives a real file reopen.
- Existing installed schema-1 Todo data is protected by the production migration path.

## Self-Check: PASSED

- Both created instrumented test files and both modified production/configuration files exist.
- Commits `afbc250` and `e723901` exist and contain no tracked deletions.
- Focused connected tests, full debug unit tests, Android-test compilation, debug assembly, and `git diff --check` passed.
- The migration contains no destructive fallback, drop, or Todo-delete statement; stub and unexpected threat-surface scans found no goal-blocking issue.

---
*Phase: 04-discover-and-diagnose*
*Completed: 2026-07-22*
