---
phase: 06-authorized-explorer-foundation
plan: "04"
subsystem: app-functions-provider
tags: [android, appfunctions, ksp, robolectric, tdd]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "01"
    provides: Independent smoke-provider Android application scaffold
provides:
  - One verification-only global alpha10 App Function in a distinct package
  - Protected generated service and packaged v2 metadata assets
  - Host contract proof for deterministic behavior and module independence
affects: [06-05, 06-06, 06-07, AOSP-04]

tech-stack:
  added: []
  patterns:
    - Generated AppFunctionServiceEntryPoint with one constant-returning function
    - API 36 Robolectric provider-contract testing on a Java 21 test launcher

key-files:
  created:
    - explorer-smoke-provider/src/main/java/io/github/ole/funcexplorer/smokeprovider/SmokeContract.kt
    - explorer-smoke-provider/src/main/java/io/github/ole/funcexplorer/smokeprovider/SmokeAppFunctionService.kt
    - explorer-smoke-provider/src/test/java/io/github/ole/funcexplorer/smokeprovider/SmokeProviderContractTest.kt
  modified:
    - explorer-smoke-provider/build.gradle.kts

key-decisions:
  - "Freeze the verification fixture as one global zero-argument function returning a bounded immutable marker."
  - "Treat host tests and APK assembly as provider-contract evidence only; installed cross-package discovery and Binder execution remain unproven under D-17."

patterns-established:
  - "Verification fixture boundary: distinct package, no project dependencies, one protected generated App Function service."
  - "Harmless smoke behavior: constant return only, with source scans excluding I/O, persistence, logging, permissions, and Todo coupling."

requirements-completed: []

coverage:
  - id: D1
    description: "Generated inventory contains exactly one enabled-by-default global function with zero parameters and a non-null String result."
    requirement: AOSP-04
    verification:
      - kind: unit
        ref: "explorer-smoke-provider/src/test/java/io/github/ole/funcexplorer/smokeprovider/SmokeProviderContractTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Generated service is exported only through the protected App Function service contract and release metadata assets are packaged."
    requirement: AOSP-04
    verification:
      - kind: unit
        ref: "SmokeProviderContractTest#generated service is exported only through the protected app function contract"
        status: pass
      - kind: build
        ref: ":explorer-smoke-provider:assembleRelease"
        status: pass
    human_judgment: false
  - id: D3
    description: "Repeated direct calls return the exact bounded marker and the provider has no app, Explorer, Todo, state, network, logging, or permission coupling."
    requirement: AOSP-04
    verification:
      - kind: unit
        ref: "SmokeProviderContractTest#function always returns the immutable bounded marker"
        status: pass
    human_judgment: false

duration: 11 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 4: Authorized Explorer Foundation Summary

**Independent protected alpha10 smoke provider with one zero-argument function returning an immutable bounded marker**

## Performance

- **Duration:** 11 min
- **Started:** 2026-07-24T02:10:54Z
- **Completed:** 2026-07-24T02:21:25Z
- **Tasks:** 1
- **Files modified:** 4

## Accomplishments

- Generated exactly one globally available App Function in the distinct `io.github.ole.funcexplorer.smokeprovider` package.
- Protected the exported generated service with `android.permission.BIND_APP_FUNCTION_SERVICE` and packaged the schema plus v2 metadata assets in debug and release APKs.
- Proved deterministic repeated results, zero parameters, bounded output, and independence from both `:app` and `:explorer`.

## Task Commits

The TDD task was committed atomically:

1. **Task 1 RED: Add failing smoke-provider contract** - `8a722ca` (test)
2. **Task 1 GREEN: Implement deterministic smoke provider** - `da7b613` (feat)

## Files Created/Modified

- `explorer-smoke-provider/src/main/java/io/github/ole/funcexplorer/smokeprovider/SmokeContract.kt` - Freezes package, generated identifier, descriptions, marker, and output bound.
- `explorer-smoke-provider/src/main/java/io/github/ole/funcexplorer/smokeprovider/SmokeAppFunctionService.kt` - Declares the alpha10 entry point and sole harmless function.
- `explorer-smoke-provider/src/test/java/io/github/ole/funcexplorer/smokeprovider/SmokeProviderContractTest.kt` - Proves inventory, metadata, manifest protection, deterministic behavior, and independence.
- `explorer-smoke-provider/build.gradle.kts` - Adds Java 21 test execution and the coroutine runtime required by the generated service.

## Decisions Made

- The fixture exposes only `BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution`; any additional generated function fails the inventory contract.
- A null built-in schema plus a generated service-backed entry point is treated as the global fixture contract.
- AOSP-04 remains incomplete: host tests establish the fixture prerequisite, while clean-image package placement, indexing, discovery, enablement, and Binder execution remain subject to the D-17 installed gate.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Added generated-service coroutine runtime**
- **Found during:** Task 1 GREEN
- **Issue:** Alpha10 generated `ExplorerSmokeAppFunctionService` imports `CoroutineScope`, `SupervisorJob`, and cancellation APIs, but the scaffolded fixture module lacked the already-pinned coroutine runtime.
- **Fix:** Added `implementation(libs.coroutines.android)` without introducing a new package or project dependency.
- **Files modified:** `explorer-smoke-provider/build.gradle.kts`
- **Verification:** Focused provider tests and both debug/release assemblies pass.
- **Commit:** `da7b613`

**Total deviations:** 1 auto-fixed (1 blocking issue).
**Impact:** Required runtime support for generated alpha10 code only; the provider contract and independence boundary are unchanged.

## Issues Encountered

- The managed sandbox could not write the shared Gradle wrapper cache; approved Gradle execution outside the sandbox completed the RED and GREEN cycles.
- Alpha10's compile-time inventory leaves the function-level description empty even though the packaged v2 XML contains it. The contract therefore checks inventory structure and response typing directly, and checks the function description in the packaged metadata asset.

## Known Stubs

None.

## TDD Gate Compliance

- RED commit `8a722ca` failed at test compilation because `SmokeContract`, the generated inventory, and the generated service did not exist.
- GREEN commit `da7b613` made all five focused provider contract tests and both debug/release assembly tasks pass.
- No refactor commit was necessary.

## User Setup Required

None for host build verification. Installed-image integration and acceptance remain later Phase 6 work under D-17.

## Next Phase Readiness

- Plan 06-05 can consume the frozen package, function identifier, and marker through Explorer-owned smoke models.
- Plans 06-06 and 06-07 can stage and verify the release APK on a selected clean Android 16 product.
- This plan makes no claim that the fixture is installed, indexed, discoverable, enabled, or executable over Binder.

## Self-Check: PASSED

- All three created source/test files exist.
- Commits `8a722ca` and `da7b613` exist in repository history.
- The complete smoke-provider unit suite and both debug/release assemblies pass.
- The release APK contains `assets/app_functions_schema.xsd` and `assets/explorer_smoke_app_functions.xml`.
- Source and dependency scans confirm one `@AppFunction`, no project dependencies, and no Todo coupling.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
