---
phase: 16-runtime-policy-filtered-viewports
plan: 03
subsystem: android-sdk
tags: [android, room, migration, diagnostics, serialization, privacy]
requires:
  - phase: 16-02
    provides: immutable portable capture policy and payload provenance contract
provides:
  - Prospective immutable capture plans carried through the exact terminal winner
  - All-or-nothing, UTF-8-bounded canonical request/result persistence
  - Explicit Room v1-to-v2 diagnostic history migration with schema evidence
affects: [16-04, diagnostic-history, sdk-diagnostics]
tech-stack:
  added: [kotlinx-serialization-json]
  patterns: [invocation-start capture snapshot, success-only payload pair, fail-open Room migration]
key-files:
  created:
    - agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/2.json
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt
key-decisions:
  - "Capture policy and request JSON are snapshotted at invocation start; later updates cannot alter an in-flight attempt."
  - "Only a successful result paired with an in-bound request persists; every unsafe case stores neither payload."
  - "Room v1 rows migrate as disabled no-payload records with deterministic record-ID-derived insertion sequences."
requirements-completed: [SDKP-02]
coverage:
  - id: D1
    description: Enabled successful terminal observations persist a canonical payload pair, while disabled or non-successful attempts retain no payload and one exact dispatch.
    requirement: SDKP-02
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*DiagnosticHistoryStorageTest'
        status: pass
    human_judgment: false
  - id: D2
    description: The instrumented migration fixture upgrades v1 records and verifies v2 reopen provenance and payload safety.
    requirement: SDKP-02
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-android:connectedDebugAndroidTest
        status: unknown
    human_judgment: true
    rationale: An API-36+ emulator or device was not attached; the instrumented test was compiled but not run.
duration: 19min
completed: 2026-07-31
status: complete
---

# Phase 16 Plan 03: Bounded Capture and Room Migration Summary

**Prospective capture plans now persist only bounded canonical request/result pairs after successful single dispatch, with a lossless Room v1-to-v2 history upgrade.**

## Performance

- **Duration:** 19 min
- **Started:** 2026-07-31T05:59:00Z
- **Completed:** 2026-07-31T06:18:09Z
- **Tasks:** 2/2
- **Files modified:** 10

## Accomplishments

- Snapshotted the enabled flag, shared byte limit, and canonical request JSON at invocation start, then consumed that exact plan at the bridge's existing atomic terminal winner.
- Persisted a request/result pair only for successful outcomes when both UTF-8 payloads fit the same invocation-start limit; disabled, failed, oversize, and serialization-failed paths persist neither value.
- Migrated private Room history to v2 without destructive fallback, preserving v1 envelopes as disabled/no-payload rows and exporting the generated v2 schema.
- Added focused terminal, storage, ABI, and instrumented migration/reopen coverage without adding retries, replay, delete, health, or retention controls.

## Task Commits

1. **Task 1: Wire one enabled successful invocation through bounded payload capture** - `0407c72` (test), `4f7ddf1` (feat)
2. **Task 2: Prove ABI preservation and migration/reopen payload safety** - `be00b90` (test)

## Decisions Made

- Serialize only `InvocationOutcome.Success.result`; terminal failures never enter the payload codec or Room payload columns.
- Enforce durable all-or-nothing mapping again in storage, so malformed internal records become safely skipped rather than partially retained.
- Keep migration identity deterministic using the legacy stable record ID and retain the storage queue's fail-open behavior.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Replaced superseded Phase 15 capture-provenance references.**
- **Found during:** Task 1
- **Issue:** The already-updated portable configuration no longer exposed the Phase 15 `captureProvenance` field, blocking Android compilation.
- **Fix:** Replaced the stale configuration-to-provenance plumbing with the planned immutable `CapturePlan` and terminal payload mapping.
- **Files modified:** `AppFunctionSdk.kt`, `AndroidInvocationBridge.kt`, `TestInvocationPlatform.kt`
- **Verification:** Focused Android unit suite passed.
- **Committed in:** `4f7ddf1`

---

**Total deviations:** 1 auto-fixed (Rule 3 blocking compatibility).
**Impact on plan:** Required to implement the planned Phase 16 policy contract; no scope expansion.

## Issues Encountered

- `ctx7` is not installed in this environment, so no CLI documentation lookup was available; implementation used the existing Room test dependency and compiled its migration fixture.
- No API-36+ emulator/device is attached. The connected migration/reopen acceptance test is compiled but unrun and recorded in `.planning/WINDOWS.md`.

## Known Stubs

None.

## Next Phase Readiness

- Plan 16-04 can add filtered snapshot pagination on top of the v2 insertion sequence and payload-safe history rows.
- Run `./gradlew :agent-sdk-android:connectedDebugAndroidTest` on API 36+ to complete migration/reopen acceptance.

## Self-Check: PASSED

- Found all planned production, unit, instrumented-test, and exported-schema files.
- Found task commits `0407c72`, `4f7ddf1`, and `be00b90` in Git history.
