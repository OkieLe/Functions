# Phase 19: Exact Invocation Reliability - Research

**Researched:** 2026-08-03  
**Domain:** Android App Functions exact execution, coroutine cancellation, and deterministic terminal outcomes  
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
| RUN-01 | Revalidate the exact originally selected function immediately before confirmed invocation and report staleness without a replacement. | Recheck only the issued `(packageName, functionId)`; require one fresh normalized witness whose canonical dispatch fingerprint equals the issued fingerprint, otherwise produce closed stale/unavailable before any request. [VERIFIED: `AppFunctionSdk.kt`; `CapabilityRegistry.kt`; CONTEXT.md] |
| RUN-02 | One confirmed host action causes at most one dispatch; post-dispatch failure is uncertainty, never retry/replay. | Preserve prepared-call CAS consumption and the bridge terminal CAS; define the dispatch boundary before the sole `executeAppFunction` call and map every later throwable/lost completion/cancellation state without making a second call. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt`; CONTEXT.md] |
| RUN-03 | Host coroutine cancellation reaches Android while retaining one deterministic terminal result. | Install the host cancellation listener on the bridge-owned `CancellationSignal`, then route cancellation, callback, synchronous throw, and watchdog through one internal first-winner gate that selects a closed outcome. [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] [VERIFIED: CONTEXT.md] |
| RUN-04 | Android permissions, metadata witnesses, callbacks, and transport stay behind private testable seams. | Extend only `internal` Android dependencies/bridge test overloads and test-source fakes; keep `AppFunctionSdkClient`, capability handles, and outcomes Android-free. [VERIFIED: `AppFunctionSdk.kt`; `AndroidInvocationBridge.kt`; `TestInvocationPlatform.kt`; `ApiBoundaryTest.kt] |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Android 16+ is the product runtime floor. [VERIFIED: `AGENTS.md`]
- Todo state and invocation history persist locally, while existing Todo mutations use opaque stable IDs and calendar-only due dates. [VERIFIED: `AGENTS.md`]
- This repository is the provider Todo app boundary, not the external Agent. [VERIFIED: `AGENTS.md`]
- Project workflow requires planning/execution through a GSD command; this artifact is the Phase 19 planning input. [VERIFIED: `AGENTS.md`]
- No project-defined skills are present. [VERIFIED: `AGENTS.md`; project skills discovery]

## Summary

Phase 19 is a reliability refinement of the Phase 18 staged authority path, not a new discovery or dispatch API. `PreparedInvocation.invoke()` already consumes its authority with an `AtomicBoolean` before calling the Android client. The Android client already has one coordinator that rechecks then dispatches, and one bridge that owns the only direct `AppFunctionManager.executeAppFunction` call. Preserve those chokepoints; make them prove the stronger Phase 19 contract. [VERIFIED: `AppFunctionSdk.kt`; `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt]

The immediate defect is deliberate legacy behavior: the bridge comments that its `CancellationSignal` has no host-wait cancellation listener, and its `suspendCancellableCoroutine` waiter becomes cancelled rather than receiving an `InvocationOutcome`. That contradicts D-01 through D-03. Android's callback API explicitly accepts a `CancellationSignal` used to cancel execution; Kotlin documents that cancellation and `resume` race asynchronously. The implementation must therefore treat cancellation as an explicit terminal contender and retain a bridge-owned atomic winner, rather than relying on continuation activity as the outcome policy. [VERIFIED: `AndroidInvocationBridge.kt`] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt]

**Primary recommendation:** Keep exact recheck and dispatch in their current private Android chokepoints, replace ambiguous local recheck rejection with a closed stale result, and implement an invocation-owned cancellation/terminal state machine whose first event yields exactly one Android-free outcome while cancelling the one platform signal at most once.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|--------------|----------------|-----------|
| Prepared-call consumption | SDK API capability | Android adapter | The public authority is consumed before any Android work; an Android callback cannot reopen it. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md] |
| Exact freshness witness | Android adapter | Android platform service | Package visibility, platform search, enabled status, scopes, metadata, and any platform token are Android-owned facts. [VERIFIED: `AppFunctionSdk.kt`] |
| Canonical fingerprint comparison | Android adapter | SDK API model | The adapter normalizes fresh Android metadata, while the portable descriptor supplies the issued contract fingerprint. [VERIFIED: `AndroidMetadataNormalizer.kt`; `MetadataNodes.kt`; `AppFunctionSdk.kt`] |
| One physical execution and cancellation signal | Android adapter | Android platform service | Only the private bridge constructs the request, supplies the `CancellationSignal`, and calls the platform once. [VERIFIED: `AndroidInvocationBridge.kt`] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] |
| Closed terminal outcome and recovery text | SDK API module | Android adapter | Hosts receive portable sealed values; Android callbacks, exceptions, and metadata never cross the public boundary. [VERIFIED: `InvocationModels.kt`; `ApiBoundaryTest.kt`; CONTEXT.md] |
| Race controls and observation | Internal/test tier | Android adapter | Fake executors, callbacks, clocks, schedulers, and terminal observers are necessary for deterministic proof but must remain `internal` or test-source-only. [VERIFIED: `AndroidInvocationBridge.kt`; `TestInvocationPlatform.kt`; CONTEXT.md] |

## Standard Stack

### Core

| Library / tool | Version | Purpose | Why standard |
|----------------|---------|---------|--------------|
| Existing `:agent-sdk-api` portable outcome contract | Kotlin 2.2.10 / project baseline | Closed cancellation, stale, and uncertainty outcomes | Existing sealed `InvocationOutcome` keeps Android transport out of host code; extend the existing algebra rather than adding a parallel result type. [VERIFIED: `InvocationModels.kt`; `gradle/libs.versions.toml`] |
| Android platform `AppFunctionManager` callback API | API 36+ | Exact request dispatch with a supplied cancellation signal | The direct API takes the request, executor, `CancellationSignal`, and `OutcomeReceiver`; it is the existing sole production dispatch boundary. [VERIFIED: `AndroidInvocationBridge.kt`] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] |
| Existing Jetpack App Functions and normalizer | `1.0.0-alpha10` / project lock | Discover and normalize fresh metadata before platform dispatch | Current code already converts Jetpack metadata into the portable descriptor fingerprint. [VERIFIED: `gradle/libs.versions.toml`; `AndroidMetadataNormalizer.kt`; `AppFunctionSdk.kt`] |
| Kotlin coroutines plus JDK atomics | coroutines `1.10.2` / JDK 17 | Host suspension, cancellation listener, and first-terminal-wins synchronization | Coroutines cancellation races with callback resume; `AtomicBoolean` is already the bridge and prepared-call synchronization convention. [VERIFIED: `gradle/libs.versions.toml`; `AndroidInvocationBridge.kt`; `AppFunctionSdk.kt`] [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] |

### Supporting

| Library / tool | Version | Purpose | When to use |
|----------------|---------|---------|-------------|
| Existing `AndroidArgumentEncoder` / `AndroidResultDecoder` | project internal | Encode one request and decode only a winning success callback | Retain the established preflight/response behavior; do not write parallel transport conversion. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidArgumentEncoder.kt`] |
| Existing `TestInvocationPlatform`, virtual scheduler, and clock | test source / internal | Deterministic stale evidence, held callback, cancellation, watchdog, and ordering tests | Add race controls only here or through existing `internal` bridge parameters. [VERIFIED: `TestInvocationPlatform.kt`; `AndroidInvocationNoRetryTest.kt`] |
| JUnit 4 + Robolectric + `kotlinx-coroutines-test` | existing project test stack | Local deterministic Android-boundary coverage | The current invocation tests are Robolectric API-36 unit tests and use `runTest`/virtual controls. [VERIFIED: `AndroidInvocationBridgeTest.kt`; `AndroidInvocationNoRetryTest.kt`; `agent-sdk-android/build.gradle.kts`] |

### Alternatives Considered

| Instead of | Could use | Tradeoff |
|------------|-----------|----------|
| Invocation-owned first-terminal gate | Let `suspendCancellableCoroutine` cancellation throw and let a late callback merely log | Reject: it preserves Phase 14's cancelled-wait behavior and cannot meet D-02/D-03's single closed host outcome. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt`; CONTEXT.md] |
| Fresh exact witness comparison | Fresh discovery followed by a new matching selection | Reject: fresh discovery can observe a plausible replacement; D-05/D-15 forbid replacement, fallback, and automatic rediscovery. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md] |
| Internal injected seam | Public callback/cancellation configuration API | Reject: D-14 prohibits public debug/configuration hooks and RUN-04 prohibits transport leakage. [VERIFIED: CONTEXT.md; `AppFunctionSdk.kt`] |

**Installation:** No external package is required or recommended for Phase 19. [VERIFIED: `gradle/libs.versions.toml`; existing module build files]

## Package Legitimacy Audit

No external package installation is recommended, so a package-legitimacy gate is not applicable. [VERIFIED: Standard Stack]

## Architecture Patterns

### System Architecture Diagram

```text
Host calls PreparedInvocation.invoke()
        |
        v
atomic consume prepared authority ----already consumed----> PreparedCallUnavailable / prepare again
        |
        v
private witness lookup + portable preflight ----failure----> pre-dispatch closed recovery outcome
        |
        v
exact fresh lookup for issued package + function only
        |-- absent / duplicate / malformed / fingerprint differs --> StaleSelection / rediscover
        |-- unavailable / disabled / permission -----------------> closed availability outcome
        v
construct one request; dispatch boundary crosses
        |
        v
private bridge creates one CancellationSignal + first-terminal gate
        |------------------------- callback success/error ---------|
        |------------------------- host cancellation -> signal.cancel()|
        |------------------------- watchdog / callback exception ---|
        v
winner normalizes exactly one Android-free terminal outcome
        |-- cancellation before crossing --> CancelledBeforeDispatch
        |-- cancellation after crossing  --> CancelledAfterDispatch + correlation ID
        |-- any other post-dispatch loss --> UncertainAfterDispatch + correlation ID
        v
best-effort terminal observer (cannot change the selected outcome)
```

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/
├── InvocationModels.kt                # add closed stale/cancellation codes and recovery-safe variants
└── CapabilityModels.kt                # retain opaque PreparedInvocation contract

agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/
├── AppFunctionSdk.kt                  # coordinator, exact recheck, private dependency contract
└── internal/
    ├── AndroidInvocationBridge.kt      # sole request/cancellation/terminal-winner boundary
    └── CapabilityRegistry.kt           # issued raw-metadata witness only

agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/
├── TestInvocationPlatform.kt           # internal held-callback, signal and lookup controls
├── AndroidInvocationNoRetryTest.kt     # deterministic cancellation/race/replay proof
└── AndroidInvocationBridgeTest.kt      # exact stale and private-boundary integration proof

.planning/phases/19-exact-invocation-reliability/
└── 19-RELIABILITY-MATRIX.md            # classify local proof versus unrun API-36+ live proof
```

### Pattern 1: Fresh evidence is a proof, not a replacement candidate

**What:** Record one canonical issued fingerprint at discovery. Immediately before dispatch, query only the issued package/function, reject when the result count is not exactly one, normalize the sole raw result, and compare every dispatch-relevant field. A fresh result is authorization evidence only if it is exactly the original target; it is never a descriptor to substitute. [VERIFIED: `CapabilityRegistry.kt`; `AppFunctionSdk.kt`; CONTEXT.md]

**When to use:** Every consumed prepared call after preflight and before constructing the one platform request. Scope/token availability must be handled conservatively: missing, duplicate, malformed, or unavailable evidence cannot prove identity. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md]

**Implementation guidance:** Change `ExactRecheck.LocalRejection` into a closed internal result that preserves only whether the externally visible mapping is `StaleSelection` or an availability condition. Expand fingerprint input deliberately to include package, function ID, enabled state, normalized schema/metadata, and platform version/token when the platform exposes it. Do not compare display-only application text. [VERIFIED: `MetadataNodes.kt`; `AppFunctionSdk.kt`; CONTEXT.md]

### Pattern 2: State machine around one irreversible boundary

**What:** Model execution as `PRE_DISPATCH` then `DISPATCHED`, with one atomic terminal state. The transition to `DISPATCHED` occurs immediately before the sole executor/platform call. Cancellation that wins before that transition maps to a pre-dispatch cancelled outcome; cancellation that wins after maps to the public post-dispatch cancellation outcome with a correlation ID. Callback success/error, timeout, and post-dispatch exception also compete for the same terminal state. [VERIFIED: `AndroidInvocationBridge.kt`; CONTEXT.md]

**When to use:** Only inside the private bridge/coordinator. `PreparedInvocation` remains consumed before entering the state machine regardless of which pre-dispatch event wins. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md]

**Example:**

```kotlin
// Source: locked D-01..D-12 plus existing AndroidInvocationBridge terminal CAS pattern.
// Names are illustrative; keep this implementation private/internal.
val terminal = AtomicReference<BridgeTerminal?>(null)
val dispatched = AtomicBoolean(false)
val signal = CancellationSignal()

fun finish(candidate: BridgeTerminal) {
    if (!terminal.compareAndSet(null, candidate)) return
    observerSafely(candidate.outcome) // fail-open
    resumeOneOutcome(candidate.outcome)
}

continuation.invokeOnCancellation {
    signal.cancel() // D-01: propagate immediately and idempotently
    finish(if (dispatched.get()) cancelledAfterDispatch() else cancelledBeforeDispatch())
}

dispatched.set(true)
executor.execute(request, signal, receiverThatCalls(::finish)) // only site
```

The planner must ensure the continuation strategy actually returns the selected closed outcome under the public contract rather than allowing Kotlin cancellation to bypass it. Kotlin's cancellation/resume machinery already has an asynchronous race; the bridge's state machine is the authoritative business-level winner. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] [VERIFIED: CONTEXT.md]

### Pattern 3: Fail-open observation after outcome selection

**What:** Generate/carry a correlation ID for every post-dispatch terminal value, select the public value first, then call the observer in `try/catch`. Observer failure, serialization failure, or diagnostics queue failure must not re-open the gate, alter dispatch, or replace the chosen outcome. [VERIFIED: `AndroidInvocationBridge.kt`; `AppFunctionSdk.kt`; CONTEXT.md]

**When to use:** Every dispatch-crossed terminal state, including cancellation after dispatch, timeout, decode failure, and callback error. [VERIFIED: CONTEXT.md]

### Anti-Patterns to Avoid

- **Using `continuation.isActive` as the terminal policy:** It decides delivery mechanics, not D-02's host-visible first-terminal outcome. Route all contenders through the bridge gate. [VERIFIED: `AndroidInvocationBridge.kt`; CONTEXT.md]
- **Cancelling then retrying/rechecking:** Cancellation does not create a new prepared authority and any post-dispatch state may have mutated the provider. [VERIFIED: CONTEXT.md]
- **Treating `LocalRejection(SELECTION_UNAVAILABLE)` as a stale result:** It hides rediscovery guidance and fails D-06. [VERIFIED: `InvocationModels.kt`; CONTEXT.md]
- **Fingerprinting only ID/package:** Schema, enabled state, scope, and platform version/token evidence can be dispatch-relevant; incomplete proof must fail closed. [VERIFIED: `MetadataNodes.kt`; CONTEXT.md]
- **Exporting fake manager/callback/signal controls:** Tests need them, hosts do not. Keep them test-source/internal as the existing `TestInvocationPlatform` pattern does. [VERIFIED: `TestInvocationPlatform.kt`; CONTEXT.md]
- **Recording a local/Robolectric result as platform-runtime proof:** D-13 explicitly requires API-36+ evidence to remain unrun until a qualifying target executes it. [VERIFIED: CONTEXT.md; `.planning/WINDOWS.md`]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Canonical function fingerprint | A second ad-hoc JSON/hash representation in the bridge | Existing `FunctionDescriptor.fromContract` fingerprint/normalization path, extended only with locked dispatch-relevant evidence | One canonical value prevents discovery and recheck comparison drift. [VERIFIED: `MetadataNodes.kt`; `AndroidMetadataNormalizer.kt`; `AppFunctionSdk.kt`; CONTEXT.md] |
| Argument validation and encoding | A cancellation-specific argument encoder | Existing `ValueSchemaValidator` and `AndroidArgumentEncoder` before dispatch | Reuse the already tested portable/transport boundary and preserve zero-dispatch rejection. [VERIFIED: `AppFunctionSdk.kt`; `AndroidInvocationBridge.kt`] |
| Platform invocation | A second manager call or background replay worker | The existing sole `AndroidInvocationBridge` execution site | A second route breaks at-most-once reasoning. [VERIFIED: `AndroidInvocationBridge.kt`; CONTEXT.md] |
| Race/test scheduler | Sleep-based cancellation tests | Existing internal executor/callback/clock/scheduler seam | Deterministic ordering proves the branch matrix without real-time flakiness. [VERIFIED: `TestInvocationPlatform.kt`; `AndroidInvocationNoRetryTest.kt`] |
| Diagnostics failure handling | A new retrying diagnostics channel | Existing fail-open terminal observer pattern | Diagnostics are observational under D-12 and cannot affect invocation. [VERIFIED: `AndroidInvocationBridge.kt`; CONTEXT.md] |

**Key insight:** One atomic prepared-call consumption gate proves authority lifetime; one atomic bridge terminal gate proves outcome lifetime. Neither substitutes for the other, and neither authorizes a second dispatch.

## Common Pitfalls

### Pitfall 1: Cancellation happens between recheck and the platform call

**What goes wrong:** The signal is cancelled but the code still crosses the dispatch boundary, or it reports `CancelledBeforeDispatch` after a real platform call began.  
**Why it happens:** A boolean checked before `execute()` is not an atomic boundary with cancellation.  
**How to avoid:** Define and test an explicit transition owned by the same state machine that selects the terminal winner; cancellation and dispatch must have deterministic ordering controls in the fake executor/gateway.  
**Warning signs:** A test can observe `platform.calls == 1` together with a before-dispatch cancellation outcome. [VERIFIED: CONTEXT.md; `TestInvocationPlatform.kt`]

### Pitfall 2: Fresh lookup returns an ID match with changed metadata

**What goes wrong:** The SDK dispatches a function whose schema, enabled state, scope, or platform token changed after host confirmation.  
**Why it happens:** Identity-only comparison treats a discovered display descriptor as durable authority.  
**How to avoid:** Compare the complete canonical dispatch fingerprint and fail closed for absent/duplicate/malformed evidence.  
**Warning signs:** Tests cover disappearance but not each fingerprint component, duplicates, malformed normalization, or a version/token change. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md]

### Pitfall 3: Host cancellation loses the selected outcome

**What goes wrong:** The continuation throws `CancellationException` while callback/timeout later writes a different diagnostic result, so there is no single host outcome.  
**Why it happens:** `suspendCancellableCoroutine` is designed for prompt cancellation and callbacks can race with resume.  
**How to avoid:** Design the bridge's waiting/return strategy around the locked closed-outcome contract; test cancellation-first, callback-first, and simultaneous ordering without relying only on `isActive`.  
**Warning signs:** Tests assert only that the signal was cancelled or that the coroutine is cancelled, not the exact returned sealed outcome and one observer event. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] [VERIFIED: CONTEXT.md]

### Pitfall 4: Post-dispatch cancellation is mistaken for safe retry

**What goes wrong:** A host gets advice to invoke again after cancellation although the provider could have run.  
**Why it happens:** A cancellation signal requests cancellation; it cannot retrospectively prove no provider side effect.  
**How to avoid:** Make `CancelledAfterDispatch` an uncertainty-family outcome with a correlation ID and explicit no-replay recovery text.  
**Warning signs:** It lacks a correlation ID, shares pre-dispatch recovery wording, or is mapped to `PreparedCallUnavailable` without uncertainty. [VERIFIED: CONTEXT.md]

### Pitfall 5: Test seams become host API

**What goes wrong:** A public factory accepts fake callbacks, signal policy, executor, or discovery provider and leaks Android transport/control to consumers.  
**Why it happens:** Deterministic races are hard to test through production services.  
**How to avoid:** Expand the existing `internal` overload/dependency pattern and test-source `TestInvocationPlatform`; add API boundary checks for no exported Android controls.  
**Warning signs:** A public `AppFunctionSdk.create` overload gains a test dependency, `CancellationSignal`, `OutcomeReceiver`, `Context` callback, or raw metadata parameter. [VERIFIED: `AppFunctionSdk.kt`; `TestInvocationPlatform.kt`; CONTEXT.md]

## Code Examples

### Exact recheck outcome mapping

```kotlin
// Source: existing AndroidDiscoverySupport.recheckExact and locked D-05..D-08.
val evidence = recheckOnly(selection.packageName, selection.functionId)
return when {
    evidence.count != 1 -> staleSelection()
    evidence.normalized == null -> staleSelection()
    evidence.normalized.fingerprint != selection.fingerprint -> staleSelection()
    !evidence.normalized.enabled -> targetDisabled()
    else -> dispatchExactlyOnce(evidence.rawMetadata)
}
```

### Deterministic race fixture

```kotlin
// Source: existing TestInvocationPlatform/TestTerminalScheduler pattern.
val platform = TestInvocationPlatform().apply { holdDispatchBeforePlatformCall = true }
val invocation = async { prepared.invoke() }
platform.cancelHostFirst()       // controlled contender one
platform.releasePlatformCall()   // controlled contender two
assertEquals(CancelledBeforeDispatch, invocation.await())
assertEquals(0, platform.calls)
assertEquals(1, platform.signalCancelCalls)
```

The fixture members above are illustrative names; they must remain internal/test-only and preserve the existing production factory path. [VERIFIED: `TestInvocationPlatform.kt`; CONTEXT.md]

## State of the Art

| Old Approach | Current Phase 19 Approach | When Changed | Impact |
|--------------|---------------------------|--------------|--------|
| Phase 14 bridge intentionally left the platform signal active after a host waiter cancelled and logged a redacted eventual terminal result. | Propagate host cancellation to the platform signal and select one explicit closed cancellation outcome through the terminal gate. | Phase 19 locked D-01 through D-03. | Changes public recovery semantics; requires focused race tests and a reviewed public-code addition. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt`; CONTEXT.md] |
| `ExactRecheck.LocalRejection` maps to `SELECTION_UNAVAILABLE`. | Map failed exact proof to closed stale selection with rediscovery guidance, reserving availability for actual platform/package/policy facts. | Phase 19 D-05 through D-08. | Hosts can distinguish stale confirmation from generic unavailability without replacement details. [VERIFIED: `AppFunctionSdk.kt`; `InvocationModels.kt`; CONTEXT.md] |

**Deprecated/outdated:**

- The comment and test expectation that a cancelled wait must leave the platform `CancellationSignal` active are superseded by D-01. Remove/update them with the new deterministic terminal proof. [VERIFIED: `AndroidInvocationBridge.kt`; `AndroidInvocationNoRetryTest.kt`; CONTEXT.md]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A single `AtomicReference`/CAS terminal-state representation will fit the existing Kotlin/Android coding style without a separate synchronization abstraction. | Architecture Patterns | Low; planner may select an equivalent private atomic state implementation. [ASSUMED] |
| A2 | Platform version/token evidence can be extracted on every relevant API level rather than only being absent and conservatively treated as unavailable. | Exact recheck | Medium; planner must inspect API 36/37 metadata surface and implement availability-aware fingerprinting. [ASSUMED] |
| A3 | The public suspend contract can return a closed cancellation outcome after the caller requests coroutine cancellation without an incompatible host-API redesign. | Terminal state machine | High; planner must prove the chosen coroutine waiting strategy with compile-time/public-contract and deterministic tests before adopting it. [ASSUMED] |

## Open Questions

1. **How will the public suspend method deliver a selected closed cancellation outcome after its parent job is cancelled?**
   - What we know: Current `suspendCancellableCoroutine` cancellation throws to the host, while D-02/D-03 require one deterministic host outcome. [VERIFIED: `AndroidInvocationBridge.kt`; CONTEXT.md]
   - What's unclear: Whether the intended API masks cancellation after signalling Android, or Phase 19 introduces an invocation-owned child/job/await strategy that preserves structured concurrency.
   - Recommendation: Make this the first planner implementation checkpoint and write RED tests for cancellation-before-dispatch, cancellation-after-dispatch, callback-first, and callback/cancellation tie ordering before production changes. [ASSUMED]

2. **What exact platform API 36/37 field supplies the optional version/token fingerprint component?**
   - What we know: Current code fingerprints normalized metadata and conditionally queries platform scopes on API 37. [VERIFIED: `AppFunctionSdk.kt`; `MetadataNodes.kt`]
   - What's unclear: Availability and stable meaning of a revision/version/token across API 36 and 37.
   - Recommendation: Use an explicit optional token component with absence encoded canonically; treat malformed fresh evidence as stale rather than inventing a token. [ASSUMED]

3. **What is the precise cancellation code/variant shape?**
   - What we know: D-03 requires distinct before/after dispatch recovery semantics and D-10 requires a correlation ID after dispatch. [VERIFIED: CONTEXT.md]
   - What's unclear: Whether they are two `InvocationOutcome` subclasses or codes within a cancellation/uncertainty family.
   - Recommendation: Choose the smallest extension of the existing sealed algebra that permits exhaustive host handling, static messages, and serialization tests; update ABI baseline only if public surface changes. [ASSUMED]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK / Gradle project toolchain | Kotlin compile and unit tests | Partially probed | Gradle wrapper access is blocked by sandbox lock-file permissions | Use approved Gradle execution during implementation; no source-level fallback. [VERIFIED: local probe] |
| Robolectric/local Android unit dependencies | Deterministic Phase 19 branch matrix | Available in existing project configuration | Existing module test stack | Run `:agent-sdk-android:testDebugUnitTest`; no new dependency. [VERIFIED: `agent-sdk-android/build.gradle.kts`; existing tests] |
| API-36+ emulator or device | Live Android App Functions cancellation/exactness proof | ✗ | `adb` is installed but its daemon cannot start in this sandbox; existing Windows ledger also records no qualifying API-36 target. | D-13 requires an explicit **unrun** matrix row; do not claim a local substitute. [VERIFIED: local `adb` probe; `.planning/WINDOWS.md`; CONTEXT.md] |

**Missing dependencies with no fallback:** A qualifying API-36+ target for privileged runtime proof; it is intentionally deferred by D-13 and must remain unrun, not omitted. [VERIFIED: CONTEXT.md; `.planning/WINDOWS.md`]

**Missing dependencies with fallback:** Gradle cache/lock access from this sandbox; run the established test commands with approved local-cache access during execution. [VERIFIED: local Gradle probe]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | Kotlin/JUnit 4 + Robolectric API 36 + `kotlinx-coroutines-test`. [VERIFIED: `AndroidInvocationBridgeTest.kt`; `AndroidInvocationNoRetryTest.kt`; `gradle/libs.versions.toml`] |
| Config file | Gradle module build scripts; no separate test configuration found. [VERIFIED: `agent-sdk-android/build.gradle.kts`] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| RUN-01 | Changed/disappeared/duplicate/malformed fresh evidence yields stale, zero dispatch, and no substitute. | Robolectric unit/integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ extend existing |
| RUN-02 | One prepared call, duplicate callbacks, timeout, late callback, decode failure, and repeated invoke yield at most one dispatch/no replay. | Deterministic bridge integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ extend existing |
| RUN-03 | Cancellation reaches exactly one signal and all cancellation/callback ordering permutations select exactly one closed outcome. | Deterministic coroutine/bridge integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ extend existing |
| RUN-04 | Public API remains Android-free and seams are non-public. | API boundary + release AAR inspection | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ extend existing |

### Release Reliability Matrix

| Evidence class | Required proof | Allowed classification |
|----------------|----------------|------------------------|
| Deterministic local/Robolectric | Exhaustive fresh-evidence, consumption, signal propagation, first-winner, no-retry, observer fail-open, and redaction tests through private seams. | **LOCAL-PROVEN** only after named tests pass. [VERIFIED: CONTEXT.md; existing test layout] |
| Release artifact / public boundary | Normal release AAR build plus public API/ABI boundary checks show no Android callback/metadata/test control leakage. | **ARTIFACT-PROVEN** only after release build and boundary tests pass. [VERIFIED: `AndroidSdkAbiTest.kt`; Phase 17 validation] |
| API-36+ live App Functions runtime | Qualifying device/emulator executes exact lookup plus cancellation against the real platform/privileged boundary. | **UNRUN — NOT RUNTIME-PROVEN** until actual evidence exists; never upgrade based on Robolectric. [VERIFIED: CONTEXT.md; `.planning/WINDOWS.md`] |

### Sampling Rate

- **Per task commit:** Run the named focused unit test(s) for the changed branch plus `git diff --check`. [VERIFIED: existing Phase 18/14 validation patterns]
- **Per wave merge:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`. [VERIFIED: existing module test topology]
- **Phase gate:** Full suite plus release AAR build green, and the reliability matrix explicitly retains the API-36+ row as unrun. [VERIFIED: CONTEXT.md; Phase 17 validation]

### Wave 0 Gaps

- [ ] Extend `AndroidInvocationNoRetryTest.kt` with cancellation-before-dispatch, cancellation-after-dispatch, callback-first, and deterministic tie/race cases; assert result, signal cancel count, dispatch count, observer count, and correlation ID as applicable. [VERIFIED: CONTEXT.md; existing test file]
- [ ] Extend `AndroidInvocationBridgeTest.kt` with changed schema/enabled/scope/token, disappearance, duplicate, and malformed exact-recheck evidence mapping to closed stale/no-dispatch behavior. [VERIFIED: CONTEXT.md; existing test file]
- [ ] Extend `InvocationModelsTest.kt` and `ApiBoundaryTest.kt` for serializable/exhaustive cancellation/stale variants, recovery strings, correlation ID, and absence of Android/test seams. [VERIFIED: `InvocationModels.kt`; `ApiBoundaryTest.kt`; CONTEXT.md]
- [ ] Add `19-RELIABILITY-MATRIX.md` with local/artifact/unrun evidence classes and do not mark runtime proof passed. [VERIFIED: CONTEXT.md; `.planning/WINDOWS.md`]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|------------------|
| V2 Authentication | No | The SDK invokes Android App Functions; it does not add user authentication in this phase. [VERIFIED: CONTEXT.md; `AndroidInvocationBridge.kt`] |
| V3 Session Management | Yes | Opaque issued sessions/choices/prepared calls retain authority only in private identity-witness maps and are consumed one-shot. [VERIFIED: `CapabilityRegistry.kt`; `AppFunctionSdk.kt`] |
| V4 Access Control | Yes | Recheck platform visibility/availability/permission, exact issued identity and enabled state immediately before one dispatch; no substitute path. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md] |
| V5 Input Validation | Yes | Preserve portable schema validation and Android encoding preflight before dispatch. [VERIFIED: `AppFunctionSdk.kt`; `AndroidInvocationBridge.kt`] |
| V6 Cryptography | No | No cryptographic material or algorithm is introduced; use existing platform permissions and opaque IDs rather than hand-rolled signing. [VERIFIED: phase scope; CONTEXT.md] |

### Known Threat Patterns for Android App Functions invocation

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Metadata changes after host confirmation redirect an effectful call | Tampering / Elevation of privilege | Fresh exact package/function witness plus full canonical fingerprint; fail closed on any ambiguity. [VERIFIED: `AppFunctionSdk.kt`; CONTEXT.md] |
| Callback/cancellation race creates conflicting host results or a second execution | Repudiation / Tampering | One dispatch site, one prepared-call CAS, one terminal CAS, and deterministic race tests. [VERIFIED: `AppFunctionSdk.kt`; `AndroidInvocationBridge.kt`; CONTEXT.md] |
| Raw provider error, callback, or metadata reaches host diagnostics | Information disclosure | Closed outcome catalog, bounded static text, Android-private bridge, and fail-open observer. [VERIFIED: `InvocationModels.kt`; `AndroidInvocationBridge.kt`; CONTEXT.md] |
| Test hook grants production callers control over manager/callback/signal | Elevation of privilege | Keep injected dependencies and race controls `internal`/test-only; retain public API boundary tests. [VERIFIED: `AppFunctionSdk.kt`; `TestInvocationPlatform.kt`; CONTEXT.md] |

## Sources

### Primary (HIGH confidence)

- `AppFunctionSdk.kt` — issued selection, exact recheck, private coordinator, staged one-shot consumption. [VERIFIED: codebase]
- `AndroidInvocationBridge.kt` — sole direct platform dispatch, terminal gate, watchdog, signal, and observer behavior. [VERIFIED: codebase]
- `CapabilityRegistry.kt`, `TestInvocationPlatform.kt`, `AndroidInvocationNoRetryTest.kt`, and `AndroidInvocationBridgeTest.kt` — current witness and deterministic test seams. [VERIFIED: codebase]
- Phase 19 `CONTEXT.md` and `REQUIREMENTS.md` — locked terminal, staleness, evidence, and privacy decisions. [VERIFIED: planning artifacts]

### Secondary (MEDIUM confidence)

- [Android `AppFunctionManager` callback API](https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager) — `executeAppFunction` parameters, enabled-state and permission constraints. [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager]
- [Kotlinx Coroutines `CancellableContinuation`](https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt) — cancellation/resume race and cancellation callback semantics. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt]

### Tertiary (LOW confidence)

- None; implementation-shape assumptions are recorded individually in the Assumptions Log.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — all required dependencies and execution paths already exist in the repository; no new package is recommended. [VERIFIED: build files; bridge]
- Architecture: HIGH — locked Phase 19 decisions map directly onto existing coordinator/bridge/capability seams. [VERIFIED: CONTEXT.md; codebase]
- Pitfalls: MEDIUM — current behavior and race controls are verified, while API-36+ live cancellation/metadata behavior is intentionally unrun. [VERIFIED: codebase; CONTEXT.md; `.planning/WINDOWS.md`]

**Research date:** 2026-08-03  
**Valid until:** 2026-08-10 for Android preview/runtime details; recheck platform API surface before live API-36+ execution.
