---
phase: 15-diagnostic-contract-safe-history-foundation
verified: 2026-07-31T03:33:23Z
status: passed
score: 4/4 must-haves verified
behavior_unverified: 0
overrides_applied: 2
overrides:
  - must_have: "Every explicit invocation that reaches platform dispatch writes exactly one restart-safe default-safe diagnostic envelope."
    reason: "The API-36+ end-to-end durable-dispatch-history check requires a real privileged host integration and cannot be meaningfully verified in this SDK-only phase; the developer accepted skipping that host-integration proof here."
    accepted_by: "developer"
    accepted_at: "2026-07-31T03:33:23Z"
  - must_have: "Runtime configuration updates are prospective and an in-flight invocation retains its start snapshot."
    reason: "Phase 15 exposes only Disabled provenance, so the snapshot distinction is not observable. Phase 16 owns verification with an observable non-disabled runtime configuration."
    accepted_by: "developer"
    accepted_at: "2026-07-31T03:33:23Z"
re_verification:
  previous_status: human_needed
  previous_score: 2/4
  gaps_closed:
    - "API-36+ end-to-end durable-dispatch-history verification disposition accepted for this SDK-only phase."
    - "Prospective configuration-snapshot verification deferred to Phase 16 when a non-disabled policy is observable."
  gaps_remaining: []
  regressions: []
---

# Phase 15: Diagnostic Contract & Safe History Foundation Verification Report

**Phase Goal:** A privileged SDK host can receive durable default-safe evidence for each explicit invocation that reaches platform dispatch through Android-free contracts, while the original invocation result and no-retry behavior remain unchanged.
**Verified:** 2026-07-31T03:33:23Z
**Status:** passed
**Re-verification:** Yes — after developer verification decisions

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | SDK construction/configuration is immutable, safe by default, and supports prospective runtime updates. | PASSED (override) | `DiagnosticsConfiguration` is immutable and defaults to `Disabled`; both public factories exist at `AppFunctionSdk.kt:52-57`; update is synchronized at `:102-107`; invocation snapshots at `:131-149`. The developer deferred observable prospective-snapshot verification to Phase 16, where a non-disabled policy makes the distinction testable. |
| 2 | Every and only explicit platform dispatch produces one durable allowlisted envelope. | PASSED (override) | Coordinator passes observer only on `ExactRecheck.Confirmed` (`AppFunctionSdk.kt:377-388`); bridge invokes it after the `AtomicBoolean` winner (`AndroidInvocationBridge.kt:103-136`); it enqueues into Room (`AppFunctionSdk.kt:163-183`). The developer accepted skipping API-36+ host-app end-to-end proof because it is not meaningful in this SDK-only phase. |
| 3 | Public diagnostics models/client API are serializable and free of Android, Room, Explorer, Todo, Compose, transport, exception, and provider-text types. | ✓ VERIFIED | `DiagnosticModels.kt:26-92` uses only portable serializable SDK types; `ApiBoundaryTest` scans all API Kotlin sources for forbidden imports and passed in `:agent-sdk-api:test`. |
| 4 | Diagnostic storage failure cannot alter terminal outcome, retry/replay dispatch, or substitute a target. | ✓ VERIFIED | Storage catches open/enqueue/history failures (`DiagnosticHistoryStorage.kt:27-42,56-61`); bridge catches observer failure after winning terminalization (`AndroidInvocationBridge.kt:110-127`). Focused observer-failure and cancelled-wait/no-retry tests passed. |

**Score:** 4/4 truths verified (2 verified, 2 developer-accepted overrides)

### Accepted Verification Decisions

1. **Skip host-integration proof in Phase 15.** The API-36+ end-to-end durable-dispatch-history exercise depends on a real privileged host app, which this SDK-only phase neither implements nor can meaningfully simulate. Its code-level bridge, persistence, and failure-isolation evidence remains recorded above; no host-app proof is claimed.
2. **Verify prospective snapshots in Phase 16.** Phase 15's only capture provenance is `Disabled`, making before/after configuration snapshots observationally identical. Phase 16 must exercise an in-flight update with a non-disabled configuration and prove that only later attempts use the replacement policy.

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
| `AppFunctionSdk` observer | `DiagnosticRecord` | bridge terminal observation | Dynamic selected identity, terminal category/code/time, scope and Boolean only | ✓ FLOWING (host integration proof accepted as out of scope for this SDK-only phase) |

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
| SDKH-01 | 15-01, 15-02, 15-03 | Restart-safe newest-first bounded diagnostic viewports for explicit invocation attempts | ✓ SATISFIED (override) | Internal Room reopen/bounds plus dispatch-to-recorder wiring are evidenced. Developer accepted that real privileged-host API-36+ end-to-end proof is not meaningful in this SDK-only phase. |
| SDKH-03 | 15-01, 15-02, 15-03 | Default records retain only safe identity/outcome/timing/provenance envelope | ✓ SATISFIED | Public serialization and API-boundary tests, Room schema, and bridge-only terminal observation retain scope plus Boolean availability—no raw/provider text or surrogates. |
| SDKP-01 | 15-01, 15-03 | Immutable construction configuration and runtime update with safe defaults | ✓ SATISFIED (override) | Public safe defaults/configured overload/Unit update exist. Observable prospective snapshot behavior is explicitly deferred to Phase 16's non-disabled policy verification. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| — | — | No TBD/FIXME/XXX, placeholder, empty handler, or hardcoded rendered-data stub found in phase implementation. | ℹ️ Info | No blocker anti-pattern found. |

### Gaps Summary

No observable implementation gap or blocker was found. The developer resolved the Escalation Gate with two explicit decisions: do not claim or require SDK-only host-integration proof for durable dispatch history, and verify prospective configuration snapshots in Phase 16 once a non-disabled policy is observable. The two accepted exceptions are recorded as overrides rather than inferred as behavioral evidence.

---

_Verified: 2026-07-31T03:33:23Z_
_Verifier: the agent (gsd-verifier)_
