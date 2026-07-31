# Future host adoption guide

This guide describes how a future Explorer-like host can use the public Agent SDK.
It is a host-owned flow: the SDK supplies public models and a client, while the host owns
presentation, navigation, selected-function state, confirmation inputs, and diagnostic
history state. The checked `:agent-sdk-host-fixture` unit test is the compilable companion
to this guide.

## Construct the client

Start by constructing the portable client through the supported configured Android factory.
The host owns both the Android application `Context` it passes in and its diagnostics
configuration. `DiagnosticsConfiguration()` starts with payload capture disabled; the host
can opt in later through the explicit policy flow below.

```kotlin
import android.content.Context
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.DiagnosticsConfiguration

fun createHostClient(context: Context): AppFunctionClient =
    AppFunctionSdk.create(context, DiagnosticsConfiguration())
```

This exact public construction is covered at API 36 by
`SupportedFactoryConstructionTest`. It runs whenever the existing
`:agent-sdk-host-fixture:testDebugUnitTest` member is included in the qualified phase matrix.

## State owned by the host

Keep the successful `DiscoveryResult.Success`, the descriptor chosen by the user, the
resulting `SelectedFunction`, and editable confirmation inputs in host state. A descriptor
is a display choice only: pass the exact descriptor from the returned snapshot back to the
same `AppFunctionClient` for selection. Do not construct, alter, cache across client
lifecycles, or automatically choose a descriptor.

```kotlin
data class HostState(
    val discovery: DiscoveryResult? = null,
    val chosenDescriptor: FunctionDescriptor? = null,
    val selection: SelectedFunction? = null,
    val confirmationArguments: PortableValue.Object = PortableValue.Object(emptyMap()),
    val diagnosticQuery: DiagnosticHistoryQuery = DiagnosticHistoryQuery(),
)
```

## Discover and render every result

Discovery is initiated by the host for a package selected by its user or product flow. Render
each closed result explicitly. Only `Success` provides a snapshot whose descriptors may be
shown for user selection.

```kotlin
suspend fun discoverForHost(packageName: String) {
    when (val result = client.discover(packageName)) {
        is DiscoveryResult.Success -> {
            state = state.copy(discovery = result)
            renderDescriptors(result.snapshot.functions, result.snapshot.rejectedFunctions)
        }
        is DiscoveryResult.InvalidPackage -> renderDiscoveryProblem(result.code, result.message)
        is DiscoveryResult.PackageUnavailable -> renderDiscoveryProblem(result.code, result.message)
        is DiscoveryResult.UnsupportedPlatform -> renderDiscoveryProblem(result.code, result.message)
        is DiscoveryResult.MissingPrivilege -> renderDiscoveryProblem(result.code, result.message)
        is DiscoveryResult.PackageNotFound -> renderDiscoveryProblem(result.code, result.message)
        is DiscoveryResult.VisibilityRestricted -> renderDiscoveryProblem(result.code, result.message)
    }
}
```

## User selection, confirmation, and exactly one invocation

When the user taps a displayed descriptor, select that exact member of the successful snapshot.
Never select a first match, rank candidates, use a fallback target, or ask the SDK to select on
the host's behalf. A successful selection opens host-owned confirmation UI. The user edits
`PortableValue.Object` arguments there, then explicitly confirms once.

```kotlin
fun chooseDescriptor(chosenByUser: FunctionDescriptor) {
    val snapshot = (state.discovery as? DiscoveryResult.Success) ?: return renderSelectionUnavailable()
    when (val selected = client.select(snapshot, chosenByUser)) {
        is SelectionResult.Selected -> {
            state = state.copy(chosenDescriptor = chosenByUser, selection = selected.selection)
            renderConfirmation(chosenByUser, state.confirmationArguments)
        }
        SelectionResult.NotInSnapshot -> renderSelectionProblem("The displayed discovery snapshot changed")
        SelectionResult.ProvenanceUnavailable -> renderSelectionProblem("Discovery is no longer usable")
        is SelectionResult.UnsupportedScope -> renderSelectionProblem("This scope cannot be invoked")
        SelectionResult.Disabled -> renderSelectionProblem("This function is disabled")
    }
}

suspend fun confirmOnce() {
    val selection = state.selection ?: return renderSelectionUnavailable()
    val arguments = state.confirmationArguments
    when (val preflight = client.validateArguments(selection, arguments)) {
        ArgumentPreflightResult.Accepted -> Unit
        is ArgumentPreflightResult.Rejected -> return renderArgumentProblem(preflight.diagnostic)
        ArgumentPreflightResult.Unavailable -> return renderSelectionUnavailable()
    }

    // This is the one explicit attempt for this user confirmation. Do not retry, replay,
    // batch, select a replacement target, or make a second automatic call from an outcome.
    when (val outcome = client.invoke(selection, arguments)) {
        is InvocationOutcome.Success -> renderSuccess(outcome.result)
        is InvocationOutcome.LocalRejection -> renderLocalRejection(outcome.code, outcome.diagnostic)
        is InvocationOutcome.AvailabilityOrPolicy -> renderAvailabilityOrPolicy(outcome.code)
        is InvocationOutcome.ProviderFailure -> renderProviderFailure(outcome.code, outcome.message)
        is InvocationOutcome.SystemFailure -> renderSystemFailure(outcome.code, outcome.message)
        is InvocationOutcome.UncertainAfterDispatch -> renderUncertain(outcome.code)
    }
}
```

An `UncertainAfterDispatch` means the target may have executed; it is not permission for the
host to retry. Render the outcome once and let a person choose any later, new action.

## Diagnostics policy is explicit and disabled by default

Use the default configuration unless the host deliberately offers a bounded-capture setting.
The public policy is prospective and does not grant history deletion, retention management,
payload search, or health controls.

```kotlin
// Default: no payload capture.
client.updateDiagnosticsConfiguration(DiagnosticsConfiguration())

// Only after an explicit host opt-in. The host picks and displays its bounded limit.
client.updateDiagnosticsConfiguration(
    DiagnosticsConfiguration.normalized(
        captureEnabled = true,
        sharedPayloadByteLimit = 64 * 1024,
    ),
)
```

## Typed diagnostic history viewports

The host owns the filters and continuation cursor. Build a `DiagnosticHistoryQuery` with exact
package, function, category, and inclusive time filters as needed; filters combine with AND
semantics. Render a `Page` and retain its `nextCursor` for an explicit next-page action.

```kotlin
suspend fun loadHistory(query: DiagnosticHistoryQuery) {
    when (val result = client.diagnosticHistory(query)) {
        is DiagnosticHistoryResult.Page -> {
            state = state.copy(diagnosticQuery = result.query)
            renderHistory(records = result.records, nextCursor = result.nextCursor)
        }
        DiagnosticHistoryResult.InvalidCursor -> {
            // Restart only with the same filters and an empty cursor; never broaden or alter filters.
            val restart = query.copy(cursor = null)
            state = state.copy(diagnosticQuery = restart)
            loadHistory(restart)
        }
    }
}

fun loadNextPage() {
    val cursor = lastRenderedNextCursor ?: return
    loadHistory(state.diagnosticQuery.copy(cursor = cursor))
}
```

Render only public `DiagnosticRecord` fields. Captured request/result JSON is absent unless the
host explicitly enabled bounded capture and the SDK safely retained both values.

## Deliberately deferred

This phase ships no public adapter, Explorer migration, Explorer dependency, Todo dependency,
UI implementation, or persistence implementation. It does not make the SDK select functions,
confirm requests, render screens, or retain host state. The public-only fixture has no
connected-device test; SDK-owned Android tests remain responsible for API-36 migration proof.
