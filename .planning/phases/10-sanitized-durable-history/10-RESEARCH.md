---
phase: 10-sanitized-durable-history
source: roadmap-requirements-and-existing-room-patterns
status: complete
---

# Phase 10 Research: Sanitized Durable History

## Goal and Requirements

Phase 10 makes invocation evidence durable across Explorer restarts without persisting raw cross-app content. Requirements HIST-01..HIST-06 require newest-first identities/outcomes, sanitized argument evidence, unknown recovery after interrupted attempts, filter/inspect/clear/retention controls, backup exclusion, and payload-free production logs. HIST-07 additionally requires explicit Room migration coverage. Phase 9 must publish a terminal or uncertain outcome event; Phase 10 owns persistence and history UI, not invocation dispatch.

## Existing Room Patterns

The Todo provider already uses Room entities, DAO relations, explicit migrations, and a database singleton in `app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt`. Its invocation tables are provider-owned and contain provider-specific fields; Explorer history must use a separate Explorer database and must not import Todo entities, DTOs, or package identifiers. Reuse the pattern of a parent invocation row plus bounded child rows, foreign keys with cascade delete, timestamp index, and schema export/migration tests.

Recommended Explorer schema (version 1):

- `history_records`: stable local id, target package, function identifier, captured timestamp, lifecycle status (`DISPATCHING`, `SUCCEEDED`, `FAILED`, `UNKNOWN`), outcome category, bounded result summary count, and optional contract fingerprint. No raw request/result blobs.
- `history_argument_summaries`: `(recordId, ordinal)` primary key, path, presence, canonical type, shape summary. Never store entered raw text or canonical scalar values.
- `history_result_nodes`: `(recordId, ordinal)` primary key, path, node kind (`SCALAR`, `OBJECT`, `UNSUPPORTED`, `TRUNCATED`), type/shape summary, and optional bounded child count. Never store scalar result value, provider message, exception extras, or stack trace.

Use Room `Flow<List<HistoryRecord>>` ordered `capturedAt DESC, id DESC`, indexed by timestamp and outcome category. Keep retention deterministic (for example, delete oldest records above a fixed maximum count and enforce a maximum child-node count per record). Clear must delete parent rows and cascade children in one transaction.

## Sanitization Boundary

Persist only values already reduced by Phase 9 review/result models:

- arguments: path, `omitted`/`explicit null`/`entered`, canonical type, and shape such as `text(4 chars)` or `finite number`;
- results: normalized node path/kind/type/shape, plus explicit unsupported/truncated reason categories that do not echo provider payloads;
- failures: stable local category (`PERMISSION_DENIED`, `PROVIDER_ERROR`, `PLATFORM_ERROR`, `TIMEOUT_OR_UNKNOWN`, etc.), never provider message text.

Make the repository accept sanitized DTOs rather than raw `CanonicalValue`, `RawInvocationValue`, `AppFunctionData`, exceptions, or strings from the provider boundary. Add tests that insert hostile-looking payloads and assert database columns contain no raw values, messages, extras, or stack traces.

## Unknown Recovery and No Replay

Before dispatch, insert a `DISPATCHING` record in the same local transaction that marks the attempt. On Explorer startup, atomically convert any stale `DISPATCHING` rows to `UNKNOWN` using a bounded age or startup sweep. `UNKNOWN` remains visible and is never dispatched/replayed automatically. A new explicit review creates a new history id. Do not infer success from process death or retry uncertain Binder outcomes.

If persistence itself fails, keep the invocation outcome in memory and expose a local storage error; do not fall back to raw payload logging. Ensure state-machine terminal transitions and repository writes are idempotent by record id.

## Repository, Filtering, and UI

Expose a repository with `observeHistory(filter)`, `observeRecord(id)`, `clearHistory()`, and retention enforcement. Filters should be provider-neutral: package, function identifier, outcome category/status, and text matching only sanitized identity fields. History detail displays timestamp, target, status/category, argument summaries, and bounded result nodes; it must not include raw entered values or provider diagnostics. Newest-first ordering must be visible and tested.

Compose UI should use a lifecycle ViewModel collecting Room `Flow`s, with explicit loading/empty/error states, bounded list/detail cards, filter controls, and a destructive clear confirmation. Large-font/landscape safe insets should follow the Phase 8 horizontal Scaffold pattern. No history action may trigger invocation.

## Backup, Logging, and Privacy

Exclude the Explorer Room database from Android backup using the app backup rules (`data-extraction-rules` for API 31+ and legacy `full-backup-content` if required by the manifest). Add source tests that assert the database domain/file is excluded. Avoid `Log.*` calls containing request/result objects; log only event ids, stable categories, and counts. Add a privacy test scanning Explorer source for raw payload/message/stack logging patterns.

## Migration and Retention Verification

Export Room schemas and write migration tests for every version increment. A migration test must create a prior schema with representative sanitized rows, open the new database, assert rows/children survive, then enforce retention. Test clear cascade, duplicate idempotency, ordering, filter combinations, startup `DISPATCHING -> UNKNOWN`, and backup-rule exclusion.

## Installed Verification Boundaries

Installed verification requires separate approvals for: (1) one invocation producing a sanitized history row, (2) process restart recovering an interrupted row as `UNKNOWN`, and (3) browsing/filtering/clearing/retention UI. Never use installed history inspection to infer raw payload absence without database/source evidence. Record package/version, history id, status/category, visible summaries, restart outcome, and no-replay observation. Provider state correlation remains Phase 11 authority.

## Risks and Open Decisions

- Choose retention limits before schema freeze; enforce both record count and child-node count to prevent unbounded growth.
- Android backup configuration differs by target/API; test both modern data-extraction rules and legacy fallback if the manifest supports both.
- Room migrations must remain explicit; destructive fallback or `fallbackToDestructiveMigration` would violate HIST-07.
- Keep timestamps local epoch milliseconds for deterministic ordering, but never persist wall-clock text from providers.
- History should store only sanitized categories from Phase 9; adding a raw “debug details” column would cross the trust boundary and require an architectural decision.
