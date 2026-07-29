# Domain Pitfalls

**Domain:** Independent Kotlin/Android SDK for privileged Android 16+ App Functions agent callers
**Researched:** 2026-07-29
**Confidence:** MEDIUM

The evidence is current official Android documentation, but the AndroidX App Functions dependency is still `1.0.0-alpha10`; its provider entry-point changed in this release. SDK architecture and all public transport types must therefore isolate the AndroidX/platform bridge and be revalidated on every alpha upgrade. Findings based on the official platform APIs are high-confidence; preview-specific behavior and product privilege provisioning remain medium-confidence until tested in the target AOSP image.

## Critical Pitfalls

### Pitfall 1: Full-content diagnostics become a cross-app sensitive-data archive

**What goes wrong:** An agent opts into capture once, and the SDK retains arbitrary function inputs, returned objects, identifiers, provider error messages, URIs, or credentials indefinitely. Even private-app storage may subsequently be exposed through backups, screenshots, bug reports, developer exports, or accidental log statements.

**Why it happens:** App Function payloads are controlled by unrelated provider schemas, so a privileged caller cannot safely assume their fields are non-sensitive. “The database is private” is not a retention policy, and using a raw serialized request/result as the display model makes later redaction impossible.

**Consequences:** Confidentiality breach, noncompliant data retention, and a difficult cleanup migration once raw rows exist. Privileged deployment increases the blast radius; Android specifically advises against logging potentially sensitive data and recommends minimization.

**Prevention:**

- Make capture an explicit SDK configuration with a secure default of `OFF`; do not infer consent from an agent call or a debug build.
- Separate the always-safe attempt envelope (timestamp, package, stable function ID, outcome category, duration, metadata fingerprint, byte counts) from the optional encrypted/full-content payload. Persist neither payload nor serialization failure text while capture is off.
- Capture only canonical bounded serializations: per-field, per-collection, and total-byte caps; no `Parcelable`, file descriptor, arbitrary `Bundle` extras, stack trace, or `toString()` fallback. Record truncation/redaction flags rather than silently claiming completeness.
- Treat provider strings and serialized content as untrusted display data: plain text only, length-limited, never executable/linkified, never sent to logcat. Disable backup/data transfer for diagnostic payloads unless a product owner deliberately approves it; provide a transactional clear-history/clear-captured-content action and a documented TTL/max-row retention policy.
- Model enabling capture as prospective. Do not resurrect old payloads when re-enabled; disabling must immediately block new full capture and make existing-content deletion possible.

**Detection:** Database inspection finds unbounded raw TEXT/BLOB columns; `Log.*` includes request/result or throwable data; capture is enabled after process restoration without a caller action; backup rules omit the database; test fixtures can place secrets in a provider result and see them in history.

**Phase to address:** **Phase 4 — Opt-in diagnostic persistence and privacy controls**, with redaction/retention adversarial tests as its exit gate.

### Pitfall 2: Privilege and package visibility are conflated with discovery correctness

**What goes wrong:** The SDK returns an empty list for a target package and callers conclude the provider has no functions. Or an ordinary host tries to use a privileged SDK and receives denied execution, while the API surface makes this look like a provider error.

**Why it happens:** Cross-package search/execution requires `EXECUTE_APP_FUNCTIONS`; search is additionally limited to packages the caller may query through `PackageManager.canPackageQuery`. Android 11+ filters package information by default, and visibility is separate from App Functions permission. In AOSP, a privileged app still needs correctly placed, allowlisted restricted permissions.

**Consequences:** False “not found” diagnoses, product-specific hacks such as hardcoding providers, and accidental claims that the SDK works in an unprivileged APK.

**Prevention:**

- Define the SDK preflight result as a first-class sealed type: `UnsupportedPlatform`, `PermissionMissing`, `PackageNotQueryable`, `ProviderNotFound`, `FunctionNotFound`, `Disabled`, and `Ready`; never collapse these into `emptyList`.
- Require explicit target package input for discovery; perform and expose package-queryability diagnostics before search. The host/AOSP integration, not the SDK, owns the minimal `<queries>`/visibility and privileged-permission allowlist policy.
- Keep test-only/sideload paths visibly unsupported for cross-package acceptance. Verify `checkSelfPermission`, `canPackageQuery`, target-package search, and explicit invocation on an installed API-36 product image.
- Do not request `QUERY_ALL_PACKAGES` from the SDK by default. If a host genuinely needs device-wide inventory, make that host-level policy an explicit, justified integration choice.

**Detection:** A known provider appears in shell tooling but not SDK results; all failures map to “empty”; fixture-specific manifest queries appear in SDK code; a build checks only manifest declarations rather than installed grants.

**Phase to address:** **Phase 1 — SDK capability/preflight and package-scoped discovery contract**, then repeat the installed privilege check in **Phase 5 — integration verification**.

### Pitfall 3: Search metadata and function identity are treated as immutable

**What goes wrong:** An agent selects a function from catalog data, the provider updates, disables it, or changes its schema, and the SDK executes stale parameters. The function can fail with invalid argument/not found, or invoke a same-ID function whose meaning changed.

**Why it happens:** The platform documents that search state is not guaranteed current between search and execution. `AppFunctionMetadata` is static catalog information, while enabled/activity state changes independently; package updates are a classic time-of-check/time-of-use boundary.

**Consequences:** Wrong target or wrong semantics, misleading retry behavior, and incorrect history attribution.

**Prevention:**

- Use an explicit selection token containing exactly `(targetPackageName, functionIdentifier, scope/activity identity when supported, canonical metadata fingerprint, discoveredAt)`. Do not let SDK APIs accept only a loose display name or an agent-produced function ID.
- Immediately before platform conversion/execution, re-fetch targeted metadata and enabled state; compare an execution-relevant fingerprint (package, ID, scope, argument/response schema, required/nullability, enum constraints, deprecation). On mismatch return `SelectionStale`, retain no armed request, and require caller re-selection.
- Subscribe to App Function observations to invalidate cached catalog entries promptly, but still make the final check because observers are not a lock. Treat package replacement/removal as invalidation.
- Bind history to both selected and revalidated fingerprints, never silently overwrite the selection record.

**Detection:** Tests update/reinstall/disable a fixture between discovery and execution and the SDK still dispatches; selection is modeled as label + method name; metadata cache has no TTL/invalidation; a changed schema produces an automatic retry.

**Phase to address:** **Phase 1 — selection identity and catalog cache semantics**, enforced in **Phase 3 — explicit invocation**.

### Pitfall 4: A “serializable” SDK leaks or corrupts platform transport semantics

**What goes wrong:** SDK DTOs expose Android `Bundle`/`Parcelable`, accept arbitrary JSON, coerce numeric values, conflate absent/null/empty, or serialize recursive metadata without bounds. At runtime conversion throws, silently changes a request, or exceeds Binder limits.

**Why it happens:** App Functions accepts constrained metadata-described values and AndroidX conversion validates types. Kotlin/JSON defaults are not equivalent to platform schema semantics. Binder's transaction buffer is currently 1 MB shared by concurrent transactions, and `TransactionTooLargeException` cannot determine whether the request reached the provider or the response failed.

**Consequences:** Lossy calls, unpredictable provider behavior, memory/CPU denial of service from hostile metadata/content, and an outcome that must not be retried blindly.

**Prevention:**

- Publish SDK-owned, versioned serializable algebraic types for metadata, values, request, success, and failure. Keep `AppFunctionData`, `Bundle`, and all platform classes internal to one adapter module.
- Validate against the revalidated schema before conversion: exact numeric range and finite floating values, enum membership, required vs omitted vs explicit null, object property names, depth/node/collection/string/byte limits, and cycle detection for metadata references.
- Define a conservative v2 conversion matrix and return `UnsupportedSchema(path, reason)` rather than guessing. Preserve canonical value ordering and format so diagnostic hashing is stable.
- Enforce a deliberately low serialized-size budget well below Binder capacity for both request and decoded response. Reject oversize locally before dispatch; classify a Binder-too-large failure as `OutcomeUnknown` unless a provider-independent proof says no call ran.
- Never use `toString()` as a transport, persistence, or UI decoder. Conversion exceptions become structured SDK conversion failures with sanitized type/path diagnostics.

**Detection:** Platform objects cross a public SDK boundary; JSON round-trip changes `Long`/null/missing values; no recursion or payload budgets; a response is rendered via `toString`; large-payload test reports a safe retry.

**Phase to address:** **Phase 2 — serializable model and platform adapter**, with fuzz/property tests for limits, nullability, numeric boundaries, schema cycles, and size accounting.

### Pitfall 5: The SDK permits autonomous or ambiguous target selection

**What goes wrong:** A convenience method takes an intent/keyword, searches all packages, chooses the “first” or “best” function, and invokes it. Alternatively, a caller passes a package/function string assembled by an LLM without a selection record.

**Why it happens:** Discovery and execution are technically adjacent, so a generic agent SDK can accidentally reintroduce planner behavior through an overloaded `invoke` helper or cache fallback.

**Consequences:** A privileged agent can perform consequential cross-app actions without a deterministic, attributable explicit selection. This violates the milestone boundary even if each platform invocation is authorized.

**Prevention:**

- Make discovery, selection, request construction, and invocation distinct types/stages. `invoke` accepts only an unexpired `SelectedFunction` created from a package-scoped discovery result plus a caller-provided request; it never accepts natural language, a query spec, or a bare function ID.
- Keep automatic refresh/reselection out of invocation. A stale selection returns a failure; it must not pick a replacement or retry a mutation.
- Include exact package name and stable function ID in every SDK result/history row. Document that host apps own their own human/agent authorization policy; the SDK provides no ranking, intent matching, or confirmation bypass.
- Test that empty, multiple, stale, disabled, and unsupported discoveries cannot reach dispatch.

**Detection:** APIs named `invokeBestMatch`, `execute(query)`, or `invoke(package, id, values)` with no selection token; package omitted from history; first-result selection; automatic retry after a stale/missing function error.

**Phase to address:** **Phase 1 — public API and safety contract**, with negative API tests maintained through **Phase 3**.

### Pitfall 6: Cancellation, timeout, and retry are misreported as non-execution

**What goes wrong:** A coroutine is cancelled or Binder fails, and the SDK automatically retries a mutation or records “cancelled/no action.” The provider may already have completed a side effect; duplicate calls result.

**Why it happens:** The platform passes cancellation into execution and the AndroidX provider coroutine is cancellable, but cancellation is cooperative and cannot roll back provider work. Binder transport likewise has partial-failure ambiguity. A remote side effect cannot be made atomic with the caller's local coroutine/history transaction.

**Consequences:** Duplicate payment/message/create-like operations, false audit records, and misleading agent decisions.

**Prevention:**

- Use an attempt state machine: `Created → Dispatching → TerminalSuccess | TerminalFailure | CancelRequested | OutcomeUnknown`. Persist/emit a unique local attempt ID before dispatch; no terminal callback may be processed twice.
- Propagate caller cancellation to the platform signal and stop local work, but classify cancellation after dispatch as at least `OutcomeUnknown` unless a documented platform response proves it was rejected before execution.
- Never auto-retry after timeout, cancellation, process death, `TransactionTooLargeException`, system error, or callback loss. Retry is a new explicit attempt requiring a new selected-function check and caller policy; the SDK should offer idempotency guidance, not invent tokens the provider does not support.
- Make callback completion exactly-once; dispose observers/cancellation handles with lifecycle-safe structured concurrency. Do not replay dispatch from `SavedStateHandle`, database rows, or process restoration.

**Detection:** A cancelled attempt becomes `Failed`/`NotExecuted`; retries occur from catch blocks; app relaunch replays a pending row; duplicate callbacks create two terminal records; tests only cancel before dispatch.

**Phase to address:** **Phase 3 — invocation state machine and failure taxonomy**, with device tests that cancel before, during, and after a mutating fixture call.

### Pitfall 7: Error categories are flattened into one “SDK error”

**What goes wrong:** Consumers cannot distinguish missing privilege, visibility, function not found, disabled function, bad argument, provider rejection, enterprise policy, cancellation, and system failure. They either prompt the user incorrectly or retry unsafe cases.

**Why it happens:** The platform has explicit `AppFunctionException` codes/categories, and AndroidX has typed subclasses, but a simplistic `Result<T>` maps every throwable to a message.

**Consequences:** Security failures look like provider defects; invalid input is retried; cancelled/ambiguous calls are declared safe; diagnostics disclose arbitrary provider error text.

**Prevention:**

- Provide a closed, serializable SDK failure taxonomy that preserves stable semantic categories and original platform code/class only as bounded diagnostics. Include at minimum `Unsupported`, `PermissionDenied`, `PackageNotQueryable`, `FunctionNotFound`, `Disabled`, `InvalidRequest`, `ProviderFailure`, `EnterpriseDisallowed`, `CancelledOrUnknownOutcome`, `SystemFailure`, `ConversionFailure`, and `UnsupportedSchema`.
- Separate preflight/search failures from platform execution failures; classify unknown new alpha codes conservatively as non-retryable system/unknown outcome until reviewed.
- Keep provider message/extras untrusted and redacted by default. State retry guidance per category: local conversion/invalid request can be corrected; selection/freshness requires rediscovery; permission/policy requires host/admin action; post-dispatch transport/cancellation requires explicit reconciliation, not retry.

**Detection:** `catch (Throwable)` becomes `Unknown`; only `message` persists; denied versus disabled have identical UI/API output; unknown alpha exception gets automatically retried.

**Phase to address:** **Phase 3 — failure/result adapter**, validated jointly with cancellation and stale-selection tests.

### Pitfall 8: History paging is nondeterministic, unbounded, or leaks payload through list queries

**What goes wrong:** A viewport query repeats/skips rows as new calls arrive, latest history reads all rows into memory, two same-millisecond entries reorder, or the list endpoint accidentally returns full captured content.

**Why it happens:** Ordering by timestamp alone is not a total order; offset paging shifts under concurrent inserts; a single entity/view is reused for both summary and detail; history is mistaken for a cache rather than durable diagnostic evidence.

**Consequences:** Agents cannot reliably inspect recent activity, memory scales with retained data, and privacy defaults are bypassed through a convenient query API.

**Prevention:**

- Store a monotonic local attempt ID and use a total order such as `createdAt DESC, attemptId DESC`. Expose viewport/keyset APIs (`before`/`after` opaque cursor containing the full ordering tuple plus filter version), bounded page size, and explicit snapshot/next-cursor semantics; do not make offset paging the canonical SDK contract.
- Return a summary projection only from viewport queries. Full payload, if capture is enabled at all, is a separately gated detail read by immutable attempt ID and must honor current privacy policy/retention.
- Add indexes for the query predicate/order, max page-size validation, cancellation-aware DAO calls, and transactionally prune by the same total ordering. Verify queries during concurrent inserts, clock ties/skew, clear-history, and migration.

**Detection:** `ORDER BY timestamp` alone; `LIMIT/OFFSET` is the only public API; no maximum size; summaries expose serialized request/result; history loading uses `SELECT *` into a list.

**Phase to address:** **Phase 4 — Room history and viewport query API**.

### Pitfall 9: Schema evolution, retention, and clear-history are handled destructively

**What goes wrong:** First updates either crash on a missing migration or use `fallbackToDestructiveMigration`, deleting diagnostic evidence. A later privacy fix cannot remove raw content safely, and retention pruning leaves rows/detail payloads inconsistent.

**Why it happens:** Room schema history and migrations are deferred until after initial persistence. The history table stores several data classes in one row, so a privacy policy change is assumed to be only a UI change.

**Consequences:** Lost audit history, upgrade crashes, legacy sensitive data remains, and an Explorer migration later cannot trust SDK data.

**Prevention:**

- Export Room schemas into version control from the first SDK database version; supply migration-test fixtures for every released version. Installed/production configuration must not use destructive fallback.
- Keep full-capture payload in a separable table keyed by attempt ID so a privacy-remediation migration can delete/drop it without corrupting the safe envelope. Make deletion/pruning transactional and test foreign-key/WAL behavior from the SDK's observable APIs.
- State retention semantics precisely: disabling capture stops future content; clear-history removes envelope and payload; TTL/max-row pruning is deterministic and audited only by aggregate counts, never content.
- Preserve migrations as SDK compatibility obligations. Bump a schema/policy version in cursors and reject incompatible cursors instead of silently returning shifted data.

**Detection:** No exported schemas or migration tests; destructive fallback present; one giant raw history entity; upgrading an old DB leaves full capture readable when capture is off; cursor decoded across an ordering migration.

**Phase to address:** **Phase 4 — database contract and retention**, with migration/privacy-remediation tests before public SDK release.

### Pitfall 10: Alpha API changes leak across the SDK public surface

**What goes wrong:** An AndroidX alpha upgrade forces every SDK client to recompile, changes serializable behavior, or causes an API-37 call to reach an Android-16/API-36 device. Existing alpha10 code examples are copied despite `AppFunctionServiceEntryPoint` and API surface changes.

**Why it happens:** Preview library types and extension functions are exported in SDK method signatures, compile SDK is mistaken for runtime support, and upgrades occur as routine dependency bumps.

**Consequences:** Binary/source incompatibility, device-specific crashes, and an SDK that cannot become the stable seam for Explorer migration.

**Prevention:**

- Put all AndroidX/platform interaction behind an `internal` bridge module; public SDK interfaces use only SDK-owned Kotlin serializable types and capability results. Pin exact alpha versions.
- Maintain API-36 runtime guards and preflight manager availability. No API-37-only attribution/discovery behavior belongs in the required path without an optional guarded capability.
- Treat each App Functions alpha bump as a breaking-change review: release notes/API diff, compile against pinned artifacts, conversion and installed API-36 smoke tests, then an intentional SDK version decision.
- Keep a deterministic fake bridge for unit tests, but do not use it as installed-platform proof.

**Detection:** `androidx.appfunctions.*` appears in public ABI; dynamic/latest versions; no release-note check; only API-37 emulator tests; `NoSuchMethodError`/null manager on API 36.

**Phase to address:** **Phase 1 — module boundary/toolchain baseline**, with an upgrade gate in **Phase 5 — release verification**.

## Moderate Pitfalls

### Pitfall 1: Main-thread or unbounded decoding work blocks a privileged agent

**What goes wrong:** Large metadata/result decoding or Room history work runs on a main/callback executor and freezes the host; cancellation arrives too late.

**Prevention:** Use explicit dispatchers/executors, bounded parse work, cooperative cancellation checks, and never perform database or deep conversion work on the main thread. The AppFunction docs explicitly warn that annotated functions run on the main thread by default; the SDK should apply the same discipline at its receiving boundary.

**Phase to address:** **Phase 2**, verified under **Phase 3** load/cancellation tests.

### Pitfall 2: Provider-controlled metadata or messages are trusted as SDK instructions

**What goes wrong:** KDoc descriptions, labels, or errors are shown as actionable markup, injected into prompts, used to classify mutating risk, or logged verbatim.

**Prevention:** Handle all provider data as untrusted content. Plain-text render, cap lengths, preserve source provenance, and do not let metadata trigger automatic execution, navigation, network actions, or policy changes.

**Phase to address:** **Phase 1** safety API and **Phase 2** conversion/UI-neutral renderer.

### Pitfall 3: Future Explorer migration reverses the dependency direction

**What goes wrong:** The SDK imports Explorer UI, Room entities, resource IDs, or Functions Todo fixtures so migration becomes a fork rather than adoption.

**Prevention:** Ship a pure SDK API/bridge/persistence boundary with no app module dependencies; make storage, clock, dispatchers, and diagnostic capture configuration injectable. Explorer later adapts its UI to the SDK rather than being a transitive dependency.

**Phase to address:** **Phase 1 — module/API architecture**, enforced by dependency and ABI checks in **Phase 5**.

## Minor Pitfalls

### Pitfall 1: Diagnostic timestamps imply a global execution order

**What goes wrong:** Wall-clock time moves backward or ties, and consumers interpret it as causal provider ordering.

**Prevention:** Use attempt ID for total local ordering, record wall-clock time for display only, and describe cross-package timing as observational.

**Phase to address:** **Phase 4**.

### Pitfall 2: Debug defaults become release defaults

**What goes wrong:** Test fixtures enable full capture, verbose logs, or permissive visibility and the configuration survives publication.

**Prevention:** Test opt-in defaults in release variants, make test configuration explicit, and add a release-build assertion that full capture and verbose payload logging are off.

**Phase to address:** **Phase 4** and final **Phase 5** verification.

## Phase-Specific Warnings

| Roadmap phase | Likely pitfall | Mitigation |
|---|---|---|
| 1. SDK boundary, capability, package discovery | Permission/visibility conflated; bare or autonomous IDs; stale catalog identity; alpha types leak public API | Sealed preflight + `SelectedFunction` contract, package-scoped APIs, queryability diagnostics, internal platform bridge, API-36 installed proof |
| 2. Serializable models and conversions | Lossy null/numeric/schema conversion; recursion or Binder-size attack; untrusted metadata | SDK-owned algebraic DTOs, closed support matrix, schema/value budgets, exact validation, conversion fuzz tests |
| 3. Explicit invocation | TOCTOU execution, duplicate mutations after cancellation/retry, flattened failures | Revalidate fingerprint/state, single-flight attempt state machine, exact-once callback handling, typed non-retryable failure taxonomy |
| 4. History and opt-in full capture | Sensitive data retained by default; offset paging races; destructive schema/privacy changes | Default-off capture, bounded canonical payloads, safe envelope/detail separation, keyset viewport cursors, retention/clear controls, tested Room migrations |
| 5. AOSP/Explorer adoption seam and release verification | Privileged host works only in one product; alpha regression; fake tests presented as device proof | Generic host integration contract, dependency-direction/ABI test, release-note review, API-36 clean-image discovery/invocation/cancellation/persistence matrix |

## Sources

- [AppFunctionManager API reference — queryability, metadata staleness, observation and execution](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — MEDIUM (official API; preview/platform boundary)
- [Overview of App Functions — caller permission and API 36 support](https://developer.android.com/ai/appfunctions) — MEDIUM (official preview documentation)
- [AndroidX App Functions alpha10 release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — MEDIUM (official current alpha release notes)
- [AppFunction cancellation and typed error guidance](https://developer.android.com/reference/androidx/appfunctions/AppFunction) — MEDIUM (official current alpha API)
- [Platform AppFunctionException error categories/codes](https://developer.android.com/reference/android/app/appfunctions/AppFunctionException) — HIGH (official API 36 platform contract)
- [Android package visibility guidance](https://developer.android.com/training/package-visibility/declaring) — HIGH (official platform policy/guidance)
- [TransactionTooLargeException — shared Binder buffer and partial-failure ambiguity](https://developer.android.com/reference/android/os/TransactionTooLargeException) — HIGH (official platform API)
- [Room migration and migration testing guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) — HIGH (official Android guidance)
- [Android log information disclosure guidance](https://developer.android.com/privacy-and-security/risks/log-info-disclosure) — HIGH (official Android security guidance)
