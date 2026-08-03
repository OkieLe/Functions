# Agent SDK v2.3 host migration

Version 2.3 intentionally removes the v2.2 direct-operation surface. This release has no compatibility shim:
migrate a host to the staged, capability-based flow below. The host owns
target selection, editable arguments, confirmation rendering, and the one explicit approval
that dispatches a prepared call.

The public-only executable companion is
[`PublicHostFlowTest`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt).
It compiles discover → choose → prepare → immutable confirmation → explicit approve against only
the API and scripted public test support; it does not receive Android transport authority.

## Retired v2.2 operations

| Retired v2.2 direct operation | v2.3 staged equivalent | Required host behavior |
| --- | --- | --- |
| `discover(packageName)` | `AppFunctionSdkClient.discover(packageName)` | Handle a `DiscoveryOutcome`; only `Discovered` issues a `DiscoverySession`. Closed discovery problems are safe to render. |
| `select(snapshot, descriptor)` | `DiscoverySession.choose(descriptor)` | Let a person explicitly choose an exact descriptor issued by that session. Do not rank, substitute, or automatically target another descriptor. |
| `validateArguments(selection, arguments)` | `ChosenFunction.prepare(arguments)` | Preparation validates arguments and returns either a `PreparedInvocation` with its immutable confirmation or a closed `PreparationOutcome.Problem`, safe to render. |
| `revalidate(selection, freshSnapshot)` | prepare a new call from the current issued choice | There is no public revalidation authority. Editing arguments or changing the host's intended action requires a **re-prepare** from the issued `ChosenFunction`; never persist or reconstruct a capability. |
| `invoke(selection, arguments)` | `PreparedInvocation.invoke()` | Render the immutable confirmation first. Only explicit host approval invokes one prepared call; do not retry, replay, batch, or substitute a target. |

## Public-only staged example

The following is the same public flow compiled by `PublicHostFlowTest`; its test names are the
executable link for this guide.

```kotlin
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome

suspend fun prepareForExplicitApproval(
    client: AppFunctionSdkClient,
    packageName: String,
    descriptorChosenByPerson: FunctionDescriptor,
    editableArguments: PortableValue.Object,
    renderConfirmation: (ConfirmationSnapshot) -> Unit,
): PreparedInvocation? {
    val session = (client.discover(packageName) as? DiscoveryOutcome.Discovered)?.session ?: return null
    val choice = (session.choose(descriptorChosenByPerson) as? SelectionOutcome.Chosen)?.function ?: return null
    val prepared = (choice.prepare(editableArguments) as? PreparationOutcome.Prepared)?.invocation ?: return null
    renderConfirmation(prepared.confirmation) // immutable data, rendered before approval
    return prepared
}

suspend fun approveOnce(prepared: PreparedInvocation) = prepared.invoke()
```

The host retains `PreparedInvocation` only long enough to associate the rendered confirmation
with that explicit approval. A prepared call is **consumed before every terminal outcome**:
calling it again safely returns the closed unavailable outcome, including after a failed or
uncertain dispatch. `UncertainAfterDispatch` never requests an automatic retry; it may already
have reached the provider, so render the result and wait for a new person-initiated action.

## Lifetime and closed outcomes

- `PackageSnapshot` and its `FunctionDescriptor` display values are immutable presentation data:
  retain them for rendering, but a copied descriptor never substitutes for the exact descriptor
  issued in its session snapshot.
- `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are SDK-issued, in-memory,
  nonpersistable authority. Hosts cannot construct, serialize, persist, reconstruct, or substitute
  them. They cannot survive client or process recreation. After replacement or restart, discover
  again and have the host select and prepare again.
- Closed discovery, selection, preparation, and invocation outcomes are safe to render. They do
  not grant an alternate target, structural authority, or a dispatch retry.
- If the person edits arguments after confirmation, discard that prepared authority and
  re-prepare from the still-issued choice before rendering a fresh immutable confirmation.

## Diagnostics remain beside discovery

Configure diagnostics and load bounded history on the **same configured AppFunctionSdkClient**
used for discovery. Configuration is observational and does not provide replay, deletion, or
retention control.

```kotlin
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticsConfiguration

fun enableDiagnostics(client: AppFunctionSdkClient) {
    client.updateDiagnosticsConfiguration(
        DiagnosticsConfiguration(captureEnabled = true, sharedPayloadByteLimit = 1024),
    )
}

suspend fun loadHistory(client: AppFunctionSdkClient) =
    client.diagnosticHistory(DiagnosticHistoryQuery(limit = 20))
```

## Host-flow checklist

1. Discover the package with the configured client and render its closed result or issued choices.
2. Record the person's explicit descriptor choice with `DiscoverySession.choose`.
3. Prepare the current arguments with `ChosenFunction.prepare` and render its immutable snapshot.
4. On an explicit approval action, invoke that `PreparedInvocation` exactly once and render its
   closed outcome.
5. After an edit, a consumed call, or client/process recreation, repeat the required discovery,
   choice, and preparation steps. Never use a compatibility adapter or automatic dispatch.
