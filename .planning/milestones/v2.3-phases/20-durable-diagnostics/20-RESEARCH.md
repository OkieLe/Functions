# Phase 20: Durable Diagnostics - Research

**Researched:** 2026-08-04
**Domain:** Android/Kotlin SDK lifecycle-owned, Room-persisted diagnostic history
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **D-01:** Diagnostics are disabled by default and enabled only through explicit host configuration.
- **D-02:** Diagnostics are client-scoped: each `AppFunctionSdkClient` owns its configuration and lifecycle.
- **D-03:** Initialization or storage failure leaves invocation normal and diagnostics unavailable until reconfiguration.
- **D-04:** History survives client recreation when the same host-supplied stable diagnostics namespace/key is used. — **Reversibility:** costly — changing the namespace contract would strand or require migration of persisted history.
- **D-05:** Concurrent clients with the same namespace share one bounded history safely.
- **D-06:** Closing a client performs a bounded best-effort flush; it never delays or changes an invocation result.
- **D-07:** Reconfiguring a client switches future records to the new namespace; old history stays under its original namespace.

- **D-08:** History is newest-first with a stable tie-breaker.
- **D-09:** The host requests page size, capped by an SDK maximum.
- **D-10:** Optional, combinable filters are time range, terminal outcome family, and function identity.
- **D-11:** A malformed, expired, or query-mismatched cursor returns a typed invalid-cursor result and never silently restarts or broadens the query.

- **D-12:** Each terminal record retains only a minimal structured summary: timestamp, function identity, outcome family, correlation ID, and redacted diagnostic code/message.
- **D-13:** Correlation IDs are directly queryable diagnostic linkage fields; raw Android transport data is never exposed.
- **D-14:** Redaction is fixed and SDK-enforced, with no host customization.
- **D-15:** Retention uses a fixed SDK record-count cap, evicting oldest records.

- **D-16:** Every supported Room schema upgrade has an explicit forward migration that preserves valid history. — **Reversibility:** one-way — changing this policy can require data migration or permanently discard persisted diagnostics.
- **D-17:** A corrupted or unreadable store disables diagnostics for that client; invocation remains unaffected.
- **D-18:** A failed migration leaves the old database untouched, marks diagnostics unavailable, and leaves invocation unaffected.
- **D-19:** Automated migration tests seed every supported old schema, upgrade, reopen, and query valid preserved history.

### the agent's Discretion
- Exact namespace/key shape, the fixed maximum page size and record cap, cursor encoding, schema versioning, and the supported migration-version range, provided all locked semantics hold.

### Deferred Ideas (OUT OF SCOPE)
None — discussion stayed within phase scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| DIA-01 | Host-owned lifecycle diagnostics must be observational and Android/Room-free. | Client-scoped `DiagnosticController`, portable API values, explicit close, and a non-blocking terminal observer. |
| DIA-02 | Bounded, privacy-safe terminal history must remain fail-open. | Namespace-scoped Room DAO, fixed retention, signed query-bound cursor, and fixed redaction mapper. |
| DIA-03 | Supported Room migrations and reopen behavior must be proven without storage leakage. | Exported schemas, explicit migrations, instrumentation `MigrationTestHelper`, and reopen/query tests. |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Keep the product on Android 16+; Todo and diagnostic state must persist locally across app reopen. [VERIFIED: `AGENTS.md`]
- Existing Todo mutations use opaque stable IDs, and due dates remain calendar-date-only; Phase 20 must not disturb these product contracts. [VERIFIED: `AGENTS.md`]
- Keep the provider app boundary separate from the external Agent; this phase changes the SDK diagnostics boundary, not an Agent implementation. [VERIFIED: `AGENTS.md`]
- Follow the established Android/Kotlin stack and keep public host values Android/Room-free. [VERIFIED: `AGENTS.md`]
- Execute repository changes only through a GSD workflow; the planner should keep implementation and verification work inside Phase 20 plans. [VERIFIED: `AGENTS.md`]

## Summary

Phase 20 should replace the currently compiled package-private `JavaDiagnosticHistoryStore` path with a private Room-backed diagnostics subsystem. The existing implementation is useful evidence, not a fit for the phase contract: it eagerly creates storage even when diagnostics are disabled, retains optional request/result JSON, has no namespace or client-close capability, and its compiled SQLite v2 database has no usable Room migration proof. [VERIFIED: codebase grep]

Keep the terminal observer strictly downstream of the first-terminal-wins invocation bridge. The observer must snapshot the currently applicable client configuration and enqueue a redacted terminal envelope; it must never await Room initialization, a database write, a purge, or a flush before returning the invocation outcome. [VERIFIED: codebase grep] This preserves Phase 19's one-dispatch and cancellation semantics while making diagnostic availability independent of invocation correctness. [VERIFIED: `.planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md`]

Use the predeclared Room 2.8.4 artifacts already pinned in the version catalog. Android's official migration guidance requires versioned exported schemas and advises explicit migration paths for complex changes; it also warns that destructive fallback permanently deletes data, which contradicts D-16 through D-19. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**Primary recommendation:** Introduce a private, lazily opened Room store with a namespace column, explicit legacy-v1/v2-to-current migrations, a bounded client-owned writer, and a portable API that exposes only fixed-redacted records, a correlation-ID filter, and typed history results.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|---|---|---|---|
| Host opt-in, namespace selection, reconfiguration, and close | API / Backend | — | The Android SDK client owns its lifecycle; no UI or Android service should own host policy. [VERIFIED: codebase grep] |
| Terminal observation | API / Backend | Android transport | The bridge determines the terminal winner; diagnostics only observe its already-final value. [VERIFIED: codebase grep] |
| Fixed redaction and portable record mapping | API / Backend | Database / Storage | Privacy rules belong before persistence and before public return values. [ASSUMED] |
| Bounded writes, retention, stable pagination, and migration | Database / Storage | API / Backend | Room owns transactional persistence; the client maps storage failure to unavailable/empty diagnostics. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |
| Cursor integrity | API / Backend | Database / Storage | The codec must bind namespace plus normalized filters, including correlation ID, before the DAO applies its seek predicate. [VERIFIED: codebase grep] |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---|---:|---|---|
| `androidx.room:room-runtime` | 2.8.4 | Private SQLite abstraction, migrations, DAO transactions | Android's official Room release page identifies 2.8.4 as stable and documents the runtime artifact. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-ktx` | 2.8.4 | Suspend DAO access | Fits the existing coroutine-based Android module. [VERIFIED: codebase grep] |
| `androidx.room:room-compiler` via KSP | 2.8.4 | Generates database/DAO implementation | The official Room setup recommends KSP for Kotlin source. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-testing` | 2.8.4 | Instrumented schema migration tests | `MigrationTestHelper` creates historical databases and validates migrations. [CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper] |

### Supporting

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| Kotlin coroutines | 1.10.2 | Isolate bounded diagnostic writer and close flush | Keep all observer work off the invocation completion path. [VERIFIED: `gradle/libs.versions.toml`] |
| Java crypto (`HmacSHA256`) | platform | Authenticate opaque cursor payloads | Retain the existing authenticated cursor design; include namespace and normalized query fingerprint. [VERIFIED: codebase grep] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|---|---|---|
| Private Room store | Existing `SQLiteOpenHelper` Java store | Existing code has cursor mechanics but cannot satisfy the explicit Room migration proof required by DIA-03. [VERIFIED: codebase grep] |
| Explicit forward migrations | `fallbackToDestructiveMigration` | Android documents that fallback deletes tables; it violates preservation of valid history. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |

**Installation:**

```kotlin
plugins { alias(libs.plugins.ksp) }

dependencies {
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    androidTestImplementation(libs.room.testing)
}
```

The catalog already pins all four artifacts at 2.8.4, but `agent-sdk-android` currently applies neither KSP nor Room dependencies. [VERIFIED: codebase grep]

## Package Legitimacy Audit

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---|---|---|---|---|---|---|
| `androidx.room:room-runtime` | Google Maven | — | — | AndroidX | Official documentation confirms 2.8.4 | Approved, existing catalog entry. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-ktx` | Google Maven | — | — | AndroidX | Official documentation confirms Room 2.8.4 setup | Approved, existing catalog entry. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-compiler` | Google Maven | — | — | AndroidX | Official documentation confirms KSP setup | Approved, existing catalog entry. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-testing` | Google Maven | — | — | AndroidX | Official API reference identifies the artifact | Approved, existing catalog entry. [CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper] |

**Packages removed due to [SLOP] verdict:** none.

**Packages flagged as suspicious [SUS]:** none. The GSD legitimacy seam supports npm, PyPI, and crates only; it cannot evaluate Google Maven coordinates, so official Android documentation is the authority used here. [VERIFIED: package-legitimacy CLI]

## Architecture Patterns

### System Architecture Diagram

```text
Host
  │ create/reconfigure/close + namespace
  ▼
AppFunctionSdkClient ──► client-scoped DiagnosticController
  │                                  │ lazy open / bounded queue
  │ prepared invoke                   ├──────────────► private Room provider + DAO
  ▼                                  │                         │ transaction: insert + per-namespace trim
first-terminal-wins Android bridge ─┘                         ▼
  │ return closed InvocationOutcome                        Room database
  └──────────────► terminal observer (redacted snapshot)       │
                                                                 ▼
Host ◄──── typed Page / InvalidCursor ◄── query + HMAC cursor + newest-first seek
```

The only arrow from diagnostics back to the caller is a history query result; no storage result feeds dispatch or the selected terminal outcome. [VERIFIED: `.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md`]

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/.../api/
├── DiagnosticModels.kt                 # portable config, record, query, page/result
└── AppFunctionSdkClient.kt              # configure/history/close lifecycle contract
agent-sdk-android/src/main/kotlin/.../android/
├── AppFunctionSdk.kt                    # client adapter; invokes private controller only
└── internal/diagnostics/
    ├── DiagnosticController.kt          # client lifecycle, bounded writer, fail-open state
    ├── DiagnosticHistoryDatabase.kt     # private @Database, DAO, entities, migrations
    ├── DiagnosticStore.kt               # Room mapping, trim/query transaction
    └── DiagnosticCursorCodec.kt         # signed query/namespace-bound cursors
```

### Pattern 1: Lazy client-scoped controller

**What:** Create no database when diagnostics are disabled. On explicit enable, atomically replace only the future-record routing configuration; the controller lazily attempts to open the singleton private store. If opening, migration, enqueue, query, or close fails, mark this controller unavailable and swallow the failure at the diagnostic boundary. [ASSUMED]

**When to use:** All creation, reconfiguration, terminal observation, history query, and close paths.

**Example:**

```kotlin
// Keep this private; invocation never awaits this call.
private fun observeTerminal(terminal: TerminalRecord) {
    val route = configuration.get().enabledRoute ?: return
    writer.trySend(route to redact(terminal)) // bounded; overflow is diagnostic loss only
}
```

### Pattern 2: Per-namespace transactional retention

**What:** Store a canonical namespace digest (not the raw namespace) on every row. In one Room transaction: assign a monotonic `sequence`, insert the redacted row, then delete rows beyond the fixed cap for that digest using `ORDER BY completedAt DESC, recordId DESC`. [ASSUMED]

**When to use:** Every successful drain of the writer queue; never as a separate best-effort cleanup that could temporarily violate the bound under concurrent clients.

### Pattern 3: Opaque, authenticated cursor bound to a normalized query

**What:** Preserve the existing URL-safe Base64 plus HMAC pattern, but sign cursor version, namespace digest, normalized filters (including optional correlation ID), page size, snapshot sequence, timestamp, and record ID. Decode failure, MAC failure, expiry, version mismatch, or fingerprint mismatch returns `DiagnosticHistoryResult.InvalidCursor`. [VERIFIED: codebase grep]

**When to use:** Every paged history query. The DAO must also apply namespace digest to every query and seek predicate.

### Pattern 4: Explicit Room migration chain

**What:** Export schemas to version control, define manual `Migration` objects for every supported predecessor, supply all migrations to `Room.databaseBuilder`, and never use destructive fallback. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**When to use:** Initial Room adoption must support the currently shipped diagnostic SQLite schema versions 1 and 2 as legacy inputs, then future versions from the new Room baseline. [VERIFIED: codebase grep]

### Anti-Patterns to Avoid

- **Eager `by lazy` store in history/query path:** the current disabled client can still open a database when history is called; model unavailable diagnostics explicitly instead. [VERIFIED: codebase grep]
- **Persisting payload JSON or raw provider/exception data:** it violates D-12/D-14; remove capture configuration, provenance, payload columns, and the boolean detail witness from the public record and schema. [VERIFIED: codebase grep]
- **Unbounded `SupervisorJob.launch` per terminal event:** it makes close and retention unbounded; use bounded queue admission and one controlled writer. [VERIFIED: codebase grep]
- **Retention after a non-transactional insert:** concurrent same-namespace clients can exceed or incorrectly trim the cap. Use one database transaction. [ASSUMED]
- **`fallbackToDestructiveMigration`:** it can delete diagnostic history. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---|---|---|---|
| Schema migration validation | Ad-hoc SQL-only test fixtures | Room exported schemas and `MigrationTestHelper` | It validates target schema, while tests still assert migrated data behavior. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |
| SQLite object mapping/transactions | New direct `SQLiteOpenHelper` storage | Private Room database + DAO transaction | DIA-03 explicitly requires Room migration evidence. [VERIFIED: `.planning/REQUIREMENTS.md`] |
| Cursor authenticity | Plain Base64 offset token | Existing HMAC cursor codec evolved to include namespace | Plain offsets permit query swapping; existing code already authenticates query-bound cursors. [VERIFIED: codebase grep] |
| Host-defined redaction | Callback/policy extension | Fixed SDK mapper | Locked D-14 prohibits host customization. [VERIFIED: `20-CONTEXT.md`] |

**Key insight:** Room is not merely a convenience here: exported schemas plus `MigrationTestHelper` make the one-way retention contract testable across release upgrades. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Common Pitfalls

### Pitfall 1: Diagnostics alter the invocation race
**What goes wrong:** storage initialization, serialization, or a full writer queue changes timing or terminal selection.
**Why it happens:** diagnostic work is performed before returning or awaited by the bridge.
**How to avoid:** build a fixed redacted envelope after the terminal winner; use non-suspending bounded admission and isolate all Room work in a supervisor writer. Assert identical terminal outcomes and dispatch counts with storage fail/disabled/full fixtures. [VERIFIED: codebase grep]
**Warning signs:** a terminal observer calls a suspend function, `join`, `await`, `runBlocking`, or touches Room on the invocation thread. [ASSUMED]

### Pitfall 2: Namespace bleed or incorrect trimming
**What goes wrong:** histories from two host namespaces mix, or one namespace evicts another's records.
**Why it happens:** namespace is used only in database naming or omitted from all DAO predicates.
**How to avoid:** normalize/digest the host namespace once, put it in every entity key/index/query/cursor fingerprint, and trim only that namespace inside the insert transaction. [ASSUMED]
**Warning signs:** concurrent-client tests observe records or cursor continuation from a different namespace. [ASSUMED]

### Pitfall 3: Migration test only validates schema
**What goes wrong:** `MigrationTestHelper` passes but meaningful old records cannot be mapped or queried after reopening.
**Why it happens:** the helper validates schema; preserved row semantics still need assertions. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]
**How to avoid:** seed each supported version with valid redacted legacy rows, migrate, open through the real store, and query a paginated page after close/reopen. [CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper]
**Warning signs:** tests call only `runMigrationsAndValidate` without querying the current DAO. [ASSUMED]

### Pitfall 4: Lost legacy data during Room adoption
**What goes wrong:** switching from the compiled v1/v2 `SQLiteOpenHelper` database to Room changes the schema identity or filename and strands existing records.
**Why it happens:** only the new Room schema is exported/tested.
**How to avoid:** retain the exact legacy database filename, write explicit migrations from both current legacy versions, and add a pre-Room fixture test for each version. Add a separate forced-migration-failure test that checks the original database can still be opened with its old schema and that diagnostics report unavailable. [VERIFIED: codebase grep]
**Warning signs:** a migration test starts only at the new Room baseline rather than legacy schema 1 and 2. [VERIFIED: codebase grep]

## Code Examples

### Explicit migration and real reopen assertion

```kotlin
// Source: https://developer.android.com/training/data-storage/room/migrating-db-versions
val migrated = helper.runMigrationsAndValidate(dbName, CURRENT_VERSION, true, *ALL_MIGRATIONS)
migrated.close()

val store = DiagnosticStore.open(context, dbName)
assertEquals(listOf("legacy-record"), store.history(query).records.map { it.recordId })
store.close()
```

The official pattern seeds an old database, runs `MigrationTestHelper`, and requires an additional data-preservation assertion. [CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper]

### Fail-open terminal observation

```kotlin
// Source: existing Phase 19 terminal-observer seam; evolve its behavior, not its placement.
private fun terminalObserver(): TerminalObserver = TerminalObserver { terminal ->
    controller.observe(redact(terminal)) // catches all diagnostic-only failures internally
}
```

The controller must receive an already-final terminal record and cannot return a value to the bridge. [VERIFIED: codebase grep]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|---|---|---|---|
| Direct package-private `SQLiteOpenHelper` history store | Private Room database with exported schemas and explicit migrations | Phase 20 | Enables DIA-03 migration/reopen proof while preserving the Android-free host boundary. [ASSUMED] |
| Optional raw request/result JSON capture | Minimal fixed-redacted terminal summary only | Phase 20 | Meets locked privacy contract; payload capture is removed rather than configurable. [VERIFIED: `20-CONTEXT.md`] |
| Global database name, no namespace | One shared private database partitioned by namespace digest | Phase 20 | Supports client recreation/reconfiguration and safe concurrent sharing. [ASSUMED] |

**Deprecated/outdated:**

- `JavaDiagnosticHistoryStore` and the commented superseded Kotlin storage implementation: replace rather than extend; both preserve payload columns and lack lifecycle namespace semantics. [VERIFIED: codebase grep]
- `DiagnosticHistoryPersistenceTest` imports missing `internal.DiagnosticHistoryDatabase` and `DiagnosticHistoryStorage`; replace it with real Room implementation tests before treating the existing test as evidence. [VERIFIED: codebase grep]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|---|---|---|
| A1 | A single shared Room database with a namespace digest is preferable to one database per namespace. | Architecture Patterns | Namespace lifecycle/migration complexity may require a different internal layout. |
| A2 | A bounded channel plus one writer is the correct close/overflow mechanism. | Architecture Patterns | Queue size and flush behavior may need adjustment for host lifecycle expectations. |
| A3 | A fixed cap of 500 records per namespace and a 250 ms close flush are appropriate. | Open Questions | Product durability/performance expectation may require different constants. |
| A4 | Legacy raw SQLite schema versions 1 and 2 should be supported by the initial Room migration range. | Architecture Patterns | If those schemas were never shipped, supporting them adds unnecessary migration work. |

## Open Questions (RESOLVED)

1. **Fixed operational constants — resolved.** Use a maximum page size of **100**, retention of **500 records per namespace**, a writer queue capacity of **64**, and a **250 ms** bounded best-effort close flush. These are SDK constants, not host configuration; public normalization and deterministic tests must use the same values. [RESOLVED: phase-20 revision]

2. **Supported migration range and database identity — resolved.** The initial Room migration range supports exactly legacy raw SQLite schema versions **1** and **2** from the Java store. The current Room builder must continue to open the original filename **`agent-sdk-diagnostic-history.db`**. Before the Java store is removed, preserve independent v1/v2 SQL or exported-schema seed fixtures in Android test assets. Migrations assign every valid legacy row to `LEGACY_DIAGNOSTICS_NAMESPACE = "legacy/agent-sdk-diagnostic-history"` and persist only `SHA-256(UTF-8(namespace))`; public history returns those migrated rows only when a client is explicitly configured with that same reserved namespace. This deterministic mapping is the compatibility bridge; other host namespaces remain isolated. [RESOLVED: D-04, D-16 through D-19; VERIFIED: Java store]

3. **Unavailable diagnostics result — resolved.** Public history uses `DiagnosticHistoryResult.Unavailable` with a fixed safe reason code and no exception details. Empty `Page` remains distinct from unavailable diagnostics. Initialization, storage, migration, and query failures transition only the affected controller to this result until explicit reconfiguration. [RESOLVED: D-03, D-17, D-18]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|---|---|---:|---|---|
| JDK | Android/Kotlin compilation | ✓ | 21.0.12 | Project baseline is JDK 17; use configured Gradle JDK if required. [VERIFIED: local command] |
| Gradle wrapper | Unit/instrumented test execution | ✗ sandbox write lock | 9.5 distribution configured | Run through approved unrestricted Gradle environment. [VERIFIED: local command] |
| `adb` | Instrumented migration/reopen test | ✓ | 1.0.41 | Emulator/device still must be available. [VERIFIED: local command] |
| Android Room dependencies | Private store and migration test | catalog only | 2.8.4 | Add existing aliases to `agent-sdk-android`; artifacts resolve from Google Maven. [VERIFIED: codebase grep] |

**Missing dependencies with no fallback:** a runnable API-36+ emulator/device is needed for final instrumentation migration proof. [ASSUMED]

**Missing dependencies with fallback:** Gradle was blocked by the sandbox lock path, not absent from the project; run the normal approved wrapper command outside the restricted sandbox. [VERIFIED: local command]

## Validation Architecture

### Test Framework

| Property | Value |
|---|---|
| Framework | JUnit 4, Robolectric 4.16.1, AndroidX instrumentation, Room `MigrationTestHelper` 2.8.4. [VERIFIED: codebase grep] |
| Config file | `agent-sdk-android/build.gradle.kts`; Room schema export configuration is a Wave 0 gap. [VERIFIED: codebase grep] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|---|---|---|---|---|
| DIA-01 | disabled/default, per-client configuration/reconfigure/close, observer failure cannot change one dispatch/outcome | Robolectric integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*' --tests '*AndroidInvocationNoRetryTest'` | ❌ Wave 0 |
| DIA-02 | namespace isolation/sharing, bounded trim, newest-first tie-breaker, time/outcome/function/correlation filters, signed cursor, fixed redaction, unavailable store | Robolectric storage/integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*'` | Partial — legacy tests exist but require replacement. [VERIFIED: codebase grep] |
| DIA-03 | seed every supported legacy schema, migrate, close/reopen, query preserved records, and prove forced migration failure leaves old data untouched | Android instrumentation | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests '*DiagnosticHistoryMigrationTest'` | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Per wave merge:** focused instrumentation migration/reopen test on API 36+ emulator.
- **Phase gate:** full suite green plus a recorded proof that legacy schema 1 and 2 migrate/reopen without destructive fallback. [ASSUMED]

### Wave 0 Gaps

- [ ] Apply KSP and existing Room dependency aliases in `agent-sdk-android/build.gradle.kts`.
- [ ] Create the private Room entity/DAO/database, schema export configuration, and checked-in current schema asset.
- [ ] Replace stale imports in `DiagnosticHistoryPersistenceTest.kt` with the real Room store and `MigrationTestHelper` fixture.
- [ ] Add deterministic storage/controller fakes reachable only through existing private/test reflection seams.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---|---|---|
| V2 Authentication | no | The host process owns its own private app storage; no user authentication flow is added. [ASSUMED] |
| V3 Session Management | no | Client lifecycle is not an authentication session; it controls only observational diagnostics. [ASSUMED] |
| V4 Access Control | yes | Android app-private database; expose records only through Android-free SDK client values. [VERIFIED: `20-CONTEXT.md`] |
| V5 Input Validation | yes | Validate bounded namespace, time range, filters, limit, and cursor format; bind a normalized query to the cursor HMAC. [VERIFIED: codebase grep] |
| V6 Cryptography | yes | Reuse platform `HmacSHA256` and `SecureRandom`; never implement a custom MAC. [VERIFIED: codebase grep] |

### Known Threat Patterns for Android diagnostics persistence

| Pattern | STRIDE | Standard Mitigation |
|---|---|---|
| Raw argument/result/provider exception retained in history | Information disclosure | Delete payload capture and map records through fixed redaction before queueing/persisting. [VERIFIED: `20-CONTEXT.md`] |
| Forged or cross-query cursor | Tampering | URL-safe authenticated cursor binds namespace and normalized query fingerprint; invalid result is typed. [VERIFIED: codebase grep] |
| Unbounded diagnostics growth | Denial of service | Fixed per-namespace count cap and bounded writer queue. [ASSUMED] |
| Store/migration failure changes invoke result | Denial of service | Catch diagnostic-only failures at controller boundary; terminal bridge does not await persistence. [VERIFIED: `.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md`] |

## Sources

### Primary (HIGH confidence)

- Project source and phase artifacts — current terminal observer, Java SQLite store, API boundary, stale migration test, and Phase 19 fail-open decision. [VERIFIED: codebase grep]

### Secondary (MEDIUM confidence)

- [Android Room migration guide](https://developer.android.com/training/data-storage/room/migrating-db-versions) — explicit migrations, schema export, migration testing, destructive fallback warning.
- [Android Room releases](https://developer.android.com/jetpack/androidx/releases/room) — Room 2.8.4 stable release and KSP setup.
- [MigrationTestHelper reference](https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper) — historical database creation and migration/data validation pattern.

### Tertiary (LOW confidence)

- Operational constants, exact namespace normalization, bounded writer implementation, and legacy migration support range are explicitly marked `[ASSUMED]` for confirmation.

## Metadata

**Confidence breakdown:**

- Standard stack: MEDIUM — official Android documentation confirms Room 2.8.4, but Context7 was unavailable and Google Maven is outside the legitimacy seam. [CITED: https://developer.android.com/jetpack/androidx/releases/room]
- Architecture: MEDIUM — core placement and current conflicts are code-verified; new controller layout is a documented recommendation. [VERIFIED: codebase grep]
- Pitfalls: MEDIUM — migration risks are official-documentation-backed; lifecycle queue constants need confirmation. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**Research date:** 2026-08-04
**Valid until:** 2026-08-11 (Room/tooling and public SDK API decisions are actively changing)
