---
phase: quick
plan: 260807-ic8
subsystem: agent-sdk-api
tags: [android, kotlin, sdk, abi, api-package]
requires:
  - phase: v2.4
    provides: "Purpose-packaged staged public SDK contracts"
provides:
  - "Shared SDK transport, schema, and value declarations under api.model"
  - "ABI baseline and artifact consumers aligned to the approved breaking package change"
affects: [agent-sdk-api, agent-sdk-host-fixture, explorer]
tech-stack:
  added: []
  patterns: ["Keep AppFunctionSdkClient as the sole root API declaration", "Use api.model for shared transport and schema values"]
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/model/CanonicalFingerprint.kt
    - agent-sdk-api/api/agent-sdk-api.api
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
key-decisions:
  - "Approved package break removes api.contract, api.schema, and api.value without compatibility aliases."
  - "The six user-staged file moves were preserved and reconciled in path-limited commits."
duration: 28min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-ic8: Agent SDK API Model Package Refactor Summary

**The public SDK now puts all six shared transport, schema, and value declaration files in `io.github.ole.agentsdk.api.model`, while `AppFunctionSdkClient` remains the sole root API type.**

## Performance

- **Tasks:** 3/3
- **Files modified:** 49
- **Completed:** 2026-08-07

## Accomplishments

- Preserved the six staged source moves and the `CanonicalFingerprint` cleanup, then migrated all SDK production consumers to `api.model`.
- Updated SDK tests, artifact-only host fixtures, and Explorer consumers without widening Android authority boundaries.
- Mechanically rebaselined every retired ABI owner to `api/model/` and added assertions that reject `contract`, `schema`, and `value` owners.

## Task Commits

1. **Move shared SDK model declarations and production consumers** — `85d7e6f` (`refactor`)
2. **Migrate SDK, host-fixture, and Explorer consumers** — `e327a53` (`refactor`)
3. **Rebaseline the approved ABI break** — `e028542` (`test`)

## Verification

- Passed: `./gradlew :agent-sdk-api:compileDebugKotlin :agent-sdk-api:compileDebugUnitTestKotlin`
- Passed: `./gradlew :agent-sdk-api:testDebugUnitTest :explorer:testDebugUnitTest`
- Passed: `./gradlew :agent-sdk-api:testDebugUnitTest :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest`
- Passed: retired Kotlin/Java import and ABI-baseline scans returned no matches; ABI baseline contains `api/model/` owners.
- Attached API-36 emulator detected: `emulator-5554`.
- Blocked outside this refactor: `./gradlew :agent-sdk-host-fixture:testDebugUnitTest` and `./gradlew releaseReadinessCheck` fail only in `ReleaseReadinessDocumentationTest#privilegedAospEvidenceIsExplicitlyDeferredAndNeverPromotedByLocalEvidence`, because its stale `unrun` expectation conflicts with the checked-in historical AOSP acceptance rows in `docs/sdk-release-evidence.md`.

## Decisions Made

- No compatibility aliases or forwarding declarations were introduced; this package break was explicitly approved.
- The existing host-fixture staging task was run before artifact tests so the released AAR was resolvable.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking issue] Staged the local release-AAR repository before host-fixture testing**
- **Found during:** Task 2
- **Issue:** The host-fixture unit classpath could not resolve the local `agent-sdk-api:2.4.0` artifact before `stagePhase22ArtifactRepository` ran.
- **Fix:** Ran the existing staging task before the dependent verification commands.
- **Files modified:** None

## Deferred Issues

- The release-readiness documentation test has a pre-existing expectation that all privileged-AOSP rows are `unrun`, while the current checked-in release evidence marks the historical AOSP-02 acceptance as `passed`. This policy/documentation mismatch is unrelated to the package refactor and was not changed.

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed commits `85d7e6f`, `e327a53`, and `e028542` exist.
- Confirmed all six model declarations exist under `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/model/`.
