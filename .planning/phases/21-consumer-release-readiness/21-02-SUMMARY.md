---
phase: 21-consumer-release-readiness
plan: "02"
subsystem: release-verification
tags: [kotlin, abi, android, aar, robolectric, diagnostics]
requires:
  - phase: 21-consumer-release-readiness
    provides: checked ABI task names and release AAR artifact route
provides:
  - reviewed v2.3 Kotlin ABI baseline enforced by normal verification
  - exact supported Android release-facade factory contract
  - focused outcome, one-shot dispatch, and redacted diagnostics release semantics
affects: [21-03, sdk-release]
tech-stack:
  added: []
  patterns: [Kotlin legacy ABI baseline, focused minified-AAR facade inspection, release-owned semantic tests]
key-files:
  created: []
  modified:
    - agent-sdk-api/api/agent-sdk-api.api
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
key-decisions:
  - "Normal release verification uses checkLegacyAbi; updateLegacyAbi follows a reviewed generated diff and migration-guide review."
  - "Only the two AppFunctionSdk.create factories returning the portable client are supported Android facade ABI."
patterns-established:
  - "Release semantics complement compatibility snapshots with public outcomes, one-shot dispatch, and fixed-redaction assertions."
requirements-completed: [REL-01]
duration: 7min
completed: 2026-08-04
status: complete
---

# Phase 21 Plan 02: ABI and Release Semantics Summary

**The v2.3 API baseline, minified AAR facade, and no-replay/privacy semantics are now mechanically locked for release verification.**

## Performance

- **Duration:** 7min
- **Completed:** 2026-08-04T07:14:35Z
- **Tasks:** 2/2
- **Files modified:** 5

## Accomplishments

- Updated the checked Kotlin ABI record to the finalized v2.3 diagnostics contract and made its normal gate plus reviewed update procedure explicit.
- Tightened release-AAR inspection to require precisely the two documented portable `AppFunctionSdk.create` factories without treating implementation bytecode as supported ABI.
- Added release-owned checks for the complete public outcome-code set and fixed-redacted, fail-open terminal diagnostics while retaining the existing consumed-invocation/no-replay proof.

## Task Commits

1. **Task 1: Prove the two published release contracts in one release check** — `4eecda5` (test)
2. **Task 2 RED: Add failing release semantic contract** — `f531f82` (test)
3. **Task 2 GREEN: Preserve behavior that compatibility snapshots cannot capture** — `ec138a9` (test)

## Verification

- Passed `./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'`.
- Passed `git diff --check`.
- Confirmed Task 2 RED failed before the GREEN assertion was completed.

## Decisions Made

- Retained separate Kotlin baseline and Android facade owners: the baseline protects Android-free API shape, while AAR inspection protects only documented factories.
- Treated the observed ABI diff as the intended, migration-guided finalized diagnostics contract and refreshed it through the reviewed `updateLegacyAbi` route.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Baseline drift] Refreshed the checked ABI baseline for finalized diagnostics**
- **Found during:** Task 1
- **Issue:** `checkLegacyAbi` reported that the checked-in baseline predated the completed diagnostics redesign.
- **Fix:** Reviewed the generated diff against the existing v2.3 migration guidance, then ran `:agent-sdk-api:updateLegacyAbi` and re-ran the normal ABI gate.
- **Files modified:** `agent-sdk-api/api/agent-sdk-api.api`
- **Commit:** `4eecda5`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed all five modified release-contract files exist.
- Confirmed commits `4eecda5`, `f531f82`, and `ec138a9` exist in Git history.
