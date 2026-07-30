---
phase: 13-portable-value-conversion
plan: "02"
subsystem: api
tags: [kotlin, portable-values, schema-validation, preflight, json-pointer]
requires:
  - phase: 13-01
    provides: Canonical Android-free request values, fixed limits, and redacted conversion diagnostics
provides:
  - Deterministic descriptor-directed request validation before Android transport conversion
  - Closed portable preflight outcomes and a source-compatible AppFunctionClient validation seam
affects: [13-03-android-conversion, 13-04-result-decoding, phase-14-invocation]
tech-stack:
  added: []
  patterns: [exact-kind validation, reserve-before-descent limits, redacted deterministic diagnostics]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidator.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidatorTest.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt
key-decisions:
  - "Expose standalone schema validation while production clients retain selection-to-metadata authority privately."
  - "Keep existing custom client fakes source-compatible through a closed Unavailable default preflight outcome."
patterns-established:
  - "Validate sorted object fields and indexed lists with escaped JsonPointer diagnostics that never include request data."
  - "Preserve schema-valid explicit null in portable preflight for the Android adapter to reject at its transport boundary."
requirements-completed: [SDKC-01, SDKC-02]
coverage:
  - id: D1
    description: Exact schema-kind validation, nullable canonical values, reference resolution, and deterministic rejection paths are portable and Android-free.
    requirement: SDKC-01
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidatorTest.kt
        status: pass
    human_judgment: false
  - id: D2
    description: All request validation limits and redacted preflight diagnostics are enforced before any Android transport conversion.
    requirement: SDKC-02
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest
        status: pass
    human_judgment: false
duration: 15min
completed: 2026-07-30
status: complete
---

# Phase 13 Plan 02: Portable Value Conversion Summary

**Portable, schema-directed argument preflight with exact scalar matching, fixed all-or-nothing limits, and redacted deterministic rejection diagnostics.**

## Performance

- **Duration:** 15 min
- **Started:** 2026-07-30T02:13:00Z
- **Completed:** 2026-07-30T02:28:06Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Added pure validation for normalized callable schemas, component references, exact scalar kinds, nullability, constraints, and unsupported metadata.
- Enforced fixed depth, node, entry, UTF-8 key/string, byte-array, and payload budgets before any future transport conversion.
- Added the serializable preflight contract to the portable client interface without breaking existing fake implementations.

## Task Commits

1. **Task 1: Specify deterministic schema validation and preflight behavior** — `ec20d56` (test)
2. **Task 2: Implement the portable validation gate and fakeable client preflight contract** — `95a3a85` (feat)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidator.kt` — deterministic, Android-free request preflight and closed outcomes.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — portable client preflight seam with a fake-compatible default.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidatorTest.kt` — exact-kind, pointer, recursion, limit, and redaction coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt` — fake-client preflight compatibility coverage.

## Decisions Made

- Standalone validation accepts `CallableMetadata`, while production clients will resolve their private selection witness before using it in Plan 13-03.
- Existing client fakes return the closed `Unavailable` outcome by default rather than requiring Android transport knowledge or a breaking interface update.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Issues Encountered

- The first RED verification required access to the shared Gradle cache outside the workspace sandbox; once permitted, it correctly failed on the absent validator and preflight API.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 13-03 can resolve issuer-owned Android metadata, invoke this validator, and reject portable explicit null only at the Android transport boundary.

## Self-Check: PASSED

- Verified `ValueSchemaValidator.kt` and `ValueSchemaValidatorTest.kt` exist.
- Verified task commits `ec20d56` and `95a3a85` exist in git history.
