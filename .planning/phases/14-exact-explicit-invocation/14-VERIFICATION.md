---
phase: 14-exact-explicit-invocation
verified: 2026-07-30T07:43:28Z
status: human_needed
score: 1/4 must-haves verified
behavior_unverified: 3
overrides_applied: 0
behavior_unverified_items:
  - truth: "A host can invoke an immutable discovered selection with canonical portable arguments, and the SDK dispatches that exact package and function at most once."
    test: "From a privileged Android 16+ host, discover and select a controllable provider function, invoke it once, and inspect the provider-side call counter and received package/function."
    expected: "The original selected package/function receives exactly one call and the host receives the matching portable Success or documented terminal outcome."
    why_human: "The production route is wired, but no test drives AndroidInvocationBridge.invoke with a controllable platform manager/callback; the focused tests only test helper mappings and an unissued-selection rejection."
  - truth: "A stale, disabled, unsupported, malformed, or foreign selection is rejected locally before execution and does not cause a substitute target to run."
    test: "Mutate/disable/remove the selected provider function after selection and invoke it; repeat with an unissued structural selection and invalid arguments while recording all provider call counters."
    expected: "Each call returns LocalRejection or AvailabilityOrPolicy as applicable; no provider function, including a similarly named replacement, runs."
    why_human: "The exact recheck code is present, but there is no executable regression for stale/disabled/ambiguous evidence, zero execution, or no substitution."
  - truth: "The SDK never autonomously selects a target, retries, replays, or batches a request; a later attempt requires a new explicit host invocation."
    test: "Invoke against a provider that emits a terminal error, delays completion, and races/cancels the host waiter; inspect provider calls and cancelled-wait log output, then issue one new host invocation."
    expected: "The original request is sent once, the SDK-owned signal remains uncancelled, exactly one redacted terminal log is produced for a cancelled waiter, and only the later explicit host call causes another dispatch."
    why_human: "One execute call site and an atomic terminal gate are visible in source, but no test exercises callback races, cancellation, watchdog timing, or request counts."
human_verification:
  - test: "Verify one exact selected dispatch using a privileged Android 16+ host and controllable provider."
    expected: "Exactly one invocation reaches only the selected package/function and returns a portable terminal outcome."
    why_human: "No automated test drives the real callback execution path."
  - test: "Verify stale/disabled/foreign selection rejection with provider call counters."
    expected: "Zero provider executions and no substitute target for every rejected selection."
    why_human: "No regression covers fresh recheck outcomes or zero-dispatch behavior."
  - test: "Verify cancellation, duplicate/lost callback, and 30-second watchdog behavior."
    expected: "No retry/replay; one terminal delivery or one redacted cancellation log; post-dispatch uncertainty uses the closed code."
    why_human: "The focused tests assert helper return values only, not these runtime transitions."
---

# Phase 14: Exact Explicit Invocation Verification Report

**Phase Goal:** Hosts can invoke only a still-valid explicit selection once and reliably distinguish every terminal outcome without SDK-directed retries, replay, batching, or target substitution.
**Verified:** 2026-07-30T07:43:28Z
**Status:** human_needed
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can invoke an immutable discovered selection with canonical portable arguments, and the SDK dispatches that exact package and function at most once. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | `AppFunctionSdk.kt` preserves issuer identity witnesses and calls coordinator; `AndroidInvocationBridge.kt` has one `executeAppFunction` site. No test drives that call or observes request count/identity. |
| 2 | A stale, disabled, unsupported, malformed, or foreign selection is rejected locally before execution and does not cause a substitute target to run. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | `recheckExact` filters only original package/function and compares fingerprint/enabled state; unissued selections fail identity lookup. No test executes these branches or proves zero dispatch. |
| 3 | The SDK never autonomously selects a target, retries, replays, or batches a request; a later attempt requires a new explicit host invocation. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | One production execute site, no retry loop, and `AtomicBoolean` terminal gate are present. Cancellation/race/watchdog and repeat-invocation behavior have no behavioral regression. |
| 4 | A host receives a closed serializable outcome that distinguishes local validation, availability or policy, provider or system, cancellation, and uncertain-after-dispatch results. | ✓ VERIFIED | `InvocationModelsTest` serializes all sealed variants; `InvocationModels.kt` enforces closed code subsets and 160-character catalog messages. Provider and timeout mapping tests pass. Host cancellation correctly remains coroutine cancellation (not an outcome), with terminal logging in the bridge. |

**Score:** 1/4 truths verified (3 present, behavior-unverified)

### D-01 through D-11 Decision Audit

| Decision | Status | Evidence |
| --- | --- | --- |
| D-01 non-cancelling dispatch | ⚠️ behavior unverified | Bridge creates its own `CancellationSignal` with no cancellation listener, but no cancellation execution test. |
| D-02 cancelled waiter completes dispatch and logs terminal metadata | ⚠️ behavior unverified | `continuation.isActive` branch and `logCancelledWait` exist; no callback-after-cancellation test. |
| D-03 redacted cancellation log | ✓ VERIFIED | Formatter accepts only category/code/package/function/elapsed fields and has no request/result/throwable parameter. |
| D-04 independently revalidated, at-most-once host calls | ⚠️ behavior unverified | Each `invoke` reaches recheck then sole bridge call in source; repeat-call test absent. |
| D-05 original-target-only fresh recheck | ⚠️ behavior unverified | Search is constrained to selected package and filtered by selected function ID; no stale/ambiguous test. |
| D-06 closed local vs availability categories | ⚠️ behavior unverified | Source maps witnessed/argument conditions and recheck availability as specified; branch tests absent. |
| D-07 pre/post-boundary classification | ⚠️ behavior unverified | Source has pre-return `SystemFailure` and post-return terminal gate mapping; no injected pre/post failure test. |
| D-08 sealed serializable outcome taxonomy | ✓ VERIFIED | `InvocationOutcome` is a serializable sealed interface; round-trip test passed. |
| D-09 bounded, redacted provider/system failures | ✓ VERIFIED | Closed mapper uses static messages; model test enforces nonblank ≤160 messages and provider catalog test passed. |
| D-10 conversion loss remains success | ✓ VERIFIED | `decodeSuccess` returns `Success(AndroidResultDecoder.decode(...))`; focused loss-node assertion passed. |
| D-11 portable/read-only AAR scope, no AAR rewriting | ✓ VERIFIED | Kotlin `@JvmStatic create(Context): AppFunctionClient` is retained; API boundary test rejects forbidden public imports and rewrite hooks, and release AAR checks passed. Strict factory-only/package-spoof ABI is correctly not assessed. |

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt` | Serializable closed outcome contract | ✓ VERIFIED | Substantive sealed model with code validation and bounded messages; tested. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | Factory-owned witness and exact invocation path | ✓ VERIFIED | Kotlin factory returns portable client; identity maps, validation, exact recheck and coordinator are connected. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` | One direct callback dispatch, terminal gate, watchdog and redacted logging | ✓ VERIFIED (structure) | Substantive, internally wired to encoder/decoder; runtime transitions remain unexercised. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` | End-to-end exact-dispatch regression | ⚠️ HOLLOW | It tests an unissued selection, helper provider mapping, timeout helper, decoder loss, and fake default; it does not invoke the platform dispatch path. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` | No-retry/adversarial regression | ⚠️ HOLLOW | It tests two pure mapping helpers only; no request count, recheck, retry, replay, cancellation, race, or substitution behavior. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionClient.invoke` | issuer-owned selection/raw-metadata witness | identity `selectedDescriptors` lookup and `rawMetadataFor` | WIRED | Unissued selections return `LocalRejection(SELECTION_UNAVAILABLE)`. |
| factory client | exact original-target recheck | `AndroidInvocationCoordinator.invoke` → `AndroidDiscoverySupport.recheckExact` | WIRED | Searches selected package and filters selected function; rejects non-single/fingerprint-changed evidence. |
| bridge | encoder/decoder | one `AndroidArgumentEncoder.encode`; `decodeSuccess` calls `AndroidResultDecoder.decode` | WIRED | Success preserves result envelope/loss semantics. |
| bridge | platform callback | one `manager.executeAppFunction` call and shared atomic terminal gate | WIRED, behavior unverified | Source contains no second execution site; callback/cancellation behavior lacks an execution test. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `AppFunctionSdk.kt` | selected descriptor/raw metadata | bounded `DiscoveryResult.Success` snapshot witness | Yes | ✓ FLOWING |
| `AndroidInvocationBridge.kt` | encoded request/result envelope | Phase 13 encoder and platform callback result through decoder | Yes in source | ⚠️ Runtime callback flow untested |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Portable outcome / factory / focused invocation tests | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | BUILD SUCCESSFUL (57 tasks; API tests and focused Android tests) | ✓ PASS, limited evidence |
| Exact one dispatch, no substitute/retry, cancellation/race/watchdog | Source/test inspection | No named test invokes `AndroidInvocationBridge.invoke` or records `executeAppFunction` calls | ? SKIP — human verification required |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDKI-01 | 14-01, 14-02, 14-06 | Explicit selected portable invocation | NEEDS HUMAN | Wiring exists; exact dispatch has no behavioral test. |
| SDKI-02 | 14-02, 14-06 | Reject unsafe selection before execution | NEEDS HUMAN | Recheck/witness code exists; zero-execution branches untested. |
| SDKI-03 | 14-02, 14-06 | At most once; no alternative/retry/replay/batch | NEEDS HUMAN | One call site/gate exist; no request-count or race test. |
| SDKI-04 | 14-01, 14-02, 14-06 | Closed serializable outcome taxonomy | SATISFIED | Model serialization and representative closed mappings passed. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| `AndroidInvocationBridgeTest.kt` | 26–68 | Claimed bridge regression only calls helper methods/unissued-selection path | ⚠️ Warning | Leaves the required real callback behavior unproved. |
| `AndroidInvocationNoRetryTest.kt` | 11–23 | Claimed no-retry regression only checks mapping helpers | ⚠️ Warning | Cannot detect retry, replay, batching, substitution, or duplicate dispatch. |

No `TBD`, `FIXME`, or `XXX` debt markers were found in the phase implementation/test files. No AAR rewriting/post-processing task or source hook was found.

### Human Verification Required

#### 1. Exact dispatch and identity

**Test:** Discover/select a controllable provider function from a privileged Android 16+ host; invoke it once with canonical portable arguments.
**Expected:** Exactly one provider call for the original selected package/function and a portable terminal outcome.
**Why human:** Current tests never drive the production callback manager or count executions.

#### 2. Rejection and no substitution

**Test:** Make the selection stale, disabled, malformed, or foreign and invoke while observing the original and candidate replacement providers.
**Expected:** Correct local/availability outcome and zero provider calls.
**Why human:** The source branch is present but unexercised.

#### 3. Cancellation and terminal races

**Test:** Cancel the host waiter after dispatch, race duplicate/error callbacks and timeout, then issue one later explicit invocation.
**Expected:** The first call remains single-dispatch, produces one terminal log with only redacted fields if cancelled, and no retry/replay occurs; the later host call is the sole additional dispatch.
**Why human:** No test injects a controllable callback or virtual clock despite the plan requiring it.

### Gaps Summary

No missing implementation artifact or unwired link was established. However, three behavior-dependent roadmap truths remain present-but-unverified: the test suite does not exercise the only platform execute path, exact pre-dispatch rejection, or cancellation/race/timeout state transitions. Under the verification contract these cannot be reported as passed on source presence alone.

---

_Verified: 2026-07-30T07:43:28Z_
_Verifier: the agent (gsd-verifier)_
