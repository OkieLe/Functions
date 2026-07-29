# Project Research Summary

**Project:** Functions Todo v2.1 — App Functions Agent SDK
**Domain:** Independent Kotlin/Android SDK for privileged Android 16+ AI-agent callers
**Researched:** 2026-07-29
**Confidence:** MEDIUM

## Executive Summary

v2.1 should deliver a publishable Android library for *authorized agent hosts*, not another agent app, a provider library, or an Explorer extraction. Its narrow contract is: a host supplies an allowed package; the SDK returns a serializable snapshot of visible App Functions; the host explicitly selects a discovered function; the SDK validates and converts a bounded serializable value tree using that function's metadata; and it dispatches exactly one request. This makes the SDK a deterministic transport and diagnostics boundary that Explorer can adopt later without becoming a dependency.

Build it around an SDK-owned, Kotlin-serializable public API and hide all AndroidX alpha and platform types behind an internal adapter. Use AppFunctions `1.0.0-alpha10` internally for readiness, search, enabled-state checks, and execution; keep `compileSdk 37` with `minSdk 36`. A privileged consuming app—not the AAR—must obtain `EXECUTE_APP_FUNCTIONS` and declare scoped package visibility. Discovery is neither authorization nor execution readiness, so the SDK must surface capability, visibility, disabled, stale-selection, and execution outcomes as distinct structured data.

The central risk is treating a privileged cross-app caller as a convenience API. Do not select targets, rank functions, retry, replay, or persist payloads by default. Full diagnostic capture is a host-controlled, prospective opt-in with bounded canonical serialization, retention and purge controls, no Logcat payloads, and backup exclusion. The alpha dependency and AOSP privilege provisioning require installed API-36 verification as a release gate; fakes and unit tests establish behavior but do not prove cross-package operation.

## Exact Scope and Requirements Implications

### In scope for v2.1

- An independent Android library module, preferably API/Android artifacts or at minimum equivalent internal package seams; no dependency on `:app`, `:explorer`, or Todo types.
- Package-scoped discovery returning deterministic, serializable descriptors: package name, stable function ID, enabled/scope/deprecation state, descriptions, parameter/response summaries, support notices, and a normalized metadata fingerprint.
- An explicit `SelectedFunction` produced from discovery, plus an immutable invocation carrying that selection and an SDK-owned `ObjectValue` argument tree.
- Metadata-aware conversion between bounded SDK values and `AppFunctionData`, serializable result conversion, typed failures, and an exact-once, no-retry execution path.
- Local diagnostics: bounded, newest-first keyset viewports of safe attempt envelopes; opt-in full canonical request/result/error capture; explicit enable/disable, retention and clear/purge operations.
- A future Explorer adapter seam only. Explorer migration itself is explicitly deferred.

### Out of scope / do not introduce

- Natural-language planning, function ranking, automatic selection, device-wide discovery by default, hidden fallback targets, retries, batching, scheduling, or invocation replay.
- UI, Compose, activities, provider annotations/services, Todo DTOs, `QUERY_ALL_PACKAGES`, networking, accounts, telemetry, payload Logcat logging, or raw transport persistence.
- General recursive schema rendering, arbitrary `AppFunctionData` escape hatches, activity-scope guessing, API-37 attribution on the API-36 baseline, and default SQLCipher.

### Requirements that roadmap phases must make observable

| Requirement implication | Acceptance evidence |
|---|---|
| A privileged host can list functions for one package | Visible provider returns deterministic descriptors; hidden/unqueryable/unauthorized states are typed failures, never an empty success. |
| A host can invoke only an explicit discovered selection | SDK dispatches the exact package/function/arguments once; invalid, stale, unsupported, or foreign selections do not dispatch. |
| The wire contract survives host process/state boundaries | Metadata, selection, values, outcomes, and history DTOs round-trip through Kotlinx Serialization without AndroidX, Bundle, Parcelable, or Room types in public ABI. |
| Result handling is safe for mutating providers | Success and closed failure taxonomy distinguish invalid input, denied/policy, disabled/not found, provider/system faults, and post-dispatch uncertainty; SDK never retries. |
| Diagnostics remain useful without becoming data retention by default | Fresh install has full capture off and no database allocation for disabled diagnostics; history summaries are bounded and payload-free. |
| Hosts can deliberately enable forensic capture | Only future attempts capture bounded canonical payloads; disabling stops new payload writes, and existing content is explicit, queryable under policy, and clearable. |
| Explorer can later adopt without reverse dependency | Dependency/ABI checks prove SDK has no Explorer/Todo/UI/resource dependency; a later Explorer-local adapter can map to the public client. |

## Key Findings

### Recommended Stack

Use a `com.android.library` module built with AGP 9.3.0, Kotlin 2.2.10/JVM 17, `compileSdk 37`, and `minSdk 36`. `androidx.appfunctions:appfunctions:1.0.0-alpha10` is the internal compatibility caller surface. Kotlin coroutines provide the public suspend API; Kotlinx Serialization defines the portable transport contract. Room 2.8.4 is appropriate only for optional, internal diagnostics persistence, with its KSP compiler confined to the SDK build.

**Core technologies:**

- Android library + AGP 9.3.0 — publish an AAR without a host UI or provider dependency.
- AppFunctions `1.0.0-alpha10` — internal `AppFunctionManager`, metadata, data conversion, enabled check, and execution bridge; pin it because it is pre-stable.
- Kotlin coroutines 1.10.2 — cancellable `suspend` discovery, invocation, and persistence APIs.
- Kotlinx Serialization JSON — versioned, SDK-owned DTOs and canonical diagnostic payloads.
- Room 2.8.4 — optional internal history store with migrations, indexed keyset queries, and retention; consumers must not need Room KSP.
- Credential-encrypted app-private storage — diagnostics location; exclude DB/WAL/SHM from backup and transfer.

The SDK uses `AppFunctionManager.getInstance`, package-filtered `searchAppFunctions`, final `isAppFunctionEnabled`, and `executeAppFunction` internally. The host owns `<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />`, scoped `<queries>`, system-image placement, and `privapp-permissions` provisioning. `compileSdk 37` does not change the Android 16/API-36 production floor; API-37 attribution remains a later runtime-gated extension.

### Public API and Boundary Contract

The public ABI must contain only SDK serializable models and interfaces. A compact façade should expose `readiness()`, `discover(PackageDiscoveryRequest)`, `invoke(ExplicitInvocation)`, and bounded `history.query(HistoryQuery)`, plus configuration/purge controls. AndroidX metadata/data/request/response/exception objects, `Context`, `Bundle`, `Parcelable`, Room entities, Paging types, and Explorer types remain internal.

`SelectedFunction` is the key safety boundary: package name, function ID, scope/activity identity when required, and discovery fingerprint. `ExplicitInvocation` accepts this selection plus an immutable `ObjectValue`; it must not accept natural language, a search expression, or a bare function ID. The value algebra distinguishes omitted object keys from explicit `null`, and supports only documented primitives/finite numerics, byte strings if deliberately enabled, lists, and objects within depth/node/byte budgets. Conversion validates the selected metadata and returns a path-specific local failure rather than guessing or stringifying unsupported values.

### Expected Features

**Must have (table stakes):**

- Capability/readiness and package-scoped discovery with deterministic serializable metadata.
- Explicit immutable target selection and metadata-aware SDK-value ↔ platform-data conversion.
- Closed serializable success/failure outcomes, including cancellation and uncertain post-dispatch completion.
- Pre-dispatch validation, final enabled-state recheck, and exactly one platform dispatch.
- Minimal durable attempt history and bounded newest-first keyset viewport.
- Full payload capture disabled by default, explicitly controlled by the host.

**Should have (differentiators):**

- Metadata fingerprints to reject stale selections before dispatch.
- Loss-aware value/result nodes and field-path conversion diagnostics for agent repair loops.
- Dual-level history: safe envelope always (when diagnostics enabled) and record-level FULL/NONE payload indicator.
- Opaque cursor viewports ordered by `(occurredAt DESC, attemptId DESC)` and an Explorer-neutral adapter seam.

**Defer:**

- Metadata observation/streaming, activity-scoped convenience helpers, recursive/reference/Parcelable schemas, schema-driven forms, payload export, presets, batch calls, and Explorer migration.

### Architecture Approach

Structure the SDK as stable public contracts plus an Android implementation. `agent-sdk-api` owns models and interfaces; `agent-sdk-android` owns the factory and internal AndroidX gateway; internal history owns Room. If a single Gradle module is initially simpler, preserve these visibility and dependency seams. The call path is: readiness → scoped discovery → immutable selection → local schema/value validation → persisted `Dispatching` attempt → final enabled check → one exact execution → metadata-aware decode/error map → terminal history row and serializable outcome. Startup reconciles abandoned dispatching rows to `UnknownAfterDispatch`; it never replays them.

**Major components:**

1. `ReadinessProbe` and `DiscoveryService` — report platform/privilege/visibility state and normalize package-filtered metadata snapshots.
2. `SelectionValidator` and `TransportCodec` — enforce selection fingerprint/scope and bounded, loss-aware conversion at one boundary.
3. `InvocationService` and `ErrorMapper` — single-dispatch state machine, final preflight, typed terminal outcomes, and no implicit retry.
4. `HistoryRepository` — safe envelope writes, optional canonical payload table, keyset viewports, retention, purge, and migration/recovery semantics.
5. Internal `AndroidXAppFunctionsGateway` — the only component importing AppFunctions/platform types.

### Critical Pitfalls

1. **Diagnostics become a sensitive cross-app archive** — default capture OFF; separate safe envelope from optional payload table; bound/redact payloads; exclude backups; no payload Logcat; provide deterministic retention and explicit clear.
2. **Privilege or package visibility looks like an empty catalog** — model unsupported, not-authorized, and not-queryable outcomes independently; verify actual permission grant and `canPackageQuery` on an installed API-36 image.
3. **Stale metadata or ambiguous identity reaches dispatch** — package/function/fingerprint form an immutable selection; recheck state immediately before dispatch, reject staleness, and never rediscover/reselect automatically.
4. **Serialization corrupts schema semantics or exceeds Binder limits** — public closed value algebra; preserve absent/null; exact range/schema checks; recursion/size budgets and fuzz tests; treat post-dispatch Binder ambiguity as unknown outcome.
5. **Cancellation/retry produces duplicate mutations** — persist a unique attempt before dispatch, complete exactly once, reconcile abandoned calls as unknown, and require a new explicit host decision to retry.

## Implications for Roadmap

### Phase 1: SDK Contract, Capability Boundary, and Scoped Discovery

**Rationale:** Freeze the generic, policy-neutral seam before adding conversion or persistence, and prove that the privileged integration boundary is diagnosable rather than hidden.

**Delivers:** Independent library/module topology; serializable public models; `SdkReadiness`; package-scoped discovery; normalized deterministic descriptors; `SelectedFunction`; Android factory/internal gateway; fake gateway tests; API/ABI and dependency-direction checks.

**Addresses:** Independent SDK, package-scoped discovery, serializable metadata, explicit selection, and future Explorer adoption seam.

**Avoids:** Conflating visibility with discovery, alpha type leakage, provider/UI dependencies, autonomous target selection, and untrusted provider metadata being treated as instructions.

**Exit evidence:** API-36 privileged image proves readiness/discovery for a known provider and reports visibility/permission failures distinctly; no public ABI references AndroidX/AppFunctions, Room, Explorer, Todo, or Android transport types.

### Phase 2: Value Contract and Metadata-Aware Conversion

**Rationale:** Invocation cannot be safe until the SDK can represent values exactly and validate them against a selected metadata snapshot.

**Delivers:** Versioned `ObjectValue`/schema descriptors, support matrix, fingerprint policy, bounds, `TransportCodec`, SDK-to-`AppFunctionData` and response decoding adapters, and conversion diagnostics.

**Addresses:** Serializable request/platform conversion and serializable platform-result conversion.

**Avoids:** Missing-versus-null loss, numeric coercion, recursive/hostile schemas, raw transport escape hatches, main-thread/unbounded parsing, and unsafe Binder-size behavior.

**Exit evidence:** Property/fuzz tests cover nullability, numerics, schema cycles, field paths, depth/node/byte limits, and deterministic canonicalization; invalid/unsupported input fails before any dispatch.

### Phase 3: Explicit Invocation, Outcome Taxonomy, and Cancellation Safety

**Rationale:** With conversion correct, implement the only side-effecting path as a strict state machine—not a convenience wrapper.

**Delivers:** Immutable `ExplicitInvocation`; final enabled/fingerprint checks; one execution; exact-once completion; closed error taxonomy; cancellation/unknown-outcome policy; safe observation data.

**Addresses:** Explicit selected invocation, structured successes/failures, and safe cancellation semantics.

**Avoids:** TOCTOU reselection, duplicate mutations, automatic retries/replays, flattened errors, and false claims that cancelled calls did not execute.

**Exit evidence:** Installed Todo-fixture tests cover valid success, invalid local request/no dispatch, provider invalid argument, denied/disabled/not-found, stale metadata, cancellation before/during/after dispatch, and no duplicate dispatch.

### Phase 4: Diagnostic History, Viewports, and Privacy Controls

**Rationale:** Persistence needs the real attempt and outcome model first; privacy and migration must be designed into schema version one.

**Delivers:** Optional Room store, safe envelope/payload-table separation, attempt recovery, opaque keyset history query, page limits/indexes, retention/prune/clear, capture enable/disable, backup rules, versioned canonical JSON, and injectable store policy.

**Addresses:** Persistent local history, bounded viewport queries, default-off full capture, explicit controls, and durable evidence for agent diagnosis.

**Avoids:** Default sensitive retention, payload leakage through summary lists, offset races, timestamp-only ordering, destructive migrations, and debug defaults leaking to release.

**Exit evidence:** Fresh install opens no diagnostic DB when disabled; capture toggling is prospective; summary pages exclude bodies; concurrent inserts do not duplicate/skip cursor rows; migration, clear, retention, process-death, backup-exclusion, and secret-in-fixture tests pass.

### Phase 5: Host Integration Contract, Release Hardening, and Explorer Adoption Proof

**Rationale:** The library is only useful if a generic privileged host can use it on the target AOSP product, and alpha dependencies must be guarded by device evidence.

**Delivers:** Consumer integration guide/sample assets for permission, queries, product placement and allowlist; installed API-36 matrix; release ABI/dependency checks; alpha-upgrade policy; optional Explorer adapter spike/parity contract without migrating Explorer.

**Addresses:** Independent privileged-agent usability and the future Explorer seam.

**Avoids:** Product-specific assumptions, fake-only proof, API-37 regressions, accidental full capture/logging, and reverse dependency during migration.

**Exit evidence:** Clean AOSP/API-36 privileged host performs discovery, explicit invocation, cancellation and persistence/reopen verification against the Todo fixture; release build confirms full capture/logging off by default and public ABI remains stable.

### Phase Ordering Rationale

- Capability and identity come first because the host cannot safely select what it cannot distinguish from a visibility/privilege failure.
- The serializable conversion boundary must precede dispatch; it is where unsupported values, schema drift, and size limits are made harmless before a privileged action.
- Invocation precedes history because history semantics must record the real state machine, including uncertain after-dispatch outcomes.
- Privacy persistence follows the stable outcome model so capture policy cannot distort execution behavior.
- Installed AOSP proof closes the milestone because manifests, fakes, and compilation cannot grant a privileged permission or prove API-36 runtime compatibility.

### Research Flags

**Phases likely needing deeper research during planning:**

- **Phase 1:** Resolve the exact alpha10 manager/search/exception API against pinned artifacts and validate the target product's permission grant plus package-visibility behavior.
- **Phase 2:** Confirm alpha10 metadata/type serialization support and define the v2 conversion support matrix before public DTOs freeze.
- **Phase 3:** Verify platform cancellation/response behavior with a mutating installed fixture; document the threshold for `UnknownAfterDispatch` conservatively.
- **Phase 4:** Decide whether particular host threat models require an injected encryption/key-management store; validate backup/data-transfer configuration and Room migration strategy.
- **Phase 5:** Perform installed clean-image checks for privileged AOSP integration and a release-note/API-diff review for every AppFunctions alpha bump.

**Phases with standard patterns:**

- **Phase 4 Room mechanics:** Room schema export, explicit migrations, composite indexes, and keyset pagination are well-documented; research is needed for contract choices, not basic implementation.
- **Phase 5 ABI/dependency checks:** standard Gradle/API surface inspection and device test wiring, once the product image contract is known.

## Confidence Assessment

| Area | Confidence | Notes |
|---|---|---|
| Stack | MEDIUM-HIGH | Toolchain and Room guidance are stable; AppFunctions alpha10 and Kotlinx Serialization version compatibility require pinned-artifact verification. |
| Features | MEDIUM | Strongly supported by official caller APIs, but metadata/exception behavior remains preview and needs installed validation. |
| Architecture | MEDIUM | The isolation and explicit-selection design is robust; exact module split and alpha bridge details need implementation confirmation. |
| Pitfalls | MEDIUM-HIGH | Privacy, package visibility, Binder ambiguity, and Room migration guidance are authoritative; AppFunctions-specific behavior is preview. |

**Overall confidence:** MEDIUM. The milestone direction is clear and intentionally constrained, while production acceptance must remain tied to the target privileged AOSP image and pinned alpha artifacts.

### Gaps to Address

- **Resolved artifact surface:** Inspect the actual alpha10 AAR/KDoc before finalizing public names and mappings; do not rely on alpha09 samples or mutable reference pages.
- **Privilege product contract:** Test the intended AOSP partition, `privapp-permissions` XML, `<queries>`, and known provider on a clean API-36 image; an SDK cannot grant its host authorization.
- **Metadata fingerprint policy:** Specify canonical normalized fields, versioning, and whether a complete fingerprint can be made stable across provider/platform changes; reject ambiguity rather than invent a false guarantee.
- **Value support matrix and budgets:** Publish exact supported types plus depth/node/string/byte ceilings and test response as well as request limits.
- **Diagnostics encryption policy:** Keep capture off by default; if a host needs encryption beyond credential-encrypted private storage, use an injected store/key-management contract rather than silently adding a database dependency.
- **History semantics:** Decide whether disabled diagnostics record no row (stack recommendation) or safe envelopes only when diagnostics are enabled; document this clearly and ensure tests enforce it. In all cases full capture remains opt-in.

## Sources

### Primary

- [Android App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16 availability and caller authorization model.
- [AndroidX AppFunctionManager](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — manager availability, search, enabled checks, execution, and metadata staleness.
- [AndroidX AppFunctionMetadata](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — identity, scope, schemas, and metadata fields.
- [AndroidX AppFunctionData](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData) — metadata-validated transport boundary.
- [AndroidX ExecuteAppFunctionRequest](https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionRequest) — explicit request addressing and platform conversion.
- [Platform AppFunctionException](https://developer.android.com/reference/android/app/appfunctions/AppFunctionException) — platform failure categories/codes.
- [Android package visibility](https://developer.android.com/training/package-visibility/declaring) — independent package query restriction.
- [Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) — migrations and testing requirements.
- [Android log information disclosure guidance](https://developer.android.com/privacy-and-security/risks/log-info-disclosure) — payload minimization and logging risk.

### Secondary / preview-sensitive

- [AndroidX App Functions release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — `1.0.0-alpha10` version and API changes; treat upgrades as explicit compatibility reviews.
- [TransactionTooLargeException](https://developer.android.com/reference/android/os/TransactionTooLargeException) — shared Binder buffer and partial-failure ambiguity.
- [Room DAO paging guidance](https://developer.android.com/training/data-storage/room/accessing-data#paging) — basis for an internal paging implementation while preserving a custom public keyset contract.

---
*Research completed: 2026-07-29*
*Ready for roadmap: yes*
