# Phase 15: Diagnostic Contract & Safe History Foundation - Research

**Researched:** 2026-07-31  
**Domain:** Android-library diagnostics contract, terminal invocation observation, and private Room persistence  
**Confidence:** HIGH for code seams and Room mechanics; MEDIUM for the exact public API naming.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

- **D-01:** Persist a diagnostic record only after an explicit `invoke()` call reaches the Android platform dispatch boundary; discovery, selection, local argument rejection, and other pre-dispatch outcomes create no record. — **Reversibility:** costly — changing this later alters the established history meaning and public expectations.
- **D-02:** Each dispatch creates exactly one record, including repeated identical dispatches. Record the eventual platform terminal outcome after a cancelled host wait; ignored duplicate or late callbacks create no additional record.
- **D-03:** Retain only an opaque SDK-generated record ID, package name, function ID, selected function scope, terminal outcome category/stable code, terminal-completion timestamp, capture provenance, and a boolean indicating whether provider/exception detail was available. Do not retain fingerprint, dispatch-start time, request/result values, or provider/exception text itself. — **Reversibility:** one-way — adding retained fields later changes the durable record schema and privacy contract.
- **D-04:** Add diagnostics operations directly to `AppFunctionClient`, including a one-shot `suspend` history query; do not expose a live database-observation stream. — **Reversibility:** costly — this is a public SDK interface consumed by host fakes and callers.
- **D-05:** Preserve `AppFunctionSdk.create(context)` with privacy-safe defaults and add a configuration overload. Runtime configuration updates return no value and apply only to invocations started after the update; in-flight calls keep their initial configuration snapshot.
- **D-06:** The one-shot history query defaults to 20 records and accepts at most 100 records. This is a viewport bound only; it does not impose retention or expiry.
- **D-07:** A diagnostic record uses the existing closed `InvocationOutcome` family as its coarse category (`Success`, `LocalRejection`, `AvailabilityOrPolicy`, `ProviderFailure`, `SystemFailure`, or `UncertainAfterDispatch`) and retains the exact stable `InvocationCode` alongside it. — **Reversibility:** costly — this is a public serialized diagnostic vocabulary.
- **D-08:** Full serialized payload capture remains disabled by default. Phase 15 records default-safe envelopes only; payload capture mechanics are Phase 16.
- **D-09:** Remove SDK-managed count/age expiry and all retention-limit configuration from v2.2. Diagnostic history has no SDK clear/delete API and persists until external application-data removal. — **Reversibility:** costly — reintroducing bounded retention changes durable-history semantics and configuration.
- **D-10:** Diagnostic storage and safe-serialization failures are silent and fail open: they never change the invocation outcome, trigger retry/replay, or surface a host health signal. — **Reversibility:** costly — v2.2 deliberately removes the diagnostics-health requirement from its public contract.

### the agent's Discretion

- Choose the internal Room schema, repository/decorator placement, migration strategy, and opaque-ID representation as long as the decisions above and the Android-free public boundary hold.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within phase scope. Explorer adoption remains Phase 17, and payload capture/filtering remain Phase 16.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|---|---|---|
| SDKH-01 | Restart-safe, newest-first, bounded viewports for explicit invocation attempts. | Private Room v1 database, descending indexed query, and one-shot `suspend` client default. Phase 15 only needs the unfiltered foundation; Phase 16 adds filters/cursors. |
| SDKH-03 | Default allowlisted envelope only. | Closed Android-free record model and a Room entity containing only record ID, package/function/scope, category/code, terminal time, capture provenance, and a provider/exception-detail-available boolean—never the detail text. |
| SDKP-01 | Immutable construction configuration plus prospective runtime update; safe default disables full capture. | Serializable immutable configuration in API, `AtomicReference`/synchronized snapshot in Android decorator, source-compatible factory overload and default client methods. |
</phase_requirements>

## Summary

Phase 15 should add the public contract in `:agent-sdk-api`, but add Room and all persistence code only in `:agent-sdk-android`. The existing API boundary test already rejects Android, AndroidX, Room, Todo, Explorer, and transport imports from the API module. Public records therefore use Kotlin serialization and primitive/string/enum fields only; Room entities and database are `internal` Android implementation details. [VERIFIED: codebase grep]

The correct observation point is not the outer `AndroidDiscoveryClient.invoke` return path. It is the bridge's atomic `finish` function after `executeAppFunction` has been called: `finish` is the one terminal gate, ignores duplicate/late callbacks, and receives a terminal result even when the suspended host continuation is no longer active. Introduce a private terminal observer/decorated dispatch dependency whose single `onTerminal(...)` call is made by that winning gate before the branch that either resumes the waiter or logs cancelled wait. The observer must enqueue the envelope onto a private `SupervisorJob + Dispatchers.IO` writer and catch all construction/queue/insert errors locally; it must never block the terminal gate, cancel/retry/replay dispatch, or expose diagnostics health. [VERIFIED: codebase grep]

At that terminal boundary, calculate one Boolean from transient provider/exception detail before discarding the detail. It reports availability only: neither the public record nor the Room row may retain the detail, a detail subtype/source, a length, a hash, or a transformed text surrogate. Carry the selected portable `FunctionScope` from `SelectedFunction` into the same envelope, but never its fingerprint. [VERIFIED: `DiscoveryModels.kt`; VERIFIED: `InvocationModels.kt`; VERIFIED: Phase 15 context]

**Primary recommendation:** create a single private Room `diagnostic_record` table at schema version 1; make bridge terminalization notify a private recorder exactly once through a decorated dispatch dependency, and have the client own one-shot history and prospective configuration while retaining the original invocation outcome unchanged.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|---|---|---|---|
| Serializable diagnostics configuration/history contract | SDK API | — | Hosts and fakes need portable, Android-free types. |
| Dispatch observation and exactly-once terminal capture | Android invocation bridge | private recorder | The bridge owns the post-dispatch atomic terminal gate. |
| Restart-safe envelope persistence/query | Android storage | SDK API mapping | Room and schema remain internal; API exposes mapped snapshots only. |
| Configuration snapshot/update | Android decorating client | SDK API config model | Per-client mutable runtime state must not persist across recreation. |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---|---:|---|---|
| `androidx.room:room-runtime` | 2.8.4 | private SQLite-backed database | Room is already version-catalogued and provides compile-time SQL checks, entities, DAOs, and migrations. [CITED: https://developer.android.com/training/data-storage/room] |
| `androidx.room:room-compiler` via KSP | 2.8.4 | generate Room implementation | Official Room 2.x guidance uses the compiler through KSP for Kotlin. [CITED: https://developer.android.com/jetpack/androidx/releases/room] |
| `androidx.room:room-ktx` | 2.8.4 | suspend DAO APIs | Existing catalog pin; use for coroutine-first DAO/repository calls. [VERIFIED: gradle/libs.versions.toml] |
| `androidx.room:room-testing` | 2.8.4 | migration tests | Existing catalog pin; exported schema history enables migration tests. [VERIFIED: gradle/libs.versions.toml] |

**Installation:** add only the existing Room catalog aliases and KSP plugin to `agent-sdk-android`; do not add Room to `agent-sdk-api`. No new third-party package is introduced. [VERIFIED: gradle/libs.versions.toml]

## Package Legitimacy Audit

| Package | Registry/authority | Verdict | Disposition |
|---|---|---|---|
| AndroidX Room 2.8.4 | AndroidX version catalog + official Android documentation | existing approved dependency | Use existing pinned aliases only. |

The package-legitimacy seam supports npm/PyPI/crates, not Maven; no new package name is proposed. [VERIFIED: repository version catalog]

## Architecture Patterns

### System Architecture Diagram

```text
Host invoke(selection, arguments)
        |
        v
AndroidDiscoveryClient validation/recheck --- pre-dispatch rejection ---> return only; no history
        |
        v
AndroidInvocationBridge dispatches exactly once
        |
        v
atomic finish() wins once on callback/error/watchdog
        |                 \
        |                  \--> duplicate/late callback -> ignored
        v
private terminal observer -> fail-open IO recorder -> Room diagnostic_record (safe envelope only)
        |
        +--> active host wait: resume original InvocationOutcome
        +--> cancelled host wait: retain terminal history, emit existing redacted log

Host history() -> AppFunctionClient -> private repository -> newest-first bounded Room rows -> Android-free records
```

### Public API: default methods preserve fake source compatibility

Add diagnostics directly to `AppFunctionClient`, but give both operations bodies. Existing host fakes implement only discovery/selection and inherit the no-op/default history behavior, just as they currently inherit `validateArguments` and `invoke`. A no-op configuration update and empty bounded viewport are the safest defaults because fake clients do not possess Android persistence. [VERIFIED: `AppFunctionClient.kt`, existing fake tests]

```kotlin
@Serializable
data class DiagnosticsConfiguration(
    val payloadCapture: PayloadCaptureMode = PayloadCaptureMode.DISABLED,
)

interface AppFunctionClient {
    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    suspend fun diagnosticHistory(limit: Int): DiagnosticHistoryViewport =
        DiagnosticHistoryViewport(records = emptyList())
}
```

Names are discretionary; preserve the behavioral shape, serialization, and default bodies. Do not expose a `Flow`, DAO, database, cursor/filter API (Phase 16), clear/delete operation, retention setting, payload content, or health signal. [VERIFIED: Phase 15 context]

### Public models: no Android/Room transport leakage

Use a closed serializable `DiagnosticOutcomeCategory` rather than serializing `InvocationOutcome`, because `InvocationOutcome.Success` carries a `ResultEnvelope` and several outcomes carry diagnostics/messages. Map the existing closed `InvocationOutcome` to category plus existing `InvocationCode`; retain the already portable selected `FunctionScope` and exactly one boolean, `providerOrExceptionDetailAvailable`, that says whether such detail existed at terminalization. Never retain the outcome object, provider/exception text, request, result, raw transport value, fingerprint, or dispatch-start time. The boolean must not encode the detail source, content, length, hash, or any other proxy. Capture provenance should initially contain a single disabled/default-safe state; Phase 16 can extend the enum compatibly. [VERIFIED: `InvocationModels.kt`; VERIFIED: `DiscoveryModels.kt`; VERIFIED: Phase 15 context]

```kotlin
@Serializable
data class DiagnosticRecord(
    val recordId: String,
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val outcomeCategory: DiagnosticOutcomeCategory,
    val outcomeCode: InvocationCode,
    val terminalCompletedAtEpochMillis: Long,
    val captureProvenance: CaptureProvenance,
    val providerOrExceptionDetailAvailable: Boolean,
)
```

Generate `recordId` with a non-semantic opaque UUID/random identifier, store it as the Room primary key, and use it as a deterministic tie-breaker for same-millisecond records. [ASSUMED] This representation is not externally constrained; it must remain opaque.

### Private Room schema/repository

Define one `@Entity(tableName = "diagnostic_record")` with only the public safe fields: opaque record ID, package name, function ID, selected `FunctionScope`, category/code, terminal time, capture provenance, and `provider_or_exception_detail_available`. Add no hidden payload, provider-text, exception-text, text-hash, error-detail, fingerprint, or dispatch-start columns in this phase. Use `record_id` as the primary key and a composite index suitable for newest-first ordering: `(terminal_completed_at_epoch_millis DESC, record_id DESC)`. `@Database(version = 1, exportSchema = true)` owns one DAO with a transactional insert and a limited descending query. Room's database class is the DAO access point, while entities represent tables and DAOs provide query/insert methods. [CITED: https://developer.android.com/training/data-storage/room]

Phase 15 starts the first SDK-owned database, so there is no prior durable schema to migrate from. Still export version-1 JSON into the Android module and commit it: exported schemas are the future migration source and must be version-controlled; never configure destructive migration for diagnostic history because the contract says records persist until external application-data removal. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

Use `Room.databaseBuilder(applicationContext, PRIVATE_DATABASE_NAME)` behind an internal singleton/repository. Room documentation recommends a singleton per process because database instances are expensive. [CITED: https://developer.android.com/training/data-storage/room]

### Configuration and factory lifecycle

Keep `AppFunctionSdk.create(context)` exactly and delegate it to `create(context, DiagnosticsConfiguration())`. Add a public overload accepting immutable configuration; the implementation constructs the private database/repository and an Android client that owns an atomic/synchronized current configuration reference. At the beginning of each `invoke`, snapshot that reference; pass only the snapshot's safe capture provenance to the recorder. `updateDiagnosticsConfiguration` replaces the reference and returns `Unit`; it must not rewrite old records or affect a call already started. [VERIFIED: Phase 15 context; VERIFIED: `AppFunctionSdk.kt`]

The recorder need not read configuration for Phase 15 beyond recording disabled provenance: no payload capture is implemented. Still snapshot configuration at the start of `AndroidDiscoveryClient.invoke` and bind that snapshot to the private observer passed through coordinator/dispatch/bridge; this makes D-05 true now and avoids a later change to invocation ownership. [VERIFIED: Phase 15 context]

### Migration/test pattern

Configure a reproducible schema location for the Android module. The current Android docs allow a Room Gradle plugin schema directory or, without that plugin, a KSP `room.schemaLocation` argument supplied through a Gradle `CommandLineArgumentProvider`; choose the latter unless the plan deliberately adds the Room plugin/version to central build configuration. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

For version 1, test that a new database writes then reopens and returns newest-first records. Add an Android instrumented migration-test scaffold now: include exported schemas as test assets and use `MigrationTestHelper` when version 2 is introduced. That helper validates the schema, but migration tests must also assert retained data manually. Tests must not use `fallbackToDestructiveMigration`, which permanently deletes rows when a path is missing. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

For D-03, include serialization and persistence tests with both Boolean values and every `FunctionScope` enum value. Assert the serialized public record and Room schema contain the scope and Boolean columns, and assert they contain no provider/exception text, exception class/source, hash, length, request/result, fingerprint, or dispatch-start fields. [VERIFIED: `DiscoveryModels.kt`; VERIFIED: Phase 15 context]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---|---|---|---|
| SQLite schema/DAO/migration validation | raw `SQLiteOpenHelper` or bespoke schema parser | private Room 2.8.4 database + exported schemas | SQL/schema correctness and future migration testing are generated/supported. |
| Exactly-once terminal detection | a second callback gate in diagnostics | existing bridge `AtomicBoolean` terminal gate | A parallel gate can disagree with dispatch terminalization and create duplicates. |
| Durable storage | file/JSON log | Room entity/DAO | Need restart safety, ordering query, and schema evolution. |
| Opaque record IDs | target-derived hash | random UUID-like SDK ID | Hashes risk semantic/linkability coupling; an ID must not encode request identity. [ASSUMED] |

## Common Pitfalls

### Recording outer `invoke()` returns

**What goes wrong:** cancelled host waits do not get a record even though the dispatched platform call later completes.  
**Avoidance:** observe only the bridge terminal gate after successful platform dispatch; pre-dispatch outcomes return without recording. [VERIFIED: `AndroidInvocationBridge.kt`]

### Letting recorder failure alter dispatch semantics

**What goes wrong:** an insert error replaces the original result, propagates cancellation, or prompts a retry.  
**Avoidance:** isolate record construction/insertion in `try/catch(Throwable)` after the winning terminal outcome exists; swallow errors and do not call dispatch again. Do not log unsafe failure detail or create a health API. [VERIFIED: Phase 15 context]

### Capturing too much by convenience

**What goes wrong:** persisting `InvocationOutcome`, request arguments, an exception, or `toString()` stores result/provider/exception text.
**Avoidance:** construct the record from an explicit allowlist and outcome mapper only. The sole detail-related field is the locked Boolean availability indicator; it is not text, a hash, a length, or a source/type discriminator. [VERIFIED: `InvocationModels.kt`; VERIFIED: Phase 15 context]

### Breakage in custom client fakes

**What goes wrong:** adding abstract history/update methods forces every host fake to implement them.  
**Avoidance:** default interface bodies, plus API tests whose minimal fake calls the defaults. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: API tests]

### Treating v1 as exempt from migration discipline

**What goes wrong:** no checked-in schema exists when Phase 16 needs to evolve it.  
**Avoidance:** export and commit v1 schema now; test reopen now and write `MigrationTestHelper` coverage for every later schema transition. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Runtime State Inventory

| Category | Items Found | Action Required |
|---|---|---|
| Stored data | No existing SDK diagnostic database/schema found. | Create private Room v1 only; no migration from prior SDK history. |
| Live service config | None — configuration is per client and must not be durable. | No external update. |
| OS-registered state | None. | None. |
| Secrets/env vars | None. | None. |
| Build artifacts | No Room-generated schema currently in the Android SDK module. | Add generated schema directory to version control; do not hand-edit generated JSON. |

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|---|---|---:|---|---|
| Gradle Android build | Room/KSP and tests | ✓ | wrapper project baseline | — |
| Room aliases | private persistence | ✓ | 2.8.4 | — |
| KSP plugin alias | Room code generation | ✓ | 2.3.4 | — |
| Android test stack | restart/migration acceptance | ✓ in catalog | runner/core catalogued | Robolectric for non-migration fast tests |

## Validation Architecture

| Property | Value |
|---|---|
| Framework | JUnit 4, Robolectric, coroutines-test; Android instrumented tests for Room persistence/migrations |
| Config | module Gradle scripts; no separate test config |
| Quick run | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| Full phase gate | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|---|---|---|---|---|
| SDKH-01 | one terminal post-dispatch record survives reopen; newest-first bounded default viewport | Robolectric/instrumented integration | `:agent-sdk-android:testDebugUnitTest` plus device test | ❌ Wave 0 |
| SDKH-03 | persisted row/API record contain only the allowlisted envelope—scope and detail-availability Boolean included, provider/exception text excluded—and disabled provenance | unit + Room integration | `:agent-sdk-api:test`, `:agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 |
| SDKP-01 | default configuration, overload, prospective update, fake defaults | API/ABI unit tests | `:agent-sdk-api:test`, `:agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 |

Additional non-regression tests must prove: no pre-dispatch history; each repeated dispatch records separately; exactly one record after duplicate callbacks; cancelled host wait still records eventual terminal outcome; recorder exception returns the original outcome and platform execute count remains one. Reuse `AndroidInvocationNoRetryTest`/`AndroidInvocationBridgeTest` seams. [VERIFIED: existing Android tests]

## Security Domain

| ASVS Category | Applies | Standard Control |
|---|---|---|
| V2 Authentication | No | Host authorization is outside Phase 15. |
| V3 Session Management | No | No session/state token is added. |
| V4 Access Control | Yes | Keep database and implementation internal; only client-facing safe records escape. |
| V5 Input Validation | Yes | Validate public viewport limit and never use caller data as SQL text; Room bound parameters. |
| V6 Cryptography | No | No encryption/key-management feature is in scope. |

| Threat Pattern | STRIDE | Mitigation |
|---|---|---|
| Diagnostic data disclosure | Information disclosure | fixed allowlist: preserve portable `FunctionScope` and a single provider/exception-detail-available Boolean, but never provider/exception text, source/type, length, hash, request, result, or transport values. |
| History-driven invocation replay | Tampering | recorder is terminal observer only; never has a dispatch path. |
| Storage outage changes call behavior | Denial of service | silent fail-open write/query handling; no retry/replay. |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|---|---|---|
| A1 | UUID-like random IDs are the best concrete opaque-ID representation. | Public models | Low; replace internally without changing opacity. |
| A2 | A descending composite timestamp/ID index is the preferred Phase 15 query index. | Private Room schema | Low; query plan can refine it before Phase 16 filters. |

## Open Questions (RESOLVED)

1. **One-shot history viewport limit**
   - Default: 20.
   - Maximum: 100.
   - A non-positive requested limit normalizes to 20.
   - An oversized requested limit normalizes to 100.
2. **Diagnostic outcome category**
   - Map exactly to the existing six `InvocationOutcome` families: `Success`, `LocalRejection`, `AvailabilityOrPolicy`, `ProviderFailure`, `SystemFailure`, and `UncertainAfterDispatch`.
   - Retain the exact existing `InvocationCode` alongside that category.

## Sources

### Primary

- [Android Room overview](https://developer.android.com/training/data-storage/room) — Room components, suspend DAOs, database construction, singleton guidance.
- [Android Room migration guide](https://developer.android.com/training/data-storage/room/migrating-db-versions) — schema export, KSP schema argument, `MigrationTestHelper`, and destructive-migration warning.
- [AndroidX Room releases](https://developer.android.com/jetpack/androidx/releases/room) — Room 2.8.4/KSP dependency guidance. 

### Repository evidence

- `agent-sdk-android/.../AndroidInvocationBridge.kt` — terminal gate, cancelled waiter branch, no-retry bridge.
- `agent-sdk-android/.../AppFunctionSdk.kt` — construction and validation/recheck/dispatch path.
- `agent-sdk-api/.../AppFunctionClient.kt` and tests — portable default-method fake compatibility and Android boundary.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — already pinned in the catalog and verified against Android documentation.
- Architecture: HIGH — terminal-gate and boundary placement verified in current source.
- Pitfalls: HIGH — locked phase decisions and existing no-retry tests make the failure modes explicit.

**Valid until:** 2026-08-30
