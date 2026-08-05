# Phase 24: Clean-Slate SDK Diagnostics - Research

**Researched:** 2026-08-05
**Domain:** Private Android Room persistence for the Android SDK diagnostic surface
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Storage ownership and lifecycle
- **D-01:** The SDK creates and owns a private Room database/store for diagnostic history; hosts interact only through the public SDK history API. — **Reversibility:** costly — moving ownership later would change persistence boundaries and host integration points.
- **D-02:** Fresh installation starts with a new SDK Room v1 store and completely ignores legacy SDK/Explorer history stores. No import, migration, or cleanup of those stores is part of this phase. — **Reversibility:** one-way — importing legacy records later would require a compatibility policy and migration semantics that are intentionally not defined now.

### Query and data contract
- **D-03:** History is queried with bounded cursor pages in newest-first order. Preserve the existing limit normalization rules and return a cursor/viewport that supports deterministic continuation.
- **D-04:** Persist only privacy-safe summaries: stable IDs, package/function identity, timestamps, outcome category, and bounded diagnostics. Raw invocation arguments and raw results are not persisted.

### the agent's Discretion
- Exact Room entity/DAO/table names, schema details, cursor encoding, and internal wiring are open for the implementation plan as long as the decisions above and existing public API constraints are preserved.
- The plan may choose the narrowest host-facing test seam needed to prove SDK-owned storage, newest-first paging, privacy redaction, and Todo-store independence.

### Deferred Ideas (OUT OF SCOPE)

- Legacy history import, migration, or deletion policy is deferred; this phase intentionally ignores those stores.
- Real installed provider discovery -> invocation -> diagnostic append/readback remains a later device/system verification concern (Phase 26), not a prerequisite for this storage refactor.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| DIA-01 | SDK diagnostics use a new private version-1 Room store with no legacy migration graph, legacy fixtures, or unpublished history import. | The current SDK Room database is v4 with three legacy migrations and test assets; the clean store must use a distinct filename, v1 schema, no migration registration, and replacement restart tests. [VERIFIED: codebase grep] |
| DIA-02 | Removing obsolete SDK/Explorer diagnostic stores never affects Todo persistence; fresh SDK history remains privacy-safe, bounded, queryable, and restart-safe. | Existing DAO/store already implement redacted envelopes, retention, newest-first snapshot cursor paging, and independent `todo.db`; preserve those behaviors while proving a clean SDK reopen and Todo independence. [VERIFIED: codebase grep] |
</phase_requirements>

## Summary

Phase 24 is a persistence-boundary replacement, not a public-API redesign. `DiagnosticModels.kt` and `AppFunctionSdkClient.kt` already expose bounded normalized queries, typed invalid/unavailable results, and a viewport convenience method. `DiagnosticStore`, `DiagnosticController`, and the composition root are already private; preserve those public and concurrency seams while substituting the obsolete database. [VERIFIED: codebase grep]

The present database is explicitly legacy-bearing: `DiagnosticHistoryDatabase` is Room v4, accepts v1→v4/v2→v4/v3→v4 migrations, and `DiagnosticStore.open()` registers all of them under `agent-sdk-diagnostic-history.db`. Reusing that filename with a new v1 schema is unsafe because an installed old v4 file is not a fresh v1 database; a new SDK-private filename is therefore required to genuinely ignore legacy content without import, migration, destructive fallback, or cleanup. [VERIFIED: codebase grep] [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

The implementation should leave Explorer's caller-side history implementation intact in this phase: it is its own `explorer-history.db` v2 and Phase 25 explicitly owns retirement of the Explorer Room history and parallel dispatch path. Phase 24 must simply neither read nor migrate it. Todo persistence lives in the provider app's separately named `todo.db`, with a distinct Room database and no SDK/Explorer dependency; an independence regression test should prove that handling obsolete diagnostic files does not alter Todo rows. [VERIFIED: codebase grep]

**Primary recommendation:** Replace the SDK Room database with a new private, separately named v1 schema and no migration graph; retain the public record/query contract and private controller, then replace legacy-migration tests with fresh-create/reopen, paging/privacy, artifact-only, and Todo-independence proof.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Diagnostic append after terminal invocation | SDK Android backend | Storage | The private `DiagnosticController` owns fail-open queueing and delegates durable append to Room. [VERIFIED: codebase grep] |
| Durable diagnostic history | SDK Android storage | SDK Android backend | The SDK-owned private Room database is the sole diagnostic persistence owner. [VERIFIED: codebase grep] |
| Bounded newest-first history query | SDK Android storage | Public SDK API | DAO cursor seek and snapshot define order; public models expose only typed pages/viewports. [VERIFIED: codebase grep] |
| Privacy boundary | SDK Android storage | SDK Android backend | Excluding raw arguments/results from the entity is stronger than read-time filtering. [VERIFIED: codebase grep] |
| Todo persistence | Provider app storage | Provider app backend | `TodoDatabase` is an independent `todo.db` owned by the Todo app. [VERIFIED: codebase grep] |
| Explorer legacy-history retirement | Explorer | — | Deferred Phase 25 owns deleting Explorer history code; Phase 24 must not couple to it. [VERIFIED: roadmap and requirements] |

## Project Constraints (from AGENTS.md)

- Android 16+ is the required platform floor.
- Todo state and invocation history must persist locally across reopening.
- Existing Todo mutations accept opaque stable IDs only.
- Due dates are calendar dates only.
- This repository implements the provider Todo app, not an external Agent.
- Use GSD workflows for repo edits; phase implementation should run through `$gsd-execute-phase`.

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `androidx.room:room-runtime` / `room-ktx` | 2.8.4 | SDK-private local database, DAO transactions, coroutine access | Already installed in `agent-sdk-android`; Room is the existing persistence implementation. [VERIFIED: codebase grep] |
| Kotlin coroutines | 1.10.2 | Fail-open queued writes and suspend reads | Already powers `DiagnosticController` and Room calls. [VERIFIED: codebase grep] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|-------------|-------------|
| `androidx.room:room-testing` | 2.8.4 | Migration fixture validation | Do not use for the new SDK database because it intentionally has no migration graph; retain it only for other modules/databases that still migrate. [VERIFIED: codebase grep] [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |
| Robolectric + AndroidX test | existing project versions | Fast storage/controller and public-host checks | Keep unit tests for queue, paging, redaction, and artifact-facing behavior; use Android instrumentation for real file/reopen proof. [VERIFIED: codebase grep] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| New SDK-private v1 filename | Reuse the legacy filename with Room migration | Violates the locked clean-slate/ignore decision by defining a compatibility path. [VERIFIED: context and codebase grep] |
| New SDK-private v1 filename | Reuse legacy filename with destructive fallback | Deletes legacy table data when a migration is missing, which is cleanup rather than ignoring it and risks undocumented policy. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |

**Installation:** No new external packages. [VERIFIED: codebase grep]

## Architecture Patterns

### System Architecture Diagram

```text
Prepared invocation terminal outcome
        |
        v
private DiagnosticController -- route disabled/unavailable --> no-op (invocation outcome unchanged)
        |
        | fixed-redacted TerminalDiagnostic, queued on Dispatchers.IO
        v
new private SDK Room v1 store -----> Diagnostic DAO (append, per-namespace trim, snapshot seek)
        |                                          |
        |                                          v
        |                                newest-first bounded rows
        v
AppFunctionSdkClient.diagnosticHistory(query) --> Page / InvalidCursor / Unavailable

Legacy SDK DB / Explorer `explorer-history.db` ----X----> no read, migration, import, or cleanup
Todo app `todo.db` ------------------------------- separate owner and files ------------------> unchanged
```

### Recommended Project Structure

```text
agent-sdk-android/
├── src/main/.../internal/diagnostics/
│   ├── DiagnosticHistoryDatabase.kt  # replacement v1 entity, DAO, and Room declaration
│   ├── DiagnosticStore.kt            # distinct clean database open path; existing read/write behavior
│   ├── DiagnosticCursorCodec.kt      # query-bound cursor; isolate clean-store cursors if needed
│   └── DiagnosticController.kt       # retain fail-open queue and lifecycle ownership
├── src/test/.../                      # storage/controller/redaction regression tests
└── src/androidTest/.../               # clean install/reopen and file-isolation tests
```

### Pattern 1: Fresh private database identity

**What:** Use a distinct SDK-private database name, `@Database(version = 1, exportSchema = true)`, and a builder with no `addMigrations` or destructive-fallback call.

**When to use:** When the product explicitly defines old persisted data as out of scope rather than compatible input.

**Example:**

```kotlin
// Source: existing SDK Room pattern + Android Room migration guidance
@Database(entities = [DiagnosticEntity::class], version = 1, exportSchema = true)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    abstract fun records(): DiagnosticDao
}

fun open(context: Context): DiagnosticStore = DiagnosticStore(
    Room.databaseBuilder(context.applicationContext, DiagnosticHistoryDatabase::class.java, CLEAN_DATABASE_NAME)
        .build(),
    DiagnosticCursorCodec.open(context),
)
```

### Pattern 2: Privacy enforced at write boundary

**What:** Continue mapping a terminal outcome into an entity with only correlation ID, package/function identity, outcome category, timestamp, code, and fixed bounded message.

**When to use:** For every diagnostic write; neither raw portable arguments nor decoded result/exception detail may enter the Room entity.

### Pattern 3: Snapshot cursor paging

**What:** Preserve query normalization, signed query/namespace cursor decoding, snapshot maximum sequence, `limit + 1` fetch, and descending `(terminalCompletedAtEpochMillis, recordSequence)` order.

**When to use:** For every public diagnostic-history request, including filtered pages and resumed pages.

### Anti-Patterns to Avoid

- **Opening `agent-sdk-diagnostic-history.db` with v1:** Existing old files are v4; this is neither a fresh store nor an ignored input. [VERIFIED: codebase grep]
- **`fallbackToDestructiveMigration()` on a legacy diagnostic filename:** It deletes existing Room tables when no migration exists, contradicting the no-cleanup decision. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]
- **Persist then redact:** Raw values could already be durable; omit them from `DiagnosticEntity` and the write mapper. [VERIFIED: codebase grep]
- **Changing invocation behavior to await diagnostics:** Terminal observation is deliberately non-suspending and failures are fail-open. [VERIFIED: codebase grep]
- **Deleting Explorer history production code in this phase:** Phase 25 owns that migration; Phase 24 only establishes the SDK store and removes legacy SDK migration baggage. [VERIFIED: roadmap and requirements]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| SQL persistence and transactional retention | Custom SQLite helper | Existing Room database/DAO and `withTransaction` | Existing code already provides generated schema validation and atomic append/trim. [VERIFIED: codebase grep] |
| Cursor integrity | Unsigned offset/token | Existing HMAC-bound `DiagnosticCursorCodec` | It binds namespace and normalized selector to prevent cursor swapping across history queries. [VERIFIED: codebase grep] |
| Asynchronous fail-open writing | Per-invocation ad hoc thread | Existing controller channel plus supervised IO scope | It preserves non-blocking terminal observation and isolates failures. [VERIFIED: codebase grep] |

**Key insight:** The phase should replace only the persistence identity and obsolete migration baggage; the established private capture, redaction, retention, paging, and fail-open mechanisms are already the correct narrow seams. [VERIFIED: codebase grep]

## Runtime State Inventory

| Category | Items Found | Action Required |
|----------|-------------|-----------------|
| Stored data | Legacy SDK `agent-sdk-diagnostic-history.db` may exist at schema v1–v4; Explorer has separately named `explorer-history.db`; Todo uses `todo.db`. [VERIFIED: codebase grep] | Code edit: new SDK database filename/schema v1 and no legacy read. No data migration and no deletion in Phase 24. |
| Live service config | None identified; diagnostics configuration is client-local `DiagnosticsConfiguration`, not an external service. [VERIFIED: codebase grep] | None. |
| OS-registered state | None identified for diagnostics. [VERIFIED: codebase grep] | None. |
| Secrets/env vars | The cursor HMAC key is stored in SDK private SharedPreferences, not an environment variable; consider a clean-store-specific preference namespace or cursor-version rejection so legacy cursors cannot become a compatibility seam. [VERIFIED: codebase grep] | Code edit if the planner chooses cursor-store decoupling; no secret migration. |
| Build artifacts | SDK Room schema JSON currently contains legacy schemas 1–4; legacy SQL assets and migration tests are compiled into `agent-sdk-android` androidTest. [VERIFIED: codebase grep] | Replace with the new v1 schema export and delete obsolete legacy test assets/tests. |

## Common Pitfalls

### Pitfall 1: Same-name database falsely treated as a clean slate

**What goes wrong:** A legacy diagnostic file survives an app update and Room tries to reconcile its old version with the new database class.

**Why it happens:** Room opens by filename and schema version; declaring a code class at v1 does not make the old file a fresh installation. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**How to avoid:** Give the new SDK store a distinct private filename and omit all legacy `Migration` declarations/fixtures; do not use destructive fallback.

**Warning signs:** Any production reference to `ALL_MIGRATIONS`, `LEGACY_DIAGNOSTICS_NAMESPACE`, old legacy database name, or a `MigrationTestHelper` test for SDK diagnostics. [VERIFIED: codebase grep]

### Pitfall 2: Legacy acceptance still carried by release tests

**What goes wrong:** The isolated AAR runtime probe seeds a v3 file and expects `legacy-v3` to appear after public reopen, preserving the very migration contract DIA-01 removes. [VERIFIED: codebase grep]

**How to avoid:** Rewrite this artifact-only test to configure a public client, verify a clean empty history, and verify reopen behavior for the new store without using internal SDK types or seeded legacy rows.

### Pitfall 3: Todo-isolation claim verified only by package names

**What goes wrong:** A test assumes different database names guarantee no impact but never creates/reopens Todo data around diagnostic-file handling.

**How to avoid:** Add one narrow instrumentation regression: persist known Todo rows, create/delete or leave ignored obsolete diagnostic filenames in the same app context, open/reopen the new SDK store, then reopen `TodoDatabase` and assert identical rows. The test must not import/migrate records. [VERIFIED: codebase grep]

### Pitfall 4: Breaking paging while changing storage

**What goes wrong:** A simplified DAO drops `recordSequence` snapshot/seek behavior, causing duplicates, skipped rows, or newly appended rows in a later page.

**How to avoid:** Preserve the current `maxSequence` snapshot and descending timestamp/sequence tie-break logic; retain filtered, tampered, cross-namespace, and concurrent writer tests. [VERIFIED: codebase grep]

## Code Examples

### Public host history query

```kotlin
// Source: agent-sdk-api AppFunctionSdkClient and DiagnosticModels
val result = client.diagnosticHistory(DiagnosticHistoryQuery(limit = 20))
when (result) {
    is DiagnosticHistoryResult.Page -> render(result.records, result.nextCursor)
    DiagnosticHistoryResult.InvalidCursor -> restartFromFirstPage()
    DiagnosticHistoryResult.Unavailable -> showDiagnosticsUnavailable()
}
```

### Stable continuation contract

```kotlin
// Source: existing DiagnosticStore query flow
val rows = dao.newestInSnapshot(/* normalized filters */, snapshot, seekTimestamp, seekSequence, limit + 1)
val page = rows.take(limit)
val nextCursor = page.lastOrNull()?.takeIf { rows.size > limit }?.let(::encodeCursor)
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| SDK Room v4 with v1/v2/v3 migration graph and legacy namespace import | Separate private SDK Room v1 with no legacy graph | Phase 24 | Fresh history has no undefined compatibility or retention policy. [VERIFIED: context and codebase grep] |
| Explorer-owned Room history used as diagnostic persistence | SDK-owned history API, with Explorer retirement planned in Phase 25 | v2.4 roadmap | Explorer must become a public SDK client rather than maintain parallel history. [VERIFIED: roadmap and requirements] |

**Deprecated/outdated:**

- Legacy SDK migrations, `legacy-diagnostic-history` fixture assets, v1–v4 diagnostic schema exports, legacy namespace constants, and v3 migration expectations: remove from the SDK test and implementation graph. [VERIFIED: codebase grep]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A clean-store-specific SharedPreferences cursor key/version is desirable even though a new database filename already prevents legacy records from being read. | Runtime State Inventory | Resolved: use `agent-sdk-diagnostics-v1`, `diagnostic.cursor.hmac.key.v1`, and cursor payload version 2; old cursors are intentionally incompatible with the new v1 store. [VERIFIED: codebase private cursor seam] |
| A2 | The Todo-independence regression is best housed as a narrow instrumentation test that exercises both database names in one application context. | Common Pitfalls | Resolved: place it in `app/src/androidTest` and add only `androidTestImplementation(project(\":agent-sdk-android\"))`; production app and SDK modules remain uncoupled. [VERIFIED: app owns TodoDatabase and Gradle test-source-set boundary] |

## Open Questions (RESOLVED)

1. **Clean database and cursor isolation:** Set `DiagnosticStore.DATABASE_NAME` to `agent-sdk-diagnostic-history-v1.db`. Rotate the private cursor state to SharedPreferences `agent-sdk-diagnostics-v1`, key `diagnostic.cursor.hmac.key.v1`, and payload version 2. This intentionally makes old cursor payloads invalid; none is a public API or a supported legacy-data contract. [VERIFIED: current identifiers are private implementation constants]
2. **Todo-isolation test placement:** Create `TodoDiagnosticStoreIsolationTest` in `app/src/androidTest/java/io/github/ole/todo/data/` and add only `androidTestImplementation(project(\":agent-sdk-android\"))` in `app/build.gradle.kts`. The test uses public SDK APIs while app production code keeps no SDK dependency. [VERIFIED: TodoDatabase ownership and Android test dependency boundary]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Gradle wrapper | Android compile/test tasks | ✓ | 9.5.0 | — [VERIFIED: local command] |
| JDK | Gradle Android tasks | ✓ | launcher 25.0.2; project daemon targets compatible Java 21 | — [VERIFIED: local command] |
| Android SDK / emulator | Instrumented clean-store and Todo-isolation proof | Not probed | — | Plan the command; Phase 26 remains the real AOSP authority. [ASSUMED] |

**Missing dependencies with no fallback:** None identified for planning. [VERIFIED: codebase grep]

**Missing dependencies with fallback:** Android device/emulator availability was not established in this research session; Robolectric covers most storage and public host contract checks, but not the instrumented file-isolation test. [ASSUMED]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4, Robolectric, AndroidX instrumentation, Room testing (existing) [VERIFIED: codebase grep] |
| Config file | Module Gradle Kotlin scripts; Room schemas under `agent-sdk-android/schemas` [VERIFIED: codebase grep] |
| Quick run command | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.Diagnostic*'` |
| Full suite command | `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest :agent-sdk-host-fixture:testDebugUnitTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| DIA-01 | New SDK Room v1 opens without migrations and never imports old SDK/Explorer records | instrumentation + artifact unit | `./gradlew :agent-sdk-android:connectedDebugAndroidTest :agent-sdk-host-fixture:phase23IsolatedReleaseDiagnosticsRuntimeProbe` | ❌ replace migration fixtures/tests |
| DIA-01 | No obsolete migration graph or legacy schema/asset remains | source/schema guard | `rg 'ALL_MIGRATIONS|LEGACY_DIAGNOSTICS_NAMESPACE|legacy-diagnostic-history' agent-sdk-android` | ❌ Wave 0 guard |
| DIA-02 | History is redacted, bounded, newest-first, cursor-stable, and restart-safe | Robolectric + instrumentation | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` | ✅ existing storage test must be adapted to clean v1 |
| DIA-02 | Obsolete diagnostic-file handling leaves persisted Todo rows intact | Android instrumentation | `./gradlew :app:connectedDebugAndroidTest --tests 'io.github.ole.todo.data.*'` | ❌ Wave 0 targeted regression |

### Sampling Rate

- **Per task commit:** The relevant module’s focused unit/instrumentation command.
- **Per wave merge:** `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest`.
- **Phase gate:** Full SDK tests and targeted instrumented persistence proof pass before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] Replace `DiagnosticHistoryMigrationTest` and legacy SQL assets with a clean-store/reopen/no-import instrumentation test.
- [ ] Replace the isolated release AAR v3-migration probe with a public-only clean-store restart probe.
- [ ] Add one Todo-independence regression with persisted Todo rows and obsolete diagnostic filenames.
- [ ] Update the SDK Room schema export to the new version-1 database only.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | No | Local private SDK storage has no user authentication boundary in scope. [VERIFIED: context] |
| V3 Session Management | No | Diagnostic namespace is client configuration, not a session credential. [VERIFIED: codebase grep] |
| V4 Access Control | Yes | Keep database/store/controller `internal` and expose history only through `AppFunctionSdkClient`. [VERIFIED: codebase grep] |
| V5 Input Validation | Yes | Preserve `DiagnosticsConfiguration` namespace validation and cursor MAC/query fingerprint validation. [VERIFIED: codebase grep] |
| V6 Cryptography | Yes | Retain platform `SecureRandom`, `HmacSHA256`, and `MessageDigest.isEqual`; do not introduce custom cryptography. [VERIFIED: codebase grep] |

### Known Threat Patterns for Android SDK diagnostics

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Raw invocation payload/result persisted in diagnostics | Information disclosure | Allowlist fixed-redacted entity fields at write time; test source and public record for prohibited payload/provenance fields. [VERIFIED: codebase grep] |
| Cursor reused with altered filters or namespace | Tampering / information disclosure | Keep signed cursor fingerprint and namespace binding; return `InvalidCursor` for malformed or mismatched tokens. [VERIFIED: codebase grep] |
| Diagnostic failure alters invocation execution | Denial of service / integrity | Keep non-suspending observation and fail-open `Unavailable`; no retry or dispatch change. [VERIFIED: codebase grep] |
| Legacy store accidentally read or destroyed | Information disclosure / integrity | Distinct v1 filename; no migration/import/cleanup/destructive fallback. [VERIFIED: context and codebase grep] |

## Sources

### Primary (HIGH confidence)

- [Project SDK diagnostic models](../../../agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt) — public limits, query/results, fixed-redacted record contract.
- [Current SDK Room store](../../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt) and [database](../../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt) — existing filename, v4 migration graph, retention, and paging.
- [Phase context](24-CONTEXT.md), [requirements](../../REQUIREMENTS.md), and [roadmap](../../ROADMAP.md) — locked clean-slate and phase-boundary decisions.
- [Todo database](../../../app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt) and [Explorer history database](../../../explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDatabase.kt) — independent database ownership/names.

### Secondary (MEDIUM confidence)

- [Android Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) — migration registration, schema export/testing, and destructive-fallback behavior.

### Tertiary (LOW confidence)

- None beyond the explicitly logged design assumptions.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — all required libraries already exist in the project; no install decision is needed. [VERIFIED: codebase grep]
- Architecture: HIGH — the private capture/store/controller seams and all legacy paths are directly identifiable in source and tests. [VERIFIED: codebase grep]
- Pitfalls: HIGH — legacy migration tests and production migration registrations make the primary failure mode concrete; Room behavior is cross-checked against official guidance. [VERIFIED: codebase grep] [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**Research date:** 2026-08-05
**Valid until:** 2026-09-04
