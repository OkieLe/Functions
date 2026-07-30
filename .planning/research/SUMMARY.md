# Project Research Summary

**Project:** Functions Todo v2.2 — SDK Diagnostics & Explorer Adoption Seams
**Domain:** Privacy-controlled, durable diagnostics for a UI-neutral Android App Functions caller SDK
**Researched:** 2026-07-30
**Confidence:** MEDIUM

## Executive Summary

Functions Todo v2.2 extends the existing privileged-host App Functions SDK with durable local diagnostic evidence, without turning it into a UI product or changing its exact at-most-once invocation behavior. The recommended design is an SDK-owned, allowlisted envelope for every terminal explicit invocation, persisted privately with Room in `:agent-sdk-android`. The Android-free `:agent-sdk-api` exposes only immutable, serializable configuration, records, filters, opaque cursors, and bounded viewports. Full serialized request/result bodies are a separate, explicit per-invocation opt-in—not the default diagnostic record.

The implementation should decorate the existing client after its established validation/recheck/dispatch path: snapshot policy, invoke exactly once, capture the terminal outcome, then persist an envelope and optionally bounded canonical JSON. The history database remains private. Public consumers receive newest-first keyset viewports filtered by package, function, outcome, and precisely documented time bounds, never Room rows, `Flow<List<...>>`, Android types, or unbounded exports. Count and age limits are retention enforcement, applied transactionally on write, configuration update, and query; the SDK exposes no clear/delete operation.

The material risks are privacy leakage, unstable pagination, retention gaps, configuration races, schema migration loss, and accidental replay behavior. Mitigate them through a strict default-safe allowlist, immutable policy snapshots, a total `(capturedAtMillis, recordId)` ordering with filter-bound cursors, Room transactions and migration tests, and forced storage-failure/no-retry tests. Explorer is deliberately a future adopter: ship an SDK-owned adapter-facing contract and concrete integration guide, but no Explorer production migration or dependency in this milestone.

## Key Findings

### Recommended Stack

Keep the current module split. Add Room only to `:agent-sdk-android`; keep `:agent-sdk-api` Android-free and serialization-oriented. This gives hosts durable, indexed, queryable history without freezing Room or Android implementation details into the SDK ABI. Configuration is per-client runtime state, so DataStore is unnecessary and would broaden the contract.

**Core technologies:**

- **Room 2.8.4 with KSP**: private history database, deterministic filtered queries, and transactional count/age pruning.
- **Kotlin 2.2.10 and coroutines 1.10.2**: immutable public models and suspend operations; preserve cancellation and off-main-thread database work.
- **Kotlinx Serialization JSON 1.8.1**: a fixed, versioned representation for explicitly opted-in `PortableValue` and `InvocationOutcome` payloads only.
- **Jetpack AppFunctions 1.0.0-alpha10**: unchanged discovery and one-attempt transport; diagnostics decorate its terminal outcome rather than replace it.
- **Existing Android library baseline**: AGP 9.3.0, `compileSdk 37`, `minSdk 36`, and JDK 17 remain unchanged.

### Expected Features

The table stakes are restart-safe safe envelopes for every terminal/local invocation attempt; bounded newest-first viewports; composable package, function, outcome, and time filters; construction-time configuration plus atomic runtime updates; explicit full-payload opt-in; automatic count/age expiry; and a documented Explorer adoption seam.

**Must have (table stakes):**

- **Default-safe envelope** — persist record identity, target package/function, timing, terminal outcome, and capture provenance without request/result values.
- **Bounded keyset viewport** — deterministic newest-first results with a unique tie-breaker and opaque continuation cursor.
- **Composable metadata filters** — exact package/function/outcome and documented time-bound filters, applied identically to continuation pages.
- **Runtime diagnostics configuration** — default-safe factory configuration plus an update API that affects later calls and immediately enforces tightened retention.
- **Automatic retention without clear** — finite count and age pruning, no public clear, delete, raw SQL, or database-file API.
- **Future Explorer adapter guide** — one-way translation from SDK contracts while the SDK remains independent of Explorer, Todo, and Compose.

**Should have (differentiators):**

- **Capture provenance per record** — distinguish deliberately uncaptured bodies from missing data.
- **Closed outcome taxonomy** — filter on the existing SDK `InvocationCode`, not provider text or UI labels.
- **Payload-size/depth bounds and safe failure indicator** — preserve the envelope if opt-in serialization cannot safely complete.
- **Bounded diagnostics health signal** — report storage trouble without changing invocation outcomes or logging sensitive data.

**Defer (post-v2.2):**

- Explorer production migration, history UI redesign, and replacement of Explorer’s existing history store.
- Cloud export, telemetry, payload-content search, manual purge, retry/replay, and persisted SDK policy settings.
- Encryption/key-management product work and privileged installed-host acceptance proof.

### Architecture Approach

The public API gains Android-free `DiagnosticsConfiguration`, retention values, diagnostic records, `HistoryQuery`, opaque `HistoryCursor`, and `HistoryViewport`, plus a configuration-update and history-query capability on the client seam. `AppFunctionSdk.create(context, configuration)` must retain a source-compatible no-configuration call with privacy-safe defaults. `:agent-sdk-android` builds the unchanged discovery/invocation client and wraps it in a `DiagnosticsDecoratingClient`; its private repository owns canonical serialization, Room access, a clock, retention, and query execution.

**Major components:**

1. **`agent-sdk-api` diagnostics contract** — immutable serializable models, bounded query/result shapes, and host-facing suspend operations; no Android, Room, Explorer, Todo, or UI types.
2. **`AppFunctionSdk` factory and decorating client** — accepts initial policy, atomically snapshots updates, delegates one invocation, and returns the original terminal outcome unchanged.
3. **Private diagnostic repository and Room DAO** — writes safe envelopes/optional payloads, prunes atomically, and performs indexed filtered keyset queries.
4. **Future Explorer-side adapter** — maps SDK catalog, selection, confirmation inputs, outcomes, and history snapshots into Explorer presentation/state, preserving Explorer confirmation UX outside the SDK.

### Critical Pitfalls

1. **Default diagnostics become a sensitive payload archive** — allowlist safe envelope fields; never serialize values, transport objects, `toString()`, exceptions, or provider messages unless full capture was explicitly enabled.
2. **Retention is only cosmetic or partially enforced** — prune age then oldest excess records transactionally on persistence, policy update, and query; delete envelope and payload together; expose no clear API.
3. **Cursor paging duplicates/skips/leaks under writes and filters** — use `(capturedAtMillis, recordId) DESC` keyset paging and bind/validate the cursor against one normalized filter set; document retention/stale-cursor semantics.
4. **Policy updates race with invocation completion** — atomically replace immutable configuration and snapshot it once per call so a record is wholly `NONE` or wholly `FULL` with truthful provenance.
5. **Diagnostics alter invocation semantics** — write only after a closed existing outcome; a history failure must fail open, preserve the outcome, rethrow cancellation as required, and never retry/replay dispatch.
6. **Schema or boundary leakage freezes the wrong contract** — export Room schemas and test migrations; never expose Room, Android, raw JSON, DAO, or Explorer types in public signatures.
7. **Explorer seam reverses dependency direction** — document an Explorer-owned one-way adapter and verify SDK modules have no Explorer/Todo/Compose imports; do not migrate Explorer now.

## Implications for Roadmap

Based on the research, suggested phase structure:

### Phase 1: Public Diagnostics Contract and Safe Persistence Foundation

**Rationale:** The privacy boundary and stable host ABI must exist before storage wiring or Explorer guidance can be trusted. It also protects the existing selection witnesses and one-dispatch behavior from a risky invasive implementation.

**Delivers:** Android-free immutable diagnostics/configuration/query/viewport types; source-compatible factory defaults; private Room schema/DAO/repository; a decorator that records one default-safe terminal envelope; schema export/migration setup; and no-retry/non-regression coverage.

**Addresses:** Default-safe envelopes, durable history, closed outcome mapping, and SDK-owned rather than Explorer-owned contract.

**Avoids:** Default payload leakage, Room/Android public API leakage, missing migrations, and dispatch/retry regressions.

### Phase 2: Runtime Policy, Opt-in Capture, Retention, and Filtered Viewports

**Rationale:** Configuration, optional body serialization, pruning, and paging share the same record model, clock, transaction boundaries, and exact ordering rules. Planning them together prevents a public viewport whose retention or cursor rules later change.

**Delivers:** Atomic runtime update; prospective `NONE`/`FULL` capture policy; bounded canonical request/result serialization; transactional age/count expiry; package/function/outcome/time filters; and deterministic keyset continuation using `limit + 1` over `(capturedAtMillis, recordId)`.

**Addresses:** Runtime configuration, full-capture opt-in, finite automatic retention, and bounded newest-first filtered inspection.

**Avoids:** Policy races, orphaned payloads, time-bound ambiguity, stale/duplicate/skip pages, unsafe serialization failures, and manual clear operations.

### Phase 3: Explorer Adoption Seam and Release-Default Validation

**Rationale:** The guide must describe finalized public contracts, not provisional storage internals. This phase verifies the library remains reusable while giving a later Explorer migration an actionable path.

**Delivers:** Explicit integration/adoption documentation with mappings for discovery, selection, confirmation, invocation outcomes, configuration, and history viewports; an adapter-facing example or compile-only proof; dependency/ABI checks; and release-style persistence, migration, privacy-default, storage-failure, and no-retry validation.

**Addresses:** Stable documented Explorer seam and continued SDK/Explorer independence.

**Avoids:** Premature Explorer migration, bidirectional dependencies, test-only unsafe defaults, undocumented ownership, and false assumptions that diagnostics persistence is infallible.

### Phase Ordering Rationale

- Public immutable contracts and a default-safe envelope come first because they define the privacy and compatibility boundary every later feature consumes.
- Policy, retention, capture, and viewports are one consistency domain: they require the same ordering, transaction, clock, cursor, and concurrency decisions.
- Explorer work is last and documentation-only because v2.2 establishes an adoption seam, not a migration; it must target the final public ABI rather than implementation details.

### Research Flags

Phases likely needing deeper research during planning:

- **Phase 1:** Confirm existing `AppFunctionClient` fake/client compatibility and the exact decorator insertion point; inspect Room schema/migration conventions already used in the repository.
- **Phase 2:** Fix public time inclusivity, invalid/stale cursor behavior, cursor/filter binding, payload byte/depth limits, concurrency semantics for in-flight calls, and query-plan-backed composite indexes before coding.
- **Phase 3:** Verify the guide against actual Explorer catalog/form/confirmation/history models and perform ABI/dependency scans; do not imply an Explorer migration.

Phases with standard patterns (skip broad research-phase):

- **Room storage setup and migration-test mechanics:** official, established Room patterns; focus research time on the project-specific public contract instead.
- **Kotlin serialization configuration:** fixed JSON configuration and schema-versioning are standard; validate selected bounds locally.

## Confidence Assessment

| Area | Confidence | Notes |
|---|---|---|
| Stack | MEDIUM | Official Room, Android, and Kotlin documentation supports the choices; Context7 was unavailable, but repository versions and module boundaries were verified. |
| Features | MEDIUM | Android privacy guidance is authoritative; exact envelope fields, cursor behavior, and host API shape are product decisions requiring implementation tests. |
| Architecture | MEDIUM | Strongly supported by existing SDK boundaries and Android data-layer guidance; final insertion/API names need codebase validation. |
| Pitfalls | MEDIUM | Privacy and Room migration risks are officially documented; concurrency and pagination guarantees must be made explicit in this SDK’s contract. |

**Overall confidence:** MEDIUM

### Gaps to Address

- **Public API compatibility:** Decide whether diagnostics methods are added directly to `AppFunctionClient` or a capability interface, then update current fakes/ABI tests without breaking host source compatibility.
- **Retention/query semantics:** Specify valid limit range, time endpoint inclusivity, zero/unlimited policy behavior, ordering timestamp definition, and exact stale cursor response.
- **Diagnostics failure visibility:** Decide whether a bounded non-payload health/status signal is needed; storage faults must never replace an invocation outcome or use raw Logcat fallback.
- **Configuration lifetime:** Runtime configuration is per-client and not persisted across restarts unless requirements change; document this plainly.
- **Migration baseline:** Identify predecessor schema/version states and add an exported-schema migration matrix before releasing a durable SDK database.
- **Payload safety bounds:** Define canonical JSON version, maximum bytes/depth, truncation/failure provenance, and record-detail exposure without putting raw bodies in list viewports.

## Sources

### Primary (official guidance)

- [Room overview](https://developer.android.com/training/data-storage/room) and [Room DAO guidance](https://developer.android.com/training/data-storage/room/accessing-data) — private structured persistence, queries, transactions, and migrations.
- [Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) and [MigrationTestHelper](https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper) — exported schemas and upgrade validation.
- [Android log information disclosure guidance](https://developer.android.com/privacy-and-security/risks/log-info-disclosure), [privacy checklist](https://developer.android.com/privacy-and-security/about), and [Android privacy guidance](https://developer.android.com/privacy) — minimize/sanitize retained diagnostic data.
- [Android data-layer guidance](https://developer.android.com/topic/architecture/data-layer) — keep storage implementation behind a repository boundary.
- [Kotlin JSON configuration](https://kotlinlang.org/docs/serialization-json-configuration.html) — fixed serialization configuration as durable schema behavior.

### Repository research

- [STACK.md](STACK.md) — concrete module/library recommendation and version compatibility.
- [FEATURES.md](FEATURES.md) — acceptance behaviors, table stakes, differentiators, and exclusions.
- [ARCHITECTURE.md](ARCHITECTURE.md) — decorator/repository boundary, invocation flow, and one-way Explorer adapter.
- [PITFALLS.md](PITFALLS.md) — privacy, retention, cursor, policy-race, migration, and dependency warnings.

---
*Research completed: 2026-07-30*
*Ready for roadmap: yes*
