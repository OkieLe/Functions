---
phase: 15-diagnostic-contract-safe-history-foundation
verified: 2026-07-31T03:26:23Z
status: human_needed
score: 2/4 must-haves verified
behavior_unverified: 2
overrides_applied: 0
behavior_unverified_items:
  - truth: "Every explicit invocation that reaches platform dispatch writes exactly one restart-safe default-safe diagnostic envelope."
    test: "On an API-36+ device/emulator, invoke a discovered and selected function, wait for its terminal callback, recreate the SDK/client, then query diagnosticHistory()."
    expected: "Exactly one newest-first record exists with the selected package/function/scope, category/code, terminal time, Disabled provenance, and only the Boolean detail-availability indicator; no pre-dispatch path produces a row."
    why_human: "Unit tests separately prove the atomic bridge observer and Room reopen behavior, but no test exercises the real client dispatch-to-async-Room-recording chain; the API-36 connected suite cannot run on the attached API-35 device."
  - truth: "Runtime configuration updates are prospective and an in-flight invocation retains its start snapshot."
    test: "On an API-36+ device/emulator, start a dispatch, issue updateDiagnosticsConfiguration while it is pending, terminalize it, and repeat with a later invocation."
    expected: "The first record keeps its start configuration provenance and the later invocation uses the replacement configuration; the update returns Unit and does not rewrite history."
    why_human: "The synchronized snapshot exists in code, but Phase 15 exposes only the Disabled provenance value and has no focused concurrent-update test."
human_verification:
  - test: "End-to-end durable dispatch history on API 36+"
    expected: "A dispatched terminal call persists one safe envelope across SDK/database reopen; local validation, selection, encoding, and recheck failures persist none."
    why_human: "connectedDebugAndroidTest is blocked: attached device e5e18081 reports SDK 35 while agent-sdk-android minSdk is 36."
  - test: "Prospective configuration snapshot"
    expected: "A configuration update applies only to later invocations and leaves the in-flight terminal envelope unchanged."
    why_human: "This state-transition invariant is not exercised by the current unit tests."
---

# Phase 15: Diagnostic Contract & Safe History Foundation Verification Report

**Phase Goal:** A privileged SDK host can receive durable default-safe evidence for each explicit invocation that reaches platform dispatch through Android-free contracts, while the original invocation result and no-retry behavior remain unchanged.
**Verified:** 2026-07-31T03:26:23Z
**Status:** human_needed
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | SDK construction/configuration is immutable, safe by default, and supports prospective runtime updates. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | `DiagnosticsConfiguration` is immutable and defaults to `Disabled`; both public factories exist at `AppFunctionSdk.kt:52-57`; update is synchronized at `:102-107`; invocation snapshots at `:131-149`. No concurrent update/snapshot test exists. |
| 2 | Every and only explicit platform dispatch produces one durable allowlisted envelope. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Coordinator passes observer only on `ExactRecheck.Confirmed` (`AppFunctionSdk.kt:377-388`); bridge invokes it after the `AtomicBoolean` winner (`AndroidInvocationBridge.kt:103-136`); it enqueues into Room (`AppFunctionSdk.kt:163-183`). Unit coverage does not exercise this complete chain, and API-36 connected test is blocked. |
| 3 | Public diagnostics models/client API are serializable and free of Android, Room, Explorer, Todo, Compose, transport, exception, and provider-text types. | ✓ VERIFIED | `DiagnosticModels.kt:26-92` uses only portable serializable SDK types; `ApiBoundaryTest` scans all API Kotlin sources for forbidden imports and passed in `:agent-sdk-api:test`. |
| 4 | Diagnostic storage failure cannot alter terminal outcome, retry/replay dispatch, or substitute a target. | ✓ VERIFIED | Storage catches open/enqueue/history failures (`DiagnosticHistoryStorage.kt:27-42,56-61`); bridge catches observer failure after winning terminalization (`AndroidInvocationBridge.kt:110-127`). Focused observer-failure and cancelled-wait/no-retry tests passed. |

**Score:** 2/4 truths verified (2 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../DiagnosticModels.kt` | Android-free, closed safe envelope/config/history viewport | ✓ VERIFIED | Substantive 93-line serializable contract; exact nine-record-field test verifies scope and Boolean-only availability. |
| `agent-sdk-api/.../AppFunctionClient.kt` | Fake-compatible Unit update and bounded one-shot query | ✓ VERIFIED | Default-body no-op/update and empty normalized viewport; no Flow/cursor/filter/delete API. |
| `agent-sdk-android/.../DiagnosticHistoryStorage.kt` | Internal Room persistence and safe failure isolation | ✓ VERIFIED | Room entity/DAO maps only allowlisted scalar fields; bound query orders terminal time then opaque ID. |
| `agent-sdk-android/.../DiagnosticHistoryDatabase.kt` and `schemas/.../1.json` | Version-1 exported Room schema, no destructive fallback | ✓ VERIFIED | `exportSchema = true`, v1 schema committed; factory has no destructive-migration option. |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Configured factory, snapshot, observer-to-storage and history wiring | ✓ VERIFIED | Public overload/ABI test, synchronized snapshot, lazy fail-open storage, async enqueue and query implementation. |
| `agent-sdk-android/.../AndroidInvocationBridge.kt` | Atomic terminal-winner observer | ✓ VERIFIED | Observer is called exactly after `compareAndSet(false, true)` wins and before active/cancelled continuation branches. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- |
| Android client invocation start | coordinator/bridge terminal observer | configuration snapshot and `ExactRecheck.Confirmed` dispatch | WIRED | `AppFunctionSdk.kt:131-149,377-388`; all local/pre-dispatch exits occur before dispatch. |
| Atomic bridge winner | terminal observer | sole `finish` gate | WIRED | `AndroidInvocationBridge.kt:103-127`; duplicate/late callbacks return before observation. Focused named test passed. |
| terminal observer | Room recorder | `CoroutineScope(SupervisorJob + IO)` enqueue | WIRED | `AppFunctionSdk.kt:163-183` constructs only `DiagnosticRecord` allowlist fields; storage catches write failures. |
| Room DAO | host one-shot viewport | newest-first query → record mapping → `diagnosticHistory` | WIRED | `DiagnosticHistoryStorage.kt:35-42,86-114`; `AppFunctionSdk.kt:109`. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `DiagnosticHistoryStorage` | `records` viewport | Room `newestFirst(limit)` SQL query | Persisted `diagnostic_records` rows ordered `terminalCompletedAtEpochMillis DESC, recordId DESC` | ✓ FLOWING |
| `AppFunctionSdk` observer | `DiagnosticRecord` | bridge terminal observation | Dynamic selected identity, terminal category/code/time, scope and Boolean only | ✓ FLOWING (end-to-end runtime path unexercised) |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| API contract plus Android unit gate | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | BUILD SUCCESSFUL; 60 tasks up-to-date | ✓ PASS |
| Atomic winner emits once | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '...AndroidInvocationBridgeTest.terminalObserverReceivesOnlyOneSafeEnvelopeFromTheWinningCallback'` | BUILD SUCCESSFUL; named test executed | ✓ PASS |
| Cancellation keeps the platform call active and does not replay | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '...AndroidInvocationNoRetryTest.cancelledWaitKeepsPlatformSignalActiveAndLogsOneRedactedTerminalEvent'` | BUILD SUCCESSFUL; named test executed | ✓ PASS |
| Device Room reopen integration | `./gradlew :agent-sdk-android:connectedDebugAndroidTest` | SKIP — attached device `e5e18081` is API 35; module minSdk is 36 | ? SKIP |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- |
| SDKH-01 | 15-01, 15-02, 15-03 | Restart-safe newest-first bounded diagnostic viewports for explicit invocation attempts | ? NEEDS HUMAN | Internal Room reopen and bounds are tested, but end-to-end production client dispatch persistence needs API-36+ execution. |
| SDKH-03 | 15-01, 15-02, 15-03 | Default records retain only safe identity/outcome/timing/provenance envelope | ✓ SATISFIED | Public serialization and API-boundary tests, Room schema, and bridge-only terminal observation retain scope plus Boolean availability—no raw/provider text or surrogates. |
| SDKP-01 | 15-01, 15-03 | Immutable construction configuration and runtime update with safe defaults | ? NEEDS HUMAN | Public safe defaults/configured overload/Unit update exist; prospective in-flight behavior lacks a targeted execution test. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| — | — | No TBD/FIXME/XXX, placeholder, empty handler, or hardcoded rendered-data stub found in phase implementation. | ℹ️ Info | No blocker anti-pattern found. |

### Human Verification Required

### 1. End-to-end durable dispatch history on API 36+

**Test:** Run `./gradlew :agent-sdk-android:connectedDebugAndroidTest` on an API-36+ emulator/device, then manually confirm one real selected dispatch survives SDK/database recreation and pre-dispatch rejection does not add a record.

**Expected:** The query returns exactly one newest-first safe record with no request/result/provider/exception content.

**Why human:** The currently attached device reports SDK 35, below this module’s Android 16/API-36 floor, and no unit test joins client dispatch to persistence.

### 2. Prospective configuration snapshot

**Test:** Start a pending dispatch, call `updateDiagnosticsConfiguration`, complete the first call, then invoke a second time on an API-36+ environment.

**Expected:** The first record retains its start snapshot; later work sees the replacement. No older record is rewritten.

**Why human:** The code snapshots under a lock, but current tests do not exercise this ordering invariant; Phase 15’s sole `Disabled` value also makes the difference non-observable until Phase 16.

### Gaps Summary

No observable implementation gap or blocker was found. This phase cannot be marked passed because two behavior-dependent contracts remain unexercised: complete dispatch-to-durable-history recording and prospective configuration snapshot semantics. This is an Escalation Gate: provide an API-36+ device/emulator and resolve the two checks above.

---

_Verified: 2026-07-31T03:26:23Z_
_Verifier: the agent (gsd-verifier)_
