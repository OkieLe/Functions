# Feature Landscape: App Functions Agent SDK

**Domain:** Independent Kotlin/Android SDK for privileged Android 16+ AI-agent callers
**Researched:** 2026-07-29
**Confidence:** MEDIUM — recommendations are grounded in current official Android/AndroidX alpha10 references; the public App Functions caller surface remains pre-stable and must be installed-tested on the target AOSP image.

## Product Standard

The SDK is a deterministic caller boundary, not an agent planner or an Explorer replacement. It lets a privileged agent app discover only the functions it is allowed to see in one explicitly supplied package, choose a returned function identity itself, construct a serializable request, and receive a serializable terminal result. The SDK must never infer a target, select a function, retry a call, or hide a platform failure behind `null`/an empty collection.

AndroidX `AppFunctionMetadata` provides the material needed for a caller contract: package, function ID, enabled state, descriptions, parameters, response, schema/components, scope, and deprecation information. `ExecuteAppFunctionRequest` is explicitly addressed by target package and function identifier. Therefore the SDK should normalize those framework objects into its own immutable, serialization-safe models at the edge and retain no Android framework object in its public data model.

The useful v2.1 promise is deliberately narrow: package-scoped discovery, explicit invocation, portable diagnostic evidence, and a clean migration seam. It is not a general schema renderer, a natural-language tool planner, a scheduler, or a cross-app data store.

## Table Stakes

Features consumers reasonably require before they can trust a privileged agent-caller SDK.

| Feature | Why Expected | Complexity | Observable acceptance behavior |
|---|---|---:|---|
| Package-scoped discovery | Agent policy must choose which provider package is in scope before inspecting functions. | Med | `discover(packageName)` returns only that package's visible functions in deterministic ID order; an invalid/hidden/unqueryable package does not masquerade as an empty successful catalog. |
| Serializable metadata snapshot | Metadata must cross agent process/state boundaries without leaking AndroidX classes. | High | Every returned function has stable `packageName` + `functionId`, enabled/scope/deprecation state, human descriptions, and serializable parameter/response/schema summaries; it round-trips through the chosen serializer. |
| Explicit immutable invocation request | Android's request already requires target package, identifier, and parameters; the SDK must preserve that explicitness. | High | `invoke(request)` dispatches exactly the request's package/function/values; no discovered "current selection" or inferred target is used. |
| SDK-value ↔ platform-data conversion | `AppFunctionData` validates against metadata and is unsuitable as the SDK's portable public payload. | High | A supported serialized request converts to platform data using the selected metadata; unsupported/invalid shape produces a local structured conversion error before dispatch. A platform success/error converts back to a serializable result without exposing framework instances. |
| Closed, structured outcome algebra | Callers need to branch safely on success, caller error, provider error, platform/system error, and uncertain cancellation. | Med | Invocation returns one terminal `Success` or `Failure` result; it does not throw platform exceptions for normal remote outcomes and never returns a `null`/ambiguous success. |
| Cancellation semantics | Platform execution accepts cancellation, but cancellation does not imply provider rollback. | Med | Cancelling exposes `Cancelled`/`UnknownCompletion` according to what is known; no automatic replay occurs and history records the known terminal/uncertain state. |
| Opt-in diagnostic history | Agents need reproducible evidence, but cross-app payloads may be sensitive. | High | History identity/outcome rows persist locally and can be queried newest-first in bounded pages. Full payload capture is off after fresh install and stays off until the caller explicitly enables it. |
| Viewport query API | Diagnostics screens and agent tools need bounded, stable reads rather than unbounded list loads. | Low | `history(viewport)` accepts an opaque cursor or bounded offset/limit plus filters, returns `items`, `nextCursor`, and has no duplicate rows while rows are appended. |
| Clear capability/authorization failures | Cross-package discovery/execution depend on platform support, permissions, visibility, enablement, and policy. | Med | Unsupported device/profile, missing execution/discovery permission, package visibility, disabled function, not found, and enterprise denial produce distinguishable machine-readable codes. |

## Recommended Public API Ergonomics

Use one compact, coroutine-first façade with `Result`-as-data for remote/platform operations. Keep normal programmer mistakes (blank package, invalid page size, duplicate map keys) as local validation failures in the same result model only at public trust boundaries; do not use exceptions as routine control flow.

```kotlin
interface AppFunctionsAgentClient {
    suspend fun discover(packageName: String): DiscoveryResult
    suspend fun invoke(request: AgentInvocationRequest): AgentInvocationResult
    suspend fun history(query: InvocationHistoryQuery): InvocationHistoryPage
    suspend fun setFullPayloadCapture(enabled: Boolean): PayloadCaptureState
}

@Serializable
data class AgentFunctionMetadata(
    val packageName: String,
    val functionId: String,
    val enabled: Boolean,
    val scope: AgentFunctionScope,
    val description: String?,
    val parameters: List<AgentParameterMetadata>,
    val response: AgentTypeMetadata?,
    val deprecation: AgentDeprecation? = null,
)

@Serializable
data class AgentInvocationRequest(
    val packageName: String,
    val functionId: String,
    val arguments: AgentValue.Object,
    val activityId: String? = null,
)
```

`AgentValue` should be a sealed serializable value tree (absent is represented by an omitted object key, not a fake null): null, boolean, integer, decimal, string, byte string, list, and object. It must preserve the distinction between omitted and explicit null. The boundary converter is the sole owner of mapping that tree to/from `AppFunctionData` and checking it against the selected metadata. This avoids making client code compile against `AppFunctionData`, `Bundle`, `Parcelable`, or the moving platform request/response classes.

Metadata should be snapshots, never live mutable references. Include a schema/metadata fingerprint in the discovery result and optionally in `AgentInvocationRequest`; on invocation, reject a supplied stale fingerprint as `METADATA_CHANGED` before dispatch rather than silently applying a changed contract. This is a differentiator, not a mandatory first cut if the platform cannot provide a stable complete fingerprint; it can be computed over the SDK-normalized snapshot.

## Error Semantics

The SDK should expose a stable, closed error code while retaining the raw platform error code only as an optional diagnostic integer. Do not promise provider error-message stability: it may contain user data or implementation detail. Full provider messages/extras belong only in opt-in full capture, subject to explicit caller policy.

| SDK category/code | Maps from / condition | Caller behavior |
|---|---|---|
| `UNSUPPORTED_PLATFORM` | No supported App Functions manager/device/profile | Do not retry; surface a capability prerequisite. |
| `DISCOVERY_DENIED` / `PACKAGE_NOT_VISIBLE` | Permission or package-query boundary prevents discovery | Repair authorization/visibility; do not treat as no functions. |
| `FUNCTION_NOT_FOUND` | Platform function-not-found, or target absent from fresh scoped discovery | Rediscover and explicitly select again; never substitute a similar function. |
| `FUNCTION_DISABLED` | Platform disabled state | Report disabled; do not retry automatically. |
| `INVALID_REQUEST` | Local conversion failure or platform invalid argument | Correct the explicit request; return field/path diagnostics when safe. |
| `PROVIDER_FAILURE` | App/provider-category AppFunctionException | Preserve category and optional safe message; no automatic retry. |
| `PERMISSION_DENIED` / `POLICY_DISALLOWED` | Execute permission/enterprise policy denied | Repair caller authority or policy; never downgrade to discovery-only success. |
| `RATE_LIMITED` | Platform limit-exceeded | Let the agent policy choose a delayed *new* explicit call; SDK does not retry. |
| `CANCELLED` | Cancellation conclusively reported | Treat provider side effects as unknown unless result proves otherwise. |
| `SYSTEM_FAILURE` / `UNKNOWN_FAILURE` | System or unmapped platform failure | Diagnose and allow caller-directed retry only as a new request. |
| `METADATA_CHANGED` / `UNSUPPORTED_VALUE` | SDK pre-dispatch contract mismatch | Rediscover/rebuild request; no dispatch occurred. |

## Differentiators

| Feature | Value Proposition | Complexity | Notes |
|---|---|---:|---|
| Explicit-selection-only API | Prevents accidental agent autonomy: discovery returns candidates, but invocation requires caller-provided package/function IDs. | Low | Do not add `invokeBestMatch`, description matching, or a "default function." |
| Loss-aware serializable value/result tree | Agent runtimes can persist/transport results while knowing whether a node was null, absent, unsupported, truncated, or conversion-failed. | High | Mark loss explicitly; never silently stringify an Android-only value. |
| Boundary-local conversion diagnostics | Errors identify `arguments.foo[2]` and expected type before a privileged call is sent. | High | Valuable for LLM repair loops and deterministic tests. |
| Opt-in full capture with durable setting | Enables forensic runs without making sensitive raw data a default database/log liability. | High | Default is disabled; toggling only affects subsequent entries; disabling must stop new full capture, not rewrite old evidence silently. |
| Dual-level history | Always retain minimal operational evidence; retain serialized request/result/error body only for entries captured while opt-in is enabled. | High | Clearly expose `payloadCapture = NONE/FULL` per record. |
| Viewport-first history | Works for UI and tool calls without unbounded database reads or race-prone mutable offsets. | Med | Prefer opaque seek cursor ordered by `(completedAt DESC, invocationId DESC)`. |
| Explorer migration seam | Explorer can swap its platform gateway for the SDK later while the SDK remains UI/provider-neutral. | Med | Put the client and serialized contracts in an independent module; Explorer adapters live outside it. |

## Anti-Features

| Anti-Feature | Why Avoid | What to Do Instead |
|---|---|---|
| Natural-language discovery, function ranking, autonomous selection, or planning | Conflates a deterministic transport SDK with an agent policy/evaluation system and violates explicit selection. | Return package-scoped metadata and let the host agent choose. |
| Explorer dependency, Compose UI, Todo DTOs, or provider-specific adapters | Prevents independent reuse and turns the future migration into a circular dependency. | Keep an Android SDK module with pure serializable models; add Explorer integration later as an adapter. |
| General recursive schema renderer / arbitrary raw `AppFunctionData` escape hatch | Makes unsupported values appear supported and hides conversion semantics from the agent. | Provide an explicit `AgentValue` support matrix and return `UNSUPPORTED_VALUE` with a path. |
| Automatic retry, batching, background scheduling, or hidden fallback targets | A repeated invocation can have side effects; a general SDK cannot know idempotency. | Return a single terminal/uncertain result; host policy creates a new explicit call if appropriate. |
| Default full request/result persistence, production payload logging, cloud export/sync | Cross-app arguments, results, messages, and extras can be personal or credential material. | Store minimal metadata by default; enable full local capture deliberately and make retention/clear policy explicit. |
| Platform objects in serialized public models | `AppFunctionData`, `Parcelable`, and AndroidX alpha classes do not form a durable agent wire contract. | Normalize at the Android adapter boundary. |
| Mutating another app's enablement or provider administration | This is an invocation SDK, not a provider-control surface. | Read enabled state and return a structured disabled failure. |
| Implicit activity-scoped execution | Activity scope requires a valid activity ID; guessing it causes function-not-found and unsafe behavior. | Require caller-supplied activity ID and return a clear unsupported/not-found result when unavailable. |

## Feature Dependencies

```text
Platform capability + privileged permission + package visibility
    └──> package-scoped discovery
            └──> normalized serializable metadata snapshot
                    └──> caller explicitly selects package + function
                            └──> value-tree → AppFunctionData conversion
                                    └──> one explicit platform invocation
                                            ├──> serializable success/failure
                                            └──> minimal history record

Explicit full-capture enablement
    └──> additional request/result/error bodies on future history records

Minimal durable history + stable seek order
    └──> viewport/cursor queries
```

## MVP Recommendation

Prioritize:

1. **Independent transport contracts and Android adapter** — serializable function metadata/value tree/request/result plus package-scoped discovery and explicit global-function invocation.
2. **Structured error mapping and conversion tests** — every expected platform exception category maps to a stable SDK code; invalid values fail pre-dispatch with a path.
3. **Minimal durable history with cursor viewport** — persisted identity, target, timing, outcome category/code, and capture mode; query newest-first using a bounded opaque cursor.
4. **Opt-in full-capture controls** — disabled by default, explicit enable/disable, record-level capture indicator, and a clear/retention contract.

Defer: metadata observation/streaming, activity-scoped helper APIs, recursive/reference/Parcelable conversion, schema-driven UI/forms, request presets, batch execution, payload export, and Explorer migration. They are not needed to prove an agent can discover, explicitly choose, invoke, and diagnose a global function.

## Acceptance Behaviors

| Scenario | Required observable result |
|---|---|
| Scoped discovery of a visible provider | Returned serializable records all carry the requested package and distinct function IDs; deterministic ordering makes repeated calls comparable. |
| Package cannot be queried / caller lacks authority | `DiscoveryResult.Failure` identifies visibility/permission/capability, not `Success(emptyList())`. |
| Agent selects a discovered global function and sends valid serialized arguments | One platform call is dispatched and returns a serializable `Success` that matches the provider's observable mutation/query result. |
| Request uses a function ID not in the supplied package | Returns `FUNCTION_NOT_FOUND`; SDK does not search other packages or choose a replacement. |
| Request contains mismatched/unsupported value | Returns `INVALID_REQUEST` or `UNSUPPORTED_VALUE` with a stable argument path, and an invocation history entry makes clear no platform dispatch occurred (if local attempts are recorded). |
| Provider returns typed invalid argument / denied / disabled / app error | SDK produces the matching stable category/code, preserves safe diagnostic context according to capture policy, and makes no retry. |
| Caller cancels while invocation is in flight | SDK reports cancellation/unknown completion; it never asserts provider rollback and never replays later. |
| Fresh SDK install | Full request/result/error capture is disabled; durable history contains only allowlisted minimal fields and production logs contain no payload body. |
| Caller enables then disables full capture | Only invocations occurring while enabled store full serialized bodies; subsequent entries revert to minimal capture, while existing full entries remain discoverable/clearable according to retention policy. |
| History viewport | A query with a valid cursor returns a bounded newest-first page and a cursor for the next page; filtering/order do not duplicate or skip rows under normal append-only use. |
| Restart | Minimal history and capture setting persist locally; no invocation is replayed on startup. |
| Future Explorer integration | Explorer can use the SDK through its public client/contracts without the SDK importing Explorer, Todo, or Compose classes. |

## Sources

Official sources checked 2026-07-29 (MEDIUM confidence from the verified research seam; AndroidX App Functions is still alpha):

- [AndroidX `AppFunctionManager`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — discovery, observation, enabled checks, execution, support floor, and permissions.
- [AndroidX `AppFunctionMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — package/function identity, enabled state, scope, parameters, response, schema/components, and deprecation metadata.
- [AndroidX `ExecuteAppFunctionRequest`](https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionRequest) — explicit package/function/parameters request and platform conversion.
- [AndroidX `AppFunctionData`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData) — metadata-validated typed data access and serialization boundary.
- [AndroidX `AppFunctionException`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionException) — request/app/system/unknown exception hierarchy and concrete typed failures.
- [Platform `AppFunctionManager`](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — API 36 cross-package permission, package visibility, metadata freshness, cancellation, and activity-scope behavior.
- [Platform `AppFunctionException`](https://developer.android.com/reference/android/app/appfunctions/AppFunctionException) — stable platform error categories/codes including denied, disabled, invalid argument, function-not-found, cancellation, and enterprise policy.
- [Android App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16 availability and authorized agent/caller role.
