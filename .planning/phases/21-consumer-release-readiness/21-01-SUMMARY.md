---
phase: 21-consumer-release-readiness
plan: "01"
subsystem: release-verification
tags: [gradle, android, robolectric, release-aar, artifact-consumer, boundary-tests]
requires:
  - phase: 21-consumer-release-readiness
    provides: fixture-owned Maven staging for generated API JAR and minified Android AAR
provides:
  - API-36 public release-artifact smoke fixture
  - five named public-only consumer scenarios
  - fail-closed guards against SDK source, implementation, and test-support leakage
affects: [21-02, 21-03, sdk-release]
tech-stack:
  added: []
  patterns: [settings-owned fixture Maven repository, produced-artifact-only host tests, hostile fixture boundary guards]
key-files:
  created:
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleasedArtifactSmokeTest.kt
  modified:
    - settings.gradle.kts
    - agent-sdk-host-fixture/build.gradle.kts
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "Host fixture tests resolve the staged release AAR through settings-owned dependency resolution because the build rejects project-level repositories."
  - "Artifact-only API-36 smoke coverage asserts closed public outcomes and deliberately does not claim privileged platform dispatch proof."
patterns-established:
  - "Release host fixtures use staged Maven coordinates and reject all direct SDK project or test-support dependencies."
requirements-completed: [REL-02]
coverage:
  - id: D1
    description: "Generated API JAR and minified Android AAR run an API-36 public factory smoke path."
    requirement: REL-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleasedArtifactSmokeTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Artifact-only fixture blocks SDK project, implementation-package, and test-support leakage."
    requirement: REL-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'"
        status: pass
    human_judgment: false
duration: 6min
completed: 2026-08-04
status: complete
---

# Phase 21 Plan 01: Released Artifact Consumer Boundary Summary

**An API-36 Robolectric host fixture now runs only from staged release artifacts and rejects any regression back to SDK source or test-support classpaths.**

## Performance

- **Duration:** 6min
- **Started:** 2026-08-04T07:02:52Z
- **Completed:** 2026-08-04T07:09:09Z
- **Tasks:** 2/2
- **Files modified:** 5

## Accomplishments

- Replaced fixture SDK project dependencies with generated API-JAR/minified-AAR Maven coordinates and added API-36 `ReleasedArtifactSmokeTest` coverage.
- Added individually named public fixture scenarios for catalog, confirmation, invocation, diagnostics configuration, and history query observation.
- Added executable hostile-fixture boundary checks that reject direct SDK project dependencies, Android implementation imports, and SDK test-support imports.

## Task Commits

1. **Task 1: Run one public workflow from the generated release artifacts** — `6ef114a` (feat)
2. **Task 2 RED: Add failing artifact boundary guards** — `62fd3b1` (test)
3. **Task 2 GREEN: Make the artifact-only consumer boundary fail closed** — `738933f` (feat)

## Files Created/Modified

- `settings.gradle.kts` — exposes the fixture-owned staging repository through settings-managed resolution.
- `agent-sdk-host-fixture/build.gradle.kts` — resolves test and authority-forgery inputs from staged producer artifacts.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` — public-only named consumer scenarios.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleasedArtifactSmokeTest.kt` — API-36 released-AAR smoke test.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — generated-artifact and hostile-leakage contract assertions.

## Decisions Made

- Used settings-owned local Maven resolution to preserve `FAIL_ON_PROJECT_REPOS` while letting the host fixture consume same-build staged artifacts.
- Kept the released-artifact fixture non-privileged: it checks documented factories and closed public outcomes, not platform dispatch.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Build configuration] Routed fixture staging through settings-managed repositories**
- **Found during:** Task 1
- **Issue:** The fixture could not add a project-level Maven repository because `RepositoriesMode.FAIL_ON_PROJECT_REPOS` is enforced.
- **Fix:** Added the fixture-owned repository to `dependencyResolutionManagement` and retained producer task dependencies before test resolution.
- **Files modified:** `settings.gradle.kts`, `agent-sdk-host-fixture/build.gradle.kts`
- **Verification:** Focused released-artifact fixture task passed.
- **Committed in:** `6ef114a`

**Total deviations:** 1 auto-fixed (Rule 3)
**Impact on plan:** Necessary Gradle wiring only; it preserves the output-only consumer boundary.

## Issues Encountered

The sandbox cannot create locks in the shared Gradle cache; verification used the approved existing cache. No dependency installation was required.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plans 21-02 and 21-03 can use the executable staged-artifact host boundary. This Robolectric proof remains explicitly non-privileged and does not replace API-36 device or privileged-AOSP evidence.

## Self-Check: PASSED

- Confirmed the staged fixture build, release-artifact smoke test, and API boundary test exist.
- Confirmed task commits `6ef114a`, `62fd3b1`, and `738933f` exist in Git history.
- Passed `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-host-fixture:testDebugUnitTest`.
