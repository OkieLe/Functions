---
phase: 01-create-and-see
plan: "01"
subsystem: infra
tags: [android, gradle, appfunctions, compose, room, ksp]
requires: []
provides:
  - Buildable Android application baseline with final package identity
  - Gradle 9.5 wrapper verified on JDK 17
  - Pinned Compose, Room, and App Functions alpha10 dependency graph
affects: [01-02, 01-03, 01-04, android-build]
tech-stack:
  added: [AGP 9.3.0, Gradle 9.5.0, KSP 2.3.4, App Functions 1.0.0-alpha10, Room 2.8.4, Compose 1.11.4, Material 3 1.4.0]
  patterns: [single Android app module, version catalog ownership, KSP main and test processors]
key-files:
  created: [settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml, gradle.properties, app/build.gradle.kts, app/src/main/AndroidManifest.xml]
  modified: [AGENTS.md, .planning/research/STACK.md, .planning/phases/01-create-and-see/01-RESEARCH.md]
key-decisions:
  - "Compile against SDK 37 while retaining minSdk and targetSdk 36 because App Functions alpha10 and Lifecycle 2.11 require the API 37 compile surface."
  - "Use androidx.appfunctions:appfunctions for alpha10 provider APIs because no separate appfunctions-service alpha10 artifact is published."
  - "Run the build with Homebrew OpenJDK 17.0.19 and a 4 GiB Gradle heap."
patterns-established:
  - "Dependency versions and coordinates are centralized in gradle/libs.versions.toml."
  - "The app module is the single owner of Android, Compose, Room, App Functions, KSP, and test configuration."
requirements-completed: [UI-02]
coverage:
  - id: D1
    description: "A checked-in Gradle 9.5 wrapper runs the Android build under JDK 17."
    requirement: UI-02
    verification:
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew --version"
        status: pass
    human_judgment: false
  - id: D2
    description: "The final-identity Android module resolves its pinned dependency graph and assembles a debug APK."
    requirement: UI-02
    verification:
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:assembleDebug"
        status: pass
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest"
        status: pass
    human_judgment: false
duration: 18 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 1: Android Build Baseline Summary

**Gradle 9.5 and AGP 9.3 now assemble the final-identity Android app with the pinned Compose, Room, and App Functions alpha10 stack under JDK 17.**

## Performance

- **Duration:** 18 min
- **Started:** 2026-07-21T01:39:26Z
- **Completed:** 2026-07-21T01:57:05Z
- **Tasks:** 2
- **Files modified:** 14

## Accomplishments

- Provisioned the complete checked-in Gradle 9.5 wrapper with distribution checksum validation.
- Configured `io.github.ole.todo` / **Todo - AI** as a single Android app module with Compose, Room, App Functions, KSP, and test tooling.
- Produced `app/build/outputs/apk/debug/app-debug.apk` using OpenJDK 17.0.19 and resolved the unit-test configuration successfully.

## Task Commits

Each task was committed atomically:

1. **Task 1: Provision every pinned wrapper artifact** - `4bf5d5e` (chore)
2. **Task 2: Resolve and build the complete Android module configuration** - `356e212` (chore)

## Files Created/Modified

- `gradlew`, `gradlew.bat`, and `gradle/wrapper/*` - Complete Gradle 9.5 wrapper with checksum-pinned binary distribution.
- `settings.gradle.kts` and `build.gradle.kts` - Repository, module, and root plugin configuration.
- `gradle/libs.versions.toml` - Central versions and coordinates for the Android stack.
- `gradle.properties` - AndroidX mode and 4 GiB Gradle heap for reliable D8 execution.
- `app/build.gradle.kts` - API 37 compile surface, Android 16 runtime floor, generation, Compose, Room, App Functions, and tests.
- `app/src/main/AndroidManifest.xml` - Final application identity and launcher declaration without broad permissions.
- `AGENTS.md` and stack research - Approved compile-SDK and App Functions artifact corrections.

## Decisions Made

- Used `compileSdk = 37` with `minSdk = 36` and `targetSdk = 36`. The newer compile surface is required by current alpha10 dependencies and does not change the Android 16+ runtime contract.
- Used only `androidx.appfunctions:appfunctions:1.0.0-alpha10` for provider APIs; the planned `appfunctions-service` coordinate is not published for alpha10.
- Selected Homebrew OpenJDK 17.0.19 at `/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home` for verification.

## Deviations from Plan

### User-Approved Architectural Changes

**1. [Rule 4 - Dependency architecture] Removed the nonexistent App Functions service artifact**
- **Found during:** Task 2
- **Issue:** Google Maven does not publish `androidx.appfunctions:appfunctions-service:1.0.0-alpha10`.
- **Fix:** Kept the official alpha10 main, compiler, and testing artifacts; provider APIs resolve from the main artifact.
- **Files modified:** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `AGENTS.md`, stack research
- **Verification:** `:app:assembleDebug` and `:app:testDebugUnitTest` both resolved successfully.
- **Committed in:** `356e212`

**2. [Rule 4 - SDK architecture] Raised only the compile SDK and increased Gradle heap**
- **Found during:** Task 2
- **Issue:** App Functions alpha10 and Lifecycle 2.11 declare `minCompileSdk=37`; the initial build also exhausted D8 memory.
- **Fix:** Set `compileSdk = 37`, retained `minSdk`/`targetSdk = 36`, and configured a 4 GiB Gradle heap.
- **Files modified:** `app/build.gradle.kts`, `gradle.properties`, `AGENTS.md`, stack research
- **Verification:** A clean dependency resolution reached `BUILD SUCCESSFUL`, created a nonempty APK, and the test configuration also resolved.
- **Committed in:** `356e212`

**Total deviations:** 2 user-approved architectural corrections.
**Impact on plan:** The Android 16+ product boundary is unchanged; the build now matches the metadata requirements of the selected current dependencies.

## Issues Encountered

- The default shell JDK is 21. Verification explicitly selected the installed Homebrew OpenJDK 17.0.19 runtime required by the plan.
- Gradle cache access required execution outside the workspace sandbox; after approval, dependency resolution and both Gradle gates completed successfully.

## Known Stubs

- `app/src/main/AndroidManifest.xml:8` declares `.ui.MainActivity`, which Plan 01-03 creates as the functional Compose shell. This is intentional in the build-only baseline and does not prevent APK assembly.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

The Android toolchain, dependency graph, package identity, generation paths, and test configurations are ready for Plan 01-02 to add the Room-backed Todo core. The launcher activity remains intentionally scheduled for Plan 01-03.

## Self-Check: PASSED

- All declared wrapper, module, manifest, and summary files exist.
- Task commits `4bf5d5e` and `356e212` are present in git history.
- The final package identity, SDK levels, APK output, and clean diff checks passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
