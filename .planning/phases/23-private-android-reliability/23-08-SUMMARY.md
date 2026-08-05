---
phase: 23-private-android-reliability
plan: "08"
subsystem: android-sdk
tags: [android, aar, kotlin, privacy, r8, javac]
requires:
  - phase: 23-07
    provides: functional-interface source inventory and staged AAR consumer-denial matrix
provides:
  - Fail-closed lexical Kotlin declaration reader for effective non-public Android production types
  - Exact source-manifest parity for nested enums, companions, sealed members, and other binary owners
  - Per-FQCN release R8 evidence and artifact-only Java consumer-denial coverage
affects: [android-sdk, phase-26-provider-acceptance]
tech-stack:
  added: []
  patterns: [lexical declaration inventory, exact source-manifest parity, release artifact consumer denial]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
key-decisions:
  - "Derive JVM binary names only from package/type-owner scopes and fail closed for local, expression-scoped, or unsupported non-public declarations."
  - "Require exact current-release R8 usage or mapping evidence whenever a source FQCN is absent from classes.jar, then retain the isolated Java denial probe."
patterns-established:
  - "Private Kotlin source inventory uses offset-preserving comment/literal masking plus supported owner-header parsing rather than line regexes."
  - "Every derived effective non-public source owner has exact manifest equality, release evidence, and direct-import/class-literal denial coverage."
requirements-completed: [SDK-03]
coverage:
  - id: D1
    description: "Scope-aware Kotlin declaration grammar certifies all effective non-public Android source owner FQCNs."
    requirement: SDK-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Release AAR and isolated Java consumer matrix deny every private source FQCN while the staged facade remains usable."
    requirement: SDK-03
    verification:
      - kind: integration
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 9min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 08: Exhaustive Kotlin Declaration Privacy Summary

**Fail-closed Kotlin declaration grammar now inventories every effective non-public Android owner and proves its release AAR consumer boundary.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-08-05T07:44:39Z
- **Completed:** 2026-08-05T07:53:44Z
- **Tasks:** 1/1
- **Files modified:** 1

## Accomplishments

- Replaced the line regex and brace-depth stack with an offset-preserving lexer and lexical scope-kind reader for supported Kotlin class-like owners.
- Added grammar fixtures for annotations, multiline headers, classes/interfaces/enums/objects/data objects, companions, fun interfaces, comments/literals, and fail-closed local/object-expression/unsupported headers.
- Expanded the exact manifest with all scan-derived nested JVM names, including real PackageEvidence and private companions, and retained release-AAR Java denial plus facade and Room exception controls.

## Task Commits

1. **Task 1: Certify exhaustive Kotlin non-public declaration grammar through the staged AAR** - `0764dfc` (test), `d438020` (feat), `e0e44a8` (refactor)

## Files Created/Modified

- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt` - Scope-aware Kotlin source reader, fixtures, strict manifest parity, release R8 evidence, and Java denial matrix.

## Decisions Made

- Only package and named type-owner scopes may yield a source binary name; direct or effectively non-public declarations under a function, accessor, lambda, object expression, or ordinary block fail with source location.
- Because the release build obfuscates some retained types instead of removing them, a source-name miss in classes.jar must have exact current-release usage or mapping evidence; the per-source Java denial probe remains mandatory.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Required exact R8 evidence for rewritten retained types**
- **Found during:** Task 1
- **Issue:** The release artifact omits original source names for some R8-obfuscated-but-retained types, so treating only `usage.txt` removals as evidence would fail the artifact matrix despite a deterministic exact mapping record.
- **Fix:** Require an exact source FQCN in the current release usage report or mapping file whenever `classes.jar` lacks that source name; absence is no longer silently accepted.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt`
- **Verification:** Focused AAR matrix, full Android SDK unit suite, and `releaseReadinessCheck` pass.
- **Committed in:** `d438020`

---

**Total deviations:** 1 auto-fixed (1 bug)
**Impact on plan:** Keeps the intended per-FQCN release evidence true for the existing R8 configuration without changing production visibility or facade APIs.

## Issues Encountered

None remaining. The focused suite first exposed the planned enum/companion omissions; the RED/GREEN commits document that correction.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 23's private Android AAR declaration-inventory gap is closed with automated release-artifact evidence.
- Phase 26's authorized Android 16+/AOSP provider acceptance remains deferred and unchanged.

## Self-Check: PASSED

- Found `AndroidAarConsumerCompileTest.kt`.
- Found commits `0764dfc`, `d438020`, and `e0e44a8`.

---
*Phase: 23-private-android-reliability*
*Completed: 2026-08-05*
