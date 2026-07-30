---
phase: 12-sdk-contract-scoped-discovery
plan: "02"
subsystem: android-sdk
tags: [android, appfunctions, discovery, robolectric, metadata]
requires:
  - phase: 12-01
    provides: portable serializable discovery and selection API
provides:
  - Android factory returning the portable AppFunctionClient
  - Package-scoped discovery with conservative availability outcomes
  - API-37 scope reconciliation and bounded alpha10 metadata normalization
affects: [phase-13, phase-14, agent-sdk-android]
tech-stack:
  added: [AndroidX App Functions alpha10, Robolectric]
  patterns: [platform quarantine, evidence-based availability, guarded API-level authority]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidDiscoveryClient.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt
  modified:
    - agent-sdk-android/build.gradle.kts
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/PlatformGateway.kt
key-decisions:
  - "API 36 service-declared functions are Global; API 37 platform metadata is the scope authority."
  - "Only confirmed package presence allows an authoritative empty search to succeed."
requirements-completed: [SDKD-01, SDKD-02, SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: Portable factory and one-shot package-scoped discovery outcomes.
    requirement: SDKD-02
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt
        status: pass
    human_judgment: false
  - id: D2
    description: API 37 scope authority and API 36 Global service treatment.
    requirement: SDKD-01
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
        status: pass
    human_judgment: false
  - id: D3
    description: Bounded portable metadata normalization with deterministic fingerprints.
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt
        status: pass
    human_judgment: false
duration: 14min
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 02: Android Scoped Discovery Summary

**Android App Functions adapter with package-scoped discovery, conservative availability evidence, guarded platform scope authority, and bounded portable metadata snapshots.**

## Performance

- **Duration:** 14 min
- **Started:** 2026-07-29T05:36:22Z
- **Completed:** 2026-07-29T05:49:35Z
- **Tasks:** 3/3
- **Files modified:** 10

## Accomplishments

- Added `AppFunctionSdk.create(context)` as the Android-only construction entry that returns the API module client.
- Contained AndroidX/framework calls in an internal gateway with validated one-package searches and closed, non-sensitive outcomes.
- Normalized alpha10 metadata to the portable node algebra with text/depth/node loss markers and contract fingerprints.

## Task Commits

1. **Task 1: Android factory and scoped gateway** — `04c9f6f` (RED), `381e9d1` (GREEN)
2. **Task 2: API 37 scope authority / API 36 Global service treatment** — `a17ff40` (RED), `131041f` (GREEN), `8d517fe` (guarded reader completion)
3. **Task 3: Bounded Android metadata normalization** — `ea1551a` (RED), `6fe6175` (GREEN)

## Files Created/Modified

- `agent-sdk-android/build.gradle.kts` — Android library test and App Functions dependencies.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — portable-client factory.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/PlatformGateway.kt` — quarantined package evidence, scoped search, and API-37 scope read.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt` — bounded metadata conversion boundary.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/` — discovery, scope, and normalization coverage.

## Decisions Made

- API 36 standard service declarations are Global and selectable only when enabled; API 37 platform scope remains authoritative.
- Empty discovery is successful only after confirmed package presence; absent, visibility-restricted, and ambiguous packages stay distinct.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected Android library package-query API usage**
- **Found during:** Task 1
- **Issue:** The platform API requires caller and target package names.
- **Fix:** Used `canPackageQuery(context.packageName, packageName)` and removed unsupported library `targetSdk` configuration.
- **Files modified:** `agent-sdk-android/build.gradle.kts`, `PlatformGateway.kt`
- **Verification:** Android SDK unit tests pass.

**2. [Rule 2 - Missing Critical] Added guarded API-37 platform scope reader**
- **Found during:** Final task validation
- **Issue:** A no-op API-37 scope source would classify all API-37 functions as Unknown.
- **Fix:** Read platform metadata under an API-37 guard and reconcile by canonical identity.
- **Files modified:** `PlatformGateway.kt`
- **Committed in:** `8d517fe`

## Known Stubs

None - all exposed discovery data is derived from the platform gateway or explicit portable loss markers.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

The Android adapter is ready for later host integration and invocation work. The successful Robolectric/unit suite is not a privileged installed-host proof; that remains deferred by the phase scope.

## Self-Check: PASSED

- Required factory, gateway, normalizer, and test files exist.
- Task commits `04c9f6f`, `381e9d1`, `a17ff40`, `131041f`, `ea1551a`, `6fe6175`, and `8d517fe` exist.
