# Architecture Patterns

**Domain:** Durable, privacy-controlled diagnostics for a UI-neutral Android App Functions SDK
**Researched:** 2026-07-30
**Confidence:** MEDIUM

## Recommended Architecture

Extend the two existing SDK modules; do not change Explorer. `:agent-sdk-api` owns Android-free diagnostic value types and host-facing operations. `:agent-sdk-android` owns a private Room implementation and returns a decorator around the existing discovery/invocation client. That decorator observes one closed invocation outcome but cannot change selection, exact recheck, dispatch, mapping, or retry behavior.

```text
Privileged host / future Explorer adapter
        │ portable models and suspend operations
        ▼
:agent-sdk-api
  AppFunctionClient + diagnostics contract
        │
        ▼
:agent-sdk-android
  AppFunctionSdk factory
       └─ DiagnosticsDecoratingClient ─────┐
          │ delegates                       │ writes/queries
          ▼                                 ▼
  AndroidDiscoveryClient             DiagnosticHistoryRepository
          │                                 │
          ▼                                 ▼
 AndroidInvocationCoordinator      Room DAO / private database
          │
          ▼
 AndroidX / platform AppFunctionManager
```

The dependency direction is one-way: a future Explorer adapter depends on the SDK public API, while neither SDK module imports Explorer, Todo, Compose, ViewModel, or Explorer Room types.

### Component Boundaries

| Component | Responsibility | Communicates with |
|---|---|---|
| `:agent-sdk-api` diagnostics models | Serializable configuration, retention policy, record envelope, filters, opaque cursor, viewport, payload-capture state | Host, tests, future Explorer adapter; no Android dependencies |
| `AppFunctionClient` diagnostics capability | Runtime configuration update and bounded history viewport query alongside existing discover/select/validate/invoke operations | Public models only |
| `AppFunctionSdk` factory | Accepts initial configuration and application context; builds base client plus history implementation | Android private implementation |
| `DiagnosticsDecoratingClient` | Snapshots configuration, delegates exactly once, then records an envelope and optional payloads | Existing client, repository |
| Existing `AndroidDiscoveryClient` | Owns raw metadata witnesses, argument validation, recheck, exact dispatch | Android discovery/coordinator only |
| `DiagnosticHistoryRepository` | Serializes allowed payloads, runs viewport reads and retention | DAO and injected clock |
| Room DAO/database | Versioned rows, deterministic filtered keyset SQL, atomic retention | Repository only |
| Future `ExplorerSdkAdapter` | Translates SDK values to Explorer catalog/form/result/history UI models while preserving confirmation UX | SDK public API only |

## Public Contract Shape

Keep new public values Android-free and immutable. Exact names should follow repository conventions, but the seam needs a configuration, bounded query, serializable viewport, and no mutation operation for history.

```kotlin
@Serializable
data class DiagnosticsConfiguration(
    val captureSerializedPayloads: Boolean = false,
    val retention: HistoryRetention,
)

@Serializable
data class HistoryQuery(
    val packageName: String? = null,
    val functionId: String? = null,
    val outcome: InvocationCode? = null,
    val occurredFromEpochMillis: Long? = null,
    val occurredUntilEpochMillis: Long? = null,
    val before: HistoryCursor? = null,
    val limit: Int,
)

interface AppFunctionClient {
    suspend fun invoke(selection: SelectedFunction, arguments: PortableValue.Object): InvocationOutcome
    suspend fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration)
    suspend fun queryInvocationHistory(query: HistoryQuery): HistoryViewport
}
```

`HistoryViewport` contains bounded envelope/payload-presence values and an opaque `nextCursor`; it must not expose Room entities, `Flow`, `PagingSource`, raw JSON columns, `Context`, AndroidX types, or a clear/delete operation. Payload details, if exposed, are an explicit bounded record-detail operation, never implicit in a list viewport.

The existing `AppFunctionSdk.create(context)` remains compatible by using a privacy-safe default. The new factory configuration establishes count/age retention and disabled payload capture. Runtime update replaces configuration for later calls and invokes retention immediately; it cannot synthesize payloads for older rows.

## Invocation and Retention Flow

```text
Host invokes immutable target + portable arguments
  → decorator snapshots configuration
  → existing client validates/rechecks/dispatches once
  → receives existing terminal InvocationOutcome
  → creates safe envelope (identity, time, outcome; no raw values)
  → if capture is enabled, serializes bounded canonical args/outcome
  → Room transaction: insert + age prune + count prune
  → returns original InvocationOutcome unchanged

Host updates configuration
  → atomically replaces current configuration
  → Room transaction immediately applies count/age limits

Host queries history
  → validates bounded filter/cursor
  → DAO filters package/function/outcome/time
  → orders capturedAtMillis DESC, recordId DESC; fetches limit + 1
  → returns entries and opaque next cursor
```

Inject a wall clock for deterministic age tests and use record IDs as the timestamp tie-breaker. Use the same sort order for retention and viewport SQL. Keyset pagination over `(capturedAtMillis, recordId)` avoids offset duplication/skips when new rows arrive. Select composite indexes from the concrete DAO queries, but timestamp and exact package/function/outcome filters are the mandatory access patterns.

Persist only after the existing call reaches a terminal result, including local rejection and availability/policy outcomes. Do not add a `DISPATCHING` state unless crash-recovery becomes a stated requirement: the current public outcome is terminal, and write-after-outcome cannot replay a remote dispatch. A history-store failure is diagnostic-only—it must return the original outcome, never retry the call, and never fall back to Logcat payload logging.

## Patterns to Follow

### Decorator around the existing client

Build `AndroidDiscoveryClient` unchanged, then wrap it before returning it from `AppFunctionSdk.create`. The existing client owns identity-witness maps and the exact single-dispatch path; persistence inside `AndroidInvocationBridge` would miss local rejections and risks tested no-retry behavior.

### Immutable configuration snapshot

Guard configuration with mutex/atomic state and snapshot it at invocation entry. A runtime update therefore cannot make one record claim a different capture policy than the serializer used. Apply retention after the configuration replacement.

### Safe envelope separate from payload

Store identity/timing/outcome in normal columns and optional canonical JSON in nullable payload columns (or an FK table), with a capture marker and schema version. Missing payload means “not captured,” not a null request/result. Only existing SDK `PortableValue` and `InvocationOutcome` representations may be persisted.

### Documentation-first Explorer seam

Publish an adoption guide mapping Explorer catalog, selection, form values, confirmation, outcome surface, and history screen to SDK values. The later adapter lives in Explorer and preserves its human confirmation policy above the SDK invocation operation. No current Explorer migration or dependency is needed.

## Anti-Patterns to Avoid

### Leaking Room or Android types

This forces hosts to share storage/lifecycle choices and makes the AndroidX alpha transport part of the stable API. Return serializable snapshots/cursors; retain Android and Room internals.

### Recording raw platform transport

`AppFunctionData`, bundles, parcelables, exception objects, and stack traces are neither durable nor privacy-safe SDK values. Serialize only portable arguments/outcomes, and only when the per-call config snapshot explicitly permits it.

### Background cleanup or host clearing

Workers add timing/power/boot behavior, while a clear API violates automatic retention/no-manual-clear requirements. Prune synchronously in history write/config-update transactions; expose no clear/delete/file API.

### SDK dependency on Explorer

It reverses the intended seam and blocks generic hosts on a UI app. Explorer adapts to SDK values later; SDK never depends on Explorer.

## Scalability Considerations

| Concern | Bounded approach |
|---|---|
| Repeated host calls | One small terminal row per call; count and age pruning cap growth. |
| Large payloads | Capture defaults off; serializer reuses SDK conversion budgets plus an explicit persisted-byte ceiling. |
| Concurrent calls/config changes | Snapshot per invocation; Room transactions serialize insert/prune operations. |
| UI adoption | Suspend snapshot viewports let Explorer adapt without Room, Paging, or SDK UI dependencies. |

## Sources

- [Room overview](https://developer.android.com/training/data-storage/room) and [Room DAOs](https://developer.android.com/training/data-storage/room/accessing-data) — structured persistence, DAO query/transaction boundaries, and migrations. **MEDIUM** (official).
- [Android data-layer guidance](https://developer.android.com/topic/architecture/data-layer) — repositories/data sources keep storage implementation behind application boundaries. **MEDIUM** (official).
- [Kotlin JSON configuration](https://kotlinlang.org/docs/serialization-json-configuration.html) — fixed serializer configuration is part of durable JSON schema. **MEDIUM** (official).
- [Android privacy guidance](https://developer.android.com/privacy) — minimize collection, supporting envelope-default and explicit payload capture. **MEDIUM** (official).

## Research Flags

- Adding diagnostics directly to `AppFunctionClient` is the smallest stable host seam; compatibility defaults may be needed for current fake clients.
- Validate concrete composite indexes through DAO query-plan tests.
- Add upgrade/migration tests before publishing diagnostics schema.
