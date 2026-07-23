---
phase: 04-discover-and-diagnose
plan: "01"
subsystem: appfunctions-contract
tags: [androidx-appfunctions, ksp, metadata, robolectric, contract-catalog]
requires:
  - phase: 03-find-and-list
    provides: six generated Todo functions and fixed mutation/query transport semantics
provides:
  - One immutable six-function catalog shared by generated metadata and the future Contract UI
  - Exhaustive function, parameter, response, field, rule, and typed-error instructions
  - Exact generated inventory, packaged XML, and manifest-protection parity tests
affects: [04-invocation-audit, 04-diagnostics-ui, 05-installed-agent-verification]
tech-stack:
  added: []
  patterns: [compile-time contract constants, catalog-to-generated-metadata parity]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionContract.kt
    - app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/TodoQueryResult.kt
key-decisions:
  - "Order the authoritative catalog and generated inventory as create, complete, delete, change due date, list before, then search."
  - "Keep all Agent-visible semantics in compile-time constants that also populate immutable UI descriptors."
patterns-established:
  - "Contract parity: annotations and UI descriptors reference the same const semantic strings."
  - "Discovery gate: assert the inventory, packaged XML, DTO components, and protected global service together."
requirements-completed: [DISC-01, DISC-02, DISC-03, DISC-04, DISC-05, DIAG-07]
coverage:
  - id: D1
    description: "The generated inventory contains exactly six globally service-backed Todo functions in the authoritative catalog order."
    requirement: DISC-01
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt#generated inventory exactly matches the six function catalog"
        status: pass
    human_judgment: false
  - id: D2
    description: "Every function explains when to use it, what it returns, and its applicable typed errors."
    requirement: DISC-02
    verification:
      - kind: integration
        ref: "TodoContractMetadataTest generated inventory and typed error tests"
        status: pass
    human_judgment: false
  - id: D3
    description: "Every parameter, response, serializable result type, and result field has nonblank catalog-matched semantics."
    requirement: DISC-03
    verification:
      - kind: integration
        ref: "TodoContractMetadataTest#generated inventory exactly matches the six function catalog"
        status: pass
    human_judgment: false
  - id: D4
    description: "Metadata explicitly documents opaque stable IDs, strict calendar dates, exclusive pending-only deadlines, and completed-inclusive literal search."
    requirement: DISC-04
    verification:
      - kind: integration
        ref: "TodoContractMetadataTest#packaged metadata publishes catalog purpose and exact field semantics"
        status: pass
    human_judgment: false
  - id: D5
    description: "The sole generated service remains exported only behind Android's App Functions binding permission."
    requirement: DISC-05
    verification:
      - kind: integration
        ref: "TodoContractMetadataTest#generated provider is the sole global manifest protected service"
        status: pass
    human_judgment: false
  - id: D6
    description: "One structured catalog supplies six typed signatures, fields, rules, errors, valid inputs, and abbreviated success examples for the Contract UI."
    requirement: DIAG-07
    verification:
      - kind: unit
        ref: "TodoContractMetadataTest catalog completeness assertions"
        status: pass
    human_judgment: false
duration: 7 min
completed: 2026-07-22
status: complete
---

# Phase 4 Plan 1: Exhaustive App Functions Contract Summary

**One immutable six-function catalog now drives exhaustive alpha10 metadata, structured Contract UI descriptors, and an exact generated parity gate.**

## Performance

- **Duration:** 7 min
- **Started:** 2026-07-22T03:44:37Z
- **Completed:** 2026-07-22T03:51:27Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments

- Added a structured catalog for all six functions with typed signatures, ordered parameters, complete result fields, possible typed errors, semantic rules, and valid abbreviated examples.
- Replaced freehand function and DTO instructions with shared compile-time constants while preserving every method body, transport property, and generated service boundary.
- Added an exact Robolectric gate covering inventory order, parameter requiredness, packaged XML prose, DTO component fields, error applicability, and the manifest-protected global provider.

## Task Commits

1. **Task 1: Establish the failing six-function metadata parity gate** - `4af47b5` (test, RED)
2. **Task 2: Publish one exhaustive contract through alpha10 metadata** - `2dd3f84` (feat, GREEN)

## Files Created/Modified

- `TodoFunctionContract.kt` - Compile-time semantic constants and immutable contract descriptor models for six functions.
- `BaseTodoAppFunctionService.kt` - Catalog-driven function, parameter, and response instructions in authoritative order.
- `TodoFunctionResult.kt` and `TodoQueryResult.kt` - Catalog-driven serializable type and field instructions.
- `TodoContractMetadataTest.kt` - Generated inventory/XML/catalog parity and protected-service assertions.

## Decisions Made

- Used the user-facing lifecycle order create, complete, delete, change due date, list before, and search for both the catalog and generated inventory.
- Kept typed-error triggers and special rules inside each function's generated instruction while also exposing them as structured descriptors for the Contract UI.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Regression compatibility] Preserved established query metadata phrases**
- **Found during:** Task 2 focused GREEN verification
- **Issue:** The exhaustive replacement was semantically correct but initially dropped exact phrases asserted by the existing Phase 3 metadata regression test.
- **Fix:** Retained the established deadline/search phrases inside the richer shared instruction constants.
- **Files modified:** `TodoFunctionContract.kt`
- **Verification:** All 19 focused metadata and provider regression tests passed.
- **Committed in:** `2dd3f84`

**2. [Rule 1 - Test harness] Removed an unsupported Robolectric ResolveInfo filter assertion**
- **Found during:** Task 2 focused GREEN verification
- **Issue:** Robolectric resolved the sole manifest service and its permission correctly but did not populate `ResolveInfo.filter`.
- **Fix:** Kept authoritative component, exported, action-resolution, service count, superclass, and binding-permission assertions and removed only the harness-specific nullable field check.
- **Files modified:** `TodoContractMetadataTest.kt`
- **Verification:** The manifest/global-service test and full focused matrix passed.
- **Committed in:** `2dd3f84`

---

**Total deviations:** 2 auto-fixed Rule 1 issues.
**Impact on plan:** Both fixes strengthened compatibility with established metadata and the real Robolectric manifest surface; function behavior and provider security were unchanged.

## Issues Encountered

None beyond the auto-fixed GREEN verification issues documented above.

## TDD Gate Compliance

- RED: `4af47b5` introduced the exhaustive contract specification and failed only because `TodoFunctionContract` and its descriptor types did not yet exist.
- GREEN: `2dd3f84` supplied the catalog and annotation integration; the focused 19-test matrix and debug APK assembly passed.
- REFACTOR: No behavior-neutral follow-up was needed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 04-02 can use the authoritative catalog names and error semantics while adding provider-boundary invocation audit persistence.
- The Contract UI can consume `TodoFunctionContract.functions` without duplicating Agent-visible prose.
- Installed platform inventory and closed-activity execution remain Phase 5 authority; this plan proves generated metadata and service protection locally.

## Self-Check: PASSED

- Both created files and all three modified production files exist.
- Commits `4af47b5` and `2dd3f84` exist with no tracked deletions.
- The focused 19-test metadata/provider matrix, full debug unit suite, Android-test compilation, and debug APK assembly passed.
- Stub and threat-surface scans found no goal-blocking placeholders and no new dependency, provider, exported component, permission, storage, network, auth, or file-access surface.

---
*Phase: 04-discover-and-diagnose*
*Completed: 2026-07-22*
