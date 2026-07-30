---
phase: 13-portable-value-conversion
plan: "04"
subsystem: android-adapter
tags: [kotlin, android, appsearch, appfunctions, portable-values, bounded-decoding]
requires:
  - phase: 13-03
    provides: Private Android conversion boundary and portable schema contracts
provides:
  - Descriptor-directed GenericDocument result decoding into a portable ResultEnvelope
  - Exact Int/Long/Float/Double restoration with redacted local loss nodes
  - Read-only source and release-AAR guards for Android transport isolation
affects: [phase-14-invocation, sdk-result-contract]
tech-stack:
  added: []
  patterns: [descriptor-directed physical decoding, local loss retention, root-loss envelope, release-AAR inspection]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidResultDecoder.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt
  modified:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
key-decisions:
  - "Decode AppSearch physical long/double storage only through the normalized response descriptor to preserve logical numeric kinds."
  - "Keep conversion failures as one redacted ResultValue.Loss at the affected pointer; use rootLoss only for non-object roots."
patterns-established:
  - "Android transport conversion stays internal and returns only Android-free ResultEnvelope values."
  - "Result budget checks reserve global capacity before descent while local string/key/byte limits preserve independent siblings."
requirements-completed: [SDKC-03]
coverage:
  - id: D1
    description: "Descriptor-directed Android result decoding preserves exact portable numeric types, null/absence semantics, and object-shaped envelopes."
    requirement: SDKC-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Malformed, unsupported, non-finite, and over-budget result branches become local redacted losses while safe siblings survive."
    requirement: SDKC-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "Public API and released AAR do not expose result transport as supported SDK surface or rewrite assembled artifacts."
    requirement: SDKC-03
    verification:
      - kind: unit
        ref: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt; agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt"
        status: pass
    human_judgment: false
metrics:
  duration: 5min
  completed: 2026-07-30
status: complete
---

# Phase 13 Plan 04: Portable Result Decoding Summary

**Android AppSearch responses now decode into bounded, Android-free result objects with exact numeric semantics and locally retained redacted conversion loss.**

## Performance

- **Duration:** 5 min
- **Started:** 2026-07-30T02:45:24Z
- **Completed:** 2026-07-30T02:50:13Z
- **Tasks:** 2/2
- **Files modified:** 4

## Accomplishments

- Added private schema-directed `GenericDocument` decoding that restores physical long/double storage to exact portable numeric kinds.
- Preserved absent versus explicit-null fields, nested objects/lists, byte arrays, and safe siblings alongside structural loss nodes.
- Enforced root object envelopes and read-only AAR/source boundary guards without artifact rewrite tasks.

## Task Commits

1. **Task 1: Specify descriptor-directed loss-aware result decoding** — `6928fd4` (test)
2. **Task 2: Implement the internal bounded decoder and complete artifact boundary guards** — `7dadfe0` (feat)

## Files Created/Modified

- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidResultDecoder.kt` — internal bounded physical-result decoder.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt` — numeric, null, loss, pointer, nesting, and budget coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — source boundary and no-AAR-rewrite checks.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` — release AAR inspection for decoder transport isolation.

## Decisions Made

- Physical `long[]` and `double[]` values are accepted only for their descriptor-directed logical kinds; range and finite validation prevents implicit numeric coercion.
- Non-object roots use an empty object payload with `rootLoss` at JSON Pointer `""`; all nested conversion failures remain local payload nodes.

## Verification

- `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidResultDecoderTest' --tests '*ApiBoundaryTest' --tests '*AndroidSdkAbiTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Issues Encountered

- The sandbox initially prevented Gradle from creating its cache lock; rerunning the planned commands with approved cache access completed successfully.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 14 can consume an Android-free, bounded `ResultEnvelope` without exposing AndroidX/AppSearch transport types.

## Self-Check: PASSED

- Verified `AndroidResultDecoder.kt` and `AndroidResultDecoderTest.kt` exist.
- Verified commits `6928fd4` and `7dadfe0` exist in git history.
