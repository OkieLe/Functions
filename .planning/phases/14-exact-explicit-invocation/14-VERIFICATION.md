---
phase: 14-exact-explicit-invocation
verified: 2026-07-30T09:00:51Z
status: passed
score: 4/4 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: human_needed
  previous_score: 1/4
  gaps_closed:
    - "A host can invoke an immutable discovered selection with canonical portable arguments, and the SDK dispatches that exact package and function at most once."
    - "A stale, disabled, unsupported, malformed, or foreign selection is rejected locally before execution and does not cause a substitute target to run."
    - "The SDK never autonomously selects a target, retries, replays, or batches a request; a later attempt requires a new explicit host invocation."
  gaps_remaining: []
  regressions: []
---

# Phase 14: Exact Explicit Invocation Verification Report

**Phase Goal:** Hosts can invoke only a still-valid explicit selection once and reliably distinguish every terminal outcome without SDK-directed retries, replay, batching, or target substitution.
**Verified:** 2026-07-30T09:00:51Z
**Status:** passed
**Re-verification:** Yes — after behavior-gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can invoke an immutable discovered selection with canonical portable arguments, and the SDK dispatches that exact package and function at most once. | ✓ VERIFIED | `AndroidInvocationBridgeTest.factoryIssuedSelectionDispatchesOnlyItsOriginalTargetAndReturnsCallbackSuccess` drives a factory-issued discovery/selection through the controllable bridge; it records exactly one call, the selected package/function, callback, signal, watchdog, and `Success`. The focused suite passed (9 tests, 0 failures). |
| 2 | A stale, disabled, unsupported, malformed, or foreign selection is rejected locally before execution and does not cause a substitute target to run. | ✓ VERIFIED | `rejectedFreshEvidenceNeverDispatchesOrSubstitutesTarget` covers local, disabled, unsupported, privilege, and package outcomes with zero calls; `malformedForeignAndInvalidInputsHaveZeroDispatches` covers stale/foreign/invalid values, again with zero calls. The production recheck only queries the original package/function and compares its fingerprint. |
| 3 | The SDK never autonomously selects a target, retries, replays, or batches a request; a later attempt requires a new explicit host invocation. | ✓ VERIFIED | `AndroidInvocationNoRetryTest` proves one request under cancellation, duplicate callbacks, decoder failure, watchdog expiry, and late callback; `onlyLaterExplicitInvocationProducesSecondRequestAfterProviderFailureUncertaintyOrCancelledWait` proves a second request occurs only after a second host `invoke`. Its 6 callback-driven tests passed with zero failures. |
| 4 | A host receives a closed serializable outcome that distinguishes local validation, availability or policy, provider or system, cancellation, and uncertain-after-dispatch results. | ✓ VERIFIED | `InvocationModelsTest` round-trips every sealed portable variant and checks bounded catalog messages. Bridge tests exercise local rejection, availability/policy, pre-dispatch `SystemFailure`, provider failure, success/loss, decode uncertainty, and `TERMINAL_TIMEOUT`; cancelled host waits remain coroutine cancellation while the bridge logs a closed terminal event. |

**Score:** 4/4 truths verified (0 present, behavior-unverified)

### D-01 through D-11 Decision Audit

| Decision | Status | Evidence |
| --- | --- | --- |
| D-01 — dispatch remains non-cancelable once begun | ✓ VERIFIED | `cancelledWaitKeepsPlatformSignalActiveAndLogsOneRedactedTerminalEvent` cancels the waiter after the recorded dispatch and asserts the SDK-owned `CancellationSignal` stays active. |
| D-02 — cancelled wait completes the dispatch and only logs its terminal result | ✓ VERIFIED | The same callback-driven test delivers success after waiter cancellation, asserts the waiter remains cancelled, one request was made, and exactly one terminal log is recorded. |
| D-03 — cancellation logs are redacted | ✓ VERIFIED | The test accepts only `category`, closed `code`, package, function, and elapsed time; it rejects result/failure content. `logCancelledWait` accepts those closed scalar fields only. |
| D-04 — later calls are independent explicit attempts | ✓ VERIFIED | The count-based regression covers provider failure, timeout uncertainty, and cancelled waiter; each stays at one request until a second explicit `invoke` raises the count to two. |
| D-05 — fresh recheck is original-target-only | ✓ VERIFIED | `AndroidDiscoverySupport.recheckExact` searches only `selection.packageName`, filters only `selection.functionId`, requires one GLOBAL match, and checks the original fingerprint. The controllable recheck rejection regression verifies no replacement request occurs. |
| D-06 — local rejection is distinct from availability/policy | ✓ VERIFIED | Factory witness/argument failures map to `LocalRejection`; recheck availability maps to `AvailabilityOrPolicy`. The rejection matrix verifies both classes and zero execution. |
| D-07 — pre-boundary system failure and post-boundary uncertainty are distinct | ✓ VERIFIED | `executorThrowBeforeReturnIsOneAttemptedPreDispatchSystemFailure` asserts `PRE_DISPATCH_SYSTEM_ERROR`; decoder failure and exact 30-second watchdog assert `RESPONSE_DECODE_FAILURE` and `TERMINAL_TIMEOUT` uncertainty. |
| D-08 — outcome algebra is sealed and serializable | ✓ VERIFIED | `InvocationOutcome` is a `@Serializable sealed interface`; the API test round-trips all variants and stable codes. |
| D-09 — provider/system details are bounded and non-sensitive | ✓ VERIFIED | Provider errors map through a closed static catalog; no provider message/payload parameter crosses the mapper. API tests enforce nonblank ≤160-character catalog messages. |
| D-10 — result-conversion loss remains success | ✓ VERIFIED | `decodeSuccess` returns `Success(AndroidResultDecoder.decode(...))`; `successfulCallbackKeepsPhase13LossInsidePortableSuccess` proves a returned loss node stays inside a successful envelope. |
| D-11 — supported portable API and read-only AAR boundary, without strict ABI/spoof closure | ✓ VERIFIED | `AppFunctionSdk.create(Context): AppFunctionClient` is retained and `ApiBoundaryTest` rejects Android/product imports from the API module. The normally assembled 100K release AAR exists and `AndroidSdkAbiTest` inspects it read-only. No `zipTree`, `rewriteAar`, or AAR post-processing is present. Strict factory-only, package-spoof, and implementation-ABI closure were intentionally not required. |

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt` | Closed, serializable portable outcome contract | ✓ VERIFIED | Substantive sealed algebra, constrained codes, and bounded messages; API serialization tests pass. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | Factory-owned witness, preflight, exact recheck, and invocation wiring | ✓ VERIFIED | A bounded identity witness resolves selected descriptors/raw metadata before `AndroidInvocationCoordinator`; test-only dependencies are internal. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` | Single platform dispatch, atomic terminal gate, watchdog, redacted logging | ✓ VERIFIED | One production `executeAppFunction` call, one `AtomicBoolean` gate, fixed watchdog, encoder/decoder flow, and callback-driven regressions. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` | Controllable internal execution seam | ✓ VERIFIED | Captures exact request identity, signal, callback, call count, virtual clock, and scheduled watchdog; it is test-source-only. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` | Exact dispatch and zero-dispatch regression | ✓ VERIFIED | 9 passing tests exercise factory-issued dispatch, exact identity, rejection matrix, and pre-boundary exception mapping. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` | Cancellation/race/watchdog/no-retry regression | ✓ VERIFIED | 6 passing tests exercise state transitions, duplicate/late callbacks, deterministic timing, redaction, and later-call-only behavior. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` | D-11 portable-factory/read-only-AAR evidence | ✓ VERIFIED | Inspects the normally built AAR and Java-visible supported factory; it does not claim retired strict ABI closure. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionClient.invoke` | Issuer-bound descriptor/raw-metadata witness | identity maps in `AndroidDiscoveryClient` | WIRED | Unissued/foreign selection returns `SELECTION_UNAVAILABLE` before coordinator dispatch. |
| Factory client | Exact original-target recheck | `AndroidInvocationCoordinator.invoke` → `dependencies.recheckExact` | WIRED | Recheck result gates dispatch; all non-confirmed results produce terminal outcome with zero test-platform calls. |
| Exact confirmation | Platform request | `dependencies.dispatch` → bridge encoder → `ContextExecutor.executeAppFunction` | WIRED | Exact-dispatch regression observes one request carrying the original selection package/function. |
| Callback/watchdog | One terminal outcome or cancelled-wait log | shared `AtomicBoolean` terminal gate | WIRED | Duplicate callback, decode failure, timeout, late callback, and cancellation tests verify exactly one terminal effect and no replay. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `AppFunctionSdk.kt` | selected descriptor and raw metadata | bounded discovery witness | Yes | ✓ FLOWING |
| `AndroidInvocationBridge.kt` | encoded platform request and decoded `ResultEnvelope` | Phase 13 encoder and callback response decoder | Yes | ✓ FLOWING — exercised via `TestInvocationPlatform` callback responses |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Exact dispatch, zero-dispatch rejection, cancellation, races, watchdog, later-call-only behavior | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | 15 tests, 0 failures; `BUILD SUCCESSFUL` | ✓ PASS |
| API portability/outcome contract, release AAR, complete Android suite | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` | `BUILD SUCCESSFUL` (57 actionable tasks); release AAR assembled | ✓ PASS |

### Probe Execution

Step 7c: SKIPPED — no Phase 14 probe scripts are declared or present; this is an Android library phase with deterministic unit/integration regressions.

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDKI-01 | 14-01, 14-02, 14-06, 14-07, 14-08 | Explicit immutable selection with canonical portable arguments | SATISFIED | Factory-issued selection reaches exactly its original request once; argument validation/encoding precedes dispatch. |
| SDKI-02 | 14-02, 14-06, 14-07 | Unsafe selection rejection before execution | SATISFIED | Recheck/foreign/invalid cases assert closed outcome and zero calls. |
| SDKI-03 | 14-02, 14-06, 14-08 | At-most-once dispatch, no target substitution/retry/replay/batching | SATISFIED | Count-based cancellation/race/timeout/provider-failure regressions prove no automatic redispatch; later explicit call is required. |
| SDKI-04 | 14-01, 14-02, 14-06, 14-07, 14-08 | Closed serializable terminal taxonomy | SATISFIED | Serialization and branch-specific closed-code regressions cover all required categories. |

No Phase 14 requirement is orphaned. No later milestone phase exists, so no failed item was deferred.

### Anti-Patterns Found

No blocker or warning anti-patterns found in Phase 14 implementation and regression files. The scan found no `TBD`, `FIXME`, or `XXX` debt markers. Nullable values and empty maps are typed model/test fixtures, not user-visible stub paths. No retry/replay/batch/substitution call path or AAR rewrite hook was found.

### Disconfirmation Pass

- **Partial-requirement check:** D-11 intentionally does not prove private implementation ABI or package-spoof resistance. That is explicitly out of scope in `REQUIREMENTS.md`; the portable API and normal read-only AAR checks remain present.
- **Misleading-test check:** The previous mapping-only tests did not exercise the bridge. The new tests call `client.invoke` through a factory-issued witness, controllable `execute` callback, request counter, cancellation signal, and scheduler; they close that evidentiary gap.
- **Error-path check:** The bridge now has passing coverage for synchronous pre-return throw, provider error, decoder failure, duplicate callback, lost callback/watchdog, late callback, and cancelled waiter.

### Gaps Summary

None. The prior three behavior-unverified truths are now exercised by deterministic named regressions. All roadmap success criteria, SDKI-01 through SDKI-04, and D-01 through D-11 are supported by code and passing evidence; D-11 remains limited to its deliberately relaxed portable/read-only-AAR contract.

---

_Verified: 2026-07-30T09:00:51Z_
_Verifier: the agent (gsd-verifier)_
