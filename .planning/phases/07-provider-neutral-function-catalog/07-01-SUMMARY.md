---
phase: 07-provider-neutral-function-catalog
plan: "01"
subsystem: catalog
tags: [androidx-appfunctions, metadata, schema, kotlin]

requires:
  - phase: 06-authorized-explorer-foundation
    provides: Preview API isolation and provider-independent Explorer module
provides:
  - Provider-neutral immutable catalog, function, failure, and diff contracts
  - Deterministic alpha10 metadata normalization with bounded reference traversal
  - Exhaustive local metadata fixture matrix for every alpha10 schema type
affects: [07-02-discovery-repository, 07-catalog-state, 08-metadata-driven-forms]

tech-stack:
  added: []
  patterns:
    - AndroidX preview metadata terminates at one normalizer boundary
    - Recursive schemas flatten to stable paths with explicit cycle and unknown rows

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt
  modified: []

key-decisions:
  - "Treat alpha10 empty description defaults as absent metadata and normalize them to Not advertised."
  - "Represent references and compositions as explicit flattened rows instead of erasing their identity."

patterns-established:
  - "Provider-neutral boundary: only MetadataNormalizer consumes AndroidX metadata types."
  - "Bounded schema traversal: stable paths, sorted object properties, declared parameter order, and visited-reference cycle markers."

requirements-completed: [DISC-04, DISC-05]

coverage:
  - id: D1
    description: "Explorer-owned immutable catalog values represent identity, advertised metadata, schema rows, failures, and diffs without AndroidX leakage."
    requirement: DISC-04
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*MetadataNormalizerTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Alpha10 metadata normalizes deterministically across every concrete type, absence case, composition, reference, unknown, and cycle."
    requirement: DISC-04
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt"
        status: pass
      - kind: integration
        ref: "./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug"
        status: pass
    human_judgment: false

duration: 9 min
completed: 2026-07-24
status: complete
---

# Phase 07 Plan 01: Provider-Neutral Metadata Contract Summary

**Immutable Explorer catalog contracts and a deterministic alpha10 normalizer now preserve every advertised detail while bounding untrusted recursive schema graphs.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-24T08:12:22Z
- **Completed:** 2026-07-24T08:20:57Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments

- Added provider-neutral stable identity, metadata, schema-row, application, snapshot, failure, and diff values.
- Normalized every alpha10 schema subtype into deterministic paths with sorted object fields, declared parameter order, explicit references/compositions, and bounded cycle/unknown markers.
- Added eight focused tests covering all concrete metadata types, nullable/required semantics, advertised absence and deprecation, equality, nested paths, and adversarial component graphs.

## Task Commits

Each task was committed atomically:

1. **Task 1: Create the Wave 0 alpha10 metadata contract** - `39ee7de` (test)
2. **Task 2: Implement immutable catalog models and metadata normalization** - `8a15df4` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt` - Explorer-owned immutable catalog contracts.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt` - Alpha10-to-domain normalization and bounded traversal.
- `explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt` - Exact metadata fixture and equality matrix.

## Decisions Made

- Alpha10 uses empty strings for omitted descriptions, so empty defaults normalize to `Not advertised` along with null values.
- Reference and composition rows retain their own identity and emit resolved children below stable `$ref`, `allOf`, and `oneOf` paths.
- Scope remains `Not advertised`; no provider scope is inferred from identifiers or implementation shape.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Aligned test fixtures with alpha10 non-null constructors**
- **Found during:** Task 2 (first executable GREEN run)
- **Issue:** Alpha10 requires non-null response and description constructor arguments while using overloads and empty strings to represent omission.
- **Fix:** Used the actual overloads for absent descriptions, retained the required Unit response section, and normalized empty description defaults as absent.
- **Files modified:** `MetadataNormalizerTest.kt`, `MetadataNormalizer.kt`
- **Verification:** Focused eight-test matrix and the full local Explorer build sample pass.
- **Committed in:** `8a15df4`

---

**Total deviations:** 1 auto-fixed (1 blocking issue).
**Impact on plan:** The adjustment preserves the intended absence semantics against the pinned alpha10 API without expanding scope.

## Issues Encountered

The initial GREEN run exposed alpha10 nullable/default constructor details; the fixtures and normalizer were corrected against the pinned local AAR.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Catalog repository work can consume only `CatalogFunction` and `CatalogSnapshot`, with AndroidX metadata isolated behind the normalizer.
- No device or installed behavior was exercised; D-21 remains intact for later explicit acceptance steps.

## Self-Check: PASSED

- All three created files exist.
- Task commits `39ee7de` and `8a15df4` exist.
- Focused metadata tests, full Explorer JVM tests, Android-test compilation, and debug assembly pass.
- No provider-specific identifiers, broad visibility, execution path, or new trust-boundary surface was introduced.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-24*
