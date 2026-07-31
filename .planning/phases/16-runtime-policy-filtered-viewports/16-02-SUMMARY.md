---
phase: 16-runtime-policy-filtered-viewports
plan: 02
subsystem: diagnostics-api
tags: [kotlin, serialization, diagnostics, privacy, pagination]
requires:
  - phase: 15-diagnostic-contract-safe-history-foundation
    provides: Android-free fail-open diagnostics envelope and one-shot history seam
  - phase: 16-runtime-policy-filtered-viewports
    provides: Approved all-or-nothing payload-capture contract
provides:
  - Immutable privacy-safe capture policy and bounded nullable payload provenance
  - Serializable filtered history query and typed page-or-invalid-cursor results
  - Source-compatible no-op defaults for custom AppFunctionClient fakes
affects: [16-03, room-migration, diagnostics-history]
tech-stack:
  added: []
  patterns:
    - Public diagnostic contracts stay Kotlin-serializable and free of Android, Room, transport, and exception types.
    - Portable fakes use empty normalized pages and no-op policy updates rather than persistence authority.
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "Use a 64 KiB default and 1 MiB maximum shared capture bound, with capture disabled by default."
  - "Use a typed Page or InvalidCursor result so malformed or mismatched cursors never restart history."
  - "Keep legacy AppFunctionClient fakes compatible with no-op policy updates and empty normalized history."
patterns-established:
  - "Paged diagnostics return normalized query metadata with each page."
  - "Read-only diagnostics capability tests assert public surface constraints without coupling to private cursor encoding."
requirements-completed: [SDKH-02, SDKP-02]
coverage:
  - id: D1
    description: Privacy-safe capture policy, nullable payload provenance, and serializable filtered page contracts.
    requirement: SDKP-02
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-api:test
        status: pass
    human_judgment: false
  - id: D2
    description: Dependency-neutral read-only public API with safe legacy fake defaults.
    requirement: SDKH-02
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt#diagnosticsContractIsPortableBoundedAndReadOnly
        status: pass
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt#portableFakeGetsNoOpConfigurationAndEmptyNormalizedHistory
        status: pass
    human_judgment: false
duration: 8min
completed: 2026-07-31
status: complete
---

# Phase 16 Plan 02: Portable Diagnostics Contracts Summary

**Android-free capture policy, filtered paged history, and compatibility defaults make diagnostic capture explicit, bounded, and safe for existing SDK fakes.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-07-31T06:01:28Z
- **Completed:** 2026-07-31T06:08:53Z
- **Tasks:** 2/2
- **Files modified:** 4

## Accomplishments

- Added serializable immutable capture policy with disabled-by-default 64 KiB shared limits and a 1 MiB maximum.
- Added AND-composed exact filters, inclusive time bounds, normalized bounded pages, and a distinct invalid-cursor outcome.
- Proved the public diagnostics boundary stays portable and a discovery-only custom fake safely supports policy updates and both history forms.

## Task Commits

Each task was committed atomically:

1. **Task 1: Define the host-visible capture and filtered-page slice** - `e4f9405` (test), `357afc5` (feat)
2. **Task 2: Lock the portable diagnostics boundary and fake compatibility** - `45af6d2` (test)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` - Serializable policy, provenance, query, and page/result models.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` - Source-compatible configuration and paged-history defaults.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt` - Contract serialization and fake-compatibility coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - Portable, bounded, read-only public API regression coverage.

## Decisions Made

- Use normalized bounds for caller convenience while direct constructors reject an invalid inclusive time interval.
- Preserve the existing one-shot history viewport as a delegating convenience over the typed paged seam.
- Keep the public surface read-only: it has no delete, retention, health, search, replay, batching, or fallback operation.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Narrowed an overbroad public-surface test assertion.**
- **Found during:** Task 2: Lock the portable diagnostics boundary and fake compatibility.
- **Issue:** A text-presence assertion treated the policy documentation's word `retention` as a forbidden public operation.
- **Fix:** Assert the absence of public operation declarations instead, preserving the explicit read-only contract while allowing its documentation to state the privacy restriction.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`
- **Verification:** `./gradlew :agent-sdk-api:test`
- **Committed in:** `45af6d2`

---

**Total deviations:** 1 auto-fixed (Rule 1 test bug).
**Impact on plan:** The correction keeps the planned behavior-focused structural coverage and adds no production scope.

## Issues Encountered

None.

## User Setup Required

None.

## Next Phase Readiness

Plan 16-03 can consume the serializable policy and query contracts for the private Room migration and capture implementation.

## Self-Check: PASSED

- Found all four planned API and test files.
- Found task commits `e4f9405`, `357afc5`, and `45af6d2` in Git history.
- Full verification passed: `./gradlew :agent-sdk-api:test`.

---
*Phase: 16-runtime-policy-filtered-viewports*
*Completed: 2026-07-31*
