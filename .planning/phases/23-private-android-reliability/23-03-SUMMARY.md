---
phase: 23-private-android-reliability
plan: "03"
subsystem: android-sdk
tags: [android, diagnostics, room, aar, consumer-boundary]
requires:
  - phase: 23-01
    provides: private Android discovery authority and issued selections
  - phase: 23-02
    provides: coordinator-owned admission and private bridge terminal winner
provides:
  - Fail-open diagnostic store open and append regression coverage
  - Artifact-only Java consumer compiler denial matrix for extracted Android internals
  - Explicit no-external-API declaration for the local decomposition
affects: [android-sdk, phase-24, phase-26]
tech-stack:
  added: []
  patterns: [post-terminal observational diagnostics, staged AAR consumer compiler checks]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
    - .planning/phases/23-private-android-reliability/COVERAGE.md
key-decisions:
  - "Diagnostic-store open and append failures are injected only from test source and compared against deterministic full terminal outcomes."
  - "The release-AAR denial matrix derives its exact private production inventory from the three extracted implementation packages and retains a public facade control."
patterns-established:
  - "Diagnostic persistence is post-terminal, non-blocking observation; failures surface only as later unavailable history."
  - "AAR boundary tests compile consumers against classes.jar plus required published/stub dependencies, never project outputs."
requirements-completed: [SDK-03, SDK-04]
coverage:
  - id: D1
    description: Failing diagnostics leave the complete terminal invocation outcome and the single dispatch count unchanged, then expose only unavailable history.
    requirement: SDK-03
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt#failingDiagnosticStoreOpenDoesNotChangeFullTerminalOutcomeOrDispatch
        status: pass
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt#failingDiagnosticStoreAppendDoesNotChangeFullTerminalOutcomeOrDispatch
        status: pass
    human_judgment: false
  - id: D2
    description: An isolated Java consumer compiles the documented facade and is denied each extracted private authority, invocation, diagnostics, and test-control type.
    requirement: SDK-04
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt#stagedAarAllowsFacadeButDeniesEveryPhasePrivateImplementationType
        status: pass
    human_judgment: false
duration: 26min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 03: Diagnostics and Consumer Boundary Summary

**Private diagnostics remain purely post-terminal observation, and an artifact-only Java consumer now proves that the Android decomposition does not become a supported SDK surface.**

## Accomplishments

- Compared deterministic full `InvocationOutcome` values and dispatch counts for working, store-open-failing, and append-failing diagnostics paths.
- Added a staged release-AAR consumer compiler matrix with a public `AppFunctionSdk`/`AppFunctionSdkClient` positive control and private implementation denials.
- Recorded that the local Kotlin/Android decomposition adds no external API integration.

## Task Commits

1. **Task 1: Preserve post-terminal fail-open diagnostics through the extracted components** — `a5a0197` (test)
2. **Task 2: Certify the final Android consumer boundary and no-external-API scope** — `f639d4c` (test)

## Verification

- Focused diagnostics/controller suite — passed.
- API, Java facade, ABI, and staged consumer compiler suite — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Boundary evidence] Retained Room database class required a non-constructible consumer probe.**
- **Found during:** Task 2
- **Issue:** Room retains its abstract database class by name for generated runtime lookup, so a class-literal compiler probe alone remained legal.
- **Fix:** The denial matrix uses an instantiation probe for that one retained abstract Room type; all other extracted types are denied by unavailable class symbol.
- **Files modified:** `AndroidAarConsumerCompileTest.kt`
- **Verification:** Staged artifact-only consumer compilation passed.
- **Committed in:** `f639d4c`

**Total deviations:** 1 auto-fixed (boundary evidence). **Impact:** No public facade contract changed; the retained Room runtime type remains non-instantiable to consumers.

## Next Phase Readiness

All Phase 23 contracts have focused Android regression coverage: private issuance, exact recheck/no substitution, one dispatch with cancellation, and fail-open diagnostics. Phase-level verification can proceed.

## Self-Check: PASSED
