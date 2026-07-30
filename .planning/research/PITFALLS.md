# Domain Pitfalls: v2.2 SDK Diagnostics & Explorer Adoption Seams

**Domain:** Privacy-controlled local invocation diagnostics for a UI-neutral Kotlin/Android App Functions SDK
**Researched:** 2026-07-30
**Confidence:** MEDIUM — Android's logging and Room migration guidance is official; cursor and concurrent-retention behavior must be fixed by this SDK's public contract and proven in its tests.

## Critical Pitfalls

### Pitfall 1: “Diagnostics” silently become a sensitive cross-app payload archive

**What goes wrong:** Default rows contain serialized requests/results, provider messages, `Throwable.toString()`, platform extras, or `PortableValue` text. A privileged host accumulates data from arbitrary providers even though it never explicitly enabled forensic capture.

**Why it happens:** A single history entity or UI model is reused for the safe summary and full detail; developers assume internal app storage makes arbitrary logging safe.

**Consequences:** Sensitive data leaks through database inspection, backups, screenshots, support exports, or logcat; a later privacy fix requires data migration/removal.

**Prevention:** Define the default envelope as a strict allowlist (record ID, package, function ID, timestamps/duration, dispatch state, outcome code/category, and capture mode). Default code paths must never serialize values or arbitrary messages. Gate bounded canonical request/result serialization behind explicit configuration, mark each record `NONE` or `FULL`, never use `toString()` as fallback, and keep diagnostic values out of logcat. Treat provider-supplied strings as untrusted plain text if full capture is shown later.

**Detection:** A fresh-client test inserts a secret in request/result/provider text and finds it in a default database row, query projection, exception, or `Log` output.

**Phase placement:** Diagnostic model and persistence foundation; make this an exit-gate privacy test before adding full capture.

### Pitfall 2: Retention is declared but not enforced everywhere

**What goes wrong:** Count/age limits run only on insertion, only on query, or only after restart. Old rows remain indefinitely in a quiet app; runtime policy reductions do not trim existing data; envelope and optional payload rows are pruned separately.

**Why it happens:** Retention is treated as presentation filtering rather than lifecycle enforcement, and deletion logic is not transactional with writes/configuration updates.

**Consequences:** The stated privacy/storage contract is false, database growth is unbounded, and summaries can point to missing or orphaned payload detail.

**Prevention:** Specify enforcement points—at minimum successful record persistence, configuration update, and history query—and make pruning transactional against a single record ID. Apply age and count together, using the exact documented total order for “oldest.” Delete dependent payload rows with the envelope (foreign key/cascade or explicit transaction). Test zero/small limits, boundary timestamps, reduced policy, idle/restart, and capture-mode mixtures. Do not expose `clearHistory()` or a public destructive purge as an escape hatch.

**Detection:** Seed over-limit/expired rows, execute each enforcement point, then assert no stale record or dependent payload remains and that a new process sees the same result.

**Phase placement:** Retention/configuration phase, before public history query documentation is frozen.

### Pitfall 3: Cursor continuation duplicates, skips, or changes meaning under writes and filters

**What goes wrong:** Rows sharing a timestamp reorder, a new invocation shifts an offset page, or page two uses filters different from page one. Results duplicate, skip entries, or leak rows outside the original package/function/outcome/time window.

**Why it happens:** Timestamp-only ordering and `LIMIT/OFFSET` are exposed as the canonical API; a cursor contains only a timestamp; filters are reapplied from mutable caller state instead of cursor/query state.

**Consequences:** Diagnostics cannot be trusted in UI or host tooling, and an investigator may make decisions from incomplete history.

**Prevention:** Define a fully unique descending order such as `(completedAt, recordId) DESC`; use a bounded seek cursor containing the entire ordering key plus a normalized query/filter version or bind the cursor to the exact query. Reject mismatched/invalid cursors predictably. Put the same predicate and total ordering in every continuation query, index the common predicate/order, and document snapshot behavior when new rows arrive. The required product guarantee should be no duplicate/skip among retained rows for one immutable query traversal—not a false global snapshot promise across expiry or concurrent inserts.

**Detection:** Tests create equal-clock records, insert newer rows between pages, combine every filter, change a filter mid-continuation, and force retention during traversal.

**Phase placement:** Viewport-query phase; require DAO/integration tests rather than only unit-testing cursor encoding.

### Pitfall 4: Runtime policy update races with invocation completion

**What goes wrong:** `updateConfiguration()` returns but an immediately later invocation uses the old capture policy; an in-flight call half-captures a request under old policy and result under new; cleanup observes a partially written row.

**Why it happens:** Capture configuration lives in mutable fields without synchronization/snapshot semantics, and persistence is split across pre-dispatch and completion callbacks.

**Consequences:** Per-record provenance is false; privacy mode becomes nondeterministic and concurrency defects are intermittent.

**Prevention:** Make configuration immutable and atomically replace a whole snapshot. At a documented point per attempt (normally before recording/dispatch), bind one configuration generation to that record; both request and result follow it. Persist the record and any optional body in one database transaction, then prune using the effective policy. Define whether policy changes affect in-flight attempts and test that rule with barriers/concurrent coroutines. Persist the effective configuration only if v2.2 promises restart continuity; otherwise clearly scope update lifetime.

**Detection:** Deterministic race tests pause an invocation on either side of policy update and prove each row is wholly `NONE` or `FULL`, never mixed or missing.

**Phase placement:** Configuration/capture phase, jointly tested with persistence and retention.

### Pitfall 5: Diagnostics accidentally change at-most-once invocation behavior

**What goes wrong:** A failed record write triggers a retry, process restoration dispatches a “pending” call, or wrapping invocation in a transaction delays/catches cancellation and changes an existing terminal result.

**Why it happens:** Persistence is wrongly coupled to dispatch success and history rows are treated as a work queue rather than evidence.

**Consequences:** Side effects can duplicate; the SDK violates its established explicit-selection/no-retry contract.

**Prevention:** Record one attempt/result without creating any replay path. Keep dispatch ownership in the existing invocation bridge; diagnostics observe its closed outcome and must never substitute a target, revalidate differently, or retry. If local persistence fails, return the existing invocation outcome unchanged and expose storage failure through a bounded diagnostic-health signal only if needed—never replay. Test cancellation, timeout, provider failure, and process recreation for exactly one dispatch.

**Detection:** Count bridge dispatches while forcing database failures, cancellation, and recreation; count stays one per explicit host invocation.

**Phase placement:** Persistence integration phase; retain existing no-retry tests as non-regression coverage.

### Pitfall 6: Room schema evolution loses evidence or retains data the policy says expired

**What goes wrong:** Introducing envelopes, payload tables, indices, or persisted configuration relies on destructive migration; upgrades crash or erase diagnostic history. A later privacy remediation cannot remove full bodies cleanly.

**Why it happens:** The database is viewed as an internal implementation detail and schemas/migrations are not tested from a released predecessor.

**Consequences:** Upgrade data loss, install failures, old payload exposure, and unreliable Explorer adoption later.

**Prevention:** Export schemas and add `MigrationTestHelper` coverage for every predecessor-to-current path. Migrate safe envelope data deliberately; separate optional payload storage from envelope storage so it can be deleted without corrupting history. Do not use destructive fallback in production. Test an old database containing `NONE` and `FULL` records plus configuration, then validate migration, retention, viewport queries, and cascade deletion.

**Detection:** CI migration test opens the prior schema, inserts representative rows, migrates, validates schema/data, and runs retention/query assertions.

**Phase placement:** First persistence phase, before shipping an SDK database version.

### Pitfall 7: Public diagnostics API leaks Android, Room, or mutable implementation details

**What goes wrong:** Hosts receive Room entities, `Flow<List<...>>`, SQLite offsets, Android `Context`, or platform exceptions. A future storage change or Explorer adapter then depends on SDK internals.

**Why it happens:** Exposing the repository is faster than defining serializable, immutable diagnostics contracts.

**Consequences:** ABI instability, UI/threading coupling, inability to enforce bounded reads, and circular dependencies in the future Explorer adoption.

**Prevention:** Publish SDK-owned immutable models (`DiagnosticRecord`, `HistoryQuery`, `HistoryViewport`, `DiagnosticsConfiguration`) and hide Room/Android behind internal modules. Validate public bounds and filters at the API boundary. Keep constructor/runtime-update APIs explicit and make a compatibility/ABI test cover their Java/Kotlin surface.

**Detection:** Public API/ABI scan finds `androidx.room`, `android.*`, Explorer, Todo, Compose, DAO, or database entity types in diagnostics signatures.

**Phase placement:** Public-contract phase, before Android storage wiring.

### Pitfall 8: The Explorer seam becomes an undocumented fork or reversed dependency

**What goes wrong:** Explorer copies SDK history code, SDK imports Explorer models/resources, or “adapter” means callbacks into Explorer UI and lifecycle state. Later migration requires a rewrite or creates a module cycle.

**Why it happens:** The current Explorer has its own history database/UI, so an implementation-first migration appears easier than defining responsibility boundaries.

**Consequences:** v2.2 exceeds scope, reuse is lost, and the SDK is no longer an independent privileged-host library.

**Prevention:** Publish an adoption guide that names ownership: SDK owns discovery/invocation/diagnostics contract and local persistence; Explorer owns confirmation, screen state, formatting, navigation, and its eventual migration decision. Define a one-way adapter from public SDK result/history records to Explorer view models, located outside the SDK. Add a module-dependency test and a compile-only/example adapter if needed; do not change production Explorer behavior in this milestone.

**Detection:** `agent-sdk-*` imports Explorer/Todo/Compose packages, Explorer production source changes to use SDK in v2.2, or documentation lacks a concrete mapping for history queries/results/configuration.

**Phase placement:** Final seam/documentation phase after public contracts are stable.

## Moderate Pitfalls

### Pitfall 1: Time semantics are underspecified

**What goes wrong:** “Age” uses local wall-clock inconsistently, clock shifts expire records early/late, or time filters use inclusive endpoints in one path and exclusive in another.

**Prevention:** Inject a clock, store a documented instant, define age comparator and start/end inclusivity, and use a record ID tie-breaker rather than time as a unique sequence. Test exact cutoffs, ties, and clock movement. Do not claim a globally causal ordering from timestamps.

**Phase placement:** Query/retention phase.

### Pitfall 2: Payload serialization failures expose content or block safe history

**What goes wrong:** An unsupported or oversize full payload throws after a call completes; the complete safe record disappears or the exception embeds raw values.

**Prevention:** Preserve the safe envelope regardless; record an allowlisted `payloadCaptureFailure`/truncation reason without data, enforce byte/depth limits, and do not turn a diagnostic serialization failure into a new invocation outcome.

**Phase placement:** Capture implementation phase.

### Pitfall 3: Retention cleanup makes continuation cursors invalid without a contract

**What goes wrong:** A next-page cursor points behind a deleted row and returns surprising results or duplicates.

**Prevention:** Version cursors and specify the response to deleted cursor anchors (seek strictly after tuple, return remaining rows, or reject as stale). Test expiry/count pruning between pages and document that finite retention prevents an indefinitely stable snapshot.

**Phase placement:** Viewport/retention integration phase.

### Pitfall 4: Missing observability for diagnostics subsystem failures

**What goes wrong:** Hosts assume every attempt has a record even when storage is unavailable, corrupted, or migration fails.

**Prevention:** Decide and document fail-open behavior (invocation semantics win), provide bounded non-payload health/status reporting, and test storage faults. Do not log raw invocation data as a fallback.

**Phase placement:** Persistence reliability phase.

## Minor Pitfalls

### Pitfall 1: Test defaults mask release defaults

**What goes wrong:** Test fixtures enable full capture or in-memory storage globally and a release regression re-enables them.

**Prevention:** Assert default configuration in production-style construction and in restart tests; make any full-capture test configuration local and explicit.

### Pitfall 2: Filter vocabulary drifts from outcome taxonomy

**What goes wrong:** UI/adapter filters use display labels while SDK uses different or newly added outcome codes.

**Prevention:** Filter on the existing closed SDK code/category; make display text an adapter concern and exhaustively test mapping.

## Phase-Specific Warnings

| Suggested phase topic | Likely pitfall | Mitigation |
|---|---|---|
| Public diagnostics contracts and persistence foundation | Default payload leakage; public Room/Android leakage; migrations omitted; diagnostics alter invocation semantics | Allowlisted immutable SDK models; internal storage bridge; exported schemas/migration tests; exactly-one-dispatch regression tests |
| Runtime configuration, capture, retention, and viewport | Policy races; partial full records; incorrect expiry; duplicate/skip/mismatched-filter pages; time ambiguity | Atomic immutable policy snapshots; transactional envelope/body/prune; unique seek cursor; exact time/filter rules; concurrency and clock-boundary tests |
| Explorer adoption seam and release validation | SDK/Explorer dependency inversion; undocumented mapping; test configuration escapes | One-way documented adapter outside SDK; dependency/ABI scans; no production Explorer migration; release-default and persistence/migration test matrix |

## Sources

- [Android log information disclosure guidance](https://developer.android.com/privacy-and-security/risks/log-info-disclosure) — official guidance to avoid sensitive data in logs and use sanitized/predictable data; supports default-safe envelopes.
- [Android privacy checklist](https://developer.android.com/privacy-and-security/about) — official guidance not to include sensitive data in log files.
- [Migrate your Room database](https://developer.android.com/training/data-storage/room/migrating-db-versions) — official Room schema export and migration-test guidance, including `MigrationTestHelper`.
- [MigrationTestHelper API](https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper) — validates schema changes and data preservation across database versions.
- Repository evidence: existing `agent-sdk-api` owns serializable `InvocationOutcome`/`InvocationCode`, while `agent-sdk-android` owns explicit selection witnesses and no-retry dispatch. v2.2 diagnostics must decorate, not replace, this boundary.
