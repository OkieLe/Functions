---
phase: 26-release-privileged-acceptance
plan: 01
subsystem: sdk-release-testing
tags: [android, robolectric, staged-artifacts, public-sdk, release-evidence]
requires:
  - phase: 25-public-sdk-explorer-migration
    provides: public SDK Explorer workflow
provides:
  - artifact-only public workflow tracer
  - guarded REL-01 evidence boundary
affects: [phase-26-aosp-acceptance]
tech-stack:
  added: []
  patterns: [deterministic-test-local-fake, staged-artifact-consumer, source-boundary-guard]
key-files:
  created:
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedExplorerWorkflowReleaseTest.kt
  modified:
    - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt
    - docs/sdk-release-evidence.md
decisions:
  - "REL-01 uses a deterministic test-local fake that directly implements staged public workflow interfaces; it cannot claim Android runtime authority."
  - "AOSP-02 remains unrun until an authorized Android 16+/AOSP machine report and separate human review are available."
metrics:
  duration: 8m
  completed: 2026-08-06
  tasks_completed: 3
  files_modified: 4
status: complete
coverage:
  - id: D1
    description: Staged API JAR/AAR consumer completes the public discovery-to-history workflow with exactly one dispatch.
    requirement: REL-01
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon"
        status: pass
    human_judgment: false
---

# Phase 26 Plan 01: Release Artifact Public Workflow Summary

**A staged API JAR/AAR consumer now exercises the complete public workflow with a guarded deterministic fake and a release matrix that keeps artifact proof distinct from AOSP acceptance.**

## Performance

- **Duration:** 8m
- **Completed:** 2026-08-06T03:42:08Z
- **Tasks:** 3/3
- **Files modified:** 4

## Accomplishments

- Added an artifact-only public workflow tracer for discovery, issued selection, portable preparation, immutable confirmation, one successful invocation, typed second-call rejection, and correlation-filtered diagnostic history.
- Enforced the deterministic fake's staged-public boundary in both the isolated build and source-level probe tests.
- Updated the release evidence matrix so REL-01 cannot be mistaken for the separate, mandatory AOSP-02 acceptance.

## Task Commits

1. **Task 1: Trace an artifact-only public Explorer workflow** - `45badde` (RED), `813a70b` (GREEN)
2. **Task 2: Enforce the isolated fixture's staged-public boundary** - `e2726f0` (RED), `7930d57` (GREEN)
3. **Task 3: Bind artifact proof to truthful release evidence** - `f1d41a5` (RED), `e958d77` (GREEN)

## Files Created/Modified

- `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedExplorerWorkflowReleaseTest.kt` - Public staged workflow fake, one-shot test, and release-matrix boundary assertion.
- `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` - Source guard for the release workflow fixture.
- `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt` - Fixture contract assertions.
- `docs/sdk-release-evidence.md` - REL-01/AOSP-02 evidence disposition matrix.

## Verification

- Passed: `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon`
- Passed: evidence scan for authorized Android 16, machine-validated report, human review, and AOSP separation language.

## Decisions Made

- Keep `ReleasedPublicWorkflowFixture` as an explicitly deterministic, test-local implementation of public API interfaces only.
- Require a machine-validated identity-bound report plus separate human review for AOSP-02; no local fixture result can clear it.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The sandbox prevented Gradle from opening its wrapper lock; verification ran successfully with approved access to the existing Gradle cache.

## Known Stubs

None.

## Next Phase Readiness

REL-01 is mechanically proven through the staged artifact boundary. AOSP-02 remains deliberately unrun and requires an authorized Android 16+/AOSP environment, its identity-bound machine report, and human review evidence.

## Self-Check: PASSED

- Verified all four implementation files exist and every recorded task commit is present in Git history.

