---
phase: 18-public-contract-reset
plan: "04"
subsystem: host-test-support
tags: [kotlin, staged-workflow, host-fixture, isolation]
requires:
  - phase: 18-02
    provides: staged public SDK facade
provides:
  - pure Kotlin scripted staged-workflow client
  - public-only host confirmation migration proof
affects: [host-fixture, api-boundary, future-sdk-consumers]
tech-stack:
  added: [agent-sdk-test-support]
  patterns: [opaque staged authorities, observable test calls, public-only build guards]
key-files:
  created:
    - agent-sdk-test-support/build.gradle.kts
    - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
  modified:
    - settings.gradle.kts
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
decisions:
  - "Future host tests script only public staged values and observe calls rather than receiving Android transport authority."
  - "The host fixture renders immutable confirmation before its explicit approval invokes a one-shot prepared call."
metrics:
  tasks_completed: 2
  duration: 5m
  completed: 2026-08-03
status: complete
---

# Phase 18 Plan 04: Public Host Test Support Summary

Pure-Kotlin scripted support now proves a host can exercise and observe the staged SDK flow without Android, Explorer, Room, or provider transport coupling.

## Accomplishments

- Added `:agent-sdk-test-support`, a Kotlin/JVM-only scripted `AppFunctionSdkClient` that issues private opaque staged authority, scripts every public outcome seam, records host-visible calls, and exposes diagnostics/history on the same client.
- Migrated the public fixture to discover → choose → prepare → render confirmation → explicit approve → invoke, including consumed-call, independent-preparation, and replacement-client proofs.
- Added API boundary guards that reject Android/product dependencies and imports from the new support module and host fixture.

## Task Commits

1. **Add pure-Kotlin scripted staged-workflow support** — `e81da53` (RED), `50686f3` (GREEN)
2. **Migrate the public host fixture and isolation checks** — `4dc7a41` (RED), `e272067` (GREEN)

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 1 - Bug] Supplied an explicit `ResultEnvelope` for the scripted success default.**
- **Found during:** Task 1
- **Issue:** `InvocationOutcome.Success` requires its Android-free result envelope.
- **Fix:** Initialized the deterministic success script with `ResultEnvelope()`.
- **Files modified:** `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt`
- **Commit:** `50686f3`

2. **[Rule 3 - Blocking issue] Removed the Android/Robolectric legacy construction fixture.**
- **Found during:** Task 2
- **Issue:** The existing test depended on the retired client and Android implementation, preventing the fixture from becoming public-only after its Android dependency was removed.
- **Fix:** Removed the directly coupled legacy test and enforced the new public-only source/build boundary.
- **Files modified:** `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/SupportedFactoryConstructionTest.kt`, `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt`
- **Commit:** `e272067`

3. **[Rule 3 - Blocking issue] Ignored the local Kotlin compiler state directory.**
- **Found during:** Task 2
- **Issue:** Gradle created `.kotlin/` as generated local state.
- **Fix:** Added it to `.gitignore`.
- **Files modified:** `.gitignore`
- **Commit:** `4dc7a41`

## Verification

- `./gradlew :agent-sdk-test-support:test` — passed.
- `./gradlew :agent-sdk-test-support:test :agent-sdk-host-fixture:test :agent-sdk-api:test` — passed.
- `git diff --check` — passed.

## Self-Check: PASSED

Verified the scripted-support artifact, migrated fixture, summary, and all four task commits exist. No stubs or unplanned public trust surfaces were introduced.
