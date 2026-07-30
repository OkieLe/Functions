---
phase: 13-portable-value-conversion
plan: "01"
subsystem: api
tags: [kotlin, kotlinx-serialization, portable-values, json-pointer, validation]
requires:
  - phase: 12-sdk-contract-scoped-discovery
    provides: Android-free callable metadata and selection contracts
provides:
  - Canonical Android-free request and result value algebras
  - Fixed UTF-8-aware V1 conversion limits and redacted diagnostics
  - RFC-6901 pointer utility and object-shaped result envelope
affects: [13-02-value-validation, 13-03-android-conversion, 13-04-result-decoding]
tech-stack:
  added: [kotlinx-serialization-json test runtime]
  patterns: [canonical sorted maps, content-safe bytes, redacted structural losses]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PortableValues.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueConversionModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/JsonPointer.kt
  modified:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "Use map membership plus a concrete Null node to distinguish omitted and explicit-null values."
  - "Keep root conversion loss separate from an always-object result payload."
  - "Expose fixed V1 UTF-8-aware limits and only redacted structural diagnostic details."
patterns-established:
  - "Construct object values through canonical key-sorting factories that reject blank keys."
  - "Model result conversion failures as pointer-addressed ResultValue.Loss nodes."
requirements-completed: [SDKC-01, SDKC-03]
coverage:
  - id: D1
    description: Canonical portable request values preserve explicit null, exact scalar kinds, byte content identity, and sorted object fields.
    requirement: SDKC-01
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt#objectMembershipPreservesOmissionExplicitNullAndSortedIdentity
        status: pass
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt#serializableValuesRoundTripWithExactVariantsAndByteContentEquality
        status: pass
    human_judgment: false
  - id: D2
    description: Fixed conversion limits, RFC-6901 pointers, redacted losses, and object-only result envelopes are host-visible and Android-free.
    requirement: SDKC-03
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-api:test --tests '*PortableValueTest' --tests '*ApiBoundaryTest'
        status: pass
      - kind: integration
        ref: ./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest
        status: pass
    human_judgment: false
duration: 15min
completed: 2026-07-30
status: complete
---

# Phase 13 Plan 01: Portable Value Conversion Summary

**Android-free canonical request/result value models with deterministic object identity, fixed conversion budgets, and redacted RFC-6901 loss diagnostics.**

## Performance

- **Duration:** 15 min
- **Started:** 2026-07-30T02:01:28Z
- **Completed:** 2026-07-30T02:16:28Z
- **Tasks:** 2
- **Files modified:** 8

## Accomplishments

- Defined serializable portable request and loss-aware result trees with explicit-null presence, exact numeric variants, content-safe bytes, and canonical object maps.
- Added V1 depth, node, entry, UTF-8 key/string, byte-array, and total-payload limits plus structural-only diagnostics.
- Enforced object-shaped result envelopes and strengthened the API boundary suite against AndroidX App Functions and AppSearch imports.

## Task Commits

1. **Task 1: Specify the canonical portable value, loss, limit, and pointer behaviors** — `bfe6f80` (test)
2. **Task 2: Implement immutable portable contract models and enforce the API boundary** — `85e26d2` (feat)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PortableValues.kt` — canonical request values and UTF-8/node/payload accounting.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueConversionModels.kt` — V1 limits, diagnostics, result losses, and envelope invariant.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/JsonPointer.kt` — escaped structural path construction.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt` — TDD contract coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — AndroidX transport import checks.

## Decisions Made

- Omission is represented only by object map membership; explicit null remains a sealed node.
- Root result conversion failure is an optional root loss paired with an empty object payload, never a bare result node.
- JSON round-trip coverage uses the Kotlin serialization JSON test runtime; production contracts stay Android-free.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing Critical] Added Kotlin serialization JSON test runtime**
- **Found during:** Task 2
- **Issue:** The required JSON serialization round-trip contract test had no JSON runtime dependency.
- **Fix:** Added the version-aligned test-only JSON runtime catalog alias and dependency.
- **Files modified:** `gradle/libs.versions.toml`, `agent-sdk-api/build.gradle.kts`
- **Verification:** PortableValueTest JSON round trip passes.
- **Committed in:** `85e26d2`

**2. [Rule 1 - Bug] Preserved canonical object and byte immutability beyond generated copy paths**
- **Found during:** Task 2
- **Issue:** private data-class constructors would expose generated copy methods that could bypass map normalization.
- **Fix:** Replaced those containers with equality-safe immutable classes and copied caller-provided byte arrays.
- **Files modified:** `PortableValues.kt`, `ValueConversionModels.kt`
- **Verification:** PortableValueTest and API tests pass.
- **Committed in:** `85e26d2`

**Total deviations:** 2 auto-fixed (1 Rule 2, 1 Rule 1). No scope expansion beyond the plan's required contract tests and safety invariants.

## Known Stubs

None.

## Issues Encountered

- The initial RED run was blocked by the sandboxed Gradle wrapper cache; the approved test run then correctly failed on the absent model surface.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 13 validation and Android adapter plans can now consume fixed portable values, limits, pointers, and loss-aware envelopes.

## Self-Check: PASSED

- Verified all three new API source files exist.
- Verified task commits `bfe6f80` and `85e26d2` exist in git history.
