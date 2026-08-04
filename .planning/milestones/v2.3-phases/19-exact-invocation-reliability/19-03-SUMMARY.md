---
phase: 19-exact-invocation-reliability
plan: "03"
subsystem: testing
tags: [android, app-functions, abi, reliability, api-boundary]
requires:
  - phase: 19-exact-invocation-reliability
    provides: cancellation terminal outcomes and exact freshness recheck implementation
provides:
  - portable API regression assertions excluding Android-private invocation controls
  - release-AAR inspection of supported portable static factory signatures
  - evidence matrix separating local, artifact, and live-runtime proof
affects: [release-verification, sdk-consumers, api-36-runtime-uat]
tech-stack:
  added: []
  patterns:
    - source-boundary assertions plus read-only release-AAR javap inspection
    - explicit evidence classes that do not promote local tests to runtime proof
key-files:
  created:
    - .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md
  modified:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
key-decisions:
  - "Treat only supported static AppFunctionSdk factory signatures as the release façade; Kotlin-internal test seams remain implementation details."
  - "Keep API-36+ privileged App Functions validation explicitly UNRUN — NOT RUNTIME-PROVEN until qualifying live evidence exists."
patterns-established:
  - "Release evidence is classified as LOCAL-PROVEN, ARTIFACT-PROVEN, or runtime-unrun rather than inferred across layers."
requirements-completed: [RUN-04]
coverage:
  - id: D1
    description: "Portable API and assembled release-AAR boundary reject leaked Android invocation controls."
    requirement: RUN-04
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "API-36+ exact dispatch and cancellation have an explicitly visible but unrun privileged-runtime evidence window."
    requirement: RUN-04
    verification: []
    human_judgment: true
    rationale: "Local/Robolectric and AAR checks cannot prove privileged Android App Functions runtime behavior."
metrics:
  duration: 10min
  completed: 2026-08-03
status: complete
---

# Phase 19 Plan 03: Private Seam and Evidence Classification Summary

**Portable SDK boundary checks, release-AAR facade inspection, and an honest API-36+ runtime evidence window for exact invocation reliability.**

## Performance

- **Duration:** 10 min
- **Completed:** 2026-08-03T07:30:42Z
- **Tasks:** 2/2
- **Files modified:** 3

## Accomplishments

- Added portable-source assertions rejecting Android metadata witnesses, cancellation signals, callbacks, schedulers, clocks, executors, and deterministic test controls.
- Added read-only `javap` inspection of the normally assembled release AAR's supported static factories.
- Published the reliability matrix with separate local and artifact statuses and an explicit `UNRUN — NOT RUNTIME-PROVEN` API-36+ row.

## Task Commits

1. **Task 1: Verify the assembled public artifact exposes no invocation-control seam** — `bec80e3` (`test`)
2. **Task 2: Publish the Phase 19 reliability evidence matrix with the live window unrun** — `d8cc1c5` (`docs`)

## Files Created/Modified

- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — locks the Android-free portable contract around private invocation controls.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` — inspects the supported release-AAR static factory signatures.
- `.planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md` — classifies local, artifact, and live privileged-runtime evidence.

## Decisions Made

- Treat the supported static `AppFunctionSdk.create` overloads as the artifact façade under test; Kotlin-internal deterministic seams are not a host configuration contract.
- Preserve API-36+ platform proof as explicitly unrun until a qualifying target and privileged caller supply the listed live evidence.

## Deviations from Plan

None - plan executed as specified.

## Issues Encountered

- An earlier broad verification attempt overlapped concurrent source changes and reported compilation diagnostics. The full Phase 19 Gradle gate was rerun after that activity and completed successfully; the host-fixture authority-forgery compilation diagnostics are expected by its negative verification task.

## Known Stubs

None.

## Next Phase Readiness

- Public boundary and artifact evidence are ready for release review.
- API-36+ live App Functions exactness/cancellation proof remains intentionally unrun and must be performed on a qualifying privileged target; it is not implied by the passing local or artifact checks.

## Self-Check: PASSED

- Found all three plan files and commits `bec80e3` and `d8cc1c5` in repository history.

---
*Phase: 19-exact-invocation-reliability*
*Completed: 2026-08-03*
