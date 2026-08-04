---
phase: 21-consumer-release-readiness
plan: "03"
subsystem: release-verification
tags: [gradle, release-evidence, robolectric, artifact-consumer, explorer-handoff]
requires:
  - phase: 21-consumer-release-readiness
    provides: ABI/facade and semantic gates plus artifact-only API-36 fixture coverage
provides:
  - checked four-environment SDK release evidence matrix
  - fixture-backed v2.3 public Explorer-fit assessment
  - root aggregate release readiness gate
affects: [sdk-release, future-explorer-migration]
tech-stack:
  added: []
  patterns: [claim-by-environment evidence matrix, fixture-linked adoption dispositions, dependency-only release aggregate]
key-files:
  created:
    - docs/sdk-release-evidence.md
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
  modified:
    - docs/agent-sdk-explorer-adoption.md
    - build.gradle.kts
key-decisions:
  - "Privileged AOSP remains an explicit, non-blocking unrun record with no current owner or inferred proof."
  - "Future Explorer fit is limited to five checked public fixture flows and does not create a production migration commitment."
requirements-completed: [REL-03, REL-04]
coverage:
  - id: D1
    description: "The release matrix validates required claim/environment rows, evidence fields, and deferred privileged-AOSP status."
    requirement: REL-03
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "The v2.3 guide maps catalog, confirmation, invocation, diagnostics, and history to exact public fixture scenarios."
    requirement: REL-04
    verification:
      - kind: integration
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 12min
completed: 2026-08-04
status: complete
---

# Phase 21 Plan 03: Consumer Release Evidence and Explorer Handoff Summary

**A checked four-environment SDK evidence matrix, fixture-backed public Explorer fit guide, and one aggregate Gradle gate now make v2.3 consumer-release claims auditable without overstating privileged runtime proof.**

## Performance

- **Duration:** 12min
- **Completed:** 2026-08-04
- **Tasks:** 2/2
- **Files modified:** 5

## Accomplishments

- Added a version-controlled release matrix for compatibility, released-artifact consumption, invocation semantics, and diagnostics/history across local JVM, Robolectric, API-36 device/emulator, and privileged AOSP.
- Kept every privileged-AOSP cell explicitly unrun, non-blocking, unassigned, and dependent on the generic privileged-host prerequisite.
- Rewrote the future Explorer handoff for the staged public SDK and linked its five assessed flows to exact checked fixture scenarios.
- Added `releaseReadinessCheck`, which aggregates ABI, API/facade and semantic, artifact fixture, and documentation-contract verification.

## Task Commits

1. **Task 1: Make release documentation and aggregate verification executable** — `cd81934` (test)
2. **Task 2: Publish documentation that satisfies the executable release record** — `700bbe4` (docs)

## Files Created/Modified

- `build.gradle.kts` — dependency-only root `releaseReadinessCheck` aggregate.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt` — hostile repository-file contract for the matrix and adoption guide.
- `docs/sdk-release-evidence.md` — per-claim, per-environment release evidence matrix.
- `docs/agent-sdk-explorer-adoption.md` — staged public API handoff with five fixture-linked dispositions.

## Verification

- Passed RED: `ReleaseReadinessDocumentationTest` failed against absent records before documentation was authored.
- Passed `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'`.
- Passed `./gradlew releaseReadinessCheck`.
- Passed `git diff --check`.

## Decisions Made

- Privileged runtime integration stays deferred as evidence work, not a hidden passing claim or a release blocker.
- The adoption guide describes only public fixture-backed fit; it neither adds an Explorer dependency nor promises production migration.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test parser] Accepted Markdown fixture links in the documentation contract**
- **Found during:** Task 2
- **Issue:** The first strict row parser expected whitespace after a fixture scenario name and rejected valid Markdown links.
- **Fix:** Made the structural assertion accept the link delimiter while retaining exact scenario-name resolution.
- **Files modified:** `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt`
- **Verification:** Narrow documentation contract and `releaseReadinessCheck` passed.
- **Committed in:** `700bbe4`

**Total deviations:** 1 auto-fixed (Rule 1)

## Known Stubs

None.

## Issues Encountered

The sandbox could not create Gradle's shared-cache lock, so verification used the approved shared Gradle cache. No dependency installation was needed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 21 now has a checked consumer release gate and truthful handoff documentation. Privileged AOSP host integration and production Explorer migration remain explicit future work.

## Self-Check: PASSED

- Confirmed all created release-evidence, adoption-guide, and documentation-test artifacts exist.
- Confirmed task commits `cd81934` and `700bbe4` exist in Git history.
- Confirmed the aggregate release gate passed after all documentation was authored.
