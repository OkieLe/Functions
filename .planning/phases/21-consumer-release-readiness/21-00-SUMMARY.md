---
phase: 21-consumer-release-readiness
plan: "00"
subsystem: release-verification
tags: [gradle, android, robolectric, release-aar, abi, artifact-consumer]
requires:
  - phase: 20-durable-diagnostics
    provides: public diagnostics boundary and minified Android SDK release artifact
provides:
  - independent generated-artifact Android consumer probe
  - checked Wave 0 record for ABI task names and artifact staging
  - synchronized release-readiness validation evidence
affects: [21-01, 21-02, 21-03, sdk-release]
tech-stack:
  added: []
  patterns: [fixture-owned local Maven staging, independent API-36 Robolectric consumer]
key-files:
  created:
    - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt
    - .planning/phases/21-consumer-release-readiness/21-WAVE-0.md
  modified:
    - agent-sdk-host-fixture/build.gradle.kts
    - .planning/phases/21-consumer-release-readiness/21-VALIDATION.md
key-decisions:
  - "Normal ABI verification uses :agent-sdk-api:checkLegacyAbi; intentional baseline updates use :agent-sdk-api:updateLegacyAbi only after a reviewed diff and migration-guide change."
  - "The independent consumer resolves only the staged API JAR and minified Android AAR through a fixture-owned local Maven repository."
patterns-established:
  - "Release consumers are proven by a nested Gradle build that has no SDK project, test-support, or internal-package edge."
requirements-completed: [REL-01, REL-02, REL-03, REL-04]
coverage:
  - id: D1
    description: "Generated API JAR and minified Android AAR compile and run in an independent API-36 Robolectric consumer."
    requirement: REL-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe"
        status: pass
    human_judgment: false
  - id: D2
    description: "Wave 0 records the actual ABI task names and distinguishes device and privileged runtime evidence as unrun."
    requirement: REL-01
    verification:
      - kind: other
        ref: ".planning/phases/21-consumer-release-readiness/21-WAVE-0.md"
        status: pass
    human_judgment: false
duration: 2min
completed: 2026-08-04
status: complete
---

# Phase 21 Plan 00: Resolved Consumer Artifact Route Summary

**A checked independent Gradle consumer now compiles and runs against only the generated API JAR and minified Android AAR, with release ABI task evidence recorded for later readiness gates.**

## Performance

- **Duration:** 2min
- **Started:** 2026-08-04T06:59:13Z
- **Completed:** 2026-08-04T07:00:32Z
- **Tasks:** 2/2
- **Files modified:** 6

## Accomplishments

- Added `phase21IsolatedArtifactConsumerProbe`, which stages the generated SDK artifacts plus explicit runtime metadata into a fixture-owned Maven repository.
- Added a standalone API-36 Robolectric consumer that uses only the supported `AppFunctionSdk` factory and public diagnostic workflow observation.
- Recorded the exact ABI verification/update tasks and marked Wave 0's executed evidence green without promoting device or privileged-AOSP proof.

## Task Commits

1. **Task 1: Implement the resolved isolated artifact-consumer regression proof** — `cfb527a` (feat)
2. **Task 2: Synchronize the executable validation contract with the proof** — `5052765` (docs)

## Files Created/Modified

- `agent-sdk-host-fixture/build.gradle.kts` — stages generated SDK artifacts and launches the nested probe.
- `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` — isolated Android/Robolectric consumer build with artifact-resolution assertion.
- `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt` — public release-AAR construction and diagnostics observation.
- `.planning/phases/21-consumer-release-readiness/21-WAVE-0.md` — immutable Wave 0 release-route evidence record.
- `.planning/phases/21-consumer-release-readiness/21-VALIDATION.md` — synchronized executed Wave 0 verification status.

## Decisions Made

- Used `:agent-sdk-api:checkLegacyAbi` for release verification and documented `:agent-sdk-api:updateLegacyAbi` as the explicitly reviewed update route.
- Used local Maven staging because independent AAR consumption needs the published runtime metadata in addition to the generated AAR file.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Build configuration] Corrected the nested Android plugin and staged Maven metadata**
- **Found during:** Task 1
- **Issue:** Applying the Kotlin Android plugin alongside AGP 9.3's built-in Kotlin support conflicted, and the initial staged Android POM did not declare AAR packaging.
- **Fix:** Removed the redundant plugin and emitted valid AAR packaging metadata for the staged release artifact.
- **Files modified:** `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts`, `agent-sdk-host-fixture/build.gradle.kts`
- **Verification:** `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` passed.
- **Committed in:** `cfb527a`

**Total deviations:** 1 auto-fixed (Rule 1)

## Issues Encountered

The sandbox could not create Gradle's shared-cache lock, so the planned verification was run with approved access to the existing Gradle cache. No dependency installation was needed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plans 21-01 through 21-03 can consume the Wave 0-proven artifact staging route. API-36 device/emulator and privileged-AOSP evidence remain intentionally unrun and must not be inferred from this Robolectric proof.

## Self-Check: PASSED

- Confirmed the isolated consumer build and Wave 0 evidence file exist.
- Confirmed task commits `cfb527a` and `5052765` exist in Git history.
- Re-ran `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` successfully.
