---
phase: 22-public-workflow-authority-reset
plan: "03"
subsystem: release-verification
tags: [gradle, kotlin, android, artifact-consumer, abi, authority]
requires:
  - phase: 22-public-workflow-authority-reset
    provides: public v2.4 staged interfaces and Android-private authority issuance
provides:
  - Coordinated v2.4 staged API JAR and Android AAR consumer artifacts
  - Packaged-artifact proofs for legal public fakes and inaccessible issuer/minting paths
  - Aggregate v2.4 ABI, Android, and isolated-consumer release gate
affects: [23-private-android-reliability, 25-public-sdk-explorer-migration, 26-release-acceptance]
tech-stack:
  added: []
  patterns:
    - A fixture-owned Maven repository derives every SDK coordinate from sdkArtifactVersion.
    - Legal public fake compilation is paired with a packaged-artifact unauthorized-access compiler probe.
key-files:
  created:
    - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedArtifactAccessConsumer.kt
    - .planning/phases/22-public-workflow-authority-reset/22-03-SUMMARY.md
  modified:
    - gradle.properties
    - agent-sdk-host-fixture/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
    - build.gradle.kts
    - settings.gradle.kts
key-decisions:
  - "D-22-01: public staged interfaces may be implemented as inert fakes, but only Android-private code issues dispatch-capable authority."
  - "D-22-03: sdkArtifactVersion=2.4.0 is the single local coordinate for staged artifacts, POMs, and the nested consumer."
patterns-established:
  - "Artifact authority proof: compile public fakes successfully, then require issuer and Android-private minting references to fail from packaged binaries."
requirements-completed: [SDK-02, SDK-05]
coverage:
  - id: D1
    description: An isolated consumer resolves only staged API JAR and Android AAR version 2.4.0 and may implement public staged interfaces inertly.
    requirement: SDK-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe"
        status: pass
    human_judgment: false
  - id: D2
    description: Packaged API/AAR compilation rejects both the removed API issuer and Android-private staged minting access while Android retains one-shot invocation coverage.
    requirement: SDK-05
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'"
        status: pass
    human_judgment: false
duration: 18min
completed: 2026-08-05
status: complete
---

# Phase 22 Plan 03: v2.4 Artifact Authority Boundary Summary

**A single `sdkArtifactVersion=2.4.0` stages the public API JAR and Android AAR, proving that consumer fakes are type-legal but cannot mint or dispatch Android authority.**

## Performance

- **Duration:** 18 min
- **Started:** 2026-08-05T02:00:00Z
- **Completed:** 2026-08-05T02:18:00Z
- **Tasks:** 2/2
- **Files modified:** 8

## Accomplishments

- Advanced the fixture Maven repository, POMs, nested consumer, and SDK resolution assertions to the one `2.4.0` coordinate.
- Made inert `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` fakes compile from the staged API JAR.
- Added a packaged JAR/AAR negative compiler probe for the deleted API issuer and Android-private `StagedAndroidClient` minting path.
- Aggregated ABI, API, Android, legal/unauthorized compiler, and artifact-only consumer checks in `releaseReadinessCheck`.

## Task Commits

1. **Task 1: Stage the canonical v2.4 artifacts and prove authorized versus unauthorized consumer access** — `f814e63` (test), `c4106ef` (feat)
2. **Task 2: Aggregate the v2.4 artifact and ABI release boundary** — `b3b97f0` (chore)

## Files Created/Modified

- `gradle.properties` — establishes `sdkArtifactVersion=2.4.0`.
- `agent-sdk-host-fixture/build.gradle.kts` — stages v2.4 artifacts, compiles legal fakes, rejects unauthorized packaged access, and launches the nested probe.
- `agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/ForgedAuthorityConsumer.kt` — inert public interface fakes accepted by the staged API JAR.
- `agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedArtifactAccessConsumer.kt` — compiler-only issuer and Android-private minting access rejection fixture.
- `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` — resolves only the staged v2.4 API and Android SDK modules.
- `build.gradle.kts` — v2.4 release-readiness aggregate.
- `settings.gradle.kts` — Phase 22 fixture Maven repository.

## Decisions Made

- Kept fake interface implementation deliberately inert: it proves type-level public legality without adding a public issuance or dispatch seam.
- Extracted `classes.jar` from the staged Android AAR for the negative compiler probe, ensuring both checks use packaged artifacts rather than source-project visibility.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Stage artifacts before Android unit-test metadata resolution**
- **Found during:** Task 1
- **Issue:** Android's `checkDebugUnitTestAarMetadata` resolved the new `2.4.0` dependency before the fixture's staging task, so the local Maven repository was not yet populated.
- **Fix:** Made unit-test AAR metadata tasks depend on `stagePhase22ArtifactRepository`.
- **Files modified:** `agent-sdk-host-fixture/build.gradle.kts`
- **Verification:** The focused fixture suite and `./gradlew releaseReadinessCheck` passed.
- **Committed in:** `c4106ef`

**Total deviations:** 1 auto-fixed (1 Rule 3). **Impact:** Enforces the intended packaged-artifact ordering without changing the public SDK surface.

## Issues Encountered

None remaining. The negative compiler probe emits the expected unresolved-reference diagnostics for both unauthorized symbols and succeeds only because that failure is required.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 22's public workflow and artifact authority boundary are complete.
- Phase 23 can decompose Android-private implementation while retaining the existing one-shot regression and packaged access proof.

## Self-Check: PASSED

- Confirmed the v2.4 staging configuration, isolated nested consumer, and unauthorized compiler fixture exist.
- Confirmed task commits `f814e63`, `c4106ef`, and `b3b97f0` exist in Git history.
- Re-ran the focused artifact/Android suite and `./gradlew releaseReadinessCheck` successfully.
