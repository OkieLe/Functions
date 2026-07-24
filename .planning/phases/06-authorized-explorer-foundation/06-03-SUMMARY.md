---
phase: 06-authorized-explorer-foundation
plan: "03"
subsystem: ui
tags: [android, compose, accessibility, readiness, tdd]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "01"
    provides: Independent Explorer launcher shell and Android application identity
  - phase: 06-authorized-explorer-foundation
    plan: "02"
    provides: Immutable six-stage fail-closed readiness snapshot
provides:
  - Lifecycle-safe immutable readiness dashboard presentation state
  - Always-visible accessible evidence cards with exact clipboard payloads
  - Ready-only fixed smoke-review entry seam
  - Distinct Material palette and developer-tool launcher icon
affects: [06-05-smoke-execution, 06-07-installed-acceptance, AOSP-03]

tech-stack:
  added: []
  patterns:
    - Immutable StateFlow replacement with cards retained during refresh
    - Stable-key LazyColumn evidence dashboard with semantic status descriptions
    - Aggregate-ready action gating with one fixed package and function identity

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt
    - explorer/src/main/res/values/colors.xml
    - explorer/src/main/res/values/themes.xml
    - explorer/src/main/res/drawable/ic_app_functions_explorer.xml
    - explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessViewModelTest.kt
    - explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/src/main/AndroidManifest.xml
    - explorer/src/main/res/values/strings.xml

key-decisions:
  - "Represent passing host-derived checks as local probes and repeat the clean-image acceptance limitation instead of claiming product integration proof."
  - "Keep the only downstream action typed to the fixed smoke package and function, and derive its presence solely from aggregate readiness."
  - "Use a stable eight-card dashboard: package identity, API/build identity, and all six ordered readiness gates."

patterns-established:
  - "Always-visible readiness: loading, refresh, error, blocked, and ready states all retain the complete card inventory."
  - "Exact evidence copy: clipboard payloads contain the visible title, status, evidence, and remediation without provider payloads."

requirements-completed: [AOSP-03]

coverage:
  - id: D1
    description: "All identity and readiness cards remain present through loading, every blocked stage, refresh, error, and ready states."
    requirement: AOSP-03
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessViewModelTest.kt"
        status: pass
      - kind: instrumentation
        ref: "explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt"
        status: compile-pass
    human_judgment: false
  - id: D2
    description: "Each card exposes visible status, evidence, remediation, semantic state, and an exact copy payload through a minimum 48dp control."
    requirement: AOSP-03
    verification:
      - kind: instrumentation
        ref: "ReadinessScreenTest#copyActionCopiesExactEvidenceAndRemediationPayload"
        status: compile-pass
      - kind: build
        ref: ":explorer:compileDebugAndroidTestKotlin"
        status: pass
    human_judgment: false
  - id: D3
    description: "Blocked snapshots cannot expose the smoke-review action; ready snapshots expose only the fixed fixture identity."
    requirement: AOSP-03
    verification:
      - kind: unit
        ref: "ReadinessViewModelTest#everyBlockedStagePublishesAllEvidenceAndNeverExposesSmokeReview"
        status: pass
      - kind: instrumentation
        ref: "ReadinessScreenTest#blockedFixturesExposeNoSmokeReviewActionAndReadyExposesExactlyOne"
        status: compile-pass
    human_judgment: false

duration: 12 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 3: Authorized Explorer Foundation Summary

**Always-visible Material readiness dashboard with immutable refresh state, exact copyable evidence, semantic status, and aggregate-ready fixed smoke gating**

## Performance

- **Duration:** 12 min
- **Started:** 2026-07-24T02:25:03Z
- **Completed:** 2026-07-24T02:36:48Z
- **Tasks:** 2
- **Files modified:** 10

## Accomplishments

- Added a lifecycle-safe `ReadinessViewModel` that preserves the full evidence-card inventory while loading or refreshing and atomically replaces it with one bounded repository snapshot.
- Made blocked and refresh-error states fail closed, while a ready snapshot can expose only the fixed smoke-provider package and function identity.
- Replaced the launcher shell with a scrollable Material dashboard whose cards show text status, evidence, remediation, semantic state descriptions, and exact 48dp copy actions.
- Added light/dark Explorer colors, a distinct code-and-node developer-tool icon, stable Compose tags/keys, and large-font reachability coverage.
- Preserved D-17 by labeling successful checks as local probes and displaying the clean-image installed-acceptance limitation rather than claiming product placement, grant, visibility, indexing, or Binder proof.

## Task Commits

Each task followed its RED/GREEN gates and was committed atomically:

1. **Task 1 RED: Add failing dashboard state contract** - `d4cbcac` (test)
2. **Task 1 GREEN: Implement fail-closed dashboard state** - `eb02e36` (feat)
3. **Task 2 RED: Add failing readiness dashboard UI contract** - `edf96b7` (test)
4. **Task 2 GREEN: Render accessible readiness dashboard** - `2608bf5` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt` - Owns immutable card presentation, refresh/error handling, exact copy payloads, and ready-only fixed action state.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt` - Renders the stable-key dashboard, semantics, clipboard controls, refresh affordance, and Explorer Material theme.
- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` - Constructs the repository-backed ViewModel and makes readiness the sole launcher content.
- `explorer/src/main/AndroidManifest.xml` - Applies the distinct icon and Explorer window theme.
- `explorer/src/main/res/values/strings.xml` - Adds dashboard action labels while retaining the locked application name.
- `explorer/src/main/res/values/colors.xml` - Defines light/dark Explorer accents and icon colors.
- `explorer/src/main/res/values/themes.xml` - Defines the Explorer activity theme.
- `explorer/src/main/res/drawable/ic_app_functions_explorer.xml` - Provides the distinct developer-tool vector icon.
- `explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessViewModelTest.kt` - Proves loading, every blocked stage, replacement refresh, bounded failure, and recreation behavior.
- `explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt` - Defines card, clipboard, semantics, gating, large-font, and light/dark UI contracts.

## Decisions Made

- Passing readiness evidence is presented as a local observation, not as authority for installed product integration.
- Dashboard identity is modeled as two cards plus all six repository probes so later blocked stages never disappear.
- The smoke-review action carries only `ReadinessRepository.FIXTURE_PACKAGE` and `FIXTURE_FUNCTION`; no arbitrary package, catalog, form, history, or execution target enters presentation state.
- Recreation always creates a fresh readiness check. No armed or one-shot call authorization exists in saved presentation state.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The managed sandbox could not write the shared Gradle wrapper cache; approved Gradle execution outside the sandbox completed both RED gates and all GREEN verification.

## Known Stubs

- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt:28` - The ready-only fixed smoke callback is the intentional integration seam for Plan 06-05, which owns review, explicit one-shot authorization, dispatch, and result UI. The current dashboard and action-gating goal is complete without claiming execution.

## TDD Gate Compliance

- Task 1 RED commit `d4cbcac` failed compilation because the dashboard ViewModel and presentation contracts did not exist.
- Task 1 GREEN commit `eb02e36` made the focused five-test ViewModel suite pass.
- Task 2 RED commit `edf96b7` failed compilation because the dashboard screen, semantic tags, and Explorer theme did not exist.
- Task 2 GREEN commit `2608bf5` made the complete Explorer unit suite, Android-test Kotlin compilation, and debug assembly pass.
- No refactor commits were necessary.

## Verification

- `:explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.readiness.ReadinessViewModelTest` — passed.
- `:explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug` — passed.
- Source scans found no catalog, general-form, history, arbitrary-execution, or `QUERY_ALL_PACKAGES` route in the Explorer launcher surface.
- Threat review found no unplanned endpoint, auth path, schema boundary, file access, or network surface. Clipboard output is bounded to the planned local evidence/remediation contract.

## User Setup Required

None for host build verification. Product-specific installed acceptance remains deferred under D-17.

## Next Phase Readiness

- Plan 06-05 can bind the typed ready-only callback to the fixed review, one-shot authorization, dispatch, and result flow.
- Plan 06-07 must still establish clean-image product placement, restricted grant, scoped visibility, indexing, enablement, and Binder evidence.
- This plan makes no installed product-integration or cross-package execution claim.

## Self-Check: PASSED

- All ten created/modified implementation and test files exist.
- Commits `d4cbcac`, `eb02e36`, `edf96b7`, and `2608bf5` exist in repository history.
- Focused ViewModel tests, the full Explorer unit suite, Android-test compilation, and debug assembly pass.
- The launcher surface contains every required readiness card and no blocked discovery or execution route.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
