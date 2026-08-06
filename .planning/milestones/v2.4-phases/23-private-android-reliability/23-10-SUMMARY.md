---
phase: 23-private-android-reliability
plan: "10"
subsystem: testing
tags: [kotlin, unicode, aar, privacy, compiler-tests]
requires:
  - phase: 23-09
    provides: Scope-first rejection of named local Kotlin declarations
provides:
  - Unicode and backticked Kotlin identifier lexical support for the private source inventory
  - Compiler-backed local declaration and AAR privacy regressions
affects: [phase-23-verification, aar-privacy, kotlin-source-inventory]
tech-stack:
  added: []
  patterns: ["Preserve raw identifier offsets while deriving logical JVM-name segments from Kotlin tokens"]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt
key-decisions:
  - "Kotlin identifier recognition is code-point aware and retains raw backticked spelling for diagnostics."
  - "Anonymous object expressions and class literals remain non-declarations; incomplete named headers fail closed."
patterns-established:
  - "Kotlin source inventory uses one tokenizer for package segments, annotations, type owners, and diagnostics."
requirements-completed: [SDK-03, SDK-04]
coverage:
  - id: D1
    description: Unicode and escaped local Kotlin declarations deterministically reach non-owner scope rejection with exact source locations.
    requirement: SDK-03
    verification:
      - kind: unit
        ref: "AndroidAarConsumerCompileTest#kotlinDeclarationReaderRejectsCompiledUnicodeAndEscapedLocalClassesAtTheirCompleteHeaders"
        status: pass
    human_judgment: false
  - id: D2
    description: Complete Unicode and escaped owner names remain in the strict source-to-AAR privacy evidence chain.
    requirement: SDK-03
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest && ./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
  - id: D3
    description: Existing staged Android behavior, consumer-denial evidence, and release readiness remain intact.
    requirement: SDK-04
    verification:
      - kind: integration
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 10min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 10: Kotlin Unicode Private Inventory Summary

**Kotlin-private AAR inventory now preserves Unicode and escaped identifiers through exact local-scope rejection and source-derived FQCN evidence.**

## Performance

- **Duration:** 10 min
- **Started:** 2026-08-05T08:24:00Z
- **Completed:** 2026-08-05T08:34:24Z
- **Tasks:** 1
- **Files modified:** 2

## Accomplishments

- Replaced the ASCII-only declaration token matcher with a code-point-aware Kotlin lexer for regular Unicode and supported backticked identifiers.
- Added compiler-backed Unicode and escaped local declarations, exact header/location assertions, Unicode owner FQCN coverage, and malformed-header rejection.
- Retained strict production source/manifest equality, release classes.jar/R8 evidence, isolated Java denial probes, facade control, and Room exception audit.

## Task Commits

1. **Task 1: Carry Kotlin-valid Unicode local declarations through the privacy reader to exact rejection** - `d4039da` (feat)

## Files Created/Modified

- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt` - Kotlin-aware private-type reader plus Unicode, escaped-name, and fail-closed regressions.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt` - Ordinary compiler-validated Unicode and backticked local/owner fixtures.

## Decisions Made

- Use code-point Unicode identifier boundaries and retain raw backticked spelling for diagnostics while using the logical identifier segment in FQCN construction.
- Treat anonymous objects and class literals as non-declarations, but reject incomplete or unsupported named class-like headers before they can disappear from inventory.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Avoided treating the next function body as the body of a bodyless escaped owner.**
- **Found during:** Task 1
- **Issue:** A bodyless escaped class could otherwise attach a following annotated function brace as its owner scope.
- **Fix:** Stop owner-body search at the next declaration boundary while preserving constructor modifiers.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt`
- **Verification:** Focused parser/AAR test, complete module suite, and release readiness passed.
- **Committed in:** `d4039da`

---

**Total deviations:** 1 auto-fixed (Rule 1)
**Impact on plan:** Required for correct ownership classification; no production or public API surface changed.

## Issues Encountered

The first Gradle invocation could not create its shared wrapper lock inside the sandbox; the same planned verification ran successfully with approved cache access.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 23's source-inventory boundary now closes Unicode and escaped Kotlin identifier paths while the release AAR matrix remains green.

## Self-Check: PASSED

- Confirmed both modified Kotlin test files exist and task commit `d4039da` is present.

---
*Phase: 23-private-android-reliability*
*Completed: 2026-08-05*
