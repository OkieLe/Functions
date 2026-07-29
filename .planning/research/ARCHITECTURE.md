# Architecture Patterns

**Domain:** Independent Kotlin/Android SDK for privileged Android 16+ AI-agent callers of App Functions
**Researched:** 2026-07-29
**Confidence:** MEDIUM — primary Android documentation was cross-checked; the AndroidX App Functions API remains alpha and therefore needs implementation-phase API verification.

## Recommended Architecture

Build a small, layered SDK whose public contract consists only of Kotlin-serializable value objects and suspend/Flow APIs. Keep every AndroidX `AppFunction*` type, `Context`, `Bundle`/platform transport object, Room entity, and Explorer type behind internal adapters. An agent should discover a function in a chosen package, select a returned immutable target, construct a serializable request, and explicitly invoke that target. The SDK must never rank, choose, retry, or re-resolve a function on the caller's behalf.

```text
Privileged agent app
  │ public serializable API: descriptors, request/result nodes, typed outcomes
  ▼
agent-sdk-api ── AgentAppFunctionsClient ── AgentHistoryStore
  │                         │                         │
  │                   internal ports                   │
  ▼                         ▼                           ▼
agent-sdk-android      AndroidXAppFunctionsGateway   RoomHistoryStore
                              │                           │
                              ▼                           ▼
                  AppFunctionManager/AppFunctionData   app-private DB
                              │
                              ▼
                    Android App Functions system service
```

AndroidX `AppFunctionManager` supplies `searchAppFunctions`, `isAppFunctionEnabled`, and `executeAppFunction`; its `getInstance` can be unavailable on unsupported devices. Cross-package discovery is constrained by both `EXECUTE_APP_FUNCTIONS` authorization and `PackageManager.canPackageQuery`, while discovery metadata can be stale between lookup and execution. Treat those as first-class readiness and execution outcomes, not exceptional hidden implementation details. [AppFunctionManager reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager)

### Module and Package Boundaries

| Module / package | Owns | Must not depend on |
|---|---|---|
| `:agent-sdk-api` / `...agent.sdk.api` | Stable serializable public models, `AgentAppFunctionsClient` interface, typed outcomes, history query/value models | AndroidX App Functions, Android framework, Room, Explorer, Functions Todo |
| `:agent-sdk-android` / `...agent.sdk.android` | Android factory, readiness probe, AndroidX gateway, metadata/transport/error adapters | Explorer and provider application code |
| `...android.platform` (internal) | `AppFunctionManager` access and `AppFunctionMetadata` ↔ `FunctionDescriptor`, `ValueNode` ↔ `AppFunctionData` conversion | Public callers directly importing AndroidX types |
| `...android.history` (internal) | Room database, DAOs, retention, encrypted app-private storage selection, record recovery | Public Room/Paging entities and any UI model |
| `...android.migration` (internal or a later optional adapter artifact) | Explorer-to-SDK adapter only after Explorer migration begins | SDK core depending on Explorer |

Make the API artifact JVM-friendly if practical (`kotlinx.serialization` models and interfaces only), with the Android artifact providing `AgentAppFunctions.create(context, config)`. If build simplicity makes separate Gradle artifacts premature, retain exactly these package/visibility seams inside one `:agent-sdk` module; do not let that temporary packaging decision leak AndroidX data classes into public signatures.

### Public API Boundary

```kotlin
interface AgentAppFunctionsClient {
    suspend fun readiness(): SdkReadiness
    suspend fun discover(request: PackageDiscoveryRequest): DiscoveryResult
    suspend fun invoke(request: ExplicitInvocation): InvocationOutcome
    val history: InvocationHistory
}

@Serializable data class PackageDiscoveryRequest(val packageName: String)
@Serializable data class ExplicitInvocation(
    val target: SelectedFunction,
    val arguments: ObjectValue,
    val requestId: String? = null,
)
```

`SelectedFunction` is the durable caller-selected identity: package name, function ID, scope/activity identity when applicable, and a metadata fingerprint/version obtained during discovery. It is not a mutable UI selection and it is not an arbitrary natural-language name. `FunctionDescriptor` returns display/instruction metadata plus serializable parameter and response schemas; the agent owns the decision to turn one descriptor into `SelectedFunction`.

Use a sealed, `@Serializable` value tree rather than a JSON string or AndroidX type in the public ABI: `Absent` is represented by a missing object key, while `Null`, string, boolean, integer/long, finite float/double, bytes only if explicitly supported, list, and object are distinct nodes. Preserve the difference between omitted and explicit null. The platform adapter validates every node against the returned descriptor before creating `AppFunctionData.Builder`; `AppFunctionData` itself is a metadata-validated key/type mapping, which is why the adapter must retain the exact platform metadata internally. [AppFunctionData reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData)

Return `InvocationOutcome.Success(value, observation)` or `InvocationOutcome.Failure(error, observation)`—never throw platform exceptions through the public API. `observation` contains target, immutable request ID, timestamps, and history ID when recorded, but never a platform object or raw stack trace. A local validation failure never dispatches; an execution failure means dispatch may have reached the provider and is never automatically retried.

### Component Boundaries

| Component | Responsibility | Communicates with |
|---|---|---|
| `ReadinessProbe` | Separates unsupported feature, missing privilege, package-visibility limitation, and usable state | Android factory, platform gateway |
| `DiscoveryService` | Runs package-scoped search, normalizes metadata to descriptors, preserves scope/schema support warnings | Platform gateway, public API |
| `SelectionValidator` | Verifies target came from/equals caller's explicit selected descriptor; validates serializable arguments locally | Discovery descriptor, invocation service |
| `InvocationService` | Creates durable attempt, performs final enabled check, sends immutable explicit request, maps terminal result | gateway, history repository |
| `AndroidXAppFunctionsGateway` | Only component importing `AppFunctionManager`, `ExecuteAppFunctionRequest`, `AppFunctionData`, metadata classes and exceptions | Android platform |
| `TransportCodec` | Metadata-aware encode/decode plus bounded conversion policy; no persistence | gateway |
| `ErrorMapper` | Maps documented platform/AndroidX categories to stable SDK errors; preserves safe diagnostic code | gateway, invocation service |
| `HistoryRepository` | Writes safe audit row transactionally, payload capture policy, viewport reads, retention/recovery | Room DAO, public history API |

### Data Flow

```text
1. agent calls readiness() → SDK returns Ready / Unsupported / NotAuthorized / VisibilityLimited
2. agent calls discover(package) → platform search → descriptor + schema-support notices
3. agent explicitly selects returned target and supplies serializable arguments
4. SDK validates request locally; invalid → failure, no dispatch
5. SDK records DISPATCHING attempt → rechecks enabled state → encodes immutable AppFunctionData
6. SDK executes exact package + function (+ required activity ID) once
7. adapter decodes response or maps typed error → history terminal row → serializable outcome
```

The final enabled check is advisory rather than an authorization guarantee: metadata/state can change after discovery. The actual execution response is authoritative, so preserve `Disabled`, `FunctionNotFound`, and invalid-argument failures rather than silently discovering again and executing a changed target. Activity-scoped functions require an activity ID and otherwise produce function-not-found; global/service functions must not receive one. [AppFunctionMetadata scope reference](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata)

## Patterns to Follow

### Pattern 1: Capability-based readiness, not a Boolean permission check

**What:** Return a sealed `SdkReadiness` describing `UnsupportedPlatform`, `ManagerUnavailable`, `NotAuthorized`, `PackageNotVisible(package)`, and `Ready` (with API/build diagnostics). `readiness()` should be inexpensive and safe before discovery.

**When:** At agent startup and before surfacing a package-specific discovery failure.

**Why:** API 36 is the Android 16 floor, but manager support and privileged authorization are device/product properties. `EXECUTE_APP_FUNCTIONS` is internal|privileged|knownSigner and is currently granted only to privileged system apps or known signers; package visibility is a second independent gate. [Permission reference](https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS), [App Functions overview](https://developer.android.com/ai/appfunctions)

### Pattern 2: Explicit immutable invocation

**What:** Keep a discovered `SelectedFunction` and canonical `ObjectValue` immutable from the caller's final invocation call through dispatch. The SDK may reject a stale fingerprint before dispatch but may not replace it with a new function or arguments.

**When:** Every execution, including headless agents.

**Example:**

```kotlin
when (val result = client.invoke(ExplicitInvocation(selected, args))) {
    is InvocationOutcome.Success -> consume(result.value)
    is InvocationOutcome.Failure -> agentHandles(result.error) // no SDK retry
}
```

**Why:** The platform exposes a direct execution API for the supplied request. Selection, confirmation policy, and retry policy belong to the privileged agent, while the SDK must guarantee that it calls only that caller-supplied target. [AppFunctionManager execution API](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager#executeAppFunction(androidx.appfunctions.ExecuteAppFunctionRequest))

### Pattern 3: Audit envelope plus opt-in payload blobs

**What:** Persist a compact envelope for every invocation attempt by default—history ID, target package/function, selected metadata fingerprint, request ID, creation/dispatch/terminal times, outcome category, and error code. Store canonical serialized arguments and result only when `FullCapture.Enabled` is explicitly configured. Disabling capture stops new payload writes; it does not silently erase existing history. Provide an explicit purge API for callers that need deletion.

**When:** All calls; capture policy changes take effect on the next attempt.

**Why:** Diagnostic identity and full cross-app data have different privacy/retention requirements. This satisfies useful durable diagnosis without making raw request/result collection the SDK default.

### Pattern 4: Keyset history viewport, not public Paging

**What:** Expose a bounded, newest-first snapshot API:

```kotlin
suspend fun query(query: HistoryQuery): HistoryViewport
// HistoryQuery(limit 1..100, before: HistoryCursor?, packageName?, functionId?, outcome?)
// HistoryViewport(entries, nextCursor, capturedAt)
```

Order by `(occurredAtEpochMillis DESC, historyId DESC)` and encode both fields in an opaque cursor. The DAO uses the same tuple predicate plus `LIMIT limit + 1` to derive `nextCursor`.

**When:** Agent diagnostics, tool/UI adapters, and later Explorer migration.

**Why:** It provides deterministic bounded views that survive insertions better than offset pagination and does not commit the SDK ABI to Android Paging. Room can return `PagingSource`, but that is an implementation/UI integration option, not the SDK's public contract. [Room DAO paging guidance](https://developer.android.com/training/data-storage/room/accessing-data#paging)

## Error and Recovery Model

Map platform/AndroidX outcomes into a stable sealed error family: `Unsupported`, `NotAuthorized`, `PackageNotVisible`, `FunctionNotFound`, `Disabled`, `InvalidRequest` (with field path but no raw value), `UnsupportedSchema`, `CancelledBeforeDispatch`, `ProviderFailure(safeCode)`, `SystemFailure(safeCode)`, and `UnknownAfterDispatch`. Preserve the underlying category internally for diagnostics; raw exception text, extras, and stack traces are opt-in capture data only if they have a documented safe-redaction policy.

Create an `Attempted`/`Dispatching` record immediately before the one actual platform invocation and close it atomically as terminal after a response. At SDK initialization, convert abandoned dispatching rows to `UnknownAfterDispatch`; never replay them. Cancellation before entering the dispatch boundary may be `CancelledBeforeDispatch`; cancellation once dispatch begins is uncertain and becomes `UnknownAfterDispatch` unless a terminal platform response was received. This makes retry an explicit agent choice with a new request ID.

## Anti-Patterns to Avoid

### Leaking AndroidX data types

**Why bad:** It exposes an alpha API, couples every agent to API-level classes, makes test fakes difficult, and turns platform transport changes into binary/API breaking changes.

**Instead:** Public serializable descriptors and value nodes; one internal AndroidX adapter.

### Calling by a discovered display name or re-searching at dispatch

**Why bad:** A display string is not stable identity; re-search may select a changed or different function and violate caller-selected execution.

**Instead:** Require the package/function identity returned by discovery and execute the immutable `SelectedFunction` supplied by the caller.

### Default full payload history

**Why bad:** Function arguments and results can contain sensitive cross-app data. A history table that always captures them turns a diagnostic helper into a data-retention system.

**Instead:** Safe envelope by default; explicit capture configuration, bounded retention, and deletion/purge controls.

### Treating discovery success as execution readiness

**Why bad:** Search metadata may be stale; function state, package visibility, privilege, or activity scope can differ at execution time.

**Instead:** Report readiness separately, re-check enabled state immediately before dispatch, and map the execution response faithfully.

## Explorer Migration Seam

Do not move Explorer models into the SDK and do not add an SDK dependency on `:explorer`. Establish an adapter contract in Explorer later:

```text
Explorer UI/view-models → ExplorerSdkAdapter → AgentAppFunctionsClient
                                         ↘ Explorer-only form/confirmation/presentation models
```

Explorer can translate its existing catalog/form/result/history view state to SDK descriptors, `ObjectValue`, `InvocationOutcome`, and `HistoryViewport`. Its human confirmation remains a UI policy above `ExplicitInvocation`; SDK's guarantee is only that it executes exactly the supplied selected target. Initially keep the old Explorer gateway and SDK side-by-side behind one Explorer-local interface, run parity tests against the Todo fixture, then cut over. The SDK has no Gradle, source, resource, or test dependency on Explorer or Functions Todo.

## Phased Build Ordering

1. **Public contract and platform readiness** — Create API models, `AgentAppFunctionsClient`, Android factory, manager availability/authorization/visibility diagnostics, and fake gateway contract tests. This freezes the seam before Room or agents consume it.
2. **Package discovery and serializable normalization** — Implement package-filtered AndroidX search, metadata-to-descriptor conversion, supported-schema notices, and immutable selected targets. Test package visibility and deterministic descriptors on an API-36 privileged image.
3. **Explicit execution and codecs** — Implement metadata-aware request encoding, response decoding, final enabled check, single-dispatch state machine, and typed error mapping. Test success, disabled, missing, invalid request, and provider/system failure paths with an installed provider.
4. **History envelopes and viewports** — Add Room persistence, crash recovery, retention, opaque keyset cursors, safe default summaries, and explicit purge. Test process death around dispatch and newest-first bounded queries.
5. **Opt-in full capture and hardening** — Add versioned canonical payload serialization, enable/disable controls, retention/purge semantics, redaction limits, and migration tests. Confirm disabled-by-default behavior and no raw values in logs.
6. **Explorer adapter migration (separate milestone)** — Introduce the Explorer-local adapter, preserve confirmation UX, run old/new parity on the Todo fixture, then remove the Explorer gateway only after installed end-to-end evidence passes.

## Scalability Considerations

| Concern | At 100 calls | At 10K calls | At 1M calls |
|---|---|---|---|
| Discovery | One-shot package search and in-memory descriptors | Cache per package with invalidation/refresh policy | Keep SDK package-scoped; agent owns catalog indexing |
| Invocation | Serial coroutine calls and envelope writes | Indexed Room writes with bounded retention | Partition/archive is product policy; SDK must cap local history |
| History | Keyset viewport over indexed target/time columns | Same query with composite `(timestamp, id)` index | Mandatory retention/purge and no unbounded payload capture |
| Payload capture | Disabled by default | Explicit size caps and canonical serializer | Reject/truncate with explicit capture status; never unbounded blobs |

## Sources

- [Android App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16+ availability and caller authorization model (primary, MEDIUM confidence after cross-check).
- [AndroidX AppFunctionManager reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — discovery, visibility constraints, execution, enabled checks, and stale metadata warning (primary, MEDIUM).
- [AndroidX AppFunctionData reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData) — metadata-validated structured transport (primary, MEDIUM).
- [AndroidX AppFunctionMetadata reference](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — global versus activity scope and activity-ID execution requirement (primary, MEDIUM).
- [Android permission reference](https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS) — Android 16 privileged/known-signer restriction (primary, MEDIUM).
- [Room DAO access guidance](https://developer.android.com/training/data-storage/room/accessing-data#paging) — Room `PagingSource` availability, deliberately kept internal (primary, MEDIUM).

## Open Research Flags

- Validate the exact alpha10 exception/response surface and serialization support against the resolved artifacts before implementation; AndroidX reference pages evolve during alpha releases.
- Verify the target AOSP product's permission grant and package-visibility policy with an installed privileged SDK sample; manifest declaration alone cannot grant `EXECUTE_APP_FUNCTIONS`.
- Decide whether full capture needs an application-supplied encryption/key-management hook. The correct default is no raw capture; cryptography is not a substitute for that default.
