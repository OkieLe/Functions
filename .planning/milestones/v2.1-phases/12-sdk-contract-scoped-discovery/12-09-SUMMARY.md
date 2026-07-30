---
phase: 12-sdk-contract-scoped-discovery
plan: "09"
subsystem: android-sdk
tags: [java, kotlin, jvm-abi, aar, security]
requires:
  - phase: 12-08
    provides: Release-AAR ABI guard and package-spoof regression baseline
provides:
  - Java-private factory nestmates for production Android client construction
  - Read-only release-AAR ABI and same-package compiler regression coverage
affects: [agent-sdk-android, SDKD-03, SDKI-05]
tech-stack:
  added: []
  patterns: [Java-owned private nestmates for JVM-enforced Android construction boundaries]
key-files:
  created:
    - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/PackageSpoofAdversaryTest.kt
key-decisions:
  - "Use Java private nested classes for the production client and capability because Kotlin cannot source-call nested private constructors from its enclosing object."
  - "Keep release AARs immutable verification inputs; normal Kotlin/Java compilation is the only production mechanism."
patterns-established:
  - "Factory-only Android authority: Java private nestmates own production client construction while Kotlin support performs discovery without selection authority."
requirements-completed: [SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: Release AAR accepts only AppFunctionSdk.create(Context) as a normal JVM production-client construction route.
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt#releaseAarMakesFactoryTheOnlyProductionConstructionRoute
        status: pass
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/PackageSpoofAdversaryTest.kt#exactPackageAdversariesCannotConstructOrInjectProductionAuthority
        status: pass
    human_judgment: false
  - id: D2
    description: Portable AppFunctionClient remains the supported host-facing seam without exposing Android production construction.
    requirement: SDKI-05
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/PackageSpoofAdversaryTest.kt#documentedFactoryControlStillCompilesAgainstReleaseAar
        status: pass
    human_judgment: false
duration: 47min
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 09: Artifact-enforced factory-only production authority Summary

**Java-private factory nestmates make `AppFunctionSdk.create(Context)` the only normal JVM route to the Android discovery client, with release-AAR access checks and exact-package adversary coverage.**

## Performance

- **Duration:** 47 min
- **Started:** 2026-07-29T09:18:30Z
- **Completed:** 2026-07-29T10:05:45Z
- **Tasks:** 2/2
- **Files modified:** 4

## Accomplishments

- Preserved the RED package-spoof regression that identifies the previous public-constructor bypass.
- Moved production client and opaque capability construction into private Java nestmates owned by the public factory.
- Kept Kotlin discovery implementation unable to mint a selected authority, and verified the release AAR read-only with javap and JavaCompiler fixtures.

## Task Commits

1. **Task 12-09-01: Expose the package-spoof bypass with artifact-level adversary tests** - `938df59` (test)
2. **Task 12-09-02: Replace package-spoofable wiring with a factory-owned opaque capability** - `eb8d976` (feat)

## Files Created/Modified

- `agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java` - Factory plus Java-private production client and capability nestmates.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` - Kotlin-only discovery support with no selection authority.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` - Verifies release class and constructor access flags.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/PackageSpoofAdversaryTest.kt` - Compiles same-package construction attempts against extracted release classes.jar.

## Decisions Made

- Java private nested constructors provide the required source-level JVM enforcement; Kotlin nested private constructors cannot be called by their enclosing Kotlin object.
- No Gradle artifact rewrite or post-processing task is used. The assembled AAR is read only verification evidence.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Replaced an attempted artifact-rewrite task with source-level Java nestmates**
- **Found during:** Task 12-09-02
- **Issue:** Kotlin cannot source-call the nested private constructors needed for real JVM-private construction; the preserved attempt worked around this by mutating compiled classes.jar, which the plan forbids.
- **Fix:** Added a Java factory owning private nested capability/client classes and retained Kotlin only as discovery support.
- **Files modified:** `AppFunctionSdk.java`, `AppFunctionSdk.kt`, `build.gradle.kts` (the forbidden uncommitted rewrite was removed and was not committed).
- **Verification:** Full API, release-AAR, ABI/adversary, Android discovery, compatibility, and Explorer test command passed.
- **Committed in:** `eb8d976`

**Total deviations:** 1 auto-fixed (Rule 3)
**Impact on plan:** Required source-level enforcement was achieved without artifact mutation or public Android construction seams.

## Issues Encountered

- Initial Kotlin-private constructor attempts failed compilation because an enclosing Kotlin object cannot invoke a nested class's private constructor. The Java nestmate design resolves this at source level.

## Known Stubs

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- The Android SDK release artifact now has a source-produced JVM access boundary and an adversary regression against same-package Java callers.

## Verification

`./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest' --tests '*AndroidDiscoveryClientTest' --tests '*ApiCompatibilityTest' :explorer:testDebugUnitTest` — passed.

## Self-Check: PASSED

- Confirmed source and test files exist.
- Confirmed commits `938df59` and `eb8d976` exist in git history.
