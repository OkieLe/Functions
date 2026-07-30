# Phase 14: Exact Explicit Invocation - Research

**Researched:** 2026-07-30
**Domain:** Android 16+/Jetpack App Functions alpha10 exact invocation, terminal outcomes, and coroutine cancellation
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Dispatch and cancellation
- **D-01:** Dispatch is non-cancelable once an invocation begins; the SDK drives that one platform dispatch to a terminal outcome rather than exposing a cancellation outcome. — **Reversibility:** costly — published coroutine and outcome semantics would change for hosts.
- **D-02:** If the waiting host coroutine is cancelled, it does not receive the terminal result. The SDK completes dispatch and writes a terminal-outcome event to the platform debug log only; it adds no persistence or host history/query API.
- **D-03:** Cancelled-wait debug logs include only outcome category, stable code, selection identity, and timing. They never include request values or result payload content.
- **D-04:** A later invocation is a new explicit host call. The same still-valid selection may be reused, but each call is independently revalidated and dispatched at most once.

### Exact target safety
- **D-05:** Immediately before dispatch, the SDK may re-check only the originally selected package/function for fresh fingerprint and enabled status. It rejects a changed target and never refreshes, replaces, or substitutes one.
- **D-06:** Stale, foreign, malformed, or invalid selections/arguments produce `LocalRejection`. Unsupported platform, missing privilege, package unavailability, and disabled target produce `AvailabilityOrPolicy`.
- **D-07:** An error before crossing the one-time dispatch boundary is `SystemFailure`; any exception or lost completion after that boundary is `UncertainAfterDispatch`.

### Closed host outcome
- **D-08:** Expose one sealed, serializable `InvocationOutcome` with cases for success, local rejection, availability/policy, provider failure, system failure, and uncertain-after-dispatch. — **Reversibility:** costly — outcome variants are a public host contract.
- **D-09:** Provider and system failures expose only a stable closed code and bounded non-sensitive message, never raw exception text or provider payload.
- **D-10:** A successful provider dispatch with result-conversion loss remains `Success(ResultEnvelope)`; the envelope’s explicit loss nodes retain that conversion evidence.

### the agent's Discretion
- Exact public type names, stable-code vocabulary, pre-dispatch recheck mechanics, Android API exception mapping, debug-log tag/format, and the one-time dispatch boundary implementation are for fresh research and planning, provided they honor every locked semantic above.

### Deferred Ideas (OUT OF SCOPE)
- Persistent invocation history, full request/result capture, and history viewports remain later diagnostics scope.
- Explorer migration and privileged-host/AOSP hardening remain later scope.
</user_constraints>

## Project Constraints (from AGENTS.md)

- Android 16+ is the runtime floor; Todo state/history persistence and stable opaque identifiers remain product requirements. [VERIFIED: codebase grep]
- The SDK must remain independent of Functions Todo and Explorer; public contracts cannot leak AndroidX App Functions, Bundle, Parcelable, Room, or product types. [VERIFIED: codebase grep]
- The existing toolchain is compile SDK 37, min SDK 36, Java 17 production bytecode, and App Functions `1.0.0-alpha10`; no build artifact rewrite task is permitted. [VERIFIED: codebase grep]
- Planning must preserve the factory-only production construction path and keep platform transport details inside `agent-sdk-android`. [VERIFIED: codebase grep]

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| SDKI-01 | A host can invoke only an immutable, explicitly selected discovered function with canonical serializable arguments. | Use the existing issuing-client identity witness, portable validation, raw metadata map, and a new explicit `invoke` API. [VERIFIED: codebase grep] |
| SDKI-02 | Before dispatch, reject stale, disabled, unsupported, malformed, or foreign selections without executing a function. | Recheck exactly the selected package/function; fingerprint mismatch is local rejection, while disabled/platform/privilege/package availability map to availability/policy. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| SDKI-03 | Confirmed invocation dispatches at most once, with no alternative target, retries, replay, or batching. | Define one explicit dispatch boundary and use an atomic terminal gate around the sole platform callback; never loop, refresh, or schedule another call. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| SDKI-04 | Host receives a closed serializable outcome taxonomy for local validation, availability/policy, provider/system, cancellation, and uncertain-after-dispatch results. | Public sealed outcomes map alpha10 `Success`/`Error` and callback/bridge states without exposing platform exceptions or raw data. [CITED: https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse] |
</phase_requirements>

## Summary

Implement a single new `suspend fun invoke(selection, arguments): InvocationOutcome` on the Android-free `AppFunctionClient`, with a sealed serializable outcome algebra in `agent-sdk-api`. The factory-owned Android client must authorize the selection through its existing identity maps, validate and encode it, re-search only the same `(packageName, functionId)`, compare the re-normalized fingerprint and enabled flag, then make exactly one direct platform `executeAppFunction` call. [VERIFIED: codebase grep] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

Do not call the alpha10 convenience `AppFunctionManager.executeAppFunction` for this operation: its installed source installs `invokeOnCancellation { cancellationSignal.cancel() }`, while the locked contract requires the dispatched platform call to continue after the host stops waiting. Instead, use the platform callback API directly with a non-null `CancellationSignal` that this SDK never cancels, hold a single atomic terminal gate, and let callback completion either resume an active waiter or write the required redacted terminal debug event. A cancelled `suspendCancellableCoroutine` waiter receives `CancellationException`, and a later `resume` is ignored, so the callback must independently normalize/log the terminal outcome. [VERIFIED: Android SDK API 36.1 source] [VERIFIED: installed alpha10 source] [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md]

**Primary recommendation:** Add a private callback-backed, non-cancelling invocation bridge that owns the one-time boundary and terminal gate; do all pre-dispatch revalidation before it, and reuse the existing encoder/result decoder only on the authorized exact target. [VERIFIED: codebase grep] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Selection authorization and canonical argument validation | API / Backend | — | This is SDK business/capability policy, not UI behavior; it uses the issuing client’s witness only. [VERIFIED: codebase grep] |
| Fresh exact-target recheck | API / Backend | Android platform service | SDK code scopes lookup to the selected package/function; the platform is authoritative for current metadata/enablement. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| One-time remote execution | Android platform service | API / Backend | The platform executes the request; the SDK owns one-call discipline and response mapping. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Host cancellation delivery and debug logging | API / Backend | Android platform log | The SDK suppresses delivery after cancellation while the platform call continues and terminal metadata is logged value-redacted. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md] |
| Result conversion | API / Backend | Android platform transport | Existing internal decoding converts the platform result document to the portable envelope. [VERIFIED: codebase grep] |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `androidx.appfunctions:appfunctions` | `1.0.0-alpha10` | Build exact `ExecuteAppFunctionRequest` and use normalized metadata. | Alpha10 is the current published alpha and its `AppFunctionManager` exposes `suspend executeAppFunction`. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Android platform `android.app.appfunctions.AppFunctionManager` | API 36+ | Callback dispatch with supplied `CancellationSignal`. | This is the API beneath Jetpack and is the required seam when dispatch must not be cancelled with the host waiter. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Kotlin coroutines | existing toolchain | Suspend public API and cancellable waiting. | `suspendCancellableCoroutine` provides prompt waiter cancellation, while terminal callback work remains independently handled. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Existing `AndroidArgumentEncoder` | project internal | Produce the one typed request payload. | Invoke after portable validation and before the dispatch boundary; do not duplicate conversion. [VERIFIED: codebase grep] |
| Existing `AndroidResultDecoder` | project internal | Decode successful `GenericDocument` response as `ResultEnvelope`. | Use only from the successful callback path. [VERIFIED: codebase grep] |
| `java.util.concurrent.atomic.AtomicBoolean` | JDK 17 | Single terminal completion/logging gate. | Guard against duplicate/racing callbacks and prevent a replay-by-callback bug. [ASSUMED] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Direct platform callback bridge | Jetpack `AppFunctionManager.executeAppFunction` | Reject: alpha10’s installed implementation cancels its `CancellationSignal` when the waiting coroutine is cancelled, contradicting D-01/D-02. [VERIFIED: installed alpha10 source] |
| Explicit exact recheck | Fresh discovery plus choosing a matching replacement | Reject: fresh discovery may observe changed metadata, but D-05 forbids refreshing or substituting the target. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Per-call direct dispatch | Retry/replay/batch executor | Reject: no retry/replay/batching is locked and any post-boundary ambiguity must remain uncertain. [VERIFIED: codebase grep] |

**Installation:** No external package installation is required; all dependencies already exist in the Android module. [VERIFIED: codebase grep]

## Architecture Patterns

### System Architecture Diagram

```mermaid
flowchart TD
    H[Host: explicit SelectedFunction + PortableValue.Object] --> A[Client-owned witness lookup]
    A -->|foreign/malformed| LR[LocalRejection]
    A --> V[Existing portable validation + typed encoder]
    V -->|invalid| LR
    V --> R[Exact recheck: selected package + function only]
    R -->|fingerprint changed| LR
    R -->|disabled / no privilege / unavailable| AP[AvailabilityOrPolicy]
    R -->|same enabled target| B[One-time dispatch boundary]
    B --> P[Platform AppFunctionManager.executeAppFunction]
    P -->|success callback| D[Existing AndroidResultDecoder]
    D --> S[Success(ResultEnvelope)]
    P -->|recognized terminal Error response| PF[ProviderFailure: closed code + static message]
    P -->|failure before boundary| SF[SystemFailure]
    P -->|throw/lost terminal after boundary| U[UncertainAfterDispatch]
    H -. host coroutine cancelled .-> C[Suppress host delivery]
    C -. does not cancel .-> P
    S --> G[If waiter cancelled: redacted debug terminal event]
    PF --> G
    U --> G
```

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/
├── AppFunctionClient.kt          # explicit suspend invoke contract
└── InvocationModels.kt           # sealed serializable InvocationOutcome and stable codes

agent-sdk-android/src/main/
├── java/.../AppFunctionSdk.java  # retains private factory/witness authority
└── kotlin/.../internal/
    ├── AndroidInvocationBridge.kt # direct callback, terminal gate, redacted logging
    ├── AndroidArgumentEncoder.kt  # reused request conversion
    └── AndroidResultDecoder.kt    # reused success conversion
```

### Pattern 1: Two gates before one irreversible boundary

**What:** First resolve the selection in the issuing client’s identity map and run existing portable/transport preflight. Then re-query only that exact identity, normalize it, compare fingerprint, check enabled, and only then create and issue one request. [VERIFIED: codebase grep] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

**When to use:** Every public `invoke` call, including reuse of a still-valid `SelectedFunction`; no previous validation/recheck may be reused as authorization for a later call. [VERIFIED: codebase grep]

**Example:**

```kotlin
// Sources: existing witness/preflight pattern + Android AppFunctionManager API.
val descriptor = witnesses[selection] ?: return InvocationOutcome.LocalRejection(FOREIGN_SELECTION)
when (val preflight = validateAndEncode(descriptor, arguments)) {
    is Rejected -> return InvocationOutcome.LocalRejection(preflight.code)
    is Encoded -> Unit
}
val fresh = searchExactly(selection.packageName, selection.functionId)
if (fresh.fingerprint != selection.fingerprint) return InvocationOutcome.LocalRejection(STALE_SELECTION)
if (!fresh.enabled) return InvocationOutcome.AvailabilityOrPolicy(TARGET_DISABLED)
// This is the sole dispatch site; no loop, catch-and-retry, or alternate target exists.
return bridge.dispatchOnce(selection, encoded, fresh)
```

### Pattern 2: Cancellable waiter, non-cancelling dispatch

**What:** `suspendCancellableCoroutine` can end delivery to a cancelled host, but its cancellation handler must not call `CancellationSignal.cancel()`. The callback owns terminal normalization and uses an atomic compare-and-set so it resumes one active waiter or logs a redacted terminal event, never both deliveries or a second dispatch. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md] [VERIFIED: Android SDK API 36.1 source]

**When to use:** After the exact platform call has been issued; do not use `withContext(NonCancellable) { launch { ... } }` because coroutine documentation warns against using `NonCancellable` with `launch`/`async` to evade structured concurrency. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md]

**Example:**

```kotlin
// Source: Android platform callback API + Kotlin cancellation semantics.
suspendCancellableCoroutine { continuation ->
    val completed = AtomicBoolean(false)
    val signal = CancellationSignal() // Intentionally never cancelled by host-wait cancellation.
    platformManager.executeAppFunction(request, Runnable::run, signal,
        object : OutcomeReceiver<PlatformResponse, PlatformException> {
            override fun onResult(value: PlatformResponse) = finish(completed) {
                val outcome = decodeSuccess(value)
                if (continuation.isActive) continuation.resume(outcome)
                else logRedactedTerminal(outcome.category, outcome.code, selection, elapsed())
            }
            override fun onError(error: PlatformException) = finish(completed) {
                val outcome = mapProviderError(error)
                if (continuation.isActive) continuation.resume(outcome)
                else logRedactedTerminal(outcome.category, outcome.code, selection, elapsed())
            }
        })
}
```

### Pattern 3: Closed, redacted outcome mapping

**What:** Model `InvocationOutcome` as `@Serializable sealed interface`: `Success(ResultEnvelope)`, `LocalRejection(code, diagnostic?)`, `AvailabilityOrPolicy(code)`, `ProviderFailure(code, message)`, `SystemFailure(code, message)`, and `UncertainAfterDispatch(code)`. Stable codes are closed enums; provider/system messages are bounded, sanitized category text rather than exception messages. [CITED: https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse] [VERIFIED: codebase grep]

**When to use:** Map all expected terminal conditions at the Android boundary before crossing into public API. A recognized terminal `ExecuteAppFunctionResponse.Error` is a determinate provider result and maps to `ProviderFailure` through a closed code/static-message catalog; it is not an uncertain completion. Reserve `UncertainAfterDispatch` for post-boundary callback exceptions, successful-response decode failure, duplicate/lost completion, and the fixed 30-second `TERMINAL_TIMEOUT`. Preserve Phase 13 loss nodes inside success rather than recategorizing the provider execution. [VERIFIED: codebase grep]

### Anti-Patterns to Avoid

- **Calling Jetpack’s suspend execute directly:** Its cancellation handler cancels platform execution; use the direct callback bridge for D-01/D-02. [VERIFIED: installed alpha10 source]
- **Refreshing and selecting a new descriptor:** A successful recheck is evidence only for the originally selected identity; changed metadata is stale, never a replacement. [VERIFIED: codebase grep]
- **`catch (Throwable)` → retry:** A post-dispatch exception has ambiguous provider side effects and must become `UncertainAfterDispatch`. [VERIFIED: codebase grep]
- **Logging `toString()` of request/response/error:** Jetpack request/error representations can contain values/messages; log only closed code/category, identity, and timing. [VERIFIED: installed alpha10 source]
- **Making cancellation a public success-like outcome:** A cancelled host waiter gets coroutine cancellation, not an outcome delivery; the eventual platform terminal event is debug-only. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Portable argument schema/budget validation | A second invocation-only validator | Existing `ValueSchemaValidator` plus `AndroidArgumentEncoder` | Phase 13 already supplies exact value semantics, redacted diagnostics, and typed encoding. [VERIFIED: codebase grep] |
| Response conversion | A parallel response parser | Existing `AndroidResultDecoder` | It already produces bounded sibling-preserving `ResultEnvelope` loss nodes. [VERIFIED: codebase grep] |
| Platform request/response transport | Raw Bundle/Parcelable conversion | Jetpack `ExecuteAppFunctionRequest` plus its public platform conversion and platform manager callback API | Retains alpha10 metadata/data conversion rather than duplicating schema transport. [CITED: https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse.Success] |
| Cancellation control | A background retry worker or `NonCancellable` launched job | A callback bridge whose supplied `CancellationSignal` is not cancelled | It preserves exactly one platform request while cancellation only stops host delivery. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

**Key insight:** “Non-cancelable dispatch” does not mean ignoring cancellation everywhere: cancellation is still the correct delivery behavior for the host coroutine, while the independently registered platform callback becomes the authority that completes/logs the already-issued request. [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md]

## Common Pitfalls

### Pitfall 1: Cancellation accidentally cancels the provider call

**What goes wrong:** Calling alpha10’s suspend `executeAppFunction` inherits its cancellation handler and sends a platform cancellation signal, violating D-01 and making any side effect ambiguous. [VERIFIED: installed alpha10 source]

**Why it happens:** The official Jetpack implementation uses `suspendCancellableCoroutine`, creates a `CancellationSignal`, and cancels it in `invokeOnCancellation`. [VERIFIED: installed alpha10 source]

**How to avoid:** Make a private direct platform callback bridge and never call `signal.cancel()` because the host waiter cancelled. Keep one atomic terminal gate and log after cancellation. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

**Warning signs:** A test observes `CancellationSignal.isCanceled`, receives platform `ERROR_CANCELLED` after host cancellation, or fails to observe a terminal debug event. [ASSUMED]

### Pitfall 2: Treating search metadata as current forever

**What goes wrong:** An old selected descriptor runs a changed/disabled function or code silently chooses a newly discovered replacement. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

**Why it happens:** Android’s documentation says search state is not guaranteed current and can change between search and execution. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

**How to avoid:** Recheck only the stored target immediately before the sole dispatch; reject absent/duplicate/mismatched fingerprint as stale and disabled as availability/policy. The platform retains a final unavoidable TOCTOU race, so a platform error maps to its terminal taxonomy rather than a retry. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

**Warning signs:** Code calls `discover()` inside invoke, filters an arbitrary first result, or has a fallback target branch. [VERIFIED: codebase grep]

### Pitfall 3: Misclassifying errors around the dispatch boundary

**What goes wrong:** The SDK claims a safe local/system failure even though the platform may have received a request. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

**Why it happens:** A synchronous exception before the API accepts the call differs from a timeout, bridge failure, or missing callback after the call has crossed the irreversible boundary. [ASSUMED]

**How to avoid:** Record the boundary only after the platform call returns normally. Pre-boundary setup/throw maps to `SystemFailure`; after-boundary unexpected throw, duplicate/missing terminal completion under a defined timeout, or decoding bridge failure maps to `UncertainAfterDispatch`. Do not retry. [ASSUMED]

**Warning signs:** One catch-all mapping, automatic timeout retry, or tests that cannot prove the platform call count stays one. [ASSUMED]

### Pitfall 4: Leaking values through diagnostics

**What goes wrong:** `errorMessage`, request `toString`, or response values reach the public outcome or Logcat. [VERIFIED: installed alpha10 source]

**How to avoid:** Convert errors to a closed stable code and bounded static message; debug logs contain only category, code, package/function identity, and elapsed duration. [VERIFIED: codebase grep]

## Code Examples

### Exact platform request and typed response handling

```kotlin
// Source: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager
val request = ExecuteAppFunctionRequest(
    targetPackageName = selection.packageName,
    functionIdentifier = selection.functionId,
    functionParameters = encodedData,
)
// The bridge uses request.toPlatformExecuteAppFunctionRequest() only internally,
// then decodes platformResponse.resultDocument with AndroidResultDecoder.
```

### Stable mapping table

| Boundary observation | Public outcome | Stable code recommendation |
|----------------------|----------------|----------------------------|
| Issuing witness absent, malformed selection, portable/transport preflight rejection, fingerprint mismatch | `LocalRejection` | `FOREIGN_SELECTION`, `MALFORMED_SELECTION`, `ARGUMENT_REJECTED`, `STALE_SELECTION` [VERIFIED: codebase grep] |
| Manager unsupported, security/privilege failure, package unavailable, fresh metadata disabled | `AvailabilityOrPolicy` | `UNSUPPORTED_PLATFORM`, `EXECUTION_NOT_PERMITTED`, `PACKAGE_UNAVAILABLE`, `TARGET_DISABLED` [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Recognized terminal `ExecuteAppFunctionResponse.Error` category | `ProviderFailure` | `PROVIDER_UNKNOWN`, `PROVIDER_PERMISSION_REQUIRED`, `PROVIDER_NOT_SUPPORTED`, `PROVIDER_ERROR_UNKNOWN`; each maps to a bounded static non-sensitive catalog message and never provider-supplied text/payload [CITED: https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse.Error] |
| Pre-dispatch unexpected error | `SystemFailure` | `PRE_DISPATCH_SYSTEM_ERROR` [ASSUMED] |
| Post-boundary callback exception, successful-response decode failure, duplicate/lost completion, or watchdog expiry | `UncertainAfterDispatch` | `POST_DISPATCH_EXCEPTION`, `TERMINAL_TIMEOUT`, `RESPONSE_DECODE_FAILURE` [ASSUMED] |
| Valid platform success, including conversion loss nodes | `Success(ResultEnvelope)` | No failure code; retain envelope loss nodes. [VERIFIED: codebase grep] |

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Earlier alpha App Functions provider examples | Alpha10 requires `@AppFunctionServiceEntryPoint` for provider declarations and exposes current client response classes. | alpha10, July 1 2026. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] | Keep this SDK on alpha10 APIs; do not copy alpha09 provider/client examples. |
| Jetpack suspend call with cancellation propagated to platform | Private direct platform callback bridge for this SDK’s locked non-cancelling dispatch rule. | Phase 14 contract decision. [VERIFIED: installed alpha10 source] | Host cancellation suppresses delivery only; it cannot cancel/retry/replay an issued dispatch. |

**Deprecated/outdated:**

- Treating `AppFunctionManager.searchAppFunctions` output as a permanent execution authorization is unsafe because Android documents that metadata can change between search and execute. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A fixed 30-second internal watchdog begins only after the exact dispatch boundary and maps missing completion to `UncertainAfterDispatch(TERMINAL_TIMEOUT)`. | Common Pitfalls / mapping table | Resolved for Phase 14; focused virtual-time tests must prove the boundary and code. |
| A2 | `AtomicBoolean` is sufficient for defensive single-terminal handling of malformed/double callback delivery. | Standard Stack / cancellation pattern | Need confirm testable behavior against actual platform callback threading. |
| A3 | A synchronous exception before `executeAppFunction` returns can be treated as pre-boundary `SystemFailure`, while anything after return is uncertain. | Common Pitfalls | Boundary implementation must make this ordering explicit and race-tested. |

## Open Questions (RESOLVED)

1. **Terminal-wait policy:** The bridge owns a fixed internal 30-second watchdog. It starts only after the direct platform execute call has returned normally and never becomes a public option, host retry policy, or a second dispatch. If it wins the one-terminal gate, it returns `UncertainAfterDispatch` with the closed stable code `TERMINAL_TIMEOUT`.
2. **Boundary classification:** Expected availability/policy conditions remain pre-dispatch classifications. Any observed unexpected error before the direct execute call returns is `SystemFailure`. Once that call returns normally, a recognized terminal provider error response is `ProviderFailure` through the closed static catalog; callback exceptions, decoder failures, duplicate/lost completion, and watchdog expiry are `UncertainAfterDispatch`. None can initiate a retry or replacement call. Device/OEM differences therefore cannot alter the closed post-boundary outcome contract.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Android SDK platform | API 36 runtime floor and compile SDK 37 bridge | ✓ | API 36, 36.1, 37.0 installed | — [VERIFIED: codebase grep] |
| App Functions alpha10 AAR/sources | Invocation bridge and API inspection | ✓ | `1.0.0-alpha10` cached | — [VERIFIED: codebase grep] |
| Android Debug Bridge | API 36/37 device/emulator acceptance tests | ✓ | 1.0.41 | — [VERIFIED: codebase grep] |
| JDK | Gradle compilation | ⚠ | JDK 21 active; project standard is JDK 17 | Set the existing JDK 17 `JAVA_HOME` used by project Gradle commands. [VERIFIED: codebase grep] |
| Gradle wrapper | unit/AAR verification | ⚠ | 9.5 configured; sandbox cannot acquire its home-directory lock | Run the approved project Gradle command outside this read-only research sandbox. [VERIFIED: codebase grep] |

**Missing dependencies with no fallback:** None detected. [VERIFIED: codebase grep]

**Missing dependencies with fallback:** Active JDK 17 selection is needed for strict toolchain verification; API 36/37 SDKs and adb are already present. [VERIFIED: codebase grep]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4, Robolectric, `kotlinx-coroutines-test`; existing Android module test suite. [VERIFIED: codebase grep] |
| Config file | `agent-sdk-android/build.gradle.kts` and module conventions; no separate test config. [VERIFIED: codebase grep] |
| Quick run command | `JAVA_HOME=<project JDK 17> ./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Invocation*'` [VERIFIED: codebase grep] |
| Full suite command | `JAVA_HOME=<project JDK 17> ./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` [VERIFIED: codebase grep] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SDKI-01 | Only a factory-issued selection with canonical arguments reaches one request containing its exact package/function. | Unit/integration fake platform bridge | `:agent-sdk-android:testDebugUnitTest --tests '*Invocation*'` | ❌ Wave 0 |
| SDKI-02 | Foreign/stale/malformed/disabled/unsupported/permission/package cases yield correct pre-dispatch outcome and zero dispatches. | Unit | `:agent-sdk-android:testDebugUnitTest --tests '*Invocation*'` | ❌ Wave 0 |
| SDKI-03 | Each confirmed call makes exactly one platform call; no retry/replay/batch/substitute path exists. | Unit/adversarial | `:agent-sdk-android:testDebugUnitTest --tests '*InvocationNoRetry*'` | ❌ Wave 0 |
| SDKI-04 | Success/loss, observed pre-boundary system failure, cancelled waiter logging, and 30-second `TERMINAL_TIMEOUT` uncertain-after-dispatch map to closed serializable outcomes. | Unit + serialization/ABI | `:agent-sdk-api:test --tests '*Invocation*' :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** Focused invocation unit tests plus `:agent-sdk-api:test`.
- **Per wave merge:** `:agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`.
- **Phase gate:** Full suite green and `:agent-sdk-android:bundleReleaseAar` ABI/adversary inspection before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] `agent-sdk-api/src/test/kotlin/.../InvocationModelsTest.kt` — sealed serializable outcome and redaction invariants for SDKI-04.
- [ ] `agent-sdk-android/src/test/kotlin/.../AndroidInvocationBridgeTest.kt` — one-call, pre/post-boundary error classification, callback race, virtual-time 29,999/30,000 millisecond terminal timeout, and cancellation/logging behavior for SDKI-01–04.
- [ ] Test-only injectable platform bridge behind the private factory authority; it must not appear in the shipped AAR API. [VERIFIED: codebase grep]
- [ ] Extend `AndroidSdkAbiTest` and `PackageSpoofAdversaryTest` to prove invoke does not expose raw transport/gateway construction and no AAR rewrite task is added. [VERIFIED: codebase grep]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | Android platform execution permission is authorization, not SDK user authentication. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| V3 Session Management | no | The SDK retains no session/token state. [VERIFIED: codebase grep] |
| V4 Access Control | yes | Factory-owned identity witness, exact `(package,function,fingerprint)` recheck, and no target substitution. [VERIFIED: codebase grep] |
| V5 Input Validation | yes | Reuse `ValueSchemaValidator` and private typed encoder before dispatch. [VERIFIED: codebase grep] |
| V6 Cryptography | no | No new cryptographic material or protocol is introduced. [VERIFIED: codebase grep] |

### Known Threat Patterns for Android App Functions SDK

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Fabricated/foreign selection invokes an arbitrary function | Elevation of Privilege | Require issuing-client identity witness; reject before raw metadata/request access. [VERIFIED: codebase grep] |
| Metadata changes after discovery and before invoke | Tampering | Recheck only original identity, compare fingerprint/enabled status, reject stale; never substitute. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Host cancellation turns into replay or hidden additional call | Repudiation / Tampering | One dispatch site, atomic terminal gate, no retry/replay/batching/fallback. [VERIFIED: codebase grep] |
| Sensitive request/result/error text reaches logs | Information Disclosure | Closed codes/static bounded messages; cancelled-wait Logcat event carries identity/category/code/timing only. [VERIFIED: codebase grep] |
| Provider-side execution status becomes unknowable after boundary | Repudiation | Surface `UncertainAfterDispatch`; do not falsely report failure or issue another request. [ASSUMED] |

## Sources

### Primary (official documentation / installed official SDK sources)

- [AndroidX App Functions alpha10 release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — alpha10 is current as of July 1 2026 and artifact coordinates.
- [AndroidX AppFunctionManager API](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — suspend execution API, permission, search freshness caveat.
- [Android platform AppFunctionManager API](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — exact callback execution signature, permission, `CancellationSignal`, enablement requirement.
- [AndroidX ExecuteAppFunctionResponse API](https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse) — sealed success/error terminal response.
- [AndroidX success response API](https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionResponse.Success) — typed return data and platform conversion.
- Installed Android API 36.1/37.0 source and installed alpha10 source AAR — direct callback and alpha10 cancellation-handler behavior. [VERIFIED: Android SDK API 36.1 source]

### Secondary (MEDIUM confidence)

- [Kotlin coroutine cancellation documentation](https://github.com/kotlin/kotlinx.coroutines/blob/master/docs/topics/cancellation-and-timeouts.md) — prompt cancellation and `NonCancellable` limits.

### Tertiary (LOW confidence)

- None; implementation-policy assumptions are listed in the Assumptions Log.

## Metadata

**Confidence breakdown:**

- Standard stack: MEDIUM — current alpha10 release and APIs were confirmed from official Android documentation; no new packages are proposed. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
- Architecture: MEDIUM — direct callback and alpha10 cancellation behavior are confirmed from installed official sources, while exact bridge boundary/test seams remain implementation decisions. [VERIFIED: installed alpha10 source]
- Pitfalls: MEDIUM — cancellation and freshness behavior are documented; watchdog/uncertain policy details are explicitly assumed and need tests. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

**Research date:** 2026-07-30
**Valid until:** 2026-08-06 (fast-moving alpha API)
