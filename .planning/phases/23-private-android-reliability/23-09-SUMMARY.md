---
phase: 23-private-android-reliability
plan: "09"
subsystem: testing
tags: [kotlin, android, aar, privacy, parser, r8]
requires:
  - phase: 23-08
    provides: Exhaustive source-derived private declaration inventory and release-AAR evidence matrix
provides:
  - Compiler-backed Kotlin local declaration fixtures with exact source-header diagnostics
  - Fail-closed scope validation before private visibility and JVM-name derivation
affects: [phase-23, aar-privacy, release-readiness]
tech-stack:
  added: []
  patterns: [Scope eligibility precedes visibility classification for lexical Kotlin declarations]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
key-decisions:
  - "Reject every named class-like declaration under a non-TypeOwner scope before visibility or FQCN derivation."
  - "Keep local enum, object, and interface probes as explicit unsupported-input coverage because the Kotlin compiler rejects those local named forms."
patterns-established:
  - "Parser fixtures that represent Kotlin grammar must be ordinary compiled test sources."
requirements-completed: [SDK-03, SDK-04]
coverage:
  - id: D1
    description: Compiler-backed local and nested Kotlin declarations fail with their real file, header name, line, and column.
    requirement: SDK-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt#kotlinDeclarationReaderRejectsCompiledUnmodifiedLocalClassAtItsHeader"
        status: pass
    human_judgment: false
  - id: D2
    description: The source manifest, release AAR evidence, consumer-denial matrix, and existing Android behavior regressions remain intact.
    requirement: SDK-04
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 5min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 09: Local Declaration Inventory Closure Summary

**Compiler-backed local Kotlin declarations now fail closed at their exact source headers before visibility classification can skip them.**

## Performance

- **Duration:** 5 min
- **Started:** 2026-08-05T08:10:03Z
- **Completed:** 2026-08-05T08:15:09Z
- **Tasks:** 1/1
- **Files modified:** 2

## Accomplishments

- Added ordinary compiled Kotlin fixtures for direct, nested-block, lambda, object-expression, and accessor local classes.
- Made `KotlinPrivateTypeReader` reject all named class-like declarations below non-owner lexical scopes before checking visibility or deriving a binary FQCN.
- Retained strict production source/manifest equality and the staged release AAR, R8, Java-denial, Room exception, and facade controls.

## Task Commits

1. **Task 1: Fail closed for real local Kotlin declarations before visibility classification** - `385bc16` (test), `99034ba` (feat)

## Files Created/Modified

- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt` - Real compiler-validated local declaration inputs.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt` - Exact local-header assertions and scope-first fail-closed parser logic.

## Decisions Made

- Scope eligibility is checked immediately after recognizing a named class-like declaration, before source visibility propagation or FQCN construction.
- The current Kotlin compiler rejects local named enum, object, and interface declarations; their parser coverage is explicitly labelled unsupported input, not valid fixture coverage.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking issue] Used the concrete unit-test compile task**
- **Found during:** Task 1
- **Issue:** `:agent-sdk-android:compileTestKotlin` is ambiguous between Android test variants and cannot execute.
- **Fix:** Verified the compiler-backed fixture with `:agent-sdk-android:compileDebugUnitTestKotlin`, then ran the focused and full debug unit suites.
- **Files modified:** None
- **Verification:** `:agent-sdk-android:compileDebugUnitTestKotlin` passed.

---

**Total deviations:** 1 auto-fixed (Rule 3)
**Impact on plan:** The concrete Android variant preserves the planned compilation proof; no production behavior or visibility changed.

## Issues Encountered

None remaining. The full verification emitted pre-existing Kotlin/Robolectric warnings but completed successfully.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- The Phase 23 source privacy inventory no longer has a silent valid-local-declaration path.
- Phase 26's authorized Android 16+/AOSP provider acceptance remains deferred and unchanged.

## Self-Check: PASSED

- Found `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt`.
- Found `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt`.
- Found commits `385bc16` and `99034ba`.

---
*Phase: 23-private-android-reliability*
*Completed: 2026-08-05*
