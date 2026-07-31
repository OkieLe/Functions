---
phase: 17-explorer-adoption-seam-release-validation
plan: 02
subsystem: testing
tags: [android, kotlin, gradle, release-aar, api-36, regression]
requires:
  - phase: 17-explorer-adoption-seam-release-validation
    provides: Public-only host fixture and explicit adoption protocol.
provides:
  - Repository-enforced host-fixture dependency and source isolation.
  - One executable release-style validation matrix with SDK-owned API-36 migration proof.
affects: [explorer-adoption, release-validation, sdk-boundary]
tech-stack:
  added: []
  patterns: [Host-fixture build/source scanner, qualified release validation matrix]
key-files:
  created:
    - scripts/verify-phase-17.sh
  modified:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
key-decisions:
  - "Fixture isolation remains a portable API regression owned by ApiBoundaryTest, not a product or device test."
  - "The release matrix assembles and inspects the normal AAR read-only while keeping migration proof in the SDK Android API-36 suite."
patterns-established:
  - "Future-host fixtures may use only testImplementation project edges to public SDK modules and may contain only portable unit-test sources."
  - "Phase release validation labels every proof owner while running one qualified Gradle matrix."
requirements-completed: [SDKE-02]
coverage:
  - id: D1
    description: Fixture build and test sources reject product, UI, persistence, Android-internal, and SDK-internal coupling.
    requirement: SDKE-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: The release-style matrix covers the public fixture, portable API, normal release AAR, Android unit behavior, and SDK-owned API-36 migration.
    requirement: SDKE-02
    verification:
      - kind: integration
        ref: scripts/verify-phase-17.sh
        status: pass
    human_judgment: false
duration: 8min
completed: 2026-07-31
status: complete
---

# Phase 17 Plan 02: Release Validation Matrix Summary

**Host-fixture isolation regressions and an API-36 release matrix now protect the portable SDK seam, normal AAR inspection, cursor behavior, exact dispatch, and migration proof.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-07-31T08:20:00Z
- **Completed:** 2026-07-31T08:28:28Z
- **Tasks:** 2/2
- **Files modified:** 2

## Accomplishments

- Extended `ApiBoundaryTest` with real-tree and hostile-fixture checks for test-only public SDK dependencies, forbidden imports, and absent production/device source roots.
- Added an executable release-style matrix that labels all six proof owners without introducing AAR rewriting, substitution, or a literal binary consumer.
- Passed the full matrix on a booted API-36 emulator, including the SDK-owned `DiagnosticHistoryPersistenceTest` migration gate.

## Task Commits

1. **Task 1: Enforce the host-fixture dependency and source isolation boundary** - `867361e` (test), `48d16c9` (feat)
2. **Task 2: Add the qualified release-style validation matrix** - `1815caf` (chore)

## Files Created/Modified

- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - Scans real and hostile fixture trees for forbidden dependency/source edges.
- `scripts/verify-phase-17.sh` - Checks for one booted API-36 device and runs the qualified fixture, API, AAR, Android unit, and connected migration matrix.

## Decisions Made

- Kept fixture isolation in the portable API suite, avoiding Explorer, Functions Todo, Compose, Room, or persistence coupling.
- Kept the release AAR on its normal assembly and existing read-only ABI inspection path; no artifact transformation or consumer substitution was added.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected fixture dependency scanner regular-expression escaping**
- **Found during:** Task 1
- **Issue:** The first scanner expression treated raw-string escapes literally and could not parse valid fixture dependencies.
- **Fix:** Corrected the Kotlin regex to match Gradle dependency syntax.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`
- **Verification:** `ApiBoundaryTest` passed against the real fixture and hostile cases.
- **Committed in:** `48d16c9`

**Total deviations:** 1 auto-fixed (Rule 1)

## Issues Encountered

- The first non-device matrix run saw an intermittent existing cursor-suite failure. Its isolated rerun and the subsequent complete non-device matrix both passed; the final API-36 matrix passed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- SDKE-02 has executable release-style coverage with the correct owner for every layer.
- No Explorer migration, public adapter, product dependency, or release-artifact mutation was introduced.

## Self-Check: PASSED

- Confirmed both task artifacts and this summary exist.
- Confirmed task commits `867361e`, `48d16c9`, and `1815caf` exist in Git history.

---
*Phase: 17-explorer-adoption-seam-release-validation*
*Completed: 2026-07-31*
