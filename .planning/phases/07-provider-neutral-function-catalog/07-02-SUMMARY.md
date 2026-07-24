---
phase: 07-provider-neutral-function-catalog
plan: "02"
subsystem: catalog
tags: [androidx-appfunctions, appsearch, package-manager, kotlin]

requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "01"
    provides: Provider-neutral catalog models and alpha10 metadata normalizer
provides:
  - One-search provider-neutral catalog discovery contract
  - Deterministically ordered application and function snapshots
  - Fail-closed prerequisite and bounded search failure mapping
affects: [07-03-catalog-state, 07-catalog-ui, 08-metadata-driven-forms]

tech-stack:
  added: []
  patterns:
    - Alpha10 metadata is normalized inside the gateway before repository assembly
    - Package labels are resolved once per package and never replace stable package identity
    - Successful empty search and typed discovery failure are disjoint outcomes

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/ApplicationIdentityGateway.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogRepository.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogRepositoryTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt

key-decisions:
  - "Return Explorer-owned normalized functions from the gateway so AndroidX preview metadata cannot leak into repository state."
  - "Interpret AppSearch result codes inside the preview gateway without adding AppSearch as a direct Explorer dependency."
  - "Keep package name authoritative and use application label only for display and primary ordering."

patterns-established:
  - "Coherent discovery: one unfiltered AppFunctionSearchSpec call carries metadata and enabled state together."
  - "Bounded failure boundary: permission, visibility, stale metadata, and platform errors never expose raw exception text."

requirements-completed: [DISC-01, DISC-03, DISC-04, DISC-05]

coverage:
  - id: D1
    description: "One unfiltered search produces a deterministic label, package, and function ordered snapshot with stable keys and enabled state."
    requirement: DISC-01
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*CatalogRepositoryTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Permission, visibility, stale-metadata, platform failure, cancellation, and successful-empty outcomes remain distinct and bounded."
    requirement: DISC-05
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*CatalogRepositoryTest' --tests '*ReadinessRepositoryTest'"
        status: pass
      - kind: integration
        ref: "./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug"
        status: pass
    human_judgment: false

duration: 8 min
completed: 2026-07-24
status: complete
---

# Phase 07 Plan 02: Provider-Neutral Discovery Repository Summary

**One unfiltered alpha10 search now becomes a complete, deterministic Explorer-owned catalog snapshot with package-safe labels, coherent enabled state, and fail-closed bounded errors.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-07-24T08:26:00Z
- **Completed:** 2026-07-24T08:34:00Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments

- Extended the existing App Functions gateway with exactly one no-argument catalog search that normalizes alpha10 metadata and returned enabled state before crossing the platform boundary.
- Added package-label resolution with package fallback, one lookup per distinct package, and deterministic label/package/function ordering.
- Added a fail-closed repository result contract that distinguishes valid empty catalogs from permission, visibility, stale-metadata, and platform failures while propagating cancellation.
- Added API-36 Robolectric coverage for call counts, duplicate labels, multi-function ordering, stable keys, enabled state, label fallback, bounded remediation, empty success, and cancellation.

## Task Commits

Each task was committed atomically:

1. **Task 1: Define the Wave 0 discovery repository contract** - `7c42de7` (test)
2. **Task 2: Implement provider-neutral discovery and snapshot assembly** - `7d9f01c` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` - One-search alpha10 discovery and bounded AppSearch mapping.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/ApplicationIdentityGateway.kt` - PackageManager label lookup with package fallback.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogRepository.kt` - Prerequisite checks, failure result contract, label resolution, grouping, and sorting.
- `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogRepositoryTest.kt` - Complete repository request-response contract.
- `explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt` - Readiness fake adaptation for the deepened gateway interface.

## Decisions Made

- Normalize metadata in `AndroidXAppFunctionGateway` using the package name as the initial label, then replace only the display label during repository assembly.
- Keep AppSearch as alpha10's hidden implementation detail and map its stable result codes reflectively inside the preview gateway rather than adding a direct dependency.
- Treat manager unavailability and unexpected prerequisite failures as platform errors; explicit permission denial and empty scoped service visibility remain their own fail-closed categories.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Preserved the no-new-dependency constraint for AppSearch failure mapping**
- **Found during:** Task 2 first executable GREEN run
- **Issue:** Direct AppSearch exception imports did not compile because alpha10 keeps AppSearch as an implementation dependency, and adding it directly would violate the plan.
- **Fix:** Kept result-code interpretation inside the AndroidX gateway using a bounded class/result-code adapter; unknown or inaccessible codes map to `PLATFORM_ERROR`.
- **Files modified:** `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt`
- **Verification:** Focused repository/readiness suites and the full local Explorer build sample pass.
- **Committed in:** `7d9f01c`

---

**Total deviations:** 1 auto-fixed (1 blocking issue).
**Impact on plan:** The adjustment preserves typed stale-metadata and permission mapping without expanding Explorer's dependency or public platform surface.

## Issues Encountered

The first GREEN compile exposed that AppSearch is not on Explorer's public compile classpath. The bounded adapter above resolved the issue without changing dependencies.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Catalog state and refresh work can consume `CatalogLoadResult` and immutable `CatalogSnapshot` without AndroidX metadata.
- Successful empty and terminal failures are already disjoint, enabling later initial/stale UI states without ambiguity.
- No installed visibility, indexing, permission, or enabled-state claim was made; D-21 device acceptance remains a later explicit checkpoint.

## Known Stubs

None. Test fixture empty lists and nullable injected failures are deliberate inputs; all production discovery paths are wired.

## Self-Check: PASSED

- All five created or modified files exist.
- Task commits `7c42de7` and `7d9f01c` exist.
- Focused `CatalogRepositoryTest` and `ReadinessRepositoryTest` suites pass.
- Full Explorer JVM tests, Android-test compilation, and debug assembly pass.
- Source inspection confirms one unfiltered catalog search, no catalog enabled-state query, no AndroidX type in repository values, no dependency or manifest change, and no `QUERY_ALL_PACKAGES`.
- No ADB, emulator, device, AOSP integration, deployment, or installed verification was performed.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-24*
