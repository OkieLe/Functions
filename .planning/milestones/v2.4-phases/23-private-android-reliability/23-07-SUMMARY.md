---
phase: 23-private-android-reliability
plan: "07"
subsystem: android-sdk
tags: [android, aar, kotlin, privacy, javac]
requires:
  - phase: 23-06
    provides: source-derived Android-private AAR inventory and consumer-denial matrix
provides:
  - Kotlin functional-interface recognition in the private source inventory
  - Exact nested TerminalObserver binary-name parity and release-AAR denial coverage
affects: [android-sdk, phase-26-provider-acceptance]
tech-stack:
  added: []
  patterns: [source-to-manifest parity, artifact-only consumer denial]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
key-decisions:
  - "Treat internal and private Kotlin fun interfaces as private source declarations, without widening production visibility."
  - "Retain DiagnosticHistoryDatabase as the sole approved JVM-public Room exception."
patterns-established:
  - "Every source-inventoried private Android type receives exact-manifest, release-bytecode, and isolated javac-denial coverage."
requirements-completed: [SDK-03]
coverage:
  - id: D1
    description: "The nested internal TerminalObserver has exact source-derived binary-name, release-bytecode, and artifact-only Java consumer-denial coverage."
    requirement: SDK-03
    verification:
      - kind: integration
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt#stagedAarAllowsFacadeButDeniesEveryPhasePrivateImplementationType"
        status: pass
      - kind: other
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 8m
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 07: Nested Functional-Interface AAR Privacy Summary

**Kotlin functional-interface parsing now puts AndroidInvocationBridge$TerminalObserver into exact AAR privacy parity, release-bytecode, and isolated Java-denial checks.**

## Performance

- **Duration:** 8m
- **Started:** 2026-08-05T07:19:00Z
- **Completed:** 2026-08-05T07:27:20Z
- **Tasks:** 1/1
- **Files modified:** 1

## Accomplishments

- Added a RED regression proving the source inventory must derive the nested `AndroidInvocationBridge$TerminalObserver` JVM binary FQCN.
- Extended Kotlin declaration recognition to include `internal` and `private fun interface` forms while preserving the existing class/interface/object and brace-scope logic.
- Added the observer to exact source/manifest parity so it is checked for release `classes.jar` visibility and artifact-only direct-Java import/class-literal denial; the public facade control and sole Room exception remain unchanged.

## Task Commits

1. **Task 1: Certify the nested internal functional-interface AAR denial path** - `9f430eb` (RED test), `e61c474` (GREEN implementation)

## Files Created/Modified

- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt` - Parses Kotlin functional interfaces, asserts the observer inventory, and includes it in the release consumer matrix.

## Decisions Made

- Keep the parser deliberately narrow: optional `fun` is accepted only in the existing private Kotlin declaration grammar.
- Preserve the Phase 26 authorized real-provider acceptance as deferred; this plan adds only local/release-artifact privacy evidence.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test compilation] Escaped the Kotlin dollar sign in the RED assertion.**
- **Found during:** Task 1
- **Issue:** The initial exact binary-FQCN string treated `$TerminalObserver` as Kotlin interpolation and did not compile.
- **Fix:** Escaped the dollar sign, after which the test compiled and failed at the intended inventory assertion before the implementation change.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt`
- **Verification:** Focused AndroidAarConsumerCompileTest RED run failed at the intended assertion; GREEN and full gates passed.
- **Committed in:** `9f430eb`

**Total deviations:** 1 auto-fixed (Rule 1).

## Issues Encountered

The sandbox initially denied Gradle's existing user-cache lock; rerunning the required verification with the approved cache access completed successfully.

## User Setup Required

None.

## Next Phase Readiness

Phase 23's final private-AAR inventory gap is closed. The independent privileged Android 16+/AOSP discovery-to-diagnostic-readback acceptance remains intentionally deferred to Phase 26.

## Self-Check: PASSED

- `AndroidAarConsumerCompileTest.kt` and this summary exist.
- RED commit `9f430eb` and GREEN commit `e61c474` exist in Git history.
- Focused test, full Android unit suite, and `releaseReadinessCheck` passed.

---
*Phase: 23-private-android-reliability*
*Completed: 2026-08-05*
