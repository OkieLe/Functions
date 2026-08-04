---
phase: 19-exact-invocation-reliability
status: evidence-classified
---

# Phase 19 Reliability Evidence Matrix

This matrix classifies the evidence available for exact invocation, cancellation, and the
public SDK boundary. Each row can earn only the status stated here; passing a local test does
not upgrade any other row.

| Evidence area | Evidence and command | Status | What it demonstrates | What it does not demonstrate |
| --- | --- | --- | --- | --- |
| Deterministic local/Robolectric branches | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` | LOCAL-PROVEN after the command passes | Scripted discovery, exact-recheck, one-shot consumption, cancellation propagation, and first-terminal-wins branches at deterministic internal seams. | Live Android App Functions framework behavior, device permissions, or privileged platform dispatch. |
| Documented facade and normal release artifact | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'` | FACADE-CONTRACT-PROVEN after the command passes | Public API source remains Android-free. The normally assembled release AAR retains exactly `AppFunctionSdk.create(Context)` and `AppFunctionSdk.create(Context, DiagnosticsConfiguration)`, both returning the portable client; neither supported factory signature exposes Android metadata, callbacks, raw requests, cancellation signals, schedulers, clocks, executors, or test drivers. | Whole-AAR JVM invisibility. Kotlin-private/internal helper classes can be JVM-visible bytecode and remain unsupported implementation details under D-18; their presence is neither a supported API nor a RUN-04 failure. A live invocation through Android's App Functions runtime is also not proven. |
| API-36+ live App Functions exactness and cancellation | Qualifying API-36+ device/emulator run with the installed provider, an external/privileged App Functions caller, and captured evidence for discovery, selected-target dispatch, cancellation, and persisted diagnostics. | **UNRUN — NOT RUNTIME-PROVEN** | Nothing yet. This row remains a visible release-evidence window. | It must not be inferred from LOCAL-PROVEN or FACADE-CONTRACT-PROVEN results. |

## Required Live Runtime Evidence

Before the final row can become runtime-proven, run on a qualifying API-36+ target and retain
the following evidence at the privileged boundary:

1. The external caller discovers the installed provider and selects one advertised function.
2. A confirmed call dispatches only that selected function, with no rediscovery, substitute
   target, retry, replay, batch, or fallback.
3. Cancellation reaches the platform call; the host observes normal coroutine cancellation and
   diagnostics record a single terminal result with its correlation ID.
4. The Todo UI/history confirms the persisted result after the caller and provider activity are
   closed and reopened.

The deferred row is an evidence status only. It is not a retry or fallback behavior, and it is
not a substitute for deterministic local proof or release-artifact proof.

## D-18 Facade Scope

RUN-04 protects the documented `AppFunctionSdk` facade, not every class emitted into the Kotlin
release artifact. The contract tests inspect the two documented factory declarations and their
portable return type, while source checks keep reflection drivers under test source and keep
helper names out of public SDK documentation and the API baseline. An all-class archive scan may
still be useful diagnostic information, but it is not an acceptance criterion: Kotlin visibility
does not establish physical JVM invisibility, and R8 names do not establish host authority.
