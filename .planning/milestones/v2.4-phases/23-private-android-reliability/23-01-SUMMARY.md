---
phase: 23-private-android-reliability
plan: "01"
subsystem: android-sdk
tags: [android, authority, discovery, staged-sdk, visibility]
requires:
  - phase: 22-public-workflow-authority-reset
    provides: public staged host workflow and exact descriptor identity contract
provides:
  - Android-private registry for raw metadata and identity-issued selections
  - Discovery authority component that records and issues only exact snapshot descriptors
  - Source and ABI boundary regressions for extracted authority internals
affects: [23-02, 23-03, android-sdk]
tech-stack:
  added: []
  patterns: [identity-witnessed Android authority, test-source reflection seam]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
key-decisions:
  - "Raw metadata and issued selection witnesses are owned by AndroidAuthorityRegistry identity maps."
  - "Test discovery remains a reflective Android test-source seam; no public factory was added."
patterns-established:
  - "Private authority components use exact object identity, never structural equality, for issuance."
requirements-completed: [SDK-03, SDK-04]
coverage:
  - id: D1
    description: Exact discovered descriptor identity is required before Android authority issuance and staged dispatch.
    requirement: SDK-03
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt#copiedSnapshotDescriptorIsRejectedBeforeLegacySelectionOrDispatch
        status: pass
    human_judgment: false
  - id: D2
    description: The Android facade retains only its two documented create factories while authority and test controls stay internal.
    requirement: SDK-04
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-android:testDebugUnitTest --tests ApiCompatibilityTest --tests AndroidSdkAbiTest --tests JavaBoundaryTest
        status: pass
    human_judgment: false
duration: 18min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 01: Private Android Authority Summary

**Android discovery now records and issues authority through focused internal identity-witness components while the two-factory public SDK facade remains unchanged.**

## Accomplishments

- Moved raw metadata, exact snapshot/descriptor witnesses, and issued selections into `AndroidAuthorityRegistry`.
- Added `AndroidDiscoveryAuthority` to own discovery recording, exact issuance, and test discovery callbacks.
- Kept scripted platform injection reflective from Android test sources and strengthened facade/source-boundary checks.

## Task Commits

1. **Task 1: Extract authentic authority and discovery behind the unchanged public facade** — `0f27607` (feat)
2. **Task 2: Prove the extracted authority and test controls remain outside consumer reach** — `923d6da` (test)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

None - plan executed exactly as written.

## Next Phase Readiness

Plan 23-02 can move invocation coordination and transport internals behind the authority-issued selection boundary. The existing reflected test seam now constructs `AndroidTestDiscovery` from its internal authority package.

## Self-Check: PASSED
