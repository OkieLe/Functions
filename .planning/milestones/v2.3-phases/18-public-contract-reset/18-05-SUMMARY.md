---
phase: 18-public-contract-reset
plan: "05"
subsystem: public-sdk-api
tags: [kotlin, abi, api-baseline, staged-workflow, migration-guide]
requires:
  - phase: 18-00
    provides: proven Kotlin legacy ABI task configuration
  - phase: 18-03
    provides: staged Android capability implementation
  - phase: 18-04
    provides: public-only staged host fixture
provides:
  - checked-in Kotlin v2.3 ABI reference with repeatable validation
  - fixture-backed v2.2-to-v2.3 staged migration guide
affects: [phase-19, sdk-consumers, release-readiness]
tech-stack:
  added: []
  patterns: [built-in Kotlin legacy ABI validation, fixture-linked API migration documentation]
key-files:
  created:
    - agent-sdk-api/api/agent-sdk-api.api
    - docs/sdk-v2.3-migration.md
  modified:
    - agent-sdk-api/build.gradle.kts
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "Use Kotlin 2.2.10's built-in legacy ABI validation rather than adding a third-party compatibility plugin."
  - "Treat the public-only host fixture as the executable source of truth for staged migration guidance."
requirements-completed: [API-04]
coverage:
  - id: D1
    description: Checked-in v2.3 ABI baseline protects the approved staged client and diagnostics contract.
    requirement: API-04
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-api:checkLegacyAbi
        status: pass
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt#legacyAbiBaselineTracksTheApprovedStagedClientContract
        status: pass
    human_judgment: false
  - id: D2
    description: A host-neutral matrix maps every retired v2.2 direct operation to the v2.3 staged public workflow.
    requirement: API-04
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt#migrationGuideMapsTheRetiredDirectClientToThePublicStagedWorkflow
        status: pass
      - kind: integration
        ref: ./gradlew :agent-sdk-host-fixture:test :agent-sdk-api:test --tests '*PublicHostFlowTest' --tests '*ApiBoundaryTest'
        status: pass
    human_judgment: false
metrics:
  duration: 10m
  completed: 2026-08-03
  tasks_completed: 2
  files_changed: 4
status: complete
---

# Phase 18 Plan 05: Public Contract Reset Summary

Kotlin's built-in ABI guard now freezes the staged v2.3 public surface, while a fixture-backed guide gives v2.2 hosts one explicit, Android-free migration path.

## Completed Tasks

1. **Verify and activate the existing Kotlin ABI baseline wiring** — `7f806a5`
   - Enabled the proven Kotlin legacy ABI validation DSL in `:agent-sdk-api`.
   - Generated and checked in the approved v2.3 ABI reference, including `discover`, diagnostics configuration, and bounded diagnostics history on `AppFunctionSdkClient`.
   - Added a focused boundary assertion for the module wiring and baseline contract.

2. **Publish and compile the v2.2-to-v2.3 migration matrix** — `c5734bc` (RED), `9d788e4` (GREEN)
   - Published a complete direct-operation matrix and public-only staged example linked to `PublicHostFlowTest`.
   - Documented explicit selection and confirmation, re-prepare after edits, one-shot consumption, nonpersistable lifetimes, safe closed outcomes, same-client diagnostics, and no automatic retry after uncertain dispatch.

## Verification

- `./gradlew :agent-sdk-api:checkLegacyAbi` — passed.
- `./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-host-fixture:test :agent-sdk-api:test --tests '*PublicHostFlowTest' --tests '*ApiBoundaryTest'` — passed.
- `./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-test-support:test :agent-sdk-host-fixture:test` — passed.
- `git diff --check` — passed.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 1 - Bug] Corrected migration-guide source assertions for signature-form operation names.**
   - **Found during:** Task 2
   - **Issue:** The initial source check expected a closing backtick immediately after an operation name, but the guide correctly documents callable signatures such as `` `discover(packageName)` ``.
   - **Fix:** Matched the documented operation prefix so the test validates each retired and staged operation without rejecting its signature.
   - **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`
   - **Verification:** Focused public-host/API verification and full Phase 18 suite passed.
   - **Committed in:** `9d788e4`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed `agent-sdk-api/api/agent-sdk-api.api` and `docs/sdk-v2.3-migration.md` exist.
- Confirmed commits `7f806a5`, `c5734bc`, and `9d788e4` exist in Git history.
