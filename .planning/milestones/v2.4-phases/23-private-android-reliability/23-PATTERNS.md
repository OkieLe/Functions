# Phase 23: Private Android Reliability - Pattern Map

**Mapped:** 2026-08-05  
**Files analyzed:** 12 planned new/modified files  
**Analogs found:** 12 / 12

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | provider/facade | request-response | same file lines 130-166 | exact |
| `.../internal/authority/AndroidAuthorityRegistry.kt` | service/registry | request-response | `AppFunctionSdk.kt` lines 871-918 | exact extraction |
| `.../internal/authority/AndroidDiscoveryAuthority.kt` | service | request-response | `AppFunctionSdk.kt` lines 172-274, 388-538 | exact extraction |
| `.../internal/invocation/AndroidInvocationCoordinator.kt` | coordinator/service | request-response | `AppFunctionSdk.kt` lines 539-570 | exact extraction |
| `.../internal/invocation/AndroidInvocationBridge.kt` | transport/service | request-response | `AppFunctionSdk.kt` lines 572-764 | exact extraction |
| `.../internal/diagnostics/DiagnosticController.kt` | controller/store adapter | event-driven, file-I/O | same file lines 27-101 | exact |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` | test utility/fake | request-response, event-driven | same file lines 29-201 | exact |
| `.../StagedWorkflowTracerTest.kt` | test | request-response | same file lines 26-74 | exact |
| `.../AndroidInvocationNoRetryTest.kt` | test | request-response, cancellation | same file lines 56-125 | exact |
| `.../DurableDiagnosticsInvocationTest.kt` | test | event-driven, file-I/O | same file lines 29-107 | exact |
| `.../ApiCompatibilityTest.kt` | boundary test | transform/reflection | same file lines 15-58 | exact |
| `.../JavaBoundaryTest.kt` / `AndroidSdkAbiTest.kt` | boundary test | reflection/artifact I/O | same files lines 18-28 / 19-56 | exact |

The private authority and invocation paths are currently nested/top-level private declarations in the monolith. The proposed filenames are from research, not locked names; retain Kotlin `private` whenever the dependency does not cross its owning file, and use the narrowest module-internal seam only where Android tests need it.

## Pattern Assignments

### `AppFunctionSdk.kt` (public facade, request-response)

**Analog:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` lines 130-166.

**Facade and factory pattern:** keep exactly two public static factories; compose private dependencies behind them. The internal staged/test creation route must not appear in the public method set.

```kotlin
object AppFunctionSdk {
    @JvmStatic
    fun create(context: Context): AppFunctionSdkClient = create(context, DiagnosticsConfiguration())

    @JvmStatic
    fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient =
        StagedAndroidClient(/* private composition graph */)
}
```

Copy the two-factory signature from lines 131-140, then move the existing private test factory at lines 142-166 behind the new private component factory/seam. Do not add an overload that mentions metadata, issued selections, transport, Room, diagnostics stores, executors, or fakes.

### `internal/authority/AndroidAuthorityRegistry.kt` (registry, request-response)

**Analog:** `AppFunctionSdk.kt` lines 871-918 (`CapabilityRegistry`).

**Identity-witness pattern:** preserve `IdentityHashMap` for snapshots, descriptors, and issued selections; the authority object alone records raw Android metadata and mints an `IssuedSelection` after an identity lookup.

```kotlin
private val snapshots = IdentityHashMap<PackageSnapshot, SnapshotWitness>()
private val selections = IdentityHashMap<IssuedSelection, SelectionWitness>()

fun issue(snapshot: PackageSnapshot, descriptor: FunctionDescriptor): IssuedSelection? {
    val witness = snapshots[snapshot] ?: return null
    val rawMetadata = witness.metadata[descriptor] ?: return null
    val selection = IssuedSelection(/* descriptor fields */)
    selections[selection] = SelectionWitness(descriptor, rawMetadata)
    return selection
}
```

Keep bounded snapshot eviction (lines 876-884) coupled to removal of selection witnesses. Never replace identity maps with data-class/equality maps or expose `IssuedSelection`, raw metadata, or witness lookup through the facade.

### `internal/authority/AndroidDiscoveryAuthority.kt` (service, request-response)

**Analog:** `AppFunctionSdk.kt` lines 172-274 (`AndroidDiscoveryClient`) and 388-538 (`AndroidDiscoverySupport`).

**Selection and discovery pattern:** select only after enabled/scope checks and registry issuance; record raw metadata immediately when discovery returns a successful snapshot.

```kotlin
if (!descriptor.enabledAtDiscovery) return LegacySelection.Disabled
if (descriptor.scope != FunctionScope.GLOBAL) return LegacySelection.UnsupportedScope(descriptor.scope)
return capabilities.issue(snapshot.snapshot, descriptor)
    ?.let(LegacySelection::Selected)
    ?: LegacySelection.NotIssued
```

Use the public-session identity gate from lines 300-312 as the upstream guard:

```kotlin
if (snapshot.functions.none { it === descriptor }) {
    SelectionOutcome.NotIssued
} else {
    legacy.select(issued, descriptor)
}
```

This component should own raw discovery metadata, exact recheck implementation, and issued-selection lookup. The coordinator receives only an authentic private issued selection/witness; it must not rediscover or choose a replacement target.

### `internal/invocation/AndroidInvocationCoordinator.kt` (coordinator, request-response)

**Analog:** `AppFunctionSdk.kt` lines 539-570.

**Admission pattern:** the coordinator calls exact recheck immediately before its one transport call, maps non-confirmed evidence to existing closed outcomes, and has no fallback branch.

```kotlin
when (val fresh = dependencies.recheckExact(context, selection)) {
    ExactRecheck.Stale -> InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
    is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
    ExactRecheck.Confirmed -> dependencies.dispatch(/* exact issued witness */)
}
```

Keep the dependency shape at lines 355-375 narrow: recheck and dispatch only. The production implementation must route to the bridge; the test fake may inject it through test-only reflection or a non-public module seam.

### `internal/invocation/AndroidInvocationBridge.kt` (transport service, request-response/cancellation)

**Analog:** `AppFunctionSdk.kt` lines 572-764.

**Cancellation and terminal-winner pattern:** retain separate `AtomicBoolean`s for terminal completion, dispatch start, and cancellation-signal idempotency.

```kotlin
val completed = AtomicBoolean(false)
val dispatchStarted = AtomicBoolean(false)
val signalCancelled = AtomicBoolean(false)

continuation.invokeOnCancellation {
    cancelSignal()
    finish {
        if (dispatchStarted.get()) InvocationOutcome.CancelledAfterDispatch()
        else InvocationOutcome.CancelledBeforeDispatch()
    }
}
```

The sole direct `executeAppFunction` call remains in the private `ContextExecutor` (lines 756-764). Preserve the terminal CAS and response/error/timeout mapping at lines 661-731; extraction must not retry, replay, or expose platform exceptions.

**Terminal diagnostics pattern:** observe only after selecting the terminal outcome and swallow observer failure.

```kotlin
if (!completed.compareAndSet(false, true)) return
val terminal = try { outcome() } catch (_: Throwable) { postDispatchException() }
try { terminalObserver?.observe(/* terminal observation */) }
catch (_: Throwable) { /* fail-open */ }
if (continuation.isActive) continuation.resume(terminal)
```

### `internal/diagnostics/DiagnosticController.kt` (diagnostic controller/store adapter, event-driven/file-I/O)

**Analog:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt` lines 27-101.

**Fail-open queue/store pattern:** terminal observation is non-suspending and storage exceptions set only local history availability.

```kotlin
fun observeTerminal(route: String?, terminal: TerminalDiagnostic) {
    if (route == null || unavailable) return
    queue.trySend(QueueItem.Terminal(route, terminal))
}

private suspend fun drain(records: ReceiveChannel<QueueItem>) {
    for (item in records) when (item) {
        is QueueItem.Terminal -> try { getStore().append(item.route, item.terminal) }
            catch (_: Throwable) { unavailable = true }
    }
}
```

Preserve `history()`’s `Unavailable` conversion on store failure (lines 59-64) and the `(Context) -> DiagnosticStore` factory + terminal callback seam (lines 27-41). Do not make diagnostic failure a returned invocation outcome.

### `TestInvocationPlatform.kt` (test-only platform fake, request-response/event-driven)

**Analog:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` lines 29-201.

**Test seam pattern:** keep this driver entirely in `src/test`. It reflects/proxies the non-public dependencies, counts `rechecks` and `calls`, captures the platform `CancellationSignal`, and injects a failing diagnostic store.

```kotlin
when (method.name) {
    "recheckExact" -> { rechecks++; exactRecheck() }
    "dispatch" -> dispatch(args!!)
}
// ...
val storeFactory: ((Context) -> DiagnosticStore)? = if (failDiagnosticStoreOpen) {
    { error("test diagnostic store open failure") }
} else null
```

Update only its reflected class/method locations and argument shapes after extraction. Keep raw metadata builders, dispatch counters, scheduler/clock, and failure controls out of `src/main` and public facade signatures.

### Focused invariant tests (tests, request-response/cancellation/event-driven)

**Authority/exact-target analog:** `StagedWorkflowTracerTest.kt` lines 41-74.

```kotlin
assertEquals(InvocationCode.STALE_SELECTION, (outcome as InvocationOutcome.LocalRejection).code)
assertEquals(1, platform.rechecks)
assertEquals(0, platform.calls)
assertEquals(SelectionOutcome.NotIssued, session.choose(issued.copy()))
assertEquals(0, platform.selectionAttempts)
```

Retain these assertions after moving registry/discovery: copied public descriptors never reach issuance; a stale issued selection has exactly one recheck and no dispatch/substitution.

**One-shot/cancellation analog:** `AndroidInvocationNoRetryTest.kt` lines 56-125.

```kotlin
invocation.cancel(); yield()
assertEquals(1, platform.calls)
assertTrue(checkNotNull(platform.signal).isCanceled)
assertEquals(InvocationCode.CANCELLED_AFTER_DISPATCH, platform.terminalObservations.single().outcomeCode)
```

Also retain the consumed stale call regression (lines 81-105): its second invocation returns `PREPARED_CALL_UNAVAILABLE`; only a fresh preparation permits another dispatch.

**Fail-open diagnostics analog:** `DurableDiagnosticsInvocationTest.kt` lines 50-68.

```kotlin
assertEquals(controlOutcome::class, enabledOutcome::class)
assertEquals(1, control.calls)
assertEquals(1, enabled.calls)
assertEquals(DiagnosticHistoryResult.Unavailable, enabledClient.diagnosticHistory(DiagnosticHistoryQuery()))
```

Compare a no-diagnostics control with an enabled-but-failing store. Assert same terminal outcome class and no additional dispatch, then assert unavailable only on later diagnostic history.

### API/AAR boundary tests (tests, reflection/artifact I/O)

**Source/API analog:** `ApiCompatibilityTest.kt` lines 15-58. Preserve exactly two public `create` factories and prohibit platform authority/test types in their parameter/return types. Update the old monolith source assertion to inspect the extracted private files/package instead of requiring helpers to remain textually in `AppFunctionSdk.kt`.

**Java/AAR analogs:** `JavaBoundaryTest.kt` lines 18-28 and `AndroidSdkAbiTest.kt` lines 19-56. Continue checking that the facade has no `DiagnosticStore` parameter/return type and inspect only the documented facade factories in the release AAR. Add/retain an extracted-components assertion that test controls remain test-source-only and no private authority/transport/store type is consumer-reachable.

## Shared Patterns

### Private authority

**Sources:** `AppFunctionSdk.kt` lines 300-312 and 871-918.  
**Apply to:** discovery, choose, prepare, coordinator input.

Use reference identity (`===`) for the public-session gate and `IdentityHashMap` for private raw-metadata/selection witnesses. Equality-compatible values are never authority.

### Closed outcomes and sole dispatch

**Sources:** `AppFunctionSdk.kt` lines 539-570, 654-731.  
**Apply to:** coordinator and bridge.

Recheck once immediately before dispatch; map stale/availability evidence before transport. One prepared-call CAS admits the coordinator, then one terminal CAS arbitrates callback/cancellation/watchdog/decode races. Only the bridge’s `ContextExecutor` calls Android transport.

### Fail-open diagnostics

**Sources:** `AppFunctionSdk.kt` lines 251-265, 661-690; `DiagnosticController.kt` lines 53-89.  
**Apply to:** terminal observation and diagnostic storage.

Take the diagnostic route at invocation start, choose the authoritative outcome, then perform best-effort observation inside `try/catch`. Storage errors affect future history (`Unavailable`) only.

### Test-only injection

**Source:** `TestInvocationPlatform.kt` lines 61-168.  
**Apply to:** all extracted private component seams.

Maintain the smallest private/internal factory/dependency seam necessary to inject exact recheck, bridge executor/scheduler/clock, raw discovery metadata, and failing diagnostic stores. Keep drivers and controls under Android test sources.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| None | — | — | Phase 23 is an extraction/refactor; every required behavior has a current implementation and focused regression analog. |

## Metadata

**Analog search scope:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android`, `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android`, diagnostics internals.  
**Files scanned:** 10 source/test analogs plus Phase 23 context and research.  
**Pattern extraction date:** 2026-08-05
