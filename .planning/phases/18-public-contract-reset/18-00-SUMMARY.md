---
phase: 18-public-contract-reset
plan: "00"
subsystem: build-validation
tags: [kotlin, gradle, abi, api-validation]
requires: []
provides:
  - "Verified Kotlin 2.2.10 ABI generation and comparison procedure for :agent-sdk-api"
  - "Exact checked-in v2.3 ABI baseline path"
affects: [18-05, public-contract-reset, agent-sdk-api]
tech-stack:
  added: []
  patterns:
    - "Use built-in Kotlin ABI validation with separate update and check Gradle invocations"
key-files:
  created:
    - .planning/phases/18-public-contract-reset/18-ABI-PROBE.md
  modified: []
key-decisions:
  - "Use Kotlin 2.2.10 built-in legacy ABI tasks; do not add a compatibility plugin."
  - "Commit the generated reference at agent-sdk-api/api/agent-sdk-api.api after the intentional reset."
patterns-established:
  - "Enable ABI validation explicitly with the experimental DSL opt-in before generating or checking a baseline."
requirements-completed: [API-04]
coverage:
  - id: D1
    description: "Reproducible ABI baseline generation/check procedure for the public SDK reset"
    requirement: API-04
    verification:
      - kind: other
        ref: "./gradlew :agent-sdk-api:updateLegacyAbi && ./gradlew :agent-sdk-api:checkLegacyAbi (separate invocations)"
        status: pass
    human_judgment: false
duration: 18min
completed: 2026-08-03
status: complete
---

# Phase 18 Plan 00: Kotlin ABI Probe Summary

**A proven built-in Kotlin 2.2.10 ABI baseline workflow for `:agent-sdk-api`, including its exact v2.3 reference path.**

## Performance

- **Duration:** 18 min
- **Completed:** 2026-08-03
- **Tasks:** 1/1
- **Files modified:** 1

## Accomplishments

- Proved Kotlin's installed `dumpLegacyAbi`, `updateLegacyAbi`, and `checkLegacyAbi` tasks against a disposable local baseline.
- Recorded the mandatory experimental DSL opt-in, baseline path, and separate generation/check commands for Plan 18-05.
- Demonstrated that a deliberate public declaration fails ABI comparison and then passes after regenerating the baseline.

## Task Commits

1. **Task 1: Probe and record the supported Kotlin ABI mechanism** — `cce341d` (docs)

## Files Created/Modified

- `.planning/phases/18-public-contract-reset/18-ABI-PROBE.md` — observed task/configuration/path/command record for ABI delivery.

## Decisions Made

- Use Kotlin Gradle Plugin 2.2.10's built-in legacy ABI validation instead of a third-party compatibility plugin.
- Plan 18-05 must generate and commit `agent-sdk-api/api/agent-sdk-api.api`, then run `checkLegacyAbi` in a separate Gradle invocation.
- Explicit API mode is not required for this mechanism; the ABI DSL opt-in and `enabled.set(true)` are required.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Build configuration] Added the required experimental ABI DSL opt-in during the disposable probe.**
- **Found during:** Task 1
- **Issue:** Enabling `abiValidation` without `ExperimentalAbiValidation` fails Kotlin build-script compilation.
- **Fix:** Temporarily added the file-level opt-in, completed the probe, and restored the build script.
- **Files modified:** `agent-sdk-api/build.gradle.kts` (temporary only)
- **Verification:** Dump, update, and separate check commands succeeded.
- **Committed in:** `cce341d` (probe record documents the required permanent configuration)

**2. [Rule 1 - Build invocation] Separated ABI update and check invocations.**
- **Found during:** Task 1
- **Issue:** Gradle 9.5 rejects a combined update/check invocation because of an implicit output dependency.
- **Fix:** Ran the supported generation and verification commands separately and recorded that requirement.
- **Files modified:** `.planning/phases/18-public-contract-reset/18-ABI-PROBE.md`
- **Verification:** Both commands succeeded as separate invocations.
- **Committed in:** `cce341d`

**Total deviations:** 2 auto-fixed (2 Rule 1)

## Issues Encountered

- The sandbox cannot write Gradle's shared cache; Gradle commands were run with approved access to the existing local cache.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 18-05 can apply the recorded configuration and baseline sequence without another Kotlin ABI tooling decision.

## Self-Check: PASSED

- Confirmed the probe record and summary exist on disk.
- Confirmed task commit `cce341d` exists in git history.
