---
phase: quick
plan: 260807-iqb
subsystem: agent-sdk-api
tags: [android, kotlin, sdk, test-fixture, reflection]
requires:
  - phase: v2.4
    provides: "Private Android staged-client composition with a narrow public SDK facade"
provides:
  - "Removal of two obsolete private Android SDK factories"
  - "Test-only reflective construction of the unchanged private staged-client route"
affects: [agent-sdk-api, android-sdk-tests]
tech-stack:
  added: []
  patterns: ["Keep test seams private by reflecting implementation construction in test source"]
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
key-decisions:
  - "Retain only the two supported public AndroidSdkClientComposition.create overloads."
  - "Preserve scripted coverage by reflecting the private AndroidDiscoveryClient and StagedAndroidClient constructors rather than adding a production test seam."
duration: 12min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-iqb: Remove Unused Android SDK Factories Summary

**The Android SDK composition now retains only its two supported public creation overloads while scripted tests construct the same private staged route reflectively.**

## Performance

- **Tasks:** 1/1
- **Files modified:** 2
- **Completed:** 2026-08-07

## Accomplishments

- Removed the unused private legacy `create` overload and `createStaged` factory without changing production Android client wiring.
- Migrated `TestInvocationPlatform` to reflectively instantiate `AndroidDiscoveryClient` and its `StagedAndroidClient` adapter using the existing scripted dependencies and diagnostics hooks.
- Confirmed no source reference to either retired factory remains, while both supported `AppFunctionSdk` calls remain present.

## Task Commits

1. **Retire private factories and preserve scripted staged-client tests** — `b7fab71` (`refactor`)

## Verification

- Passed: `rg -n -g '*.kt' -g '*.java' 'createStaged|create\\(context: Context, dependencies: AndroidInvocationDependencies' agent-sdk-api/src/main agent-sdk-api/src/test agent-sdk-api/src/androidTest` returned no matches.
- Passed: `AppFunctionSdk` retains `AndroidSdkClientComposition.create(context)` and `AndroidSdkClientComposition.create(context, configuration)`.
- Passed: `./gradlew :agent-sdk-api:testDebugUnitTest`.

## Decisions Made

- Kept the private implementation types private; test-only reflection preserves the existing scripted invocation coverage without widening the Android SDK surface.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Restored imports required by retained private constructor defaults**
- **Found during:** Task 1
- **Issue:** Removing the retired factories initially removed imports still used by `AndroidDiscoveryClient` default parameters.
- **Fix:** Restored the `AndroidTestDiscovery` and `DiagnosticStore` imports only.
- **Files modified:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt`
- **Verification:** `./gradlew :agent-sdk-api:testDebugUnitTest` passed.
- **Committed in:** `b7fab71`

**Total deviations:** 1 auto-fixed (Rule 1)

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed commit `b7fab71` exists.
- Confirmed both modified Kotlin files exist and the focused retired-factory scan is clean.
