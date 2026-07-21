---
phase: 01-create-and-see
plan: "04"
subsystem: appfunctions
tags: [android-app-functions, ksp, room, robolectric, api-36]
requires:
  - phase: 01-create-and-see
    plan: "03"
    provides: Application-owned Room repository shared with the visible Todo UI
provides:
  - Secure generated TodoAppFunctionService exposing one typed createTodo operation
  - Structured Todo result metadata with stable ID, description, due date, and completion state
  - Local generated-dispatch proof for persistence and typed atomic invalid-input rejection
affects: [01-05, 01-07, appfunctions, installed-uat]
tech-stack:
  added: []
  patterns: [annotated abstract AppFunctionService entry point, generated-service manifest binding, generated inventory contract test]
key-files:
  created: [app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt, app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt, app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt]
  modified: [app/src/main/AndroidManifest.xml]
key-decisions:
  - "Test the real generated TodoAppFunctionService and generated inventory directly because alpha10 AppFunctionTestRule only aggregates test-source functions and produced an empty same-pass aggregate inventory in this module."
  - "Treat the compiler's resources/assets/todo_app_functions.xml as the authoritative alpha10 metadata output and verify that exact asset is packaged in the APK."
patterns-established:
  - "App Function adapter: generated service -> annotated base service -> application-owned TodoRepository -> Room."
  - "Error boundary: translate only TodoValidationException into AppFunctionInvalidArgumentException; unexpected failures and cancellation retain their original behavior."
requirements-completed: [FUNC-01, FUNC-02]
coverage:
  - id: D1
    description: "The alpha10 compiler generates one protected createTodo service with explicit input and structured result metadata."
    requirement: FUNC-01
    verification:
      - kind: integration
        ref: "JDK17 ./gradlew :app:assembleDebug plus generated service/XML/APK/merged-manifest assertions"
        status: pass
    human_judgment: false
  - id: D2
    description: "Generated createTodo dispatch returns the persisted structured Todo through the application-shared repository."
    requirement: FUNC-01
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt#generated dispatch returns and persists the structured Todo"
        status: pass
    human_judgment: false
  - id: D3
    description: "Blank, malformed, and impossible inputs return typed invalid-argument errors without inserting rows."
    requirement: FUNC-02
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt#generated dispatch returns typed errors without inserts"
        status: pass
    human_judgment: false
duration: 24 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 4: Generated createTodo App Function Summary

**A permission-protected alpha10 generated service now dispatches createTodo into the shared Room repository and returns the persisted Todo's stable structured identity.**

## Performance

- **Duration:** 24 min
- **Started:** 2026-07-21T02:24:00Z
- **Completed:** 2026-07-21T02:47:39Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Declared the annotated abstract provider and supported-primitive result contract before inspecting compiler output.
- Registered only the generated service with `BIND_APP_FUNCTION_SERVICE`, the platform service action, and alpha10 schema/v2 metadata properties.
- Proved the real generated inventory and dispatcher return the persisted stable ID and structured fields while rejecting all planned invalid inputs atomically.

## Task Commits

Each task was committed atomically:

1. **Task 1: Implement the typed createTodo provider source** - `64c26cb` (feat)
2. **Task 2: Inspect generated artifacts, register the service, and prove execution** - `e87d1ec` (test)

## Files Created/Modified

- `TodoFunctionResult.kt` - Narrow serializable transport DTO and explicit result-field instructions.
- `BaseTodoAppFunctionService.kt` - Alpha10 entry point, shared repository lookup, create adapter, and narrow validation-error translation.
- `AndroidManifest.xml` - Exported generated service protected by the platform binding permission and metadata contract.
- `CreateTodoAppFunctionTest.kt` - Exact generated inventory plus real generated-dispatch success/error/persistence proof.

## Decisions Made

- Used the compiler-generated inventory and concrete service directly for local execution. Alpha10's documented `AppFunctionTestRule` registers functions from test code, while this module's test KSP aggregate remained empty even when a test entry point was generated; a duplicate test-only provider would have been misleading.
- Kept JDK 17 as the production build baseline and used JDK 21 only for Robolectric's API 36 sandbox, which explicitly requires Java 21.
- Asserted `resources/assets/todo_app_functions.xml`, the actual alpha10 KSP output, and additionally proved it is packaged at `assets/todo_app_functions.xml` in the APK.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Corrected the generated metadata path to alpha10's asset output**
- **Found during:** Task 2 generated-output inspection
- **Issue:** The plan expected `generated/ksp/debug/resources/xml/todo_app_functions.xml`, but alpha10 generates `generated/ksp/debug/resources/assets/todo_app_functions.xml`.
- **Fix:** Verified the compiler's exact asset path and confirmed the asset is packaged in the debug APK.
- **Files modified:** Verification harness only; no product source correction was required.
- **Verification:** Exact generated XML field assertions and APK entry assertion passed.
- **Committed in:** `e87d1ec`

**2. [Rule 3 - Blocking] Replaced empty AppFunctionTestRule aggregation with real generated-service execution**
- **Found during:** Task 2 focused local test
- **Issue:** Alpha10's test KSP generated the test service/inventory but its same-pass aggregate inventory was empty, so `AppFunctionTestRule` discovered zero functions. It also documents test-source registration rather than production-provider discovery.
- **Fix:** Exercised the production-generated `TodoAppFunctionService` directly with requests built from the production-generated inventory, preserving a truthful end-to-end local dispatch boundary.
- **Files modified:** `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt`
- **Verification:** All three focused tests passed, including generated dispatch and typed error responses.
- **Committed in:** `e87d1ec`

**3. [Rule 3 - Blocking] Split Robolectric and production build JVMs**
- **Found during:** Task 2 API 36 local test startup
- **Issue:** Robolectric rejected API 36 on Java 17 and explicitly requires Java 21 for that sandbox.
- **Fix:** Ran the API 36 local simulation on installed Java 21 while retaining and re-running the production assembly on the pinned JDK 17 baseline.
- **Files modified:** None.
- **Verification:** Focused API 36 tests and JDK 17 debug assembly both passed.
- **Committed in:** `e87d1ec`

**4. [Rule 2 - Correctness] Made DTO instruction annotation targets explicit**
- **Found during:** Task 2 final build review
- **Issue:** Kotlin warned that the default constructor-property annotation target will change in a future compiler.
- **Fix:** Applied `@param:AppFunctionInstruction` explicitly so alpha10 metadata generation remains stable and warning-free.
- **Files modified:** `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt`
- **Verification:** Regenerated XML retains instructions for all four result fields; focused tests and assembly pass.
- **Committed in:** `e87d1ec`

**Total deviations:** 4 auto-fixed (1 missing critical metadata stability, 3 blocking preview/test integration issues).
**Impact on plan:** Product scope and provider architecture are unchanged; verification now follows the artifacts and execution behavior actually published by alpha10.

## Issues Encountered

- Gradle cache access required approved execution outside the workspace sandbox.
- App Functions remains a preview API. Plan 01-05 still owns authoritative installed platform discovery and activity-closed execution on API 36.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 01-05 can install the debug APK, list the packaged createTodo metadata, and execute the protected generated service through platform tooling.
- The exact function ID is `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo`.
- No provider blocker remains; real cross-package privilege remains an installed-environment precondition.

## Self-Check: PASSED

- All declared provider, manifest, test, generated-service, generated-asset, merged-manifest, APK, and summary files exist.
- Task commits `64c26cb` and `e87d1ec` are present in git history.
- JDK 17 `:app:assembleDebug`, API 36 focused generated-service tests, generated metadata assertions, packaged asset assertion, merged-manifest assertions, and `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
