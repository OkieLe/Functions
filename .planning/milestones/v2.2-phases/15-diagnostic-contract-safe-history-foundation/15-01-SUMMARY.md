---
phase: 15-diagnostic-contract-safe-history-foundation
plan: 01
subsystem: api
tags: [kotlin, serialization, diagnostics, app-function-sdk, privacy]
requires:
  - phase: 14-exact-explicit-invocation
    provides: Android-free AppFunctionClient and closed InvocationOutcome contracts
provides:
  - Serializable D-03 diagnostic record envelope with a fixed privacy allowlist
  - Fake-compatible, one-shot bounded diagnostics client methods
  - Regression tests for diagnostics API portability and record shape
affects: [15-02, 15-03, 16-runtime-policy-filtered-viewports, 17-explorer-adoption]
tech-stack:
  added: []
  patterns: [allowlisted serializable records, default-bodied portable client operations]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "DiagnosticsConfiguration exposes only disabled capture provenance, with no payload, retention, or health controls."
  - "Diagnostic history uses an empty bounded one-shot default so existing Android-free fakes remain source-compatible."
  - "DiagnosticRecord retains scope and availability Boolean only; it never serializes provider or exception content or a surrogate."
patterns-established:
  - "Map InvocationOutcome families into a closed diagnostic category while retaining InvocationCode separately."
  - "Normalize public history limits centrally before creating a one-shot viewport."
requirements-completed: [SDKH-01, SDKH-03, SDKP-01]
coverage:
  - id: D1
    description: Portable serialized diagnostics envelope with the D-03 scope and availability fields only.
    requirement: SDKH-03
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt#diagnosticRecordRoundTripsOnlyTheDurableAllowlist
        status: pass
    human_judgment: false
  - id: D2
    description: Default-safe fake history viewport with documented 20/100 normalization.
    requirement: SDKH-01
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt#portableFakeGetsNoOpConfigurationAndEmptyNormalizedHistory
        status: pass
    human_judgment: false
  - id: D3
    description: Source-compatible diagnostics configuration update with immutable safe defaults.
    requirement: SDKP-01
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-api:test
        status: pass
    human_judgment: false
duration: 9min
completed: 2026-07-31
status: complete
---

# Phase 15 Plan 01: Portable Diagnostic Contract Summary

**Android-free, serializable diagnostic envelopes with a strict D-03 allowlist and fake-safe one-shot history defaults.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-31T02:43:58Z
- **Completed:** 2026-07-31T02:53:18Z
- **Tasks:** 2/2
- **Files modified:** 4

## Accomplishments

- Added a serializable diagnostic record containing only opaque identity, scope, category/code, terminal time, disabled capture provenance, and detail-availability Boolean.
- Added immutable safe diagnostics configuration plus default-bodied update and bounded one-shot history methods to `AppFunctionClient`.
- Added outcome-family, serialization, limit normalization, fake compatibility, and Android-free API boundary regressions.

## Task Commits

1. **Task 1: define the portable diagnostic envelope and fake-safe diagnostics seam** - `a4ed0af`, `780a8d1` (test, feat)
2. **Task 2: lock the revised diagnostics privacy boundary in API regressions** - `636a52d` (test)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` - portable diagnostics models, outcome mapping, and viewport normalization.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` - fake-compatible diagnostics defaults.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt` - serialization, mapping, limits, and fake-default coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - diagnostics public-boundary contract assertions.

## Decisions Made

- Kept construction safe by exposing only disabled capture provenance; there are no payload, retention, deletion, cursor, filter, or health controls.
- Used a central 20-default/100-maximum normalizer and an empty default viewport, so fake callers receive bounded behavior without persistence.
- Kept provider/exception information as one Boolean availability signal rather than a text, source, type, length, hash, or transformed surrogate.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The Gradle-managed JDK could compile but could not launch test workers in this environment. Running the required test command with the locally installed JDK 17 completed successfully; no project configuration changed.

## Known Stubs

None.

## Next Phase Readiness

- Phase 15-02 can implement private Android persistence against the fixed portable envelope and one-shot viewport contract.
- No public API leak or retained detail surrogate was introduced.

## Self-Check: PASSED

- Confirmed the four delivered source/test files exist and all three task commits are present in Git history.

---
*Phase: 15-diagnostic-contract-safe-history-foundation*
*Completed: 2026-07-31*
