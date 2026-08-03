# Architecture Patterns

**Domain:** Kotlin/Android App Functions Agent SDK quality and Explorer-migration readiness
**Researched:** 2026-08-03
**Confidence:** MEDIUM

## Recommended Architecture

Keep the two published modules, but deliberately replace the current all-purpose `AppFunctionClient` workflow with a small, explicit host facade. The public API must express the only valid path — discover a package, choose an issued function, validate a concrete request, then invoke once — while `:agent-sdk-android` retains AndroidX metadata, raw witnesses, platform policy checks, and Room behind that facade.

```text
Future Explorer / any privileged host
  owns UI state, confirmation, navigation, and host policy
                  │ Android-free SDK API
                  ▼
:agent-sdk-api
  AppFunctionSdkClient (facade) ── discovery → issued selection → prepared call
  DiagnosticsReader / DiagnosticsPolicy
  immutable serializable request, outcome, and history values
                  │ implementation only
                  ▼
:agent-sdk-android
  AndroidSdkClient
  ├── AndroidDiscoveryAdapter     (AppFunctionManager search/status/version gates)
  ├── SelectionRegistry           (bounded private raw-metadata witnesses)
  ├── InvocationCoordinator       (preflight → exact recheck → sole dispatch)
  └── DiagnosticsSink/Reader      (private Room + cursor codec)
                  │
                  ▼
Android AppFunctionManager / privileged platform boundary
```

The migration seam remains one-way: Explorer consumes only `:agent-sdk-api` and creates the Android implementation through `AppFunctionSdk`. Neither SDK module imports Explorer, Compose, Todo, or Explorer persistence. The host retains explicit confirmation above `invoke`; the SDK never selects autonomously or retries a dispatched action.

### Component Boundaries

| Component | Responsibility | Communicates With |
|---|---|---|
| `:agent-sdk-api` workflow facade | Public, Android-free discover/select/preflight/invoke operations and closed outcomes | Hosts and Android implementation |
| `DiscoverySession` / issued catalog handle | Makes a successful discovery the capability needed to select; owns no Android transport | Facade and private registry token |
| `PreparedInvocation` | Immutable, selection-bound request after preflight; presents exactly one `invoke()` operation | Host confirmation UI and invocation coordinator |
| `DiagnosticsReader` and `DiagnosticsPolicy` | Typed bounded pages and explicit prospective capture policy, separate from call execution ergonomics | Host and private diagnostics adapter |
| `AndroidDiscoveryAdapter` | Package grammar, manager availability, scoped search, API 36/37 capability differences, normalization | `AppFunctionManager`, private witness registry |
| `SelectionRegistry` | Bounded association of issued public handles with raw metadata; invalidates stale/revoked issuance | Discovery adapter and invocation coordinator |
| `InvocationCoordinator` | Validates portable values, performs exact original-target recheck, then reaches the sole dispatch bridge | Registry, encoder, bridge |
| `AndroidInvocationBridge` | The only production `executeAppFunction` call; terminal gate, timeout classification, cancellation semantics, decode | Platform and diagnostic observer |
| `DiagnosticsSink/Reader` | Fail-open, serialized asynchronous record persistence; Room migration, typed cursor pages | Bridge observation and host history queries |
| Explorer adapter (future, Explorer-owned) | Maps catalog/form/confirmation/outcome/history view state to public SDK values | SDK public API only |

### Public Contract Shape

The existing interface forces hosts to retain both a `DiscoveryResult.Success` and a `FunctionDescriptor`, call `select`, separately call `validateArguments`, and then call `invoke`. It also supplies no-op/default implementations for execution and diagnostics, which makes an incomplete fake appear operational. v2.3 permits breaking changes, so use one cohesive replacement rather than layering more default methods onto this interface.

```kotlin
interface AppFunctionSdkClient : AutoCloseable {
    suspend fun discover(packageName: String): DiscoveryOutcome
    suspend fun history(query: DiagnosticHistoryQuery): DiagnosticHistoryResult
    fun updateDiagnostics(policy: DiagnosticsPolicy)
}

interface DiscoverySession {
    val catalog: PackageSnapshot
    fun choose(descriptor: FunctionDescriptor): ChooseOutcome
}

interface ChosenFunction {
    fun prepare(arguments: PortableValue.Object): PrepareOutcome
}

interface PreparedInvocation {
    val summary: InvocationSummary // safe identity + schema-derived display data
    suspend fun invoke(): InvocationOutcome // exactly one host-confirmed attempt
}
```

`DiscoveryOutcome`, `ChooseOutcome`, and `PrepareOutcome` stay closed serializable result families analogous to the existing results. A `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are opaque, non-serializable capability handles issued by one client; their public snapshots remain serializable for rendering. This makes host code read left-to-right, prevents constructed `SelectedFunction` values from being mistaken for authorization, and keeps raw metadata private. `PreparedInvocation` is single-use: consume its local atomic gate before suspension, returning a closed `AlreadyAttempted`/selection-unavailable result on a duplicate press without redispatching.

Keep data-only values — `PackageSnapshot`, `FunctionDescriptor`, portable values, outcomes, diagnostics query/record/page — Android-free and immutable. Do not make Explorer's ViewModels, Room entities, `Flow`, `PagingSource`, `Context`, AndroidX metadata, exception instances, or callback transports public SDK types.

## Data Flow

```text
1. Host: client.discover(package)
   → Android adapter checks supported manager, privilege/visibility, searches only that package
   → normalizes metadata and issues a bounded session + raw witness registry entry
   → host renders serializable catalog

2. Host: session.choose(user-chosen descriptor)
   → registry verifies exact issued catalog member, enabled global scope, and provenance
   → returns opaque chosen-function handle

3. Host: chosen.prepare(form values)
   → portable schema validation + private Android encoder preflight
   → returns explicit renderable rejection or one single-use prepared invocation

4. Host: user confirms → prepared.invoke()
   → consume prepared handle
   → exact recheck of original package/function/fingerprint; never search for a replacement
   → sole bridge dispatch and terminal outcome mapping; no retry after dispatch
   → terminal observer queues a fail-open diagnostic record
   → return original closed outcome unchanged

5. Host: client.history(query)
   → private Room DAO applies exact AND filters and authenticated cursor snapshot
   → returns bounded public page; host owns pagination and rendering
```

For API 36, treat discovery and execution as the baseline already verified by the repository. Encapsulate API 37+ scope/observer/visibility additions in `AndroidDiscoveryAdapter` capability branches, returning explicit unsupported/availability states rather than leaking build-version checks across client flow code. The platform is still experimental, so that adapter becomes the small replacement point when AndroidX/platform signatures move.

Diagnostics remain observational: record only after the terminal bridge boundary, never turn storage failures into invocation failures, and never let history write timing create a retry. Give the client explicit application-lifetime ownership (`close()` cancels the diagnostics scope and closes private storage); construct one client per host process/application rather than per Compose recomposition or screen.

## Patterns to Follow

### Capability pipeline, not a bag-of-methods client

**What:** Return opaque issued handles for each advancement of the explicit flow, but retain public immutable snapshots for rendering and durable host state.

**When:** All host discovery, confirmation, and invocation flows.

**Why:** It removes incidental host bookkeeping and makes the valid execution sequence visible in types. It also preserves the v2.1 identity-witness property without exporting Android metadata.

### Narrow Android adapter and one dispatch chokepoint

**What:** Move manager access, platform-version branching, recheck, raw-metadata ownership, and direct framework calls behind dedicated internal adapters. Preserve exactly one production `executeAppFunction` call site.

**When:** Android/App Functions alpha evolution and reliability work.

**Why:** It localizes preview API churn and makes one-attempt/no-retry proof mechanically auditable.

### Explicit lifecycle and structured diagnostic work

**What:** Make the factory return an `AutoCloseable` SDK client (or an explicit owner object); give its `SupervisorJob`, database, and observers a documented application scope. Serialize diagnostic writes through one sink/actor or transaction queue and expose a test drain hook only internally.

**When:** Factory, diagnostics, and host migration preparation.

**Why:** The current private background scope is unowned by the public client contract, so close/recreate and immediate-history ordering are otherwise ambiguous.

### Contract-first public API migration

**What:** Define the replacement API and one host-fixture flow first; delete obsolete default-method compatibility shims in the intentional v2.3 break, then add API dump/check validation and a concise migration guide.

**When:** Before changing Android implementation internals.

**Why:** A clean pre-Explorer break is cheaper than propagating today’s ergonomics into Explorer. Kotlin distinguishes source, binary, and behavioral compatibility; even when binary compatibility is intentionally broken, the new public surface needs a checked baseline.

### Private Room storage with migration proof

**What:** Keep Room entities/DAO/cursor codec internal, version schemas in source control, and test all historical migrations plus reopen/query behavior on API 36+.

**When:** Any diagnostics schema/index/cursor evolution.

**Why:** This keeps host APIs portable and follows Room’s migration model; device-side verification matters because host SQLite behavior can differ from Android devices.

## Anti-Patterns to Avoid

### Default execution/diagnostic methods on a fakeable interface

**What:** A public interface where unsupported implementations silently return `SystemFailure`, empty pages, or no-op configuration updates.

**Why bad:** It conflates “not implemented” with real platform failure and permits partial fakes to pass through production-looking host flows.

**Instead:** Require the cohesive facade for production capability; provide a deliberate `FakeAppFunctionSdkClient` test utility or explicit unsupported result only where a feature is truly optional.

### Passing `SelectedFunction` as the host’s long-lived execution authority

**What:** Treating a serializable selected value as sufficient to execute after arbitrary time or client lifecycle changes.

**Why bad:** It obscures witness ownership, makes stale selection handling indirect, and exposes a multi-step protocol as loosely connected calls.

**Instead:** Use opaque session/chosen/prepared handles while allowing serializable identity snapshots only for display/persistence. Require fresh discovery after process recreation.

### UI-dependent or SDK-owned confirmation

**What:** Add Explorer forms, ViewModels, navigation, or automatic confirmation into the SDK.

**Why bad:** It couples a generic privileged caller to one UI and weakens the established host-owned human confirmation boundary.

**Instead:** Return schema/summary values needed for UI; Explorer applies confirmation and calls the single-use prepared invocation.

### “Best effort” rediscovery or retry after dispatch

**What:** On stale target, timeout, callback anomaly, or cancellation, search again or invoke again automatically.

**Why bad:** A provider might already have performed a consequential mutation.

**Instead:** Recheck only the original target before dispatch; after dispatch return a closed uncertain terminal outcome and leave a new explicit host confirmation to create any future attempt.

### Public Room/history implementation details

**What:** Expose database names, rows, Room DAO/Flow/Paging APIs, raw cursor payload, or a host clearing operation.

**Why bad:** It fixes implementation choices in the SDK contract, makes privacy boundaries harder to maintain, and blocks storage redesign.

**Instead:** Public immutable filtered pages and opaque cursors only; private migration and retention policy remain implementation details.

## Scalability Considerations

| Concern | At 100 users / calls | At 10K calls | At 1M calls |
|---|---|---|---|
| Metadata discovery | Per-explicit-package search, small bounded witness registry | Evict sessions by age/count; never retain raw metadata in UI state | Keep only scoped discovery; consider manager observation as invalidation signal on supported API levels, not broad polling |
| Invocation correctness | One prepared handle and terminal atomic gate | Per-invocation state isolated; no global locks around platform callback | Keep bridge stateless except terminal gate; emit metrics/envelopes asynchronously |
| Diagnostics | Small Room rows, bounded public pages | Indexed filter + cursor queries; serialized writes; explicit client close | Retention/rotation policy requires a separate product decision; do not add silent data loss in v2.3 |
| Explorer migration | Public fixture proves workflow | Adapter maps public snapshots only | SDK remains UI-neutral; batch/observer behavior needs a dedicated later phase |

## Advisable Build Order

1. **Freeze behavioral invariants and public replacement contract.** Write API-level tests for issued-session provenance, explicit selection, single-use prepared invocation, closed failures, public-boundary isolation, and source/binary API baseline. Decide the intentional breaking package/type names before refactoring internals.
2. **Introduce the facade over current tested internals.** Implement discovery session, chosen-function, and prepared-invocation adapters atop the existing witness registry and coordinator; prove the exact old end-to-end flow still maps to one platform dispatch.
3. **Extract Android reliability seams.** Separate manager/version/permission discovery, selection registry, recheck coordinator, and bridge. Inject clock/scheduler/manager dependencies only internally; add API 36 and API 37 capability-branch regression suites.
4. **Own lifecycle and diagnostics delivery.** Return the closeable client/owner, cancel background work deterministically, define query-after-terminal ordering, and run Room schema/migration/reopen tests on qualifying API 36+ hardware or emulator.
5. **Publish host migration evidence.** Update the public-only fixture and adoption guide to the new linear flow, build a thin Explorer adapter prototype in test/fixture code only, and add release-AAR/API-dump gates. Do not migrate Explorer production screens in this milestone.

## Sources

- [AppFunctions overview](https://developer.android.com/ai/appfunctions) — caller permission, Android 16 availability, discovery/execution through `AppFunctionManager`, and experimental status. **LOW** (official page retrieved via WebSearch; provider classification was LOW).
- [AppFunctionManager API reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — API 37 observer and cross-package visibility surface. **LOW** (official page retrieved via WebSearch; provider classification was LOW).
- [Room testing guidance](https://developer.android.com/training/data-storage/room/testing-db) and [Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) — device-side DAO/migration testing and schema history. **LOW** (official pages retrieved via WebSearch; provider classification was LOW).
- [Kotlin backward-compatibility guidance](https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html) — source/binary/behavioral compatibility and API validation. **LOW** (official page retrieved via WebSearch; provider classification was LOW).

## Research Flags

- The platform’s API 37 observer/permission details are evolving; verify exact AndroidX/platform signatures during the implementation phase against the target SDK, rather than exporting them through the SDK facade.
- Decide whether a prepared invocation may survive configuration change only or must be invalidated by all new discovery; preserve the no-replacement/no-retry rule either way.
- A connected API 36+ Room migration/reopen test is still an evidence gap in project records and must become a v2.3 reliability gate.
- Before Explorer migration, validate that the new host flow can represent Explorer’s current schema-form, confirmation, and history state without leaking Explorer types back into SDK.
