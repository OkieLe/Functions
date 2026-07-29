---
phase: 06-authorized-explorer-foundation
plan: "01"
subsystem: android-foundation
tags: [android, compose, appfunctions, robolectric, gradle]

requires: []
provides:
  - Independent :explorer Android application with the locked io.github.ole.funcexplorer identity
  - Independent :explorer-smoke-provider verification application boundary
  - Exported App Functions Explorer launcher shell
  - Executable dependency, package, and source coupling guard
affects: [06-02-readiness, 06-03-dashboard, 06-04-smoke-provider, 06-09-aosp-bundle]

tech-stack:
  added: []
  patterns:
    - Independent Android application modules share only version-catalog dependencies
    - API 36 Robolectric workers use JDK 21 while application bytecode remains Java 17

key-files:
  created:
    - explorer/build.gradle.kts
    - explorer/src/main/AndroidManifest.xml
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/src/main/res/values/strings.xml
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt
    - explorer-smoke-provider/build.gradle.kts
    - explorer-smoke-provider/src/main/AndroidManifest.xml
  modified:
    - settings.gradle.kts

key-decisions:
  - "Keep Explorer and its smoke provider as separate Android applications with no Gradle project dependencies."
  - "Run API 36 Robolectric tests with a Java 21 test launcher while preserving Java 17 production bytecode."
  - "Treat host builds as module-boundary evidence only; product placement, grants, indexing, visibility, and Binder execution remain unproven."

patterns-established:
  - "Explorer independence guard: inspect declared dependencies and production Kotlin roots while excluding generated build output."
  - "Scoped visibility: request EXECUTE_APP_FUNCTIONS and query only the AppFunctionService action."

requirements-completed: [AOSP-01]

coverage:
  - id: D1
    description: "Explorer and smoke-provider modules build independently with distinct locked application identities."
    requirement: AOSP-01
    verification:
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew projects :explorer:assembleDebug :explorer-smoke-provider:assembleDebug"
        status: pass
      - kind: other
        ref: "./gradlew :explorer:dependencies --configuration debugRuntimeClasspath (no project dependency)"
        status: pass
    human_judgment: false
  - id: D2
    description: "The exported Compose launcher resolves as io.github.ole.funcexplorer.MainActivity with the App Functions Explorer label."
    requirement: AOSP-01
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt#explorerIdentityAndLauncherMatchLockedContract"
        status: pass
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:assembleDebug"
        status: pass
    human_judgment: false
  - id: D3
    description: "Executable guards reject Gradle project coupling, Functions Todo imports, and Todo-specific production identifiers."
    requirement: AOSP-01
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt#repositoryModulesHaveNoTodoOrProjectCoupling"
        status: pass
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt#boundaryGuardRejectsInjectedAppDependencyAndTodoImport"
        status: pass
    human_judgment: false
  - id: D4
    description: "Explorer declares the privileged execution permission and one scoped App Function service query without broad package enumeration."
    requirement: AOSP-01
    verification:
      - kind: other
        ref: "explorer/src/main/AndroidManifest.xml contract scan"
        status: pass
    human_judgment: false

duration: 10 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 1: Authorized Explorer Foundation Summary

**Independent Android Explorer and smoke-provider applications with a Compose launcher and executable anti-coupling contract**

## Performance

- **Duration:** 10 min
- **Started:** 2026-07-24T01:39:19Z
- **Completed:** 2026-07-24T01:48:36Z
- **Tasks:** 2
- **Files modified:** 8

## Accomplishments

- Registered independently buildable `:explorer` and `:explorer-smoke-provider` Android applications with distinct package identities and no project dependencies.
- Added the exported `App Functions Explorer` Compose launcher while retaining the scoped `EXECUTE_APP_FUNCTIONS` and service-query manifest contract.
- Added a Robolectric boundary suite that validates the launcher and rejects injected `:app` dependencies, Functions Todo imports, and Todo-specific production identifiers.

## Task Commits

Each task was committed atomically:

1. **Task 1: Register independent Android application modules** - `7e24aea` (chore)
2. **Task 2 RED: Add failing Explorer independence contract** - `64bdfc1` (test)
3. **Task 2 GREEN: Add independent Explorer launcher shell** - `fa637f2` (feat)

## Files Created/Modified

- `settings.gradle.kts` - Registers both independent application modules.
- `explorer/build.gradle.kts` - Configures the Explorer application, Compose, tests, App Functions, and the Java 21 Robolectric worker.
- `explorer/src/main/AndroidManifest.xml` - Declares the launcher, privileged permission request, and scoped service visibility.
- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` - Hosts the minimal Compose entry shell.
- `explorer/src/main/res/values/strings.xml` - Defines the locked application name.
- `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt` - Enforces identity and source/dependency boundaries.
- `explorer-smoke-provider/build.gradle.kts` - Configures the independent KSP-enabled verification provider.
- `explorer-smoke-provider/src/main/AndroidManifest.xml` - Reserves the protected generated service declaration for Plan 06-04.

## Decisions Made

- Both new applications consume shared version-catalog artifacts but declare no Gradle project dependency, preserving D-03.
- The API 36 Robolectric test process uses JDK 21 because Robolectric 4.16 requires it; compile options remain Java 17 as required by the application baseline.
- D-17 remains explicit: these host-side builds prove source/module independence only. No AOSP product, `/product` placement, privileged grant, scoped installed visibility, metadata indexing, or Binder execution claim was made, and no `06-ACCEPTANCE-AUTHORITY.md` was created.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Configured the Robolectric worker for Java 21**
- **Found during:** Task 2 RED
- **Issue:** The plan's Java 17 Gradle invocation reached Robolectric, but its Android SDK 36 sandbox refused to start because Robolectric 4.16 requires a Java 21 test runtime.
- **Fix:** Configured Explorer `Test` tasks with a Java 21 Gradle launcher while retaining Java 17 source/target compatibility for production code.
- **Files modified:** `explorer/build.gradle.kts`
- **Verification:** The rerun reached the intended missing-launcher RED assertion, and the final focused suite passed under the original Java 17 Gradle command.
- **Committed in:** `64bdfc1`

---

**Total deviations:** 1 auto-fixed (1 blocking issue).
**Impact on plan:** The fix changes only the host test worker runtime and preserves the locked Android/JDK bytecode contract.

## Issues Encountered

- The managed sandbox could not access the shared Gradle wrapper cache; approved Gradle execution outside the sandbox completed all builds and tests.

## Known Stubs

None. The minimal launcher shell is the intentional Phase 6 entry point described by the plan and is replaced by the readiness dashboard in Plan 06-03.

## TDD Gate Compliance

- RED commit `64bdfc1` failed at `ExplorerIndependenceTest.kt:46` because no launcher activity was declared.
- GREEN commit `fa637f2` made all three focused tests and `:explorer:assembleDebug` pass.
- No refactor commit was necessary.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- The independent package/module identities are locked for readiness, fixture-provider, and AOSP bundle work.
- Ready for Plans 06-02 and 06-04.
- Product-specific acceptance remains deferred to the approved D-17 sequence and is not implied by this plan.

## Self-Check: PASSED

- All eight created/modified implementation files exist.
- Commits `7e24aea`, `64bdfc1`, and `fa637f2` exist in repository history.
- Both applications assemble; the focused independence suite passes; the Explorer runtime dependency report contains no Gradle project dependency.
- No unplanned acceptance-authority record exists.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
