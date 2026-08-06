---
phase: 25-public-sdk-explorer-migration
plan: 04
subsystem: Explorer legacy authority retirement
tags: [android, explorer, public-sdk, deletion]
requires: [25-03]
provides: [public-only Explorer source tree, exact legacy deletion manifest]
affects: [25-05, 26]
tech-stack:
  added: []
  patterns: [manifest-governed authority retirement, public-SDK-only presentation]
key-files:
  created: []
  modified:
    - .planning/phases/25-public-sdk-explorer-migration/25-DELETION-MANIFEST.md
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt
  deleted:
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/
    - explorer/src/main/java/io/github/ole/funcexplorer/smoke/
    - legacy Explorer Room, form, invocation, and associated test sources
key-decisions:
  - "MainActivity remains only a public workflow/history navigation root under ExplorerTheme."
  - "Explorer-side catalog, direct transport, Room diagnostics, readiness, and smoke authority are deleted; explorer-smoke-provider remains Phase 26-only."
metrics:
  duration: 10m
  tasks_completed: 2
  files_modified: 72
completed: 2026-08-06
status: complete
---

# Phase 25 Plan 04: Retire Explorer Legacy Authority Summary

**Explorer now has a manifest-governed, public-SDK-only presentation surface with all duplicate transport, persistence, and smoke authority retired.**

## Accomplishments

- Finalized the exact deletion manifest with the retained public-only MainActivity navigation contract and Phase 26 smoke-provider fence.
- Deleted the Explorer catalog, raw form serializer, Room history, invocation state machine, direct platform gateway, readiness UI, and Explorer-owned smoke dispatcher plus their legacy tests.
- Updated the retained independence test to inspect the public workflow/history surface rather than the deleted catalog surface.
- Preserved `explorer-smoke-provider/` unchanged for Phase 26 acceptance.

## Verification

- `test -f .planning/phases/25-public-sdk-explorer-migration/25-DELETION-MANIFEST.md && rg -F 'explorer-smoke-provider' .planning/phases/25-public-sdk-explorer-migration/25-DELETION-MANIFEST.md`
- `./gradlew :explorer:testDebugUnitTest`

Both passed.

## Task Commits

1. **Verify and finalize the exact legacy source/test deletion manifest** — `f344061`
2. **Delete all manifest-owned Explorer authority and legacy tests** — `9a1c0c8`

## Decisions Made

- The activity may navigate only the public workflow and public SDK history presentation under the extracted theme.
- The provider fixture is excluded from this removal and remains Phase 26 infrastructure.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed the manifest and retained public workflow, SDK-history, and theme sources exist.
- Confirmed all manifest-owned legacy sources are absent.
- Confirmed the Phase 26 `explorer-smoke-provider` service source remains.
- Confirmed commits `f344061` and `9a1c0c8` exist.
