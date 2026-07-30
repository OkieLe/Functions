---
phase: 14-exact-explicit-invocation
plan: "06"
subsystem: agent-sdk-invocation
tags: [kotlin, android, app-functions, portable-api, release-aar]
requires:
  - phase: 14-02
    provides: exact recheck, atomic terminal bridge, and closed invocation outcomes
provides:
  - Kotlin JVM-static Android client factory
  - Issuer-bound discovery-to-invocation witness continuity
  - D-11-aligned portable and read-only release-AAR checks
affects: [phase-14-validation, sdk-release-verification]
tech-stack:
  added: []
  patterns: [identity-bound-witness, Kotlin-JVM-factory, read-only-AAR-inspection]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - .planning/phases/14-exact-explicit-invocation/14-VALIDATION.md
    - .planning/ROADMAP.md
key-decisions:
  - "Kotlin AppFunctionSdk owns the bounded identity-map selection and raw-metadata witness registry behind the supported @JvmStatic factory."
  - "D-11 retains portable contract and normal read-only AAR evidence while superseding closed-ABI and package-spoof acceptance gates."
requirements-completed: [SDKI-01, SDKI-02, SDKI-03, SDKI-04]
coverage:
  - id: D1
    description: Kotlin factory preserves the supported Java/Kotlin callable create(Context) route and rejects unissued selections before dispatch.
    requirement: SDKI-01
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt#factoryKeepsJvmStaticCreateContract
        status: pass
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#factoryClientRejectsAnUnissuedSelectionBeforeDispatch
        status: pass
    human_judgment: false
  - id: D2
    description: Exact target recheck, one dispatch, cancellation handling, redaction, and loss-aware outcomes remain covered after the Kotlin migration.
    requirement: SDKI-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'"
        status: pass
    human_judgment: false
  - id: D3
    description: Release validation retains portable API and read-only normal-AAR checks without closed-ABI or package-spoof gates.
    requirement: SDKI-03
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest"
        status: pass
    human_judgment: false
metrics:
  duration: 31min
  completed: 2026-07-30
status: complete
---

# Phase 14 Plan 06: Kotlin Factory D-11 Closure Summary

**Kotlin’s supported `AppFunctionSdk.create(Context)` now owns the bounded discovery witness path while preserving exact one-dispatch invocation behavior and read-only release-AAR validation.**

## Accomplishments

- Replaced the Java factory with a Kotlin `@JvmStatic` factory, retaining the issuer-owned identity registry, raw metadata retention, selection eviction, argument preflight, exact recheck, and bridge dispatch path.
- Added Kotlin-factory and unissued-selection regressions without altering D-01 through D-10 behavior coverage.
- Replaced factory-private and package-spoof ABI gates with supported factory signature, portable API, and normal read-only AAR checks; removed the obsolete adversary test.
- Marked the D-11 closure passed in Phase 14 validation and roadmap records.

## Task Commits

1. **Task 1: Replace the Java factory with one Kotlin factory-to-invocation witness path** — `71e46a7` (test), `76e5a2b` (feat)
2. **Task 2: Align portable and release checks with D-11 without weakening behavior evidence** — `5c1cfc2` (test)
3. **Task 3: Reconcile Phase 14 validation and roadmap with the completed D-11 gap closure** — `61c4351` (docs)

## Verification

- Focused factory and invocation regression suite — passed.
- D-11 portable/release regression suite — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Decisions Made

- The Kotlin factory keeps selection authority tied to the issuing client's identity-map witness and never makes raw metadata a public transport seam.
- Closed implementation ABI and package spoof resistance are not acceptance criteria under D-11; behavioral authority and portable/read-only-AAR evidence remain mandatory.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Restored the existing bridge import after moving the client to Kotlin.**
- **Found during:** Task 1
- **Issue:** The migration initially omitted the coordinator's `AndroidInvocationBridge` import, preventing Kotlin compilation.
- **Fix:** Restored the existing internal bridge import without changing invocation behavior.
- **Files modified:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`
- **Verification:** Focused factory and invocation regression suite passed.
- **Committed in:** `76e5a2b`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed the Kotlin factory, adapted AAR test, API boundary test, validation record, and roadmap entry exist.
- Confirmed task commits `71e46a7`, `76e5a2b`, `5c1cfc2`, and `61c4351` exist in git history.

## Next Phase Readiness

Phase 14's three executable plans are complete; strict ABI/package-spoof artifacts remain historical and are not current acceptance gates.
