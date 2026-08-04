---
phase: 19-exact-invocation-reliability
plan: "11"
subsystem: android-sdk-contract
tags: [kotlin, android, app-functions, facade, abi, testing]
requires:
  - phase: 19-10
    provides: Kotlin-private exact invocation implementation behind AppFunctionSdk
provides:
  - Facade-only source, reflection, and release-AAR checks for the two AppFunctionSdk factories
  - Explicit evidence that JVM-visible Kotlin helpers are unsupported implementation details
  - Reliability matrix retaining the unrun API-36+ runtime proof window
affects: [RUN-04, release-contract, phase-19-validation]
tech-stack:
  added: []
  patterns: [facade-scoped artifact inspection, source checks for test-only drivers, classified runtime evidence]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md
    - .planning/phases/19-exact-invocation-reliability/19-VALIDATION.md
key-decisions:
  - "RUN-04 guards only the documented AppFunctionSdk facade and its two create overloads."
  - "Kotlin-private helper JVM visibility is unsupported implementation detail, not a bytecode-private acceptance claim."
patterns-established:
  - "Inspect only documented facade declarations in release AAR tests; keep all-class scans diagnostic-only."
requirements-completed: [RUN-04]
coverage:
  - id: D1
    description: AppFunctionSdk exposes exactly its two documented portable create factories in source, reflection, and the release artifact.
    requirement: RUN-04
    verification:
      - kind: integration
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt#releaseAarRetainsExactlyTheTwoDocumentedFacadeFactories"
        status: pass
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt#documentedFacadeDeclaresExactlyTwoPortableCreateFactories"
        status: pass
    human_judgment: false
  - id: D2
    description: Local behavior and facade contract evidence remain distinct from the unrun privileged API-36+ proof.
    requirement: RUN-04
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest"
        status: pass
    human_judgment: false
metrics:
  duration: 18m
  completed: 2026-08-04
status: complete
---

# Phase 19 Plan 11: Facade ABI Evidence Summary

**The Android SDK now protects only the two supported `AppFunctionSdk.create` factories, while keeping Kotlin helper bytecode visibility explicitly outside the supported contract.**

## Accomplishments

- Replaced the invalid archive-wide export allowlist with a release-AAR check scoped solely to the documented facade factories and portable client return type.
- Added reflection/source checks that reject Android transport or test authority in supported factory signatures, keep drivers in test source, and prevent helper names from entering public documentation/API baselines.
- Classified the final evidence honestly: deterministic local tests and facade-contract checks pass; privileged API-36+ proof remains **UNRUN — NOT RUNTIME-PROVEN**.

## Task Commits

1. **Task 1: Prove the documented two-overload Kotlin facade contract** — `84f76ae` (test)
2. **Task 2: Align reliability evidence and final validation with the D-18 contract** — `935eaa8` (docs)

## Files Created/Modified

- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` — release artifact inspection limited to `AppFunctionSdk`.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt` — source/reflection contract checks for supported factories and unsupported helpers.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — follows Kotlin consolidation for private result-conversion coverage.
- `.planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md` — D-18 evidence classification.
- `.planning/phases/19-exact-invocation-reliability/19-VALIDATION.md` — passing facade and local-matrix records.

## Decisions Made

- The Android consumer ABI is the documented facade, not an assertion that every Kotlin helper is physically JVM-inaccessible.
- Whole-AAR scans can inform diagnostics but cannot accept or reject RUN-04 under D-18.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Updated a stale API-boundary source assertion after Kotlin consolidation.**
- **Found during:** Task 1 verification
- **Issue:** `ApiBoundaryTest` referenced the removed standalone `AndroidResultDecoder.kt`, preventing the planned facade suite from running.
- **Fix:** Asserted that `AndroidResultDecoder` remains private in consolidated `AppFunctionSdk.kt`.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`
- **Verification:** Focused facade command and full local/facade matrix passed.
- **Committed in:** `84f76ae`

**Total deviations:** 1 auto-fixed (Rule 3).

## TDD Gate Compliance

The pre-existing archive-wide assertion failed as expected because Kotlin helpers are JVM-visible. The approved facade behavior already existed when the replacement test was introduced, so the focused replacement contract passed without a production GREEN change; the task commit records the new regression gate.

## Verification

- Passed: `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'`
- Passed: `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest`
- Passed: `rg -F 'UNRUN — NOT RUNTIME-PROVEN' .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md`

## Self-Check: PASSED

- Task commits `84f76ae` and `935eaa8` exist.
- All five changed contract/evidence files exist.
- No known stubs or new threat surface were introduced.

## Next Phase Readiness

RUN-04 has an honest facade contract gate. The qualifying privileged API-36+ runtime exercise remains intentionally deferred.

---
*Phase: 19-exact-invocation-reliability*
*Completed: 2026-08-04*
