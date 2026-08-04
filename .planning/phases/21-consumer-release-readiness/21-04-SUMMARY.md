---
phase: 21-consumer-release-readiness
plan: "04"
subsystem: testing
tags: [gradle, maven, kotlin-serialization, artifact-consumer, release-readiness]
requires:
  - phase: 21-03
    provides: staged artifact-only consumer and Explorer-fit release documentation
provides:
  - Direct staged API consumption with serialization-runtime metadata verification
  - Checked truthful Explorer confirmation and invocation dispositions
affects: [release-readiness, Explorer adoption, SDK publication]
tech-stack:
  added: []
  patterns:
    - Direct-coordinate artifact probes resolve a runtime-only API configuration separately from Android AAR consumption.
    - Documentation claims are accepted only as executable public behavior or a named deferred prerequisite.
key-files:
  modified:
    - agent-sdk-host-fixture/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
    - docs/agent-sdk-explorer-adoption.md
key-decisions:
  - "Publish API POM runtime metadata for serialization-core and coroutines instead of relying on Android AAR transitives."
  - "Defer Confirmation and Invocation until a public fixture can obtain a discoverable descriptor from an authorized provider runtime."
requirements-completed: [REL-02, REL-04]
coverage:
  - id: D1
    description: Direct staged API artifact resolves serialization runtime and round-trips a public serializable value.
    requirement: REL-02
    verification:
      - kind: integration
        ref: ":agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe"
        status: pass
      - kind: unit
        ref: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt#directApiArtifactConsumerRequiresPublishedCoordinatesAndSerializationMetadata"
        status: pass
    human_judgment: false
  - id: D2
    description: Explorer adoption guide records behavior-backed public flows and qualified Confirmation/Invocation deferrals.
    requirement: REL-04
    verification:
      - kind: unit
        ref: "agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt#explorerGuideHasExactlyFiveCheckedPublicFixtureFlowDispositions"
        status: pass
      - kind: integration
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 22min
completed: 2026-08-04
status: complete
---

# Phase 21 Plan 04: Consumer Release Readiness Gap Closure Summary

**Direct staged API serialization consumption is now metadata-complete, while Explorer confirmation and invocation claims are explicitly deferred until a real public descriptor source exists.**

## Performance

- **Duration:** 22min
- **Completed:** 2026-08-04T07:50:21Z
- **Tasks:** 2/2
- **Files modified:** 7

## Accomplishments

- Published `kotlinx-serialization-core:1.8.1` and coroutine runtime metadata in the staged API POM; an isolated API-36 consumer resolves the direct API coordinate and JSON round-trips a public model.
- Kept the artifact boundary fail-closed for source-project, SDK-test-support, and internal authority leakage.
- Replaced unsupported Confirmation and Invocation assertions with checked deferred dispositions that name the authorized public-descriptor prerequisite; no Explorer production dependency was added.

## Task Commits

1. **Task 1: Prove direct released API consumption through complete staged metadata** - `0a411e8` (test), `c0bc604` (feat)
2. **Task 2: Enforce truthful Confirmation and Invocation evidence in the Explorer handoff** - `fc6ebf4` (test), `075698d` (docs)

## Files Created/Modified

- `agent-sdk-host-fixture/build.gradle.kts` - stages complete API runtime POM metadata without widening staged SDK binaries.
- `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` - resolves the direct API coordinate and validates its runtime-only dependency graph.
- `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt` - exercises a public serialization round-trip from staged artifacts.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - guards direct-coordinate metadata and adapts fixture expectations to actual evidence.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` - retains only public flows it actually executes.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt` - enforces behavior-or-disposition documentation claims.
- `docs/agent-sdk-explorer-adoption.md` - defers Confirmation and Invocation with the concrete public-descriptor prerequisite.

## Decisions Made

- The generated API POM declares serialization-core and coroutines explicitly; a direct API consumer cannot rely on the Android AAR to mask omitted metadata.
- No public artifact-only descriptor issuance route exists, so Confirmation and Invocation remain `deferred/out of scope` rather than being inferred from invalid-package discovery.
- Privileged-AOSP evidence remains unrun, non-blocking, and unassigned; this plan neither migrates Explorer nor adds an Explorer production dependency.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Kept the hostile authority compiler classpath artifact-only after API metadata became transitive**
- **Found during:** Task 1
- **Issue:** `releasedApiArtifacts.singleFile` failed once the completed API POM resolved its runtime dependencies.
- **Fix:** Marked the hostile compiler configuration non-transitive so it continues to compile only against the staged API JAR.
- **Files modified:** `agent-sdk-host-fixture/build.gradle.kts`
- **Verification:** `./gradlew releaseReadinessCheck`
- **Commit:** `c0bc604`

**2. [Rule 1 - Bug] Updated stale fixture-name guards and Markdown link parsing after removing unsupported workflow scenarios**
- **Found during:** Task 2
- **Issue:** Existing API and documentation tests treated scenario names as evidence and parsed Markdown links as raw method names.
- **Fix:** Retained only actually executable fixture flows and extracted linked method identifiers correctly.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`, `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt`
- **Verification:** `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'` and `./gradlew releaseReadinessCheck`
- **Commit:** `075698d`

**Total deviations:** 2 auto-fixed (Rule 1).

## Known Stubs

None. Confirmation and Invocation are intentionally deferred, documented with their concrete prerequisite, and do not prevent this plan's truthfulness goal.

## Verification

- `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` — passed.
- `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` — passed.
- `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'` — passed.
- `./gradlew releaseReadinessCheck` — passed.
- `git diff --check` — passed.

## Self-Check: PASSED

- All seven planned source/build/document files exist and the four task commits are present in git history.

## Next Phase Readiness

Release consumers have a complete direct API artifact proof. Future Explorer work needs an authorized provider runtime that yields a public discoverable descriptor before it can promote Confirmation or Invocation beyond their current deferred disposition.
