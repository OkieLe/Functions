---
phase: 07-provider-neutral-function-catalog
plan: "05"
subsystem: ui
tags: [kotlin, compose, robolectric, app-functions, navigation]

requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "02"
    provides: Provider-neutral catalog repository and normalized discovery boundary
  - phase: 07-provider-neutral-function-catalog
    plan: "03"
    provides: One-load CatalogViewModel with current-key detail lookup
  - phase: 07-provider-neutral-function-catalog
    plan: "04"
    provides: Read-only catalog and detail Compose surfaces
provides:
  - Readiness-gated activity route from diagnostics through catalog to current-key detail
  - Lazy one-time catalog discovery with retained query and snapshot across detail navigation
  - Executable provider-neutral manifest and source contract guards
  - Runnable API-36 Robolectric readiness UI coverage
affects: [07-06-installed-catalog-verification, 08-metadata-driven-forms, 09-confirmed-execution]

tech-stack:
  added: []
  patterns:
    - Activity-owned closed Readiness/Catalog/Detail(FunctionKey) route
    - Shared lightweight dependency holder with dedicated ViewModel factories
    - Lazy-list host Compose tests scroll through the owning container

key-files:
  created:
    - explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt
  removed:
    - explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt

key-decisions:
  - "Create and retain CatalogViewModel only on the first readiness-authorized catalog entry so navigation and resume do not silently rediscover."
  - "Carry only FunctionKey in detail route state and resolve detail against the current CatalogViewModel snapshot."
  - "Keep the Phase 6 fixed smoke workflow beside, but independent from, the generic Browse functions route."

patterns-established:
  - "Route authority: readiness is the only catalog entry point; blocked and error states expose no browse callback."
  - "Provider-neutral guard: manifest breadth, provider literals, and general execution affordances fail fixture-backed host tests."

requirements-completed: [DISC-01, DISC-03, DISC-04, DISC-05]

coverage:
  - id: D1
    description: "The production manifest remains service-scoped and catalog surfaces reject provider-specific literals and hidden execution affordances."
    requirement: DISC-05
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*ExplorerIndependenceTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Browse functions is available only after aggregate readiness and remains independent from the fixed smoke review workflow."
    requirement: DISC-01
    verification:
      - kind: automated_ui
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*ReadinessScreenTest'"
        status: pass
    human_judgment: false
  - id: D3
    description: "Activity wiring lazily creates one catalog ViewModel, routes detail by FunctionKey, and preserves normal back navigation without lifecycle or polling refresh."
    requirement: DISC-03
    verification:
      - kind: integration
        ref: "./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug"
        status: pass
    human_judgment: false

duration: 6 min
completed: 2026-07-24
status: complete
---

# Phase 07 Plan 05: Readiness-Gated Catalog Routing Summary

**A readiness-authorized activity route now opens one retained provider-neutral catalog, navigates to current-snapshot details by FunctionKey, and returns normally without hidden refresh or execution paths.**

## Performance

- **Duration:** 6 min
- **Started:** 2026-07-24T08:57:00Z
- **Completed:** 2026-07-24T09:02:36Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Strengthened the Explorer independence contract with fixture-proven rejection of broad package visibility, provider-specific catalog literals, and general catalog/detail execution affordances while retaining the exact scoped service query and restricted permission.
- Added a ready-only 48dp Browse functions action without changing the fixed smoke review and dispatch workflow.
- Wired a closed activity-owned Readiness/Catalog/Detail route that lazily creates the catalog ViewModel once, retains its snapshot and query across detail navigation, carries only FunctionKey, and resolves details from current authority.
- Moved readiness Compose coverage to the API-36 Robolectric host suite and kept Android-test compilation plus the full local Explorer build green.

## Task Commits

Each task was committed atomically:

1. **Task 1: Strengthen provider-neutral and scoped-visibility guards** - `9ac6b6b` (test)
2. **Task 2: Wire readiness-gated catalog and detail routes** - `7480db9` (feat)

## Files Created/Modified

- `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt` - Scoped manifest, provider neutrality, and inspection-only source guards.
- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` - Shared dependencies, lazy catalog factory, and closed activity route.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt` - Ready-only Browse functions action and callback.
- `explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt` - Runnable readiness, browse gating, smoke preservation, accessibility, and configuration contracts.
- `explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt` - Removed after its coverage moved to the host suite.

## Decisions Made

- Instantiate the catalog ViewModel through the activity ViewModelStore on first Browse functions selection, not during activity creation or lifecycle events.
- Keep route values closed to `Readiness`, `Catalog`, and `Detail(FunctionKey)`; AndroidX metadata and function values never become navigation state.
- Preserve all fixed smoke authorization and execution behavior inside readiness while exposing catalog browsing as a separate callback.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Adapted moved Compose tests to runnable lazy-list host semantics**
- **Found during:** Task 2 focused Robolectric verification
- **Issue:** The former instrumented suite repeatedly replaced rule content and queried offscreen lazy items as if all rows were composed, causing nine host failures after the planned move.
- **Fix:** Kept one mutable composition per test and scrolled the owning LazyColumn to each tagged item before assertion.
- **Files modified:** `explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt`
- **Verification:** Focused readiness/independence tests and the full local Wave 5 gate pass.
- **Committed in:** `7480db9`

---

**Total deviations:** 1 auto-fixed (1 blocking issue).
**Impact on plan:** The correction makes the requested host suite genuinely runnable without changing production behavior or expanding scope.

## Issues Encountered

The moved Compose suite required host-correct lazy-list scrolling and single-composition state updates; the Rule 3 adjustment above resolved both failures.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 07-06 can perform separately approved installed catalog verification against this reachable route.
- Phase 8 can extend the current-key detail seam without changing provider-neutral route identity.
- Local results remain explicitly non-authoritative for installed AOSP behavior; no ADB, emulator, device, AOSP, deployment, install, or installed verification was performed.

## Known Stubs

None. Empty callbacks and generated fixture values occur only in host tests; production catalog, detail, refresh, and back routes are fully wired.

## Threat Flags

None. The route adds no endpoint, file access, schema change, general execution request, package enumeration, observer, polling loop, or broadcast receiver.

## Self-Check: PASSED

- All four current created or modified files exist, and the instrumented test path was intentionally replaced by its host-test path.
- Task commits `9ac6b6b` and `7480db9` exist.
- Focused `ExplorerIndependenceTest` and `ReadinessScreenTest` suites pass.
- Full `:explorer:testDebugUnitTest`, `:explorer:compileDebugAndroidTestKotlin`, and `:explorer:assembleDebug` gate passes.
- Source inspection confirms exact `FunctionKey` detail routing and no provider literal, broad visibility, form, review, general execution, lifecycle observer, polling, or package-broadcast refresh.
- No installed or device interaction was performed or claimed.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-24*
