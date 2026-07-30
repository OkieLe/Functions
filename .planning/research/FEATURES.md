# Feature Landscape: v2.2 SDK Diagnostics & Explorer Adoption Seams

**Domain:** Durable, privacy-controlled diagnostics for a UI-neutral Kotlin/Android App Functions caller SDK
**Researched:** 2026-07-30
**Confidence:** MEDIUM — Android privacy guidance is authoritative; the exact public diagnostic contract and Explorer seam are product decisions to validate with the existing SDK's ABI and persistence tests.

## Product Standard

v2.2 turns every explicit SDK invocation attempt into locally durable operational evidence that a privileged host can inspect after process death. The record is an allowlisted diagnostic envelope, not an unbounded transcript: it identifies the target package and function, attempt/completion time, terminal outcome category/code, and whether payloads were captured. It must be sufficient to explain what happened without retaining request or result values by default.

The host owns diagnostic policy at construction and can replace it at runtime. A new policy affects future capture immediately and automatic cleanup thereafter; it does not retroactively manufacture payloads for older safe records. Count and age retention are enforcement limits, not a convenience UI feature: expired rows disappear automatically, and no public host operation clears history on demand.

The Explorer seam is a future adoption boundary, not a migration. The SDK remains independent of Explorer, Functions Todo, Compose, and provider-specific types. Documentation plus a stable adapter-facing contract should let Explorer later translate its UI models and history needs into the SDK without changing the SDK to accommodate Explorer internals.

## Table Stakes

| Feature | Why Expected | Complexity | Observable acceptance behavior |
|---|---|---:|---|
| Persistent safe diagnostic envelope | An SDK host needs restart-safe evidence for every attempted call, including pre-dispatch rejection and uncertain completion. | High | An attempt is queryable after client/process recreation with stable ID, target package/function, timestamps, outcome code/category, dispatch state, and payload-capture state; request/result values are absent by default. |
| Newest-first bounded viewport | A diagnostics UI/tool must not load the entire database and must have deterministic ordering. | Med | Query accepts a bounded page/viewport and returns records ordered `(completedAt DESC, recordId DESC)` (or equivalent documented tie-breaker); the first viewport is newest-first and never exceeds its declared bound. |
| Package, function, outcome, and time filters | Operational investigation starts from “which provider/function failed and when?” | Med | A viewport can combine any filters; every returned row satisfies all supplied filters and its order/cursor semantics remain stable. |
| Construction-time diagnostics configuration | Hosts need a secure, explicit default before the first invocation. | Low | `AppFunctionSdk.create(...)` accepts configuration; omitted configuration produces no serialized request/result payload capture and finite retention defaults. |
| Runtime configuration update | A host may enable a short forensic window or tighten retention without rebuilding its client. | Med | A public update operation atomically publishes the new policy for later calls; a subsequent invocation reflects it and existing data is trimmed by the new limits. |
| Opt-in full serialized payload capture | Payloads can make provider failures explainable, but cross-app values can contain sensitive data. | High | Fresh/default configuration captures no serialized request/result body. Enabling capture affects only future records; each full record says it was captured under the enabled policy. |
| Automatic age and count expiry | Diagnostic data must not grow forever or survive longer than the host policy permits. | High | Retention enforcement removes rows older than the age threshold and removes oldest excess rows beyond the count limit during normal write/query/config-update paths; no manual-clear SDK API exists. |
| Explorer adoption guide and adapter seam | Future migration should reuse the SDK rather than duplicate platform-caller behavior. | Med | Documentation shows a one-way Explorer adapter over public SDK contracts; the SDK compiles without Explorer/Todo/Compose dependencies and does not instantiate Explorer UI/history classes. |

## Differentiators

| Feature | Value Proposition | Complexity | Notes |
|---|---|---:|---|
| Safe envelope always, full bodies only by opt-in | Gives hosts useful evidence while following Android guidance to avoid sensitive logs. | High | Define an allowlist; do not serialize `toString()` outputs, throwables, platform extras, or arbitrary provider messages into default rows. |
| Per-record capture provenance | A host can tell whether absent payloads were deliberately not captured rather than lost. | Low | Expose `payloadCapture = NONE/FULL` and policy version/effective-at information if the API has a configuration generation. |
| Closed outcome taxonomy in history | Existing `InvocationCode` values make filtering stable across UI, tests, and future consumers. | Low | Preserve exact existing SDK outcome code/category; do not make consumers parse message text. |
| Snapshot/viewport rather than unbounded `Flow<List<...>>` public API | Fits both headless hosts and a later Explorer page while putting memory and latency bounds in the contract. | Med | Prefer a stable seek cursor/token over public raw Room offset; document invalid/stale cursor behavior. |
| One-way adapter boundary | Lets Explorer adopt incrementally and keeps its UI lifecycle/history presentation outside the SDK. | Med | The adapter translates SDK `HistoryViewport`/records into Explorer view models; no bidirectional callback or SDK dependency on Explorer types. |

## Anti-Features

| Anti-Feature | Why Avoid | What to Do Instead |
|---|---|---|
| Payload capture enabled by default | Request/result bodies can contain user, provider, credential, or proprietary data. | Store an allowlisted envelope by default; require explicit host configuration for full serialized values. |
| A public `clearHistory()` or destructive “clear all” control | It defeats durable diagnostic evidence and the stated automatic-retention contract. | Enforce finite count/age retention automatically; hosts shorten policy if they need future data to expire faster. |
| Retroactive capture/redaction rewrite as a configuration side effect | It creates misleading historical provenance and cannot recover uncaptured data. | Make policy prospective; expire old rows through normal retention enforcement. |
| Unbounded history/export/sync/cloud telemetry | It creates privacy, storage, and authorization scope beyond local diagnostics. | Keep data local, bounded, and queryable through viewports only. |
| Explorer migration, Compose surfaces, or Explorer database replacement | v2.2 must establish the seam before committing a UI migration. | Ship an integration guide and a small adapter contract/sample; defer Explorer implementation. |
| Explorer/Todo types in SDK public models | Couples a reusable caller SDK to current applications and risks circular dependencies. | Use SDK-owned serializable records, filters, and adapter interfaces. |
| Automatic retry/replay prompted by history | A record does not establish operation idempotency; replay can duplicate side effects. | Preserve existing at-most-once behavior; a host may initiate a new explicit call. |
| Filtering on serialized payload content | It encourages broad sensitive-data indexing and makes the privacy default ineffective. | Filter only allowlisted envelope metadata: package, function, outcome, and time. |

## Feature Dependencies

```text
Existing explicit selection + one-attempt InvocationOutcome
    └──> SDK-owned diagnostic envelope and stable outcome mapping
            └──> local persistence + deterministic newest-first key
                    ├──> bounded filtered history viewport
                    └──> automatic count/age retention

Construction configuration ──> initial capture/retention policy
Runtime policy update ───────> prospective capture behavior + cleanup
Explicit full-capture opt-in ─> serialized request/result fields on new rows only

Public SDK history/config contracts ─> documented one-way Explorer adapter
```

## MVP Recommendation

Prioritize:

1. **SDK-owned envelope, storage, and deterministic viewport contract** — record every terminal/local attempt with a stable outcome code and minimal metadata; prove persistence and combined filters.
2. **Configuration and retention enforcement** — default-safe construction, runtime update, finite count/age cleanup, and no manual-clear surface.
3. **Full-capture gate and privacy regression suite** — prove values are absent by default, appear only in post-enable entries, and stop appearing after disable.
4. **Explorer seam documentation** — publish the adapter boundary and adoption steps without modifying Explorer production code.

Defer: Explorer migration, history UI redesign, cloud export, payload search, manual purge, payload encryption/key-management product work, telemetry upload, agent policy/retries, and installed privileged-host proof. They either broaden the milestone or require a separate host/application acceptance boundary.

## Acceptance Behaviors

| Scenario | Required observable result |
|---|---|
| Fresh SDK construction without a diagnostics argument | Invocation history persists safe envelope rows but not serialized request/result values; any public default configuration reports payload capture disabled. |
| Client constructed with full capture disabled then a successful invocation occurs | Row contains package, function, terminal outcome, timestamps/ordering identity, and capture mode `NONE`; request and result body fields are absent, not merely hidden by UI. |
| Host enables capture at runtime | A later valid invocation produces a `FULL` record with serialized request/result values subject to defined serialization bounds; a prior `NONE` record remains without bodies. |
| Host disables capture after a forensic window | Subsequent records revert to `NONE`; disabling never triggers an invocation or replay. |
| Local rejection, provider failure, system failure, and uncertain-after-dispatch outcome | Each produces one diagnosable record with the matching stable existing `InvocationCode`; no normal outcome is converted to an unstructured exception or silently omitted. |
| Query first viewport | It returns no more than the requested bounded size, newest first, using a documented deterministic tie-breaker for equal timestamps. |
| Query filters | Package, function, outcome, start/end time filters can be composed; all rows match every supplied condition and unrelated rows are excluded. |
| Query continuation | The follow-on viewport/cursor advances through the same filtered ordering without duplicate rows; invalid request bounds/cursors fail predictably and without mutating history. |
| Count limit is reduced below stored rows | Automatic enforcement removes the oldest rows until the configured maximum is satisfied; no host calls a clear API. |
| Age limit passes or is reduced | Automatically expired rows are no longer returned after the next defined enforcement point; clock boundary behavior is documented and testable. |
| Restart/recreate | Retained envelopes and effective configuration remain available locally; expired rows remain absent and no historic call is reissued. |
| Explorer adoption proof | Integration documentation identifies the public SDK types/methods an Explorer adapter uses, mapping selection, invocation result, and history viewport; a dependency check proves SDK code has no Explorer, Todo, or Compose imports. |
| Existing SDK invocation semantics | Diagnostics does not alter explicit target selection, package scope, outcome algebra, or at-most-once/no-retry behavior. |

## Sources

Official Android guidance checked 2026-07-30 (MEDIUM confidence through the research seam):

- [Log Info Disclosure — Android Developers](https://developer.android.com/privacy-and-security/risks/log-info-disclosure) — Android advises against logging sensitive data, recommends predictable/sanitized fields, and recommends app-managed internal storage for necessary detailed logs.
- [Android privacy checklist](https://developer.android.com/privacy-and-security/about) — directs apps not to include sensitive data in Logcat messages or log files.
- [Android security checklist](https://developer.android.com/privacy-and-security/security-tips) — recommends minimising access to sensitive/personal information and warns about on-device logs.
- [AndroidX Room](https://developer.android.com/training/data-storage/room) — local persistence basis; v2.2 must define its own public ordering, filtering, and bounded viewport semantics rather than expose database implementation details.

Repository evidence checked 2026-07-30:

- `agent-sdk-api` already exposes a serializable closed `InvocationOutcome`/`InvocationCode` model and a UI-neutral `AppFunctionClient`.
- `agent-sdk-android` already protects explicit selection witnesses and retains its no-retry invocation behavior; diagnostics should decorate this boundary rather than replace it.
