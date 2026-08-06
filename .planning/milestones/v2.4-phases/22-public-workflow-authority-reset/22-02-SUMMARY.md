---
phase: 22-public-workflow-authority-reset
plan: "02"
subsystem: api
tags: [kotlin, android, sdk, documentation, staged-workflow]
requires:
  - phase: 22-public-workflow-authority-reset
    provides: public v2.4 staged interfaces and Android-private authority issuance
provides:
  - Removal guards for retired v2.3 compatibility source and migration guidance
  - Consumer release evidence for the sole discovery-to-diagnostics workflow
  - Explicit Explorer Phase 25 and privileged-AOSP scope fence
affects: [22-03, explorer-migration, release-acceptance]
tech-stack:
  added: []
  patterns:
    - Source inventory tests protect the staged public facade from retired compatibility material.
    - Consumer evidence describes one configured client through diagnostics.
key-files:
  created:
    - .planning/phases/22-public-workflow-authority-reset/22-02-SUMMARY.md
  modified:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
    - docs/sdk-release-evidence.md
    - docs/agent-sdk-explorer-adoption.md
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
key-decisions:
  - "D-22-02: consumers use one public staged workflow from discovery through diagnostics."
  - "D-22-03: v2.3 compatibility markers and migration guidance are deleted rather than adapted."
patterns-established:
  - "Surviving public documents must exclude Android-private helper names and historic compatibility promises."
requirements-completed: [SDK-01, SDK-02]
coverage:
  - id: D1
    description: Retired direct-operation marker and v2.3 migration guide are absent while API and Android boundary guards remain active.
    requirement: SDK-01
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: Release and Explorer material document the v2.4 staged workflow, diagnostics, and Phase 25 scope fence.
    requirement: SDK-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'"
        status: pass
    human_judgment: false
duration: 4min
completed: 2026-08-05
status: complete
---

# Phase 22 Plan 02: Compatibility Cleanup and v2.4 Evidence Summary

**v2.3 compatibility material removed; consumer evidence now describes the sole v2.4 staged host workflow through diagnostics.**

## Performance

- **Duration:** 4 min
- **Started:** 2026-08-05T01:51:00Z
- **Completed:** 2026-08-05T01:55:03Z
- **Tasks:** 2
- **Files modified:** 7

## Accomplishments

- Removed the retired direct-operation marker and unpublished v2.3 migration guide.
- Replaced historic-asset assertions with absence and staged-facade inventory guards.
- Updated release and adoption material to describe discovery → selection → preparation → confirmation → invocation → diagnostics on one configured public client.

## Task Commits

1. **Task 1: Remove compatibility-only sources and assertions** - `6c37e9d` (test), `63935ba` (feat)
2. **Task 2: Rewrite release evidence around the v2.4 workflow boundary** - `9e55f2f` (docs)

## Files Created/Modified

- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - Guards retired asset absence and the staged-only client route.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt` - Checks only surviving public documents for private helper leakage.
- `docs/sdk-release-evidence.md` - Records v2.4 workflow evidence and Phase 22 artifact task names.
- `docs/agent-sdk-explorer-adoption.md` - Fences Explorer migration to Phase 25 while describing the supported workflow.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt` - Validates workflow wording, diagnostics, scope fence, and private-helper exclusions.

## Decisions Made

- Kept `SelectionModels.kt` because it is a surviving staged public interface, not a compatibility asset.
- Referenced the Phase 22 artifact task names that Plan 03 will provide, without changing Plan 03-owned build wiring.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The sandbox initially prevented Gradle and Git from accessing their user-level state; approved scoped execution completed all required tests and commits.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 03 can rename and provide the Phase 22 artifact tasks referenced by the release documents. Explorer migration remains explicitly deferred to Phase 25.

## Self-Check: PASSED

- Required surviving documents and source guards exist; retired compatibility source and migration guide are absent.
- Task commits `6c37e9d`, `63935ba`, and `9e55f2f` exist in Git history.
