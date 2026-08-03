# Phase 19: Exact Invocation Reliability - Research

**Researched:** 2026-08-03
**Domain:** Android API 36/37 App Functions, Kotlin coroutine cancellation, exact discovery-to-dispatch authorization
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Cancellation boundary and terminal winner
- **D-01:** Host cancellation must immediately propagate to the Android platform call. — **Reversibility:** costly — it defines the host-visible cancellation guarantee at the privileged Android boundary.
- **D-02:** The first terminal event wins deterministically when platform response and cancellation race; there is exactly one host outcome.
- **D-03:** Distinguish `CancelledBeforeDispatch` from `CancelledAfterDispatch`; the latter warns that the target may have run. — **Reversibility:** costly — closed outcome codes become public host recovery semantics.
- **D-04:** Any `PreparedInvocation.invoke()` attempt consumes its prepared call, including cancellation before dispatch; reuse requires preparation of a new call.

### Exact-target staleness proof
- **D-05:** Immediately before dispatch, reject on disappearance or any dispatch-relevant metadata/fingerprint change; never substitute a replacement function. — **Reversibility:** costly — weakening the exact-target invariant would change consequential host behavior.
- **D-06:** Return closed `StaleSelection` with rediscovery guidance and no replacement-target details.
- **D-07:** Canonical freshness fingerprint covers package, function ID, schema, enabled state, and platform version/token when available.
- **D-08:** Duplicate or malformed fresh lookup evidence is `StaleSelection`, because exact identity cannot be proven.

### Closed outcomes and diagnostics isolation
- **D-09:** Every failure after dispatch begins remains `UncertainAfterDispatch` with a stable safe code and no retry/replay signal.
- **D-10:** Every post-dispatch terminal result, including `CancelledAfterDispatch`, carries a diagnostic correlation ID.
- **D-11:** Pre-dispatch outcomes give explicit stage-specific recovery guidance (rediscover, fix arguments, or prepare again) and never advise reinvoking a consumed call.
- **D-12:** Diagnostics and terminal-observer failures are fail-open and never alter dispatch or the selected public outcome.

### Evidence and test seams
- **D-13:** Cover all Phase 19 branches through deterministic local/Robolectric tests; defer API-36+ live proof. The release reliability matrix must record that proof as unrun rather than runtime-proven.
- **D-14:** Keep fake clocks, executors, discovery gateways, cancellation signals, callbacks, and race controls internal or test-only; add no public debug/configuration hooks.
- **D-15:** If exact-target proof cannot be established, return closed stale/unavailable state; never automatically rediscover, substitute, or fall back.

### the agent's Discretion
- Exact Kotlin names for cancellation codes, private seams, fingerprint representation, and test fixture design may follow established SDK style while preserving these decisions.

### Deferred Ideas (OUT OF SCOPE)

- API-36+ device/emulator proof is intentionally deferred but must remain visible as an unrun reliability-matrix window.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| RUN-01 | Revalidate the exact originally selected function immediately before confirmed invocation and report staleness without a replacement. | Query only issued identity; require exactly one normalized fresh witness and an equal canonical fingerprint; absence, duplicate, malformed, scope/state mismatch, or unavailable proof does not dispatch. |
| RUN-02 | One confirmed action dispatches at most once; post-dispatch faults are uncertain and never retried/replayed. | One bridge-owned dispatch transition and atomic terminal record; never use terminal result to trigger another execution. |
| RUN-03 | Host cancellation reaches Android while the action has one deterministic terminal treatment. | Install an idempotent cancellation handler on the bridge-owned `CancellationSignal`; separate internal terminal recording from the semantics of a cancelled caller continuation. |
| RUN-04 | Android transport and deterministic controls remain private while evidence is classified honestly. | Keep seams internal/test source; release-AAR/API tests plus a matrix separating local, artifact, and live privileged-runtime proof. |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Android 16+ is the product runtime floor.
- Todo state and invocation history must persist locally; Todo mutations use opaque stable IDs and calendar-only due dates.
- The repository provides the Todo app, not the external Agent.
- This research is part of the GSD planning workflow; direct implementation changes remain outside its scope.
- No project-defined skills are present.

## Summary

Phase 18’s staged authority is the right starting point: `CapabilityRegistry` retains private issued witnesses; `StagedAndroidClient.issuedPrepared()` consumes authority with `AtomicBoolean` before `legacy.invoke`; and `AndroidInvocationCoordinator` is the single pre-dispatch chokepoint. [VERIFIED: codebase grep] The current implementation does **not** yet meet the Phase 19 cancellation decision: `AndroidInvocationBridge` explicitly creates a signal with no host-wait cancellation listener, and the existing test asserts the signal remains uncancelled. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt`]

The important correction to the existing Plan 19-01 wording is semantic, not cosmetic. `suspendCancellableCoroutine` guarantees prompt cancellation: after the host Job is cancelled it will not successfully resume with a normal value, even if a callback resumes it. Thus cancellation delivery to Android and an internal first-terminal record are achievable, but a cancelled caller cannot reliably receive a normal `InvocationOutcome` from the same cancelled suspension. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html] Plan the explicit public observation contract accordingly (for example, a documented cancellation exception plus a separately durable/observable terminal record), or change the public invocation shape through a deliberate contract decision; do not claim a cancellation listener alone delivers `CancelledAfterDispatch` to the cancelled coroutine. This is an unresolved conflict with D-02/D-03 that must be resolved before implementation.

Android API 37 documentation explicitly warns that searched metadata may be stale by execution time; it also separates static metadata from runtime state. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] The current recheck is close but incomplete against D-07: it filters the exact package/function ID, rejects a match count other than one, rejects disabled/scope mismatch, normalizes metadata, and compares the issued fingerprint. It has no platform version/token component, and API 37’s documented current-state API is not used for an explicit runtime-state witness. [VERIFIED: `AppFunctionSdk.kt`] The phase must define a private fingerprint/evidence representation that records which token is unavailable and fails closed when required evidence cannot be formed.

**Primary recommendation:** Amend Plan 19-01 before execution so one internal terminal state owns cancellation, callback, timeout, and synchronous fault races, but tests distinguish (a) Android cancellation-signal delivery and recorded closed terminal state from (b) what a caller whose Job is already cancelled can observe.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Prepared-call consumption | API / SDK host boundary | Android internal | One-shot authority is portable; only a consumed issued witness can enter Android. |
| Exact fresh proof | Android internal | API / SDK host boundary | Android metadata/state are privileged transport evidence and must not leak. |
| Physical execution and cancellation signal | Android platform boundary | Android internal | `AppFunctionManager` owns execution; bridge owns one request and one signal. |
| Terminal arbitration and diagnostics record | Android internal | local storage | Atomic state classifies races; observation/storage is fail-open. |
| Human-visible recovery | API / SDK host boundary | — | Closed portable outcome/recovery language belongs to the host contract. |

## Standard Stack

### Core

| Library / API | Version | Purpose | Why Standard |
|---------------|---------|---------|--------------|
| Android platform App Functions | API 36/37 | Search, current state, execution, `CancellationSignal`, `OutcomeReceiver` | The privileged runtime boundary required by the product. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Kotlin coroutines | project-managed | Suspend bridge and cancellation handling | `suspendCancellableCoroutine` is the existing callback boundary, with documented cancellation rules. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html] |
| Robolectric + JUnit + coroutines test | existing project dependencies | Deterministic branch/race tests | Existing Phase 18/19 Android SDK test infrastructure uses these. [VERIFIED: codebase grep] |

### Supporting

| Library / API | Purpose | When to Use |
|---------------|---------|-------------|
| `CancellationSignal` | Best-effort platform cancellation | Create once per dispatched request; cancel idempotently from the bridge-owned handler. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunction] |
| `AppFunctionManager.searchAppFunctions` / API 37 state calls | Fresh exact evidence | Immediately before dispatch; never use results as a replacement selection. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

**Installation:** None — this phase adds no external package.

## Architecture Patterns

### System Architecture Diagram

```text
PreparedInvocation.invoke()
        |
        v
[consume once] --already consumed--> Local pre-dispatch result
        |
        v
[fresh issued-id lookup + state/token evidence]
   | absent / duplicate / malformed / mismatch
   +------------------------------------------> StaleSelection (zero dispatch)
        |
        v
[single dispatch transition] -> AppFunctionManager.executeAppFunction(request, signal, callback)
        |                                  ^
        | host Job cancellation ------------|  cancel signal exactly once
        v
[atomic terminal record: callback | cancellation | timeout | fault]
        |
        +--> fail-open diagnostic observer with correlation ID after dispatch
        +--> caller-observation policy (must respect prompt cancellation)
```

### Recommended Project Structure

```text
agent-sdk-api/.../InvocationModels.kt             # closed portable outcome/observation contract
agent-sdk-android/.../AppFunctionSdk.kt           # issued witness and exact recheck coordinator
agent-sdk-android/.../AndroidInvocationBridge.kt  # sole dispatch, signal, terminal state
agent-sdk-android/src/test/.../TestInvocationPlatform.kt # internal deterministic controls
agent-sdk-android/src/test/.../AndroidInvocationNoRetryTest.kt # branch and race proof
.planning/phases/19-.../19-RELIABILITY-MATRIX.md  # evidence classification
```

### Pattern 1: Internal terminal record, not continuation state

**What:** Model dispatch state (`not dispatched` / `dispatched`) and one terminal winner in private state. A cancellation handler changes this record and calls `CancellationSignal.cancel()` at most once. Callback, timeout, decode failure, and observer failure cannot trigger another execution.

**When to use:** Every invocation that crosses the non-idempotent Android execution boundary.

**Why:** `invokeOnCancellation` can race callback registration and must use thread-safe external operations; prompt cancellation can suppress a normal continuation resume. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html]

```kotlin
// Source: Kotlin coroutine cancellation docs; adapt behind AndroidInvocationBridge only.
continuation.invokeOnCancellation {
    signal.cancel() // bridge guard makes this idempotent
    terminalGate.tryWin(cancelledAfterDispatch())
}
```

### Pattern 2: Exact proof is identity-scoped and fail-closed

**What:** Fresh lookup is constrained to issued `(packageName, functionId)`. Normalize exactly one matching metadata item, retrieve/validate current state where the platform exposes it, then compare a complete canonical witness. Do not retain or dispatch the fresh metadata as a new user choice.

**When to use:** Immediately before the sole physical request.

**Current code gap:** `ExactRecheck.Confirmed` presently carries raw fresh metadata and compares only `FunctionDescriptor.fingerprint`; map duplicate/malformed/no-token cases to the locked stale result rather than the generic `SELECTION_UNAVAILABLE`. [VERIFIED: `AppFunctionSdk.kt`; `CanonicalFingerprint.kt`]

### Anti-Patterns to Avoid

- **Continuation-as-terminal-gate:** `continuation.isActive` and `resume` do not provide a host-visible first-result guarantee after Job cancellation; use a separate atomic state record. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html]
- **Fresh-search substitution:** Never dispatch a different matching descriptor or a newly discovered package function; fresh evidence proves only the issued identity.
- **Metadata-only state claim on API 37:** Search metadata can be stale; include current state/token evidence or classify the proof unavailable/stale. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]
- **Promoting local tests to runtime proof:** Robolectric proves the bridge model, not a live privileged App Functions service.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Android cancellation transport | Custom binder cancellation | `CancellationSignal` passed to `executeAppFunction` | It is the platform’s cancellation mechanism. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunction] |
| Callback suspension | Ad-hoc blocking wait | `suspendCancellableCoroutine` plus private atomic state | Correct cancellation registration has documented concurrency requirements. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html] |
| Discovery-to-execute freshness | Timer/TTL heuristic | Immediate exact lookup plus state/token witness | Android documents that metadata can change between search and execute. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

**Key insight:** Platform cancellation is best-effort execution control, while terminal outcome classification is SDK state management; they must be designed as two linked but separate concerns.

## Common Pitfalls

### Pitfall 1: Treating coroutine cancellation as a normal result

**What goes wrong:** The host cancels a Job, the bridge calls `resume(CancelledAfterDispatch)`, and tests/production observe `CancellationException` instead of the closed value.

**Why it happens:** Prompt cancellation prevents successful continuation resume after Job cancellation. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html]

**How to avoid:** Decide and test the observation surface explicitly: cancelled caller receives cancellation while internal/durable observation records one closed outcome, or introduce an approved independently observable receipt. Do not promise both on the existing suspend return path.

### Pitfall 2: Incomplete exact fingerprint

**What goes wrong:** A package/function ID is unchanged but schema, enabled state, scope, or platform state changes; execution proceeds based on an old selection.

**How to avoid:** Canonicalize identity, scope, enabled state, schema/metadata, and available platform version/token; treat missing, duplicate, malformed, or inconsistent fresh evidence as `StaleSelection`. The existing descriptor hash includes contract fields but no platform version/token. [VERIFIED: `CanonicalFingerprint.kt`; `AndroidMetadataNormalizer.kt`]

### Pitfall 3: Wrong stale mapping

**What goes wrong:** Disappearance, duplicate, malformed normalization, or mismatch returns generic `SELECTION_UNAVAILABLE`/availability, losing the locked rediscovery semantics.

**How to avoid:** Define an evidence-class mapping before coding: proof-not-established => `StaleSelection`; environment/platform/package access unavailable => closed unavailable/policy outcome; no branch starts dispatch. Existing code maps non-single/mismatch to `SELECTION_UNAVAILABLE`. [VERIFIED: `AppFunctionSdk.kt`]

### Pitfall 4: Overstated evidence

**What goes wrong:** A Robolectric fake accepts signal cancellation, so documentation claims Android runtime cancellation is proven.

**How to avoid:** Matrix rows are `LOCAL-PROVEN`, `ARTIFACT-PROVEN`, and `UNRUN — NOT RUNTIME-PROVEN`; only API-36+/privileged live evidence can advance the last row.

## Code Examples

### Exact recheck classification

```kotlin
// Internal coordinator policy; no fresh candidate becomes a replacement selection.
when (val evidence = discovery.recheckIssued(selection)) {
    is ExactEvidence.Proven -> bridge.dispatch(evidence.rawMetadata)
    ExactEvidence.Missing,
    ExactEvidence.Duplicate,
    ExactEvidence.Malformed,
    ExactEvidence.FingerprintMismatch -> staleSelection()
    is ExactEvidence.Unavailable -> unavailable(evidence.code)
}
```

### Required deterministic test matrix

```kotlin
// Tests own callback ordering and the signal; public factory signatures do not.
assertEquals(1, platform.calls)
hostJob.cancel()
assertTrue(platform.signal!!.isCanceled)
assertEquals(1, platform.calls)
assertEquals(1, terminalRecords.size) // even if the cancelled host cannot await it
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Treat discovery metadata as enough to execute | Recheck immediately before execution; API 37 documents separate current state and warns search can be stale | API 37 platform API | Exactness must include current evidence, not a discovery TTL. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Rely on a cancellable continuation to select terminal outcome | Atomic bridge state plus cancellation handler | Current coroutine semantics | Cancellation delivery and caller-observation semantics must be independently tested. [CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html] |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A platform version/token, if exposed by the project’s concrete API 36/37 build surface, can be incorporated without public API leakage. The official reference checked establishes distinct state APIs but not a specific token field used by this project. | Architecture Patterns | Fingerprint design may need to represent absence rather than compare a token. |
| A2 | An independently observable terminal receipt/history is an acceptable way to reconcile D-02/D-03 with coroutine cancellation, if the user wants a normal closed result after cancellation. | Summary | This changes/clarifies the public observation contract and requires a decision. |

## Open Questions

1. **What exactly is the post-cancellation host observation contract?**
   - What we know: Android cancellation can be delivered; Kotlin cancelled continuations cannot reliably return a normal result.
   - What's unclear: Whether D-02/D-03 mean an internal/durable terminal result, a result to a non-cancelled observer, or a new public receipt.
   - Recommendation: Block Plan 19-01 implementation until the plan specifies one of those meanings and updates its must-have/test wording.

2. **Which API 37 state/version fields are canonical dispatch proof in this build?**
   - What we know: current code checks metadata normalization, enablement, global scope, and a descriptor fingerprint; official docs distinguish metadata and runtime state.
   - What's unclear: exact availability and semantics of an SDK-accessible version/token for the current compiled artifacts.
   - Recommendation: Add a Wave 0 compile/API-reference probe; absence must be represented as unavailable evidence, never silently omitted where D-07 requires it.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK | Gradle/unit tests | ✓ | 21.0.12 | Project toolchain selects compatible JDK as configured |
| Gradle wrapper | Unit/release checks | ✗ in sandbox | Wrapper lock under `~/.gradle` is not writable | Run with approved host Gradle access |
| Android `adb` | Deferred live evidence | ✓ | installed | No substitute for live API-36+ privileged proof |
| API-36+ emulator/device with required privilege | Runtime evidence | ✗ / not confirmed | — | Remains explicitly UNRUN |

**Missing dependencies with no fallback:** qualifying API-36+ privileged runtime target for live proof.

**Missing dependencies with fallback:** sandbox Gradle wrapper lock; use approved host execution for local tests.

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4 + Robolectric + `kotlinx-coroutines-test` |
| Config file | module Gradle files / version catalog |
| Quick run command | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| RUN-01 | Exact issued identity recheck rejects all unprovable evidence with zero calls | Robolectric/unit | focused Android SDK test command | ❌ Wave 0 expansion |
| RUN-02 | One dispatch/first terminal gate/no retry | Robolectric/unit | `AndroidInvocationNoRetryTest` | ✅ |
| RUN-03 | Signal cancellation delivered; caller cancellation vs recorded terminal semantics | Robolectric/unit | focused Android SDK test command | ❌ Wave 0 expansion |
| RUN-04 | Private seams and evidence classification | API/release artifact + doc check | `:agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` | ✅ / matrix ❌ |

### Sampling Rate

- **Per task commit:** focused test command plus `git diff --check`
- **Per wave merge:** full suite command
- **Phase gate:** full suite green; live row remains UNRUN until executed on qualifying target

### Wave 0 Gaps

- [ ] Deterministic cancellation test that asserts signal delivery and distinguishes it from cancelled caller result delivery.
- [ ] Exact-evidence fixtures for absent, duplicate, malformed, scope/state mismatch, and token unavailable/change.
- [ ] Compile/API probe for API 37 state/version-token availability.
- [ ] `19-RELIABILITY-MATRIX.md` with unrun live-runtime row.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No authentication is introduced. |
| V3 Session Management | no | Prepared authority is a local capability, not an authenticated session. |
| V4 Access Control | yes | Preserve Android App Function permission/policy outcomes; never substitute target. |
| V5 Input Validation | yes | Reuse preflight/schema validation before dispatch. |
| V6 Cryptography | limited | Reuse SHA-256 canonical fingerprint; do not invent a custom cryptographic protocol. |

### Known Threat Patterns for Android App Functions

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| TOCTOU metadata/state change | Tampering / elevation | Immediate issued-identity recheck and fail-closed stale result. |
| Duplicate/malformed search evidence | Tampering | Require exactly one normalized witness; zero dispatch otherwise. |
| Cancellation/callback race causes replay | Tampering | One dispatch transition and atomic first-terminal record; no retry/replay path. |
| Internal transport seam leaks into host API | Information disclosure / elevation | Internal visibility plus source/release-AAR boundary tests. |

## Sources

### Primary (MEDIUM confidence)
- [Android AppFunctionManager reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — API 37 metadata can be stale; discovery/state/execution APIs and permission boundary.
- [Android AppFunction provider reference](https://developer.android.com/reference/android/app/appfunctions/AppFunction) — provider receives `CancellationSignal`; callback must be called exactly once.
- [Android AppFunctionException reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionException.html) — `ERROR_CANCELLED` and request/runtime failure classifications.
- [Kotlin suspendCancellableCoroutine reference](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html) — prompt cancellation and concurrent cancellation-handler constraint.

### Secondary (MEDIUM confidence)
- Project source: `AppFunctionSdk.kt`, `AndroidInvocationBridge.kt`, `CapabilityRegistry.kt`, `CanonicalFingerprint.kt`, and Phase 18 summaries — current seams and gaps. [VERIFIED: codebase grep]

### Tertiary (LOW confidence)
- None.

## Metadata

**Confidence breakdown:**
- Standard stack: MEDIUM — official documentation was consulted through official-source search after Context7 CLI was unavailable.
- Architecture: MEDIUM — grounded in current source and official cancellation/freshness rules; API-37 token details remain open.
- Pitfalls: HIGH — current code directly demonstrates the cancellation listener absence and generic stale mapping; coroutine cancellation behavior is documented.

**Research date:** 2026-08-03  
**Valid until:** 2026-08-10 — App Functions remains a fast-moving Android API surface.
