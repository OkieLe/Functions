---
phase: 06-authorized-explorer-foundation
plan: "05"
subsystem: app-functions-caller
tags: [android, appfunctions, compose, authorization, state-machine, tdd]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "02"
    provides: Fail-closed readiness pipeline and isolated AndroidX App Functions gateway
  - phase: 06-authorized-explorer-foundation
    plan: "03"
    provides: Always-visible readiness dashboard and ready-only smoke seam
  - phase: 06-authorized-explorer-foundation
    plan: "04"
    provides: Independent fixed zero-argument smoke provider contract
provides:
  - Frozen fixed-call review with an ephemeral one-call authorization token
  - Exactly-once alpha10 dispatch using AppFunctionData.EMPTY
  - Bounded discovery, readiness, review, dispatch, and result evidence
  - Duplicate, recreation, refresh, wrong-marker, and no-retry regression coverage
affects: [06-07-installed-acceptance, AOSP-04]

tech-stack:
  added: []
  patterns:
    - Authorization token consumed atomically before suspend dispatch
    - Preview execution response normalized to local bounded outcomes at the gateway
    - Cross-package payload and exception content never enters presentation state

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeContract.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeStateMachine.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/smoke/SmokeStateMachineTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessViewModelTest.kt
    - explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt

key-decisions:
  - "Keep readiness probing and fixed smoke dispatch as separate narrow interfaces even though AndroidXAppFunctionGateway implements both."
  - "Store only local smoke states and failure categories; compare the provider marker inside the state machine and discard all raw response content."
  - "Treat host state-machine tests, Android-test compilation, and release assembly as application-path evidence only; installed Binder execution remains unproven under D-17."

patterns-established:
  - "Exactly-once review cycle: Ready → Reviewing(token) → Dispatching → Passed/Failed, with a new token required after an explicit ready reset."
  - "Refresh-safe dispatch: readiness changes cannot open a second review while a call is in flight, and a non-ready completion cannot publish a result."
  - "Fixed gateway boundary: target package, function identifier, and AppFunctionData.EMPTY are constructed only inside AndroidXAppFunctionGateway."

requirements-completed: []

coverage:
  - id: D1
    description: "The immutable review contains the exact independent fixture package, function identifier, zero arguments, harmless behavior, and expected marker."
    requirement: AOSP-04
    verification:
      - kind: unit
        ref: "SmokeStateMachineTest#readyOpensOneFrozenReviewMatchingTheIndependentFixtureContract"
        status: pass
      - kind: instrumentation
        ref: "ReadinessScreenTest#reviewIsNonEditableAndShowsTheExactFixedHarmlessCallBeforeAuthorization"
        status: compile-pass
    human_judgment: false
  - id: D2
    description: "Duplicate authorization, repeated callbacks, recreation, and refresh cannot dispatch a second call, and failures never auto-retry."
    requirement: AOSP-04
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/smoke/SmokeStateMachineTest.kt"
        status: pass
      - kind: unit
        ref: "ReadinessViewModelTest#duplicateAuthorizationThroughViewModelDispatchesOnlyOnce"
        status: pass
    human_judgment: false
  - id: D3
    description: "The application constructs only the fixed zero-argument alpha10 request and maps results/errors to bounded local evidence."
    requirement: AOSP-04
    verification:
      - kind: build
        ref: "JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleRelease"
        status: pass
      - kind: other
        ref: "Source scan for fixed ExecuteAppFunctionRequest fields, AppFunctionData.EMPTY, raw payload/error rendering, project dependencies, and QUERY_ALL_PACKAGES"
        status: pass
    human_judgment: false
  - id: D4
    description: "Independent installed discovery and Binder execution return the expected marker on the approved clean Android 16 image."
    requirement: AOSP-04
    verification:
      - kind: manual
        ref: "Plan 06-07 clean-image installed acceptance under D-17"
        status: pending
    human_judgment: true

duration: 23 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 5: Authorized Explorer Foundation Summary

**Fixed alpha10 zero-argument smoke dispatch with immutable review, consumed one-call authorization, refresh-safe exactly-once state, and bounded stage evidence**

## Performance

- **Duration:** 23 min
- **Started:** 2026-07-24T02:54:34Z
- **Completed:** 2026-07-24T03:17:38Z
- **Tasks:** 2
- **Files modified:** 9

## Accomplishments

- Added an Explorer-owned copy of the independent fixture identity and a state machine that freezes review details, consumes one ephemeral token before suspension, and requires a new review cycle for another call.
- Extended the AndroidX alpha10 gateway with one fixed `ExecuteAppFunctionRequest` using the smoke package, function identifier, and `AppFunctionData.EMPTY`.
- Mapped success, provider rejection, security rejection, unsupported execution, platform failure, and marker mismatch to bounded local outcomes without rendering or logging raw provider content.
- Wired readiness, review, authorization, dispatch, refresh, pass, failure, and reset behavior through the launcher ViewModel and dashboard.
- Added regression coverage for double taps, repeated callbacks, recreation, refresh during dispatch, wrong markers, gateway errors, no retry, non-editable review, disabled dispatch action, and stage-specific UI evidence.

## Task Commits

Each TDD gate was committed atomically:

1. **Task 1 RED: Add failing one-call smoke contract** - `4d61469` (test)
2. **Task 1 GREEN: Enforce one-call smoke authorization** - `82da630` (feat)
3. **Task 2 RED: Add failing smoke dashboard contract** - `d6690d3` (test)
4. **Task 2 GREEN: Wire fixed authorized smoke dispatch** - `8098382` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeContract.kt` - Duplicates only the fixed fixture package, function, harmless behavior, and marker across the independent module boundary.
- `explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeStateMachine.kt` - Owns immutable review, token consumption, exactly-once dispatch, refresh safety, and bounded terminal states.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` - Isolates alpha10 fixed-request construction and response/error normalization.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt` - Coordinates readiness refresh with the smoke state machine and exposes no editable target.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt` - Renders fixed review, explicit authorization, disabled dispatch, stage evidence, bounded result, and ready reset.
- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` - Replaces the intentional Plan 06-03 callback stub with the production gateway/state-machine route.
- `explorer/src/test/java/io/github/ole/funcexplorer/smoke/SmokeStateMachineTest.kt` - Proves fixed review, exactly-once authorization, recreation/refresh safety, failure bounds, and no retry.
- `explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessViewModelTest.kt` - Proves duplicate ViewModel authorization and fail-closed refresh coordination.
- `explorer/src/androidTest/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt` - Defines the fixed review and bounded stage-evidence Compose contracts.

## Decisions Made

- Readiness search/enabled operations remain on `AppFunctionGateway`; fixed execution uses the separate `SmokeDispatcher` seam. The AndroidX implementation owns both without forcing readiness fakes to implement execution.
- Provider marker content is used only for exact equality inside the state machine. A pass stores no returned string, and failures store no exception text, extras, stack trace, or provider payload.
- The ready-reset control returns only to `Ready`; a second invocation still requires opening a new immutable review and consuming a new token.
- AOSP-04 remains open. D-17 requires Plan 06-07 to prove product placement, grant, visibility, indexing, enablement, and Binder execution on the approved clean image.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Prevented refresh from opening a concurrent dispatch**
- **Found during:** Task 2 ViewModel integration
- **Issue:** A readiness refresh could replace `Dispatching` with `Blocked` and then `Ready`, making a second review possible while the first suspend call remained in flight.
- **Fix:** Retained `Dispatching` across readiness changes, tracked the latest readiness separately, and published the terminal result only when readiness remained valid.
- **Files modified:** `SmokeStateMachine.kt`, `SmokeStateMachineTest.kt`
- **Verification:** `readinessRefreshCannotOpenASecondCallWhileDispatchIsInFlight` passes with one gateway call.
- **Commit:** `8098382`

**2. [Rule 2 - Missing Critical Functionality] Connected the launcher to the production smoke route**
- **Found during:** Task 2 production wiring
- **Issue:** Plan 06-03 intentionally left `MainActivity` with an empty callback, but Plan 06-05's file list omitted that launcher file. Leaving it unchanged would make the implemented review and dispatch unreachable.
- **Fix:** Reused one `AndroidXAppFunctionGateway` for readiness and fixed dispatch, passed it to `ReadinessViewModel`, and removed the callback stub.
- **Files modified:** `MainActivity.kt`
- **Verification:** Full Explorer unit suite, Android-test Kotlin compilation, and release assembly pass.
- **Commit:** `8098382`

**3. [Rule 3 - Blocking] Kept readiness and execution gateway seams independent**
- **Found during:** Task 2 GREEN compilation
- **Issue:** Making `AppFunctionGateway` inherit the smoke dispatcher forced all readiness-only test fakes to implement execution and blocked the unit suite.
- **Fix:** Kept `AppFunctionGateway` and `SmokeDispatcher` narrow and separate while the AndroidX adapter implements both.
- **Files modified:** `AppFunctionGateway.kt`
- **Verification:** The complete Explorer unit suite compiles and passes.
- **Commit:** `8098382`

**Total deviations:** 3 auto-fixed (1 bug, 1 missing critical functionality, 1 blocking issue).
**Impact:** The fixes strengthen exactly-once behavior and complete the planned production route without expanding the fixed target, adding dependencies, or changing the D-17 acceptance boundary.

## Issues Encountered

- The managed sandbox could not write the shared Gradle wrapper cache. Approved Gradle execution outside the sandbox completed both RED/GREEN cycles and final verification.
- Context7 did not surface the alpha10 execution signatures. The locally resolved official alpha10 AAR was inspected directly for the exact request, response, return-value, and typed-exception APIs.

## Known Stubs

None. The Plan 06-03 launcher callback stub was removed, and all fixed smoke presentation states are backed by the production state machine.

## TDD Gate Compliance

- Task 1 RED commit `4d61469` failed test compilation because the smoke contract and state machine did not exist.
- Task 1 GREEN commit `82da630` made the focused six-case state-machine suite pass; Task 2 added the seventh refresh/concurrency regression.
- Task 2 RED commit `d6690d3` failed Android-test compilation because the smoke presentation state, tags, fixed review, and callbacks did not exist.
- Task 2 GREEN commit `8098382` made the full Explorer unit suite and Android-test Kotlin compilation pass.
- No refactor commits were necessary.

## Verification

- `:explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.smoke.SmokeStateMachineTest` — passed.
- `:explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.smoke.SmokeStateMachineTest --tests io.github.ole.funcexplorer.readiness.ReadinessViewModelTest` — passed.
- `:explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleRelease` — passed after the final commit.
- Source scans confirm the only execution request uses `SmokeContract.PACKAGE_NAME`, `SmokeContract.FUNCTION_ID`, and `AppFunctionData.EMPTY`.
- Source scans found no raw error-message/result rendering, `QUERY_ALL_PACKAGES`, Todo coupling, arbitrary target input, or Explorer project dependency on the smoke provider.

## Threat Flags

None. The planned human-review → authorization and Explorer → provider Binder boundaries are covered by T-06-01, T-06-02, and T-06-05; no unplanned endpoint, schema, file-access, auth, or network surface was introduced.

## User Setup Required

None for host build verification. Clean-image installed acceptance remains mandatory in Plan 06-07 under D-17.

## Next Phase Readiness

- The application-side fixed smoke workflow is ready for the approved product's installed acceptance sequence.
- Plan 06-07 must still prove `/product` placement, restricted permission grant, scoped visibility, metadata indexing, enabled state, different package/UID identity, and Binder return of the exact marker.
- Host state-machine tests and release assembly do not satisfy or replace that clean-image evidence.

## Self-Check: PASSED

- All nine created/modified implementation and test files exist.
- Commits `4d61469`, `82da630`, `d6690d3`, and `8098382` exist in repository history.
- The focused state-machine/ViewModel suites and final plan-level build command pass.
- AOSP-04 remains pending, and no D-17 installed-product claim was recorded.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
