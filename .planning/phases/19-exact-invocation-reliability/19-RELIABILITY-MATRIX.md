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
| Portable public boundary and normal release artifact | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ARTIFACT-PROVEN after the command passes | Public API source remains Android-free and the normally assembled release AAR exposes only the supported portable static factory contract, without Android metadata witnesses, callback, cancellation-signal, scheduler, clock, executor, or deterministic test controls on that facade. | A live invocation through Android's App Functions runtime or a guarantee that a device accepts, discovers, or executes the provider. |
| API-36+ live App Functions exactness and cancellation | Qualifying API-36+ device/emulator run with the installed provider, an external/privileged App Functions caller, and captured evidence for discovery, selected-target dispatch, cancellation, and persisted diagnostics. | **UNRUN — NOT RUNTIME-PROVEN** | Nothing yet. This row remains a visible release-evidence window. | It must not be inferred from LOCAL-PROVEN or ARTIFACT-PROVEN results. |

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
