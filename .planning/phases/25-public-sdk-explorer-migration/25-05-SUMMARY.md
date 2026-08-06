---
phase: 25-public-sdk-explorer-migration
plan: 05
subsystem: Explorer public SDK boundary
tags: [android, explorer, public-sdk, dependency-guard]
requires: [25-04]
provides: [public-SDK-only Explorer dependency graph, exhaustive source/build boundary guard]
affects: [26]
tech-stack:
  added: []
  patterns: [public-facade dependency, mutation-tested source boundary]
key-files:
  created:
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerPublicSdkBoundaryTest.kt
  modified:
    - explorer/build.gradle.kts
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt
key-decisions:
  - "Explorer depends only on the local public agent-sdk-android facade; direct App Functions, Room, KSP, and their test declarations are forbidden."
  - "Boundary enforcement scans every Explorer production Kotlin source and its Gradle script while leaving the Phase 26 smoke provider outside scope."
metrics:
  duration: 12m
  tasks_completed: 2
  files_modified: 3
completed: 2026-08-06
status: complete
---

# Phase 25 Plan 05: Public SDK Boundary Summary

**Explorer is now a public-SDK-only consumer, with regression guards that reject direct platform, persistence, SDK-internal, and retired-authority drift.**

## Accomplishments

- Removed Explorer's direct App Functions, Room runtime/ktx, Room KSP, and App Functions/Room test dependencies, retaining the public `agent-sdk-android` facade and existing UI/test infrastructure.
- Added a final dependency assertion to the retained Explorer independence suite.
- Added an exhaustive boundary test that walks every Explorer production Kotlin source plus `explorer/build.gradle.kts`.
- Proved the guard rejects injected AndroidX App Functions, Room, SDK-internal, raw Android metadata/data/result, and retired catalog/history/invocation/smoke families; documented public SDK imports pass.
- Left `explorer-smoke-provider/` and all Phase 26 AOSP/release acceptance assets unchanged.

## Verification

- `./gradlew :explorer:assembleDebug :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ExplorerIndependenceTest`
- `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ExplorerPublicSdkBoundaryTest --tests io.github.ole.funcexplorer.ExplorerIndependenceTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- `./gradlew :explorer:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`

All passed.

## Task Commits

1. **Remove legacy dependencies after manifest completion** — `d29db58`
2. **Enforce the exhaustive public-SDK source/build boundary** — `03c7d98`

## Decisions Made

- Explorer consumes the supported `agent-sdk-android` public facade rather than owning platform or diagnostics dependencies.
- Boundary checks are exhaustive for the Explorer module but deliberately exclude the Phase 26 smoke-provider acceptance asset.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Used the project's available JUnit assertions**
- **Found during:** Task 2 verification
- **Issue:** `assertDoesNotThrow` is unavailable in the project's JUnit version, preventing test compilation.
- **Fix:** Exercised the permitted fixture directly; any rejection still fails the test.
- **Files modified:** `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerPublicSdkBoundaryTest.kt`
- **Commit:** `03c7d98`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed the public boundary test exists.
- Confirmed task commits `d29db58` and `03c7d98` exist.
- Confirmed the complete Explorer and public SDK verification suite passes.
