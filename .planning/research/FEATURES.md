# Feature Landscape

**Domain:** v2.4 SDK Cleanup & Explorer Migration — privileged Android App Functions verification host
**Researched:** 2026-08-04
**Overall confidence:** MEDIUM — the desired host workflow is high-confidence from current project contracts; Android’s current official App Functions documentation confirms the cross-package discovery, state, permission, and explicit execution constraints. The exact v2.4 public names and clean-slate diagnostic schema are intentional product decisions still to be designed.

## Table Stakes

Features the migrated Explorer must provide for a human verifier. Each row is a product expectation, not a mandate to retain the old Explorer implementation.

| Feature | Why Expected | Complexity | Notes / testable expectation |
|---------|--------------|------------|------------------------------|
| Explicit package entry and package-scoped discovery | The SDK and Android platform operate on a requested owner package; a verifier must know precisely which provider is being inspected. | Medium | Explorer accepts a syntactically valid package name, discovers only that package, and renders either its deterministic function snapshot or a typed discovery problem. A successful empty package result is distinct from a failure. [HIGH local / MEDIUM platform] |
| Function list from the issued SDK session | Users need browseable functions before choosing one, but discovery metadata is presentation data, not invocation authority. | Medium | Render descriptors and rejected/unsupported metadata from the SDK’s package snapshot. Selecting a row uses the exact descriptor issued by that same session; copied, stale, or cross-package descriptors cannot silently substitute a target. [HIGH local] |
| Metadata-derived bounded argument form | A verifier must enter supported arguments without knowledge of a provider-specific UI. | High | Preserve common scalar, enum, and simple-object form rendering plus truthful unsupported-schema messaging. Convert the edited form to SDK portable values; local conversion/preparation errors remain on the form and do not open confirmation. [HIGH local] |
| Immutable confirmation before dispatch | App Functions may cause real side effects, so a user must see the exact package, function, and canonical arguments that will be sent. | High | `prepare` produces the snapshot rendered on review. Editing any value, changing the function, refreshing/restarting, or backing out invalidates that review and requires a fresh prepare. The confirm button invokes only the reviewed prepared call. [HIGH local / MEDIUM platform] |
| One explicit action, at most one dispatch | Duplicate execution is unacceptable after timeout, cancellation, decoding trouble, or a second tap. | High | One confirmation can result in one SDK `invoke` call. The prepared capability is consumed before a terminal result; repeat confirmation, automatic retry, replay, batch dispatch, or fallback target selection is absent. [HIGH local] |
| Typed outcome screen with uncertainty-safe recovery | A human needs an understandable result without parsing raw exceptions; some failures may have reached the provider. | Medium | Render success, local rejection, availability/policy, provider failure, system failure, cancellation, and uncertain-after-dispatch as typed SDK outcomes. For dispatched uncertainty/cancellation, say to inspect the target and begin a new human action—never offer “retry this call.” [HIGH local] |
| SDK-owned diagnostic history | The verifier needs durable, privacy-safe evidence correlated to SDK attempts, including when the Explorer restarts. | High | Explorer configures and queries diagnostics through the same public SDK client. It shows newest-first bounded records and correlation IDs/outcome categories, and handles `Unavailable`/invalid cursor as history state rather than invocation failure. Invocation history persists across Explorer recreation when diagnostics are configured. [HIGH local] |
| Retained readiness and authorized-device proof | The app still has a restricted Android 16+/AOSP deployment boundary; a blank UI must not disguise missing privilege/support. | Medium | Retain visible readiness/privilege guidance and prove the exact migrated flow on an authorized privileged AOSP image: package entry → discovery → prepare/confirm → one execution → typed outcome → SDK history after reopen. [HIGH project constraint / MEDIUM official platform] |

## Differentiators

These make v2.4 a clear verification tool rather than merely a rewritten v2.0 Explorer.

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| SDK-shaped, visibly staged Explorer | The UI teaches and proves the supported external-host boundary: discover → choose → prepare → immutable confirmation → invoke → outcome/history. | High | Every visible transition maps to a public SDK outcome or capability. This is the principal migration proof: Explorer must not call Android transport, SDK internal witnesses, or an Explorer-only adapter to fill a workflow gap. |
| Package filter as a safety and evidence boundary | It prevents accidental broad enumeration and gives screenshots/history a clear target provider. | Medium | The entered package remains visible through discovery, function selection, confirmation, outcome, and relevant history filtering. Switching packages starts a new discovery/session rather than merging catalogs. |
| Direct diagnostic correlation | A result and durable history can be related without Explorer duplicating or sanitizing a second invocation ledger. | Medium | Show SDK diagnostic correlation ID when the terminal outcome supplies one; history comes from the SDK’s redacted record model. This makes failures diagnosable without exposing raw payloads or Room schema. |
| Clean-slate diagnostic experience | Removing migration baggage makes history behavior legible for a newly unpublished SDK boundary. | Medium | Existing SDK diagnostic rows/schema compatibility are intentionally not a user promise in v2.4. On upgrade, the UX must be truthful—fresh/empty history is acceptable; corrupt/missing legacy state must not block discovery or invocation. |
| Deterministic verifier journey | A bounded flow makes automated and human privileged-AOSP UAT repeatable. | Medium | Test tags/state assertions can verify invalid package, empty result, unsupported schema, form rejection, review invalidation, terminal outcomes, reopen history, and no replay. |

## Retain vs. Retire

| Area | Retain in v2.4 | Retire / replace | Reason |
|------|----------------|------------------|--------|
| Discovery UI | Loading/empty/problem states, manual refresh/retry, function metadata and unsupported-schema truthfulness | Global catalog grouped by all installed applications, catalog query/collapse/diff behavior | The new user starts with an explicit package, matching SDK scope and avoiding global discovery. |
| Selection and forms | Explicit row selection; common scalar/enum/simple-object forms; validation before review | Explorer `FunctionKey`/catalog snapshot as execution authority; direct platform form serializer/gateway flow | SDK-issued session/choice owns authority; Explorer owns only rendering and editing. |
| Confirmation | Exact package/function/arguments review and explicit confirm | Reconstructed `ReviewedInvocation` used to execute through Explorer integration | SDK `PreparedInvocation.confirmation` is immutable and is the only public route to one-shot dispatch. |
| Outcome | Provider-neutral structured success/failure rendering and “new review” recovery | Explorer-local failure taxonomy/normalizer as the authoritative execution outcome | Public SDK typed `InvocationOutcome` is the host contract and carries uncertainty semantics. |
| History | Visible, durable, privacy-safe diagnostic evidence; bounded filtering/navigation | Explorer Room database, clear/delete control, separate start/complete recording, Explorer history sanitizer | The SDK becomes the single diagnostic owner. No parallel truth can disagree with SDK dispatch. |
| Readiness/AOSP integration | Readiness surface, restricted-permission diagnostics, generic AOSP assets, installed privileged proof | Any implication that Robolectric or an ordinary APK proves privileged access | Authorization remains a deployment prerequisite and must be tested on the specified path. |

## Anti-Features

| Anti-Feature | Why Avoid | What to Do Instead |
|--------------|-----------|-------------------|
| Cross-package global catalog | It conflicts with the package-scoped SDK boundary and makes the evidence target ambiguous. | Require explicit package input; rediscover after package changes. |
| Autonomous selection, ranking, or natural-language planning | It expands the product into an AI agent and undermines human verification authority. | Let a person select one offered descriptor and explicitly approve one reviewed call. |
| Direct Explorer use of Android AppFunction APIs, SDK internals, Room, or test seams | It bypasses the purpose of migration and can hide a broken public SDK boundary. | Explorer depends only on supported public SDK API plus normal UI/form code. |
| Explorer-owned invocation history or a dual-write bridge | Two histories can disagree, duplicate payload handling, and perpetuate retired schema/migration complexity. | Read diagnostics exclusively from the configured SDK client. |
| Clear/delete/retention controls for SDK diagnostics | They contradict the established durable diagnostic contract and introduce ambiguous evidence loss. | Keep history observational; reset only through external app-data lifecycle, if needed for test setup. |
| Automatic retry/replay/batch/fallback after an outcome | A timeout or post-dispatch error may already have changed the provider. | Render the terminal outcome and require a new discovery/selection/preparation action. |
| Broad recursive-schema renderer | It is unrelated to validating the SDK boundary and risks executing inputs the UI cannot describe faithfully. | Continue bounded common-schema support and label complex schemas unsupported without executing. |
| Legacy compatibility/migration UX for unpublished SDK diagnostics | v2.4 explicitly permits clean-slate cleanup; preserving old rows/API baggage obscures the new contract. | Use one new schema and document the non-preservation decision in release notes/UAT. |

## Feature Dependencies

```text
Public SDK cleanup + Android-private capability minting
    → public package discovery outcome/session
    → explicit descriptor choice
    → form values → preparation outcome
    → immutable confirmation snapshot
    → one-shot typed invocation outcome
    → SDK diagnostic record/history
    → migrated Explorer UI + privileged-AOSP verification

Package entry
    → scoped discovery snapshot
    → scoped function list and selection
    → confirmation shows the same package
    → history filtered/correlated to that package
```

## MVP Recommendation

Prioritize:

1. **Public SDK cleanup and diagnostic clean slate** — establish the single host workflow and direct diagnostic contract first; it determines every Explorer boundary.
2. **Package-scoped Explorer journey** — replace global catalog authority with package entry, SDK discovery/session selection, retained bounded forms, and SDK preparation/immutable confirmation.
3. **One-shot outcomes and SDK history** — render typed outcomes, remove Explorer history ownership, then verify restart-safe diagnostics and no replay.
4. **Privileged Android 16+/AOSP proof** — run the real deployment-path UAT after public-only integration is complete.

Defer: global catalog restoration, autonomous agent behavior, any Explorer-specific public adapter, payload search/retention APIs, legacy diagnostics migration, and generalized recursive schema UI.

## Acceptance Expectations

| Scenario | Expected observable behavior |
|----------|------------------------------|
| Invalid/unavailable/unprivileged package | No Android execution; Explorer renders the SDK’s typed discovery problem and supports deliberate correction/retry. |
| Valid package with no functions | Explorer renders an authoritative empty scoped result, not an error or a global fallback. |
| Supported descriptor and invalid arguments | Form shows typed preparation rejection; confirm is unavailable and no history terminal invocation is created. |
| Argument edit after review | Prior prepared call is discarded; Explorer cannot invoke it and must render a newly prepared immutable confirmation. |
| Confirm twice / outcome then navigate back | At most one platform dispatch occurs; second use never replays and returns/retains a safe unavailable state. |
| Provider failure, timeout, decode failure, or post-dispatch cancellation | Outcome identifies typed failure/uncertainty; Explorer offers no automatic retry and tells the verifier to inspect target state then start a new action. |
| Explorer close/reopen with diagnostics enabled | Newest-first SDK diagnostic history remains queryable, redacted, bounded, and correlated when a correlation ID exists. |
| Code-level boundary audit | Explorer has no imports/dependencies on SDK internal packages, Android transport/metadata gateway, SDK diagnostic Room, or Explorer’s retired history store. |
| Authorized AOSP device path | An installed privileged Explorer completes the scoped flow against the Todo provider and visibly correlates outcome/history with persisted Todo state. |

## Sources

- Local product scope: `.planning/PROJECT.md` (v2.4 goal, constraints, active requirements, out-of-scope decisions). **HIGH**.
- Local shipped contract: [`docs/sdk-v2.3-migration.md`](../../docs/sdk-v2.3-migration.md), `agent-sdk-api/.../CapabilityModels.kt`, `WorkflowOutcomes.kt`, `InvocationModels.kt`, and `DiagnosticModels.kt`. **HIGH** for retained v2.3 behavior; v2.4 removal/renaming remains planned work.
- Local Explorer baseline: `explorer/.../MainActivity.kt`, `catalog/CatalogScreen.kt`, `invocation/InvocationReviewScreen.kt`, `invocation/InvocationOutcomeScreen.kt`, and `history/HistoryScreen.kt`. **HIGH** for behavior to retain/retire.
- [Android App Functions overview](https://developer.android.com/ai/appfunctions) and [platform API reference](https://developer.android.com/reference/android/app/appfunctions/package-summary): privileged cross-package discovery/execution, metadata/state/execute lifecycle, Android 16+ availability. **MEDIUM** (official sources cross-checked through current search).
- [AndroidX AppFunctionManager reference](https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionManager): package querying/permission constraints and warning that discovery metadata can change before execution. **MEDIUM** (official source).
- [Add AppFunctions API guidance](https://developer.android.com/ai/appfunctions/add-appfunctions): explicit function identifier verification and on-device `adb shell cmd app_function` validation context. **MEDIUM** (official source).
