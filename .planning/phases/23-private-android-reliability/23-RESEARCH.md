# Phase 23: Private Android Reliability - Research

**Researched:** 2026-08-05  
**Domain:** Kotlin Android adapter decomposition, capability authority, cancellation-safe one-shot transport, and fail-open diagnostics  
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

DATA_A7f3Kq2M_START
### Private Component Boundaries
- **D-23-01:** Split `AppFunctionSdk.kt` by responsibility: discovery/authority issuance, invocation coordination/transport, and diagnostics become focused private Android components. The public facade composes them but does not own their implementation details. — **Reversibility:** costly — moving ownership again would touch the Android adapter, focused tests, and all private wiring seams.
- **D-23-02:** A dedicated private Android authority/registry component owns raw metadata and exact target witnesses. Only it can issue authentic staged authority; the facade and public handles remain unable to mint it.
- **D-23-03:** Keep every decomposition type non-public. Explorer and ordinary consumers must not access raw metadata, target witnesses, transport, Room, diagnostic stores, or test controls.

### Invocation Guarantees
- **D-23-04:** Recheck the exact selected target immediately before the sole allowed platform dispatch, using the private issued selection/witness.
- **D-23-05:** A private invocation coordinator is the sole component allowed to call platform transport and owns the one-shot dispatch guard. Coroutine cancellation propagates to the platform cancellation signal and retains the existing before/after-dispatch typed cancellation outcomes.
- **D-23-06:** Preserve every existing closed typed invocation outcome exactly; do not expose Android/platform exceptions or simplify them into generic failures. — **Reversibility:** costly — changing these outcomes would change the public SDK contract established in Phase 22.

### Diagnostic Failure Isolation
- **D-23-07:** Diagnostics are private and fail-open. Diagnostic storage failure is observational only: it never substitutes, retries, or otherwise changes the authoritative invocation outcome.
- **D-23-08:** A private diagnostics controller/store boundary owns storage errors. A later diagnostic-history read may be unavailable, but invocation calls never surface a new diagnostic failure result.
- **D-23-09:** Retain focused failure-injection tests comparing working and failing stores; they must prove identical invocation outcomes and no additional dispatch.

### Test Seam Discipline
- **D-23-10:** Use the smallest private dependency interfaces/factories needed by each Android component. Android test sources inject fakes through those seams without widening production visibility.
- **D-23-11:** Keep platform fakes, raw metadata builders, Room/store failure controls, and dispatch counters in Android test source sets; assert they remain absent from public API/AAR consumer paths.
- **D-23-12:** Add/retain contract tests for all four invariants: private-only issuance, exact recheck/no substitution, one dispatch with cancellation semantics, and fail-open diagnostics.
DATA_A7f3Kq2M_END

### the agent's Discretion

DATA_B9v1Lm4R_START
- Exact private package/file names and constructor/factory wiring are implementation choices, provided the responsibility split and visibility constraints above hold.
DATA_B9v1Lm4R_END

### Deferred Ideas (OUT OF SCOPE)

DATA_C5n8Wx0P_START
None — discussion stayed within Phase 23's decomposition and reliability scope.
DATA_C5n8Wx0P_END
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|---|---|---|
| SDK-03 | Android-private code alone mints authentic staged authority and keeps raw metadata, exact-target witnesses, transport, Room, and test-only controls inaccessible to Explorer and ordinary consumers. | [VERIFIED: codebase grep] Authority registry/witness, Android transport, diagnostics and test-only fakes can be moved behind separate non-public components while `AppFunctionSdk.create(...)` remains the two-method facade. |
| SDK-04 | The oversized Android SDK implementation is decomposed into focused private components without changing exact recheck, cancellation, at-most-once dispatch, typed outcome, or fail-open diagnostic behavior. | [VERIFIED: codebase tests] Existing tracer, no-retry, bridge, diagnostics, facade, and AAR tests identify the behavior that must remain green after file extraction. |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- [VERIFIED: AGENTS.md] Android 16+ is the product floor; Todo and invocation history persist locally; existing mutations use opaque stable IDs; due dates remain calendar dates; this repository is the provider app, not the external Agent.
- [VERIFIED: AGENTS.md] Do not add direct repository edits outside a GSD workflow; this Phase 23 research output is its planning artifact.
- [VERIFIED: AGENTS.md] No project skills are present and no extra project skill rules apply to this phase.

## Summary

[VERIFIED: codebase grep] `agent-sdk-android/.../AppFunctionSdk.kt` is 1,437 lines and currently combines the public facade, staged-handle adaptation, private authority registry, discovery/recheck, invocation coordination/transport, codecs, and diagnostics wiring. Phase 23 should extract only the factory-composed implementation graph: an authority/discovery owner, an invocation coordinator plus bridge, and the existing diagnostics owner. Preserve `AppFunctionSdk.create(Context)` and `AppFunctionSdk.create(Context, DiagnosticsConfiguration)` as the only supported Android entry points.

[VERIFIED: codebase tests] The behavior is already concentrated in focused tests: exact descriptor identity rejects an equal copy before selection/dispatch; each prepared call uses `AtomicBoolean.compareAndSet`; recheck maps stale or availability evidence before dispatch; the bridge has one terminal CAS and cancels a `CancellationSignal`; diagnostic observer/store errors are swallowed and later history may be unavailable. Extraction must move these operations intact, not reinterpret their results.

**Primary recommendation:** [VERIFIED: codebase architecture] Keep a thin public facade and introduce a non-public `authority` owner that returns an opaque private issued selection, a non-public coordinator that consumes that selection and is the only caller of transport, and a private diagnostics adapter invoked only after terminal outcome selection.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|---|---|---|---|
| Public Android SDK construction | API / Backend | Android client library | [VERIFIED: codebase grep] `AppFunctionSdk` exposes only two static factory overloads returning `AppFunctionSdkClient`. |
| Authentic staged authority and raw metadata witnesses | Android client library | — | [VERIFIED: codebase grep] `CapabilityRegistry` uses identity maps for snapshots, descriptors, and issued selections. |
| Exact target freshness decision | Android client library | Android platform service | [VERIFIED: codebase grep] Recheck queries the issued package/function and compares scope, enabled state, and fingerprint before transport. |
| Single platform execution and cancellation propagation | Android client library | Android platform service | [VERIFIED: codebase grep] `AndroidInvocationBridge` owns `CancellationSignal`, terminal CAS, timeout, and the direct `executeAppFunction` call. |
| Durable diagnostic observation/history | Android client library | Database / Storage | [VERIFIED: codebase grep] `DiagnosticController` queues terminal envelopes to private Room-backed `DiagnosticStore`. |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---|---|---|---|
| Kotlin coroutines | Existing project-selected version | Cancellation-aware suspend transport | [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] `suspendCancellableCoroutine` is the existing mechanism for cancellation-safe callback bridging. |
| Android App Functions / `CancellationSignal` | Existing Android 16+/compile SDK 37 stack | Exact platform transport and cancellation | [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] `executeAppFunction` accepts the request, executor, cancellation signal, and terminal `OutcomeReceiver`; [VERIFIED: codebase grep] the current bridge is the sole caller. |
| Room diagnostics | Existing project-selected Room stack | Private diagnostic storage | [VERIFIED: codebase grep] `DiagnosticStore` remains the private persistence adapter; Phase 24, not Phase 23, changes its schema/lifecycle. |

### Supporting

| Library | Version | Purpose | When to Use |
|---|---|---|---|
| `java.util.IdentityHashMap` | JDK 17 | Identity-only authority witness storage | [VERIFIED: codebase grep] Retain for snapshot/descriptor/selection witnesses; value equality is explicitly insufficient authority. |
| `AtomicBoolean` | JDK 17 | One-shot prepared-call and terminal-winner guards | [VERIFIED: codebase grep] Retain independent guards for prepared-call consumption and callback/cancellation/timeout terminal arbitration. |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|---|---|---|
| Private issued witness + identity maps | Public serializable token or equal descriptor | [VERIFIED: Phase 22 verification] Reject: an equality-compatible descriptor must not authorize selection, and public consumers must not mint authority. |
| One coordinator/bridge transport path | Retries, fallback target selection, or caller-side dispatch | [VERIFIED: requirements/CONTEXT] Reject: violates at-most-once, exact-target, and closed-outcome contracts. |
| Existing private diagnostics controller/store | Diagnostic error returned from `invoke()` | [VERIFIED: DurableDiagnosticsInvocationTest] Reject: failing storage must not alter terminal invocation class or dispatch count. |

**Installation:** [VERIFIED: phase scope] No external package installation is required; use the existing Android/Kotlin/Room dependencies.

## Architecture Patterns

### System Architecture Diagram

```text
Host / Explorer
   │ public AppFunctionSdk.create + staged interfaces
   ▼
AppFunctionSdk facade (two supported factories only)
   │ composes private components
   ├──► AuthorityDiscoveryRegistry
   │       platform discovery → public snapshot + identity/raw-metadata witness
   │       exact descriptor object ──► opaque private IssuedSelection
   │
   └──► Staged workflow adapter
            coordinator creates one private prepared-call admission
               │
               ▼
         InvocationCoordinator
            owns prepared-call CAS, then exact recheck of IssuedSelection
               ├─ stale/policy ──► existing typed closed outcome (no dispatch)
               └─ confirmed ──► InvocationBridge (sole transport)
                                  │ CancellationSignal + terminal CAS
                                  ▼
                             Android AppFunctionManager
                                  │ terminal observation, after winner chosen
                                  ▼
                         DiagnosticsController → private Room DiagnosticStore
                                  └─ storage failure: unavailable history only; no outcome change
```

### Recommended Project Structure

```text
agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/
├── AppFunctionSdk.kt                         # public facade only; staged wiring
├── internal/authority/
│   ├── AndroidAuthorityRegistry.kt            # issued selection + identity witnesses
│   └── AndroidDiscoveryAuthority.kt           # discovery, raw metadata capture, exact recheck
├── internal/invocation/
│   ├── AndroidInvocationCoordinator.kt        # preflight, exact recheck, dispatch admission
│   └── AndroidInvocationBridge.kt             # sole platform execute/cancel/terminal mapping
└── internal/diagnostics/                      # existing controller/store; facade only wires it
```

[VERIFIED: CONTEXT discretion] The package/file names above are a recommended layout, not a locked name. Keep all new types Kotlin-`private` where a file-local seam suffices; use Kotlin-`internal` only for the minimal production-to-test seam already protected by the Android module boundary. Do not put test fakes or factory controls in `src/main`.

### Pattern 1: Authentic authority through private identity witnesses

**What:** [VERIFIED: codebase grep] Record raw `AppFunctionMetadata` keyed by the exact discovered `FunctionDescriptor` object. Issue an opaque private selection only after both the public session’s `===` check and registry lookup succeed. The issued selection must be usable only with its registry-held descriptor/raw metadata witness.

**When to use:** [VERIFIED: Phase 22 verification] Every selection/prepare/invoke transition that might otherwise accept copied public values.

**Implementation rule:** [VERIFIED: codebase tests] Preserve the two gates in order: public `snapshot.functions.none { it === descriptor }` rejects copies before private selection; registry identity lookup rejects unrecorded snapshot/descriptor values. Do not replace `IdentityHashMap` with equality-keyed maps.

### Pattern 2: Recheck before the sole dispatch admission

**What:** [VERIFIED: codebase grep] `InvocationCoordinator` calls `recheckExact(context, issuedSelection)` immediately before `dispatch`; only `Confirmed` reaches transport. It maps stale evidence to `LocalRejection(STALE_SELECTION)` and availability/policy evidence to `AvailabilityOrPolicy(code)`.

**When to use:** [VERIFIED: codebase tests] After a prepared call wins its one-shot guard and before any `executeAppFunction` invocation.

```kotlin
// Source: existing AndroidInvocationCoordinator behavior
return when (val fresh = authority.recheckExact(context, issued)) {
    ExactRecheck.Stale -> InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
    is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
    ExactRecheck.Confirmed -> transport.dispatch(issued, witness, arguments)
}
```

### Pattern 3: One-shot dispatch with terminal-race arbitration

**What:** Per D-23-05, the private invocation coordinator creates and owns one dedicated `AtomicBoolean` for each prepared invocation, consumes it before exact recheck and bridge admission, and never shares it with another prepared call. The bridge has a separate terminal `AtomicBoolean` so callback success/error, cancellation, watchdog, decode failure, and synchronous exception elect one terminal outcome without a retry.

**When to use:** [VERIFIED: codebase tests] Every `PreparedInvocation.invoke()`; do not share consumption state across independently prepared calls.

```kotlin
// Source: existing staged and bridge behavior
if (!coordinatorPreparedGuard.compareAndSet(false, true)) {
    return InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
}
return coordinator.invoke(issued, arguments)

continuation.invokeOnCancellation {
    signal.cancel()
    finish { if (dispatchStarted.get()) CancelledAfterDispatch() else CancelledBeforeDispatch() }
}
```

[CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] Cancellation and completion can race; retain an explicit atomic terminal winner and make cancellation propagation idempotent rather than assuming callback order.

[CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] The platform method accepts one `CancellationSignal` and one `OutcomeReceiver` for an execution request. Preserve the bridge's single executor call and pass the same signal that its coroutine cancellation handler cancels; do not introduce a second dispatch route during extraction.

### Pattern 4: Post-terminal, fail-open diagnostics

**What:** [VERIFIED: codebase grep] Construct the authoritative outcome first, then invoke a private terminal observer inside `try/catch`. `DiagnosticController.observeTerminal` performs non-suspending admission to a bounded queue; storage failures set `unavailable` and affect only subsequent history reads.

**When to use:** [VERIFIED: DurableDiagnosticsInvocationTest] For every terminal result, including cancellation/timeout/provider failure, without retrying transport or replacing the result.

### Anti-Patterns to Avoid

- **Moving raw metadata into a public staged handle:** [VERIFIED: requirements] This allows consumer-visible values to become authority; retain metadata only in private registry witnesses.
- **Re-discovering and substituting a matching function during invocation:** [VERIFIED: CONTEXT] Exact recheck validates the issued target; it must never select a replacement.
- **Combining the prepared-call guard and terminal callback guard:** [VERIFIED: codebase architecture] They protect distinct races—dispatch admission versus terminal outcome selection—and collapsing them obscures at-most-once reasoning.
- **Making reflection control classes production-public to simplify tests:** [VERIFIED: CONTEXT] Test fakes, raw builders, store failures, and counters must remain in Android test source sets.
- **Letting diagnostic failure escape `invoke()`:** [VERIFIED: DurableDiagnosticsInvocationTest] It changes the authoritative outcome and violates fail-open isolation.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---|---|---|---|
| Callback-to-coroutine cancellation bridge | Blocking wait, polling loop, or custom continuation | Existing `suspendCancellableCoroutine` bridge | [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] It is designed for cancellation-aware callback adaptation; retain current atomic guards around application-level outcome policy. |
| Capability authorization | Serializable token, descriptor equality, or public issuer | Private identity registry and opaque issued selection | [VERIFIED: Phase 22 verification] Exact descriptor reference identity is the verified authority witness. |
| Dispatch retry/recovery | Automatic retry, fallback discovery, replay | Closed `InvocationOutcome` mapping | [VERIFIED: requirements] The host receives typed recovery information without a second platform call. |
| Diagnostic recovery | Invocation retry when Room queue/open/append fails | Private `DiagnosticController` unavailable state | [VERIFIED: DiagnosticController.kt] Storage errors are observational and history returns `Unavailable`. |

**Key insight:** [VERIFIED: codebase tests] These mechanisms solve different failure domains; the implementation stays reliable by composing them in strict order—authority → one-shot admission → exact recheck → sole dispatch → terminal outcome → best-effort observation.

## Common Pitfalls

### Pitfall 1: Breaking identity authority during extraction

**What goes wrong:** [VERIFIED: codebase tests] A refactor changes a map key or parameter to equality-based comparison, allowing `issued.copy()` to reach private selection.

**Why it happens:** [VERIFIED: codebase grep] `FunctionDescriptor` is portable presentation data; only its exact discovered instance is an authority witness.

**How to avoid:** [VERIFIED: StagedWorkflowTracerTest] Preserve `===` at public session selection and `IdentityHashMap` in the authority registry; retain the copied-descriptor regression.

**Warning signs:** [VERIFIED: StagedWorkflowTracerTest] `selectionAttempts` increments or dispatch count becomes nonzero after selecting a copied descriptor.

### Pitfall 2: Recheck moved too early or after dispatch

**What goes wrong:** [VERIFIED: codebase tests] A stale issued target is not rejected at invocation time, or a replacement target is dispatched.

**How to avoid:** Per D-23-05, make coordinator admission consume its own per-prepared-call CAS, then call `recheckExact` immediately before the bridge; the bridge is a private implementation invoked only by the coordinator and must accept an already rechecked issued witness, not perform discovery/fallback.

**Warning signs:** [VERIFIED: AndroidInvocationNoRetryTest] Stale calls show `calls > 0`, `rechecks != 1`, or produce anything other than `STALE_SELECTION`.

### Pitfall 3: Cancellation changes outcome classification

**What goes wrong:** [VERIFIED: codebase grep] A refactor cancels the coroutine but does not cancel the platform signal, or labels cancellation based on callback timing rather than whether dispatch began.

**How to avoid:** [VERIFIED: codebase grep] Keep `dispatchStarted`, idempotent `signal.cancel()`, and the terminal CAS in the bridge. Preserve `CancelledBeforeDispatch` / `CancelledAfterDispatch` as existing typed outcomes.

**Warning signs:** [VERIFIED: AndroidInvocationNoRetryTest] Cancellation has a non-cancelled signal, more than one terminal observation, or a second dispatch.

### Pitfall 4: Diagnostics become an execution dependency

**What goes wrong:** [VERIFIED: DurableDiagnosticsInvocationTest] Failed store opening/append changes the invocation outcome, blocks completion, or triggers another platform call.

**How to avoid:** [VERIFIED: DiagnosticController.kt] Snapshot route before invocation, observe after a terminal winner, catch observer/store failures, and expose only `DiagnosticHistoryResult.Unavailable` on later reads.

**Warning signs:** [VERIFIED: DurableDiagnosticsInvocationTest] Control and failing-store outcome classes differ, or failing-store dispatch count exceeds one.

### Pitfall 5: Tests force production visibility wider

**What goes wrong:** [VERIFIED: codebase grep] Moving a helper makes platform transport, raw metadata, or factory controls public because tests need a fake.

**How to avoid:** [VERIFIED: CONTEXT] Keep tests in `src/test`; inject only narrow private/internal factory dependencies. Update reflection names once at the test fixture boundary, or replace reflection with module-internal test access only if the resulting type remains absent from facade signatures and consumer docs/AAR contract.

**Warning signs:** [VERIFIED: ApiCompatibilityTest/AndroidSdkAbiTest] A facade signature mentions a transport/test type, more than two public create factories exist, or docs/API artifacts name internal helpers.

## Code Examples

### Non-public composition root

```kotlin
// Source: recommended extraction from the current AppFunctionSdk behavior
object AppFunctionSdk {
    @JvmStatic fun create(context: Context): AppFunctionSdkClient =
        create(context, DiagnosticsConfiguration())

    @JvmStatic fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient {
        val diagnostics = AndroidDiagnostics(context.applicationContext, configuration)
        val authority = AndroidAuthorityDiscovery(context.applicationContext)
        val coordinator = AndroidInvocationCoordinator(authority, AndroidInvocationBridge(context.applicationContext))
        return StagedAndroidClient(authority, coordinator, diagnostics)
    }
}
```

[VERIFIED: AndroidSdkAbiTest] The exact component constructors are discretionary, but the compiled facade must continue to declare exactly those two public static factories returning `AppFunctionSdkClient`.

### Outcome-preserving terminal observation

```kotlin
// Source: existing AndroidInvocationBridge / DiagnosticController behavior
private fun finish(factory: () -> InvocationOutcome) {
    if (!completed.compareAndSet(false, true)) return
    val outcome = runCatching(factory).getOrElse { postDispatchException() }
    runCatching { diagnostics.observeTerminal(outcome.toTerminalDiagnostic(issued)) }
    watchdog?.let(scheduler::cancel)
    if (continuation.isActive) continuation.resume(outcome)
}
```

[VERIFIED: DurableDiagnosticsInvocationTest] The observation must not wrap, replace, retry, or otherwise mutate `outcome`.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|---|---|---|---|
| Public/API-side authority issuance and compatibility paths | Android-private authentic issued handles behind staged public interfaces | [VERIFIED: Phase 22 verification] Phase 22 | Phase 23 must preserve the post-reset public boundary rather than reintroducing a minting seam. |
| Monolithic Android adapter file | Focused private authority, invocation, and diagnostics components | [VERIFIED: Phase 23 CONTEXT] This phase | Responsibilities and failure-injection tests become independently maintainable without changing host behavior. |

**Deprecated/outdated:**

- [VERIFIED: Phase 22 verification] API-side staged authority issuance and v2.3 compatibility/migration paths are retired and must not reappear in private-component wiring.

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|---|---|---|
| — | No unverified implementation claim is required; recommended file names are explicitly discretionary rather than factual commitments. | Architecture Patterns | Low — planner may choose another non-public layout. |

## Open Questions (RESOLVED)

1. **Android test seam:** Keep production dependency interfaces, factories, raw-metadata witnesses, coordinator/bridge controls, and diagnostics controls Kotlin-`private` in their owning production files. `TestInvocationPlatform` remains in `src/test` and reaches only the smallest required construction seams through test-source reflection/proxies; its fakes, builders, counters, failing stores, and hooks never move into `src/main`. This avoids relying on unproven friend-path access and, per D-23-10/D-23-11, requires no production visibility widening. The staged release-AAR compiler-denial test will prove that every extracted private type remains inaccessible to an artifact-only consumer.

2. **Codec ownership:** `AndroidDiscoveryAuthority` owns metadata normalization, discovery response mapping, and raw-metadata-to-issued-witness conversion. `AndroidInvocationBridge` owns argument encoding, request construction, response decoding, and provider/platform failure mapping because those conversions terminate at the sole transport call. `AndroidInvocationCoordinator` owns only prepared-call admission, exact recheck, and the stale/availability branch; it does not duplicate codecs or transport mapping. Move code with this ownership and preserve all existing conversion outcomes.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|---|---|---|---|---|
| Gradle wrapper / user cache | Android unit and release-AAR tests | ✗ in sandbox | [VERIFIED: attempted `./gradlew --version`] Wrapper could not create/open its `.gradle` distribution lock due to sandbox permission | Run the documented Gradle commands in the normal approved project environment. |
| JDK / Android Gradle toolchain | Android compilation and Robolectric | [VERIFIED: build files] Configured for Java 17, compile SDK 37, min SDK 36 | Existing project toolchain | — |
| Robolectric + coroutine test dependencies | Focused Android reliability tests | [VERIFIED: `agent-sdk-android/build.gradle.kts`] Declared in `testImplementation` | Existing project dependencies | — |

**Missing dependencies with no fallback:**

- [VERIFIED: environment probe] None for implementation; sandbox-only Gradle cache access prevents local execution here but not planning.

**Missing dependencies with fallback:**

- [VERIFIED: environment probe] Gradle verification must run outside this filesystem sandbox using the project’s existing wrapper/cache access.

## Validation Architecture

### Test Framework

| Property | Value |
|---|---|
| Framework | [VERIFIED: build files] JUnit + Robolectric (SDK 36) + `kotlinx-coroutines-test` Android unit tests |
| Config file | [VERIFIED: build files] `agent-sdk-android/build.gradle.kts`; `testDebugUnitTest` depends on `bundleReleaseAar` |
| Quick run command | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` |
| Full suite command | `./gradlew releaseReadinessCheck` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|---|---|---|---|---|
| SDK-03 | Only exact issued descriptor can obtain private authority; public facade exposes exactly two portable factories | Robolectric + reflection/AAR boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ [VERIFIED: codebase files] |
| SDK-04 | Fresh exact recheck rejects stale target without substitution/dispatch | Robolectric | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` | ✅ [VERIFIED: codebase files] |
| SDK-04 | One prepared call dispatches at most once; cancellation maps typed before/after outcomes and signal cancellation | Robolectric + coroutines | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ [VERIFIED: codebase files] |
| SDK-04 | Diagnostic open/append failure leaves terminal outcome and dispatch count unchanged | Robolectric + injected failing store | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest' --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest'` | ✅ [VERIFIED: codebase files] |

### Sampling Rate

- **Per task commit:** [VERIFIED: test mapping] Run the focused class(es) for the component just moved, plus `ApiCompatibilityTest` when a seam or factory changes.
- **Per wave merge:** [VERIFIED: build files] `./gradlew :agent-sdk-android:testDebugUnitTest`.
- **Phase gate:** [VERIFIED: root build] `./gradlew releaseReadinessCheck` must be green; it includes Android unit tests, AAR assembly, API ABI/tests, and artifact-consumer probes.

### Wave 0 Gaps

- [ ] [VERIFIED: phase decisions] Add or explicitly retain a single focused contract test that asserts extracted components remain non-public/non-consumer-reachable while Android test-only fake controls stay under `src/test`.
- [ ] [VERIFIED: phase decisions] Add or explicitly retain a direct test showing the coordinator receives only the exact issued selection/witness at recheck and has no substitution branch.
- [ ] [VERIFIED: codebase inspection] Update `ApiCompatibilityTest` source-path assertions, which currently hard-code `AppFunctionSdk.kt` and names implementation helpers expected in that monolith.
- [ ] [VERIFIED: TestInvocationPlatform.kt] Update the reflection fixture or replace it with an equally private test seam after moving `createStaged` and bridge nested interfaces; do not leave brittle old class-name lookups.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---|---|---|
| V2 Authentication | No | [VERIFIED: phase scope] No user authentication feature is introduced. |
| V3 Session Management | No | [VERIFIED: phase scope] Staged handles are local invocation authority, not user sessions. |
| V4 Access Control | Yes | [VERIFIED: Phase 22 verification] Private identity witnesses, opaque issued selections, facade/AAR boundary tests, and exact recheck enforce authority. |
| V5 Input Validation | Yes | [VERIFIED: codebase grep] Existing preflight schema validation and Android argument encoding remain before dispatch. |
| V6 Cryptography | No new control | [VERIFIED: phase scope] No cryptographic feature changes; diagnostic namespace hashing remains existing private behavior. |

### Known Threat Patterns for Android staged invocation

| Pattern | STRIDE | Standard Mitigation |
|---|---|---|
| Forged equal descriptor reaches authority | Elevation of Privilege | [VERIFIED: StagedWorkflowTracerTest] Reference-identity session gate plus `IdentityHashMap` registry witnesses. |
| Stale selection dispatches a changed/replaced target | Tampering | [VERIFIED: AndroidDiscoverySupport] Exact recheck of package, ID, scope, enabled state, and fingerprint immediately before dispatch. |
| Cancellation/callback/timeout trigger repeated dispatch or conflicting outcome | Repudiation / Availability | [VERIFIED: AndroidInvocationBridge] Separate one-shot and terminal CAS guards, idempotent signal cancellation, one terminal observer. |
| Diagnostic store failure changes execution outcome | Availability | [VERIFIED: DurableDiagnosticsInvocationTest] Catch observer/store failure and report later history as unavailable only. |
| Test controls leak into consumer surface | Elevation of Privilege | [VERIFIED: ApiCompatibilityTest/AndroidSdkAbiTest] Keep controls in test sources and enforce facade/AAR signatures. |

## Sources

### Primary (HIGH confidence)

- [VERIFIED: codebase] `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — current authority, recheck, coordinator, bridge, cancellation, terminal and facade behavior.
- [VERIFIED: codebase] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/{StagedWorkflowTracerTest,AndroidInvocationNoRetryTest,AndroidInvocationBridgeTest,DurableDiagnosticsInvocationTest,TestInvocationPlatform}.kt` — existing invariant and failure-injection evidence.
- [VERIFIED: codebase] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/{ApiCompatibilityTest,AndroidSdkAbiTest,JavaBoundaryTest}.kt` — public/API/AAR isolation controls.
- [VERIFIED: planning artifacts] Phase 23 CONTEXT, REQUIREMENTS, ROADMAP, and Phase 22 verification — locked scope and predecessor public contract.

### Secondary (MEDIUM confidence)

- [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] — `executeAppFunction` request, callback, enabled-target, permission, and cancellation-signal contract.
- [CITED: https://github.com/kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/CancellableContinuation.kt] Coroutine continuation cancellation/resume race behavior used to validate retaining the bridge’s atomic terminal winner.

### Tertiary (LOW confidence)

- None.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — [VERIFIED: build files/codebase] no new dependency decision; existing Android, coroutines, Room and JDK primitives are directly inspected.
- Architecture: HIGH — [VERIFIED: codebase tests/CONTEXT] locked responsibility split maps directly to current implementation seams and regression tests.
- Pitfalls: HIGH — [VERIFIED: focused tests] each listed failure mode has existing code/test evidence.

**Research date:** 2026-08-05  
**Valid until:** 2026-09-04 for this codebase-specific refactor research; re-inspect if Phase 22/23 source changes before planning.
