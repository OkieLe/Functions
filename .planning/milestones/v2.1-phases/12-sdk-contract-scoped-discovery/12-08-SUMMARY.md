---
phase: 12-sdk-contract-scoped-discovery
plan: "08"
subsystem: sdk-contract
tags: [kotlin, android, aar, javap, abi, security]
requires:
  - phase: 12-07
    provides: private Android production wiring and initial AAR inspection
provides:
  - Release-AAR-wide bytecode capability guard for Android client construction
affects: [agent-sdk-android, agent-sdk-api, explorer, phase-14]
tech-stack:
  added: []
  patterns: [release AAR javap inventory, bytecode root-to-capability analysis]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
key-decisions:
  - "Private nested implementation classes are analyzed as non-roots while every externally visible release member and field remains a capability root."
metrics:
  duration: 29min
  tasks: 1
  files: 1
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 08: Release AAR Production-Construction Capability Guard Summary

The release Android AAR now has a complete `javap -p -v -c` inventory guard that allows only `AppFunctionSdk.create(Context)` to reach production client construction.

## Accomplishments

- Replaced the inverted constructor-presence assertion with bytecode evidence collection for every class in `classes.jar`, including nested and synthetic classes.
- Modelled declarations, access flags, constant-pool references, fields, member instructions, `<clinit>` code, and Object-erased flows.
- Rejects externally reachable minting, gateway, field, bridge, accessor, default-helper, or class-initializer paths, with full evidence in failures.
- Preserved the Android-free `AppFunctionClient` fake seam and verified its API and Explorer consumers.

## Task Commits

1. Task 12-08-01 — `f1b5e45` (RED), `7ff1b1f` (GREEN)

## Verification

- `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidSdkAbiTest' :agent-sdk-api:test :explorer:testDebugUnitTest` — passed.

## Decisions Made

- Private nested implementation classes are not externally reachable capability roots; their enclosing access metadata remains retained in the release ABI evidence.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected false-positive same-owner bytecode edges**
- **Found during:** Task 12-08-01
- **Issue:** Prefix-only class matching incorrectly treated unrelated nested members as calls to `AppFunctionSdk.create`.
- **Fix:** Match JVM owner/member references precisely and treat `<clinit>` as its own evidence-bearing root.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt`
- **Commit:** `7ff1b1f`

## Known Stubs

None.

## Self-Check: PASSED

- `AndroidSdkAbiTest.kt` exists and contains the complete release bytecode inventory guard.
- Both TDD gate commits, `f1b5e45` and `7ff1b1f`, exist.
