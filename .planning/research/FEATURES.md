# Feature Landscape

**Domain:** Kotlin/Android App Functions host SDK quality and migration readiness
**Researched:** 2026-08-03
**Overall confidence:** MEDIUM — the shipped v2.1/v2.2 contracts provide high-confidence local evidence; current Android and Kotlin primary guidance confirms the platform and public-library constraints.

## Table Stakes

Features a privileged Android SDK host needs before a production UI adopts the SDK. Missing any of these leaves a host with an unsafe, awkward, or unprovable integration.

| Feature | Why Expected | Complexity | Notes |
|---------|--------------|------------|-------|
| One obvious public host workflow | A host developer must be able to follow discovery → explicit choice → argument preflight → one confirmed invocation → typed outcome without learning private provenance or combining overlapping convenience APIs. | High | Make one coherent, documented public path the primary API; retain explicit selection and host-owned confirmation. A v2.3 break is appropriate where it removes competing or misleading entry points. [MEDIUM] |
| Clear, closed outcome and problem vocabulary | Hosts must render discovery, selection, argument, availability, provider, and uncertain-after-dispatch states deterministically without parsing exceptions or provider text. | Medium | Use stable public codes and serializable models, with KDoc that distinguishes safe retryable local rejections from `UncertainAfterDispatch`, which must never auto-retry. [HIGH local / MEDIUM external] |
| Explicit selection authority and stale-target handling | App Function metadata may change between discovery and execution, while cross-package calls require visibility, privilege, and enabled state. | High | Preserve a selection tied to an SDK-issued discovery snapshot; expose the revalidation/refresh decision in a host-ergonomic way, never a fallback selection. [MEDIUM] |
| Exactly-once dispatch semantics | A generic host can invoke consequential functions; retries or a second dispatch after a callback, cancellation, or decode failure can duplicate side effects. | High | The API must make one explicit confirmed action map to at most one platform request. It should surface terminal uncertainty rather than retrying. [HIGH local / MEDIUM external] |
| Android lifecycle, cancellation, and threading reliability | The SDK's platform bridge crosses callbacks, Android permissions, package visibility, storage, and host coroutine lifecycles. | High | Establish regression coverage for cold client creation, cancellation timing, callback completion races, package/app updates, enabled-state changes, and fail-open diagnostics. Keep platform calls on their documented callback executor and storage off the UI path. [MEDIUM] |
| Privacy-safe diagnostics that remain easy to use | Hosts need durable evidence during migration, but default diagnostic output must not capture arbitrary cross-app payloads. | Medium | Keep default-safe envelopes, explicit prospective opt-in for bounded payload capture, typed filtered cursor pages, and diagnostics failures that do not alter invocation outcomes. Make this flow discoverable from the main client API. [HIGH local] |
| Consumer-grade public API and migration proof | Explorer adoption needs an SDK contract that compiles and behaves as an external host sees it, not merely internal tests. | High | Add public API/ABI baselines, isolated consumer fixture tests, release-AAR checks, migration notes mapping v2.2 calls to v2.3, and Android 16/API 36 privileged-host evidence where the platform is the authority. Kotlin distinguishes binary, source, and behavioral compatibility; because v2.3 permits intentional breaks, version and document them rather than accidentally retaining them. [MEDIUM] |
| Intentional internal boundaries | The public host API must be simple while metadata witnesses, Android transport, Room/cursors, and diagnostic queueing remain replaceable implementation details. | High | Restructure behind explicit seams; tests should prove the public contract and key boundary behavior, not grant consumers access to internals. [HIGH local] |

## Differentiators

Features that make the SDK notably safer to migrate into Explorer, beyond merely retaining the existing v2.2 behavior.

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Host-oriented facade or session flow over existing safety primitives | Reduces the current cognitive load of coordinating discovery success, descriptor identity, selection, preflight, invocation, diagnostics policy, and cursors while keeping the host in control. | High | Prefer a small, composable public flow with coherent names over an Explorer-specific adapter. Do not hide selection or confirmation. [MEDIUM] |
| Explicit migration kit | Lets Explorer owners move deliberately: a short before/after guide, migration checklist, API-diff report, and consumer fixture demonstrate the new intended flow. | Medium | This is especially valuable because v2.3 can break public API intentionally; source changes should be mechanical where possible and semantic changes called out. [MEDIUM] |
| Runtime reliability evidence matrix | Gives adopters a concise proof of what is local, Robolectric, API-36 device/emulator, and privileged AOSP-only evidence. | Medium | Makes unsupported claims visible and turns future host integration into a bounded validation task rather than rediscovery. [MEDIUM] |
| Public-contract test harness patterns | A minimal fake/test support story lets host teams test their presentation state machines without acquiring Android dispatch authority. | Medium | Keep fakes constrained to the public contract; do not expose production transport constructors or internal metadata witnesses. [HIGH local] |

## Anti-Features

Features to explicitly NOT build in this milestone.

| Anti-Feature | Why Avoid | What to Do Instead |
|--------------|-----------|-------------------|
| Explorer production migration | It couples the quality-improvement work to UI behavior and makes it hard to distinguish SDK contract defects from migration defects. | Finish v2.3 API, reliability, and consumer-proof work; migrate Explorer in the next milestone. |
| Public Explorer adapter, UI state model, or Compose dependency | Freezes an Explorer-shaped abstraction before real migration requirements are known and violates SDK independence. | Provide a host-oriented public contract and migration guide/fixture only. |
| Autonomous discovery ranking, function selection, or natural-language planning | It weakens the security model and contradicts the explicit human-selection/confirmation boundary. | Let the host present candidates and require a human-confirmed exact selection. |
| Automatic retry, replay, batching, or fallback target selection | App Functions can be consequential; a post-dispatch failure is uncertain rather than permission to duplicate the call. | Return a typed terminal outcome and require a new explicit host action for another attempt. |
| Raw exception/provider text or default request/result payload logging | Cross-app metadata and payloads can contain sensitive data and unstable implementation details. | Keep bounded codes and allowlisted diagnostic envelopes; capture payloads only through the existing explicit, bounded policy. |
| Recursive schema rendering or a general form/UI framework | That is Explorer product scope and adds a broad, difficult-to-test UI abstraction to the SDK. | Keep portable schemas and preflight; let the future Explorer own rendering. |
| Compatibility theater | Retaining deprecated overloads or default-parameter shims can create accidental JVM binary/source ambiguity while v2.3 expressly allows improvement-driven breaks. | Make the v2.3 API clean, version/document the break, ship migration examples, and establish ABI checks for the new baseline. |

## Feature Dependencies

```text
Public workflow redesign → migration guide + isolated consumer fixture → Explorer migration
Explicit discovery snapshot/selection → preflight → exactly-once invocation
Closed terminal outcomes → host rendering + default-safe diagnostic envelope
Android reliability seams → local regressions + API-36/privileged integration evidence
Diagnostics policy/history → host-oriented diagnostics ergonomics + migration proof
Intentional v2.3 API baseline → ABI/source contract checks for subsequent releases
```

## MVP Recommendation

Prioritize:

1. **Coherent public host workflow and closed outcomes** — settle the public API before improving internals, because every later consumer test and migration artifact depends on it.
2. **Selection/invocation reliability hardening** — preserve explicit authority, revalidation, at-most-once dispatch, and lifecycle-safe Android bridge behavior with focused regressions.
3. **Release-quality consumer and migration evidence** — prove the revised public API from an isolated host, publish a deliberately versioned migration path, and separate device/platform evidence from local tests.

Defer: Explorer migration, UI adapters, autonomous selection, payload-search/retention management, and broad schema rendering. They either pre-commit the SDK to one host or expand the security surface before the quality baseline is stable.

## Sources

- [Android App Function Manager reference](https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager) — discovery can be stale; cross-package discovery/execution is permission, visibility, and enabled-state constrained. **MEDIUM** via Context7 official documentation.
- [Android App Functions integration guidance](https://developer.android.com/ai/appfunctions/add-appfunctions) — platform integration and verification context. **MEDIUM** via existing project research and official Android guidance.
- [Kotlin backward-compatibility guidelines for library authors](https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html) — binary/source/behavioral compatibility distinctions, default-parameter and data-class pitfalls, and API baseline validation. **MEDIUM**.
- [Kotlin API consistency guidance](https://kotlinlang.org/docs/api-guidelines-consistency.html) — consistent naming, parameter ordering, and error handling reduce developer misuse. **MEDIUM**.
- [Kotlin API simplicity guidance](https://kotlinlang.org/docs/api-guidelines-simplicity.html) — public API should minimize components and state intent explicitly. **MEDIUM**.
- [Android app compatibility guidance](https://developer.android.com/guide/app-compatibility) — proactive platform compatibility testing and avoiding non-SDK dependencies. **MEDIUM**.
- Local shipped evidence: `.planning/PROJECT.md`, v2.1/v2.2 milestone verification reports, and current SDK public contracts. **HIGH** for the existing behavior and scope; not proof of future privileged-host behavior.
