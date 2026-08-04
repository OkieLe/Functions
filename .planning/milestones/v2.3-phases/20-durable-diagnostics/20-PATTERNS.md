# Phase 20: Durable Diagnostics - Pattern Map

**Mapped:** 2026-08-04  
**Files analyzed:** 12 implementation/build/test targets (plus generated Room schema assets)  
**Analogs found:** 12 / 12

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-api/.../api/DiagnosticModels.kt` | model | transform / request-response | same file | exact (evolve portable model contract) |
| `agent-sdk-api/.../api/AppFunctionSdkClient.kt` | interface | request-response | same file | exact |
| `agent-sdk-android/build.gradle.kts` | config | build / codegen | same file | exact |
| `agent-sdk-android/.../android/AppFunctionSdk.kt` | client adapter / controller integration | event-driven | same file | exact |
| `agent-sdk-android/.../internal/diagnostics/DiagnosticController.kt` | controller | event-driven / file-I/O | `AppFunctionSdk.kt` | role-match |
| `agent-sdk-android/.../internal/diagnostics/DiagnosticHistoryDatabase.kt` | model / database | CRUD / migration | `JavaDiagnosticHistoryStore.java` | data-flow match |
| `agent-sdk-android/.../internal/diagnostics/DiagnosticStore.kt` | service | CRUD / file-I/O | `JavaDiagnosticHistoryStore.java` | role-match |
| `agent-sdk-android/.../internal/diagnostics/DiagnosticCursorCodec.kt` | utility | transform | `JavaDiagnosticHistoryStore.java` | exact core-pattern match |
| `agent-sdk-android/.../android/JavaDiagnosticHistoryStore.java` | retired service | CRUD / file-I/O | `DiagnosticStore.kt` (replacement) | replacement |
| `agent-sdk-api/.../api/InvocationModelsTest.kt` | test | transform | same file | exact |
| `agent-sdk-android/.../android/DiagnosticHistoryStorageTest.kt` | test | CRUD / event-driven | same file | exact (replace fixture target) |
| `agent-sdk-android/.../android/DiagnosticHistoryPersistenceTest.kt` | instrumentation test | migration / file-I/O | same file | exact (repair and evolve) |

The plan should also update Room exported schema JSON under `agent-sdk-android/schemas/.../DiagnosticHistoryDatabase/` after code generation. These are generated migration fixtures, not hand-authored runtime source.

## Pattern Assignments

### `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` (model, transform)

**Analog:** the existing `DiagnosticModels.kt`; preserve this single Android-free, `@Serializable` public-model file rather than leaking Room entities.

**Imports and bounded normalization pattern** (lines 1-33):

```kotlin
import kotlinx.serialization.Serializable

const val DEFAULT_DIAGNOSTIC_HISTORY_LIMIT = 20
const val MAX_DIAGNOSTIC_HISTORY_LIMIT = 100

fun normalizeDiagnosticHistoryLimit(limit: Int): Int = limit.coerceIn(
    minimumValue = 1,
    maximumValue = MAX_DIAGNOSTIC_HISTORY_LIMIT,
).let { normalized ->
    if (limit <= 0) DEFAULT_DIAGNOSTIC_HISTORY_LIMIT else normalized
}
```

**Closed result and input validation pattern** (lines 111-172):

```kotlin
@Serializable
data class DiagnosticHistoryQuery(/* filters + limit + cursor */) {
    init {
        require(startCompletedAtEpochMillis == null ||
            endCompletedAtEpochMillis == null ||
            startCompletedAtEpochMillis <= endCompletedAtEpochMillis)
    }
    fun normalized(): DiagnosticHistoryQuery = copy(limit = normalizeDiagnosticHistoryLimit(limit))
}

@Serializable
sealed interface DiagnosticHistoryResult {
    @Serializable data class Page(/* ... */) : DiagnosticHistoryResult
    @Serializable data object InvalidCursor : DiagnosticHistoryResult
}
```

**Phase application:** replace capture/payload/provenance fields with the fixed redacted record allowlist; add host opt-in namespace/configuration, correlation-ID query filter, and typed `Unavailable` result. Preserve `@Serializable`, constructor `init` validation, normalized query semantics, and closed result branches.

---

### `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` (interface, request-response)

**Analog:** same file (lines 1-20).

```kotlin
interface AppFunctionSdkClient {
    suspend fun discover(packageName: String): DiscoveryOutcome

    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration)

    suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult

    suspend fun diagnosticHistory(limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT):
        DiagnosticHistoryViewport = when (val result = diagnosticHistory(DiagnosticHistoryQuery(limit = limit))) {
            is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
            DiagnosticHistoryResult.InvalidCursor -> DiagnosticHistoryViewport.empty(limit)
        }
}
```

**Phase application:** add explicit `close`/lifecycle ownership only as an Android-free client operation and make the convenience projection consciously handle every new typed result (not silently turn unavailable storage into empty history).

---

### `agent-sdk-android/build.gradle.kts` (config, build/codegen)

**Analog:** same file, plugins/dependencies layout (lines 1-59).

```kotlin
plugins {
    alias(libs.plugins.android.library)
}

dependencies {
    implementation(project(":agent-sdk-api"))
    implementation(libs.appfunctions)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
```

**Phase application:** apply the existing `libs.plugins.ksp` alias; add the already-catalogued Room runtime/ktx/compiler/testing aliases to their matching configurations; configure Room schema export to the checked-in `schemas` directory. Do not introduce versions or direct coordinates because `gradle/libs.versions.toml` lines 11 and 42-45 already own Room 2.8.4 aliases.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` (client adapter, event-driven)

**Analog:** same file's Android client and terminal bridge. Keep diagnostics downstream of the terminal gate.

**Current configuration snapshot and adapter forwarding** (lines 199-220, 334-349):

```kotlin
private val configurationLock = Any()
private var diagnosticsConfiguration = configuration

override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
    synchronized(configurationLock) {
        if (diagnosticsConfiguration == configuration) return
        diagnosticsConfiguration = configuration
    }
}

override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
    historyStorage.history(query)
```

**Fail-open asynchronous observer seam** (lines 270-292):

```kotlin
private fun terminalObserver(): AndroidInvocationBridge.TerminalObserver =
    AndroidInvocationBridge.TerminalObserver { terminal ->
        try {
            diagnosticScope.launch {
                historyStorage.enqueue(/* terminal-derived record */)
            }
        } catch (_: Throwable) {
            // Queueing diagnostics is strictly fail-open.
        }
    }
```

**First-terminal-wins observation placement** (lines 694-730):

```kotlin
fun finish(outcome: () -> InvocationOutcome) {
    if (!completed.compareAndSet(false, true)) return
    val terminal = try { outcome() } catch (_: Throwable) { postDispatchException() }
    try {
        terminalObserver?.observe(TerminalObservation(/* terminal fields */))
    } catch (_: Throwable) {
        // Observation is fail-open and cannot alter a dispatched terminal outcome.
    }
    if (continuation.isActive) continuation.resume(terminal)
}
```

**Phase application:** replace the eager `JavaDiagnosticHistoryStore by lazy` and unbounded `launch` with one client-scoped `DiagnosticController`. Snapshot a route at invocation start/reconfiguration boundary, call only non-suspending controller observation from this observer, and forward typed history/close without passing Room types across this file's public boundary. Retire payload capture (`CapturePlan`, `CapturedPayload`, related imports) rather than retaining optional raw JSON.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt` (controller, event-driven/file-I/O)

**Analog:** `AppFunctionSdk.kt` lines 199-292 (configuration lock plus fail-open terminal observer).

**Copy:** the lock/snapshot discipline and broad diagnostic-only `Throwable` boundary above. The controller must own route changes, lazy open state, bounded `trySend` admission, query mapping, and bounded best-effort `close`; no controller call may be awaited from `AndroidInvocationBridge.finish`.

**Error-handling requirement from analog:** the observer catches failures and has no return value used by the bridge (lines 270-292 and 725-730). Map controller/store failures to typed unavailable diagnostics; never rethrow into invocation.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt` (database/model, CRUD/migration)

**Analog:** `JavaDiagnosticHistoryStore.java` lines 83-103 (legacy schema, migration, transaction, newest-first query), with Room replacing direct `SQLiteOpenHelper`.

```java
Database(Context c,String n){super(c,n,null,2);}
public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
  if(oldVersion<2){
    db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN ...");
  }
}
synchronized void insert(DiagnosticRecord r){
  SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
  try { /* insert + sequence */ db.setTransactionSuccessful(); }
  finally { db.endTransaction(); }
}
```

**Phase application:** make a private Room `@Database` with private entity/DAO and explicit `Migration` chain from legacy schema 1 and 2. Keep legacy database identity/filename so existing installs migrate. The Room transaction must insert then trim only the matching namespace digest; use every query/order predicate for namespace + `completedAt DESC, recordId DESC`. Never configure destructive fallback.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt` (service, CRUD/file-I/O)

**Analog:** `JavaDiagnosticHistoryStore.java` lines 31-68 and 99-103.

```java
DiagnosticHistoryResult history(DiagnosticHistoryQuery requested) {
  DiagnosticHistoryQuery query = requested.normalized();
  try {
    CursorToken cursor = null;
    if (query.getCursor() != null && (cursor = cursorCodec.decode(query.getCursor(), query)) == null)
      return DiagnosticHistoryResult.InvalidCursor.INSTANCE;
    long snapshot = cursor == null ? database.maxHistorySequence() : cursor.snapshot;
    ArrayList<DiagnosticRecord> records = database.newestFirst(query, snapshot, cursor, query.getLimit() + 1);
    /* trim to page, encode continuation from final record */
    return new DiagnosticHistoryResult.Page(page, query, next);
  } catch (Throwable ignored) { return new DiagnosticHistoryResult.Page(new ArrayList<>(), query, null); }
}
```

**Phase application:** retain normalized-query → decode cursor → fixed snapshot → fetch `limit + 1` → continuation structure, but return `Unavailable` for store failure instead of an indistinguishable empty page. Map Room entity to fixed-redacted portable records at this boundary; raw transport, payload, and exception fields must never be persisted or returned.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticCursorCodec.kt` (utility, transform)

**Analog:** `JavaDiagnosticHistoryStore.java` lines 70-82.

```java
String encode(DiagnosticHistoryQuery q,long snapshot,long timestamp,String id) {
  /* version + fingerprint + snapshot + seek tuple, URL-safe Base64 payload + HMAC */
}
CursorToken decode(String token, DiagnosticHistoryQuery q) {
  /* split, decode, constant-time MAC check, version/fingerprint check, parse tuple */
}
private static byte[] fingerprint(DiagnosticHistoryQuery q) {
  /* canonical nullable filters and normalized limit, SHA-256 */
}
```

**Phase application:** preserve URL-safe Base64, HmacSHA256, `MessageDigest.isEqual`, versioning, normalized query fingerprint, snapshot, and `(timestamp, recordId)` seek tuple. Extend the fingerprint/token to namespace digest and correlation-ID filter; reject malformed, expired, version-mismatched, MAC-invalid, or query-mismatched cursors as `InvalidCursor`.

---

### `agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaDiagnosticHistoryStore.java` (retired service)

**Replacement:** private Room `DiagnosticHistoryDatabase` + `DiagnosticStore` + `DiagnosticCursorCodec` above.

This is not a candidate for extension: it eagerly opens storage through `historyStorage by lazy` in `AppFunctionSdk.kt` lines 207-208, catches history failures as an empty `Page` (Java lines 48-68), stores optional payload JSON (lines 84-103), and has no client namespace/lifecycle contract. Remove it only after production references and its legacy unit tests are migrated.

---

### `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt` (test, transform)

**Analog:** same file's serializable closed-model tests, especially lines 40-116.

```kotlin
val encoded = json.encodeToString(DiagnosticRecord.serializer(), record)
assertEquals(record, json.decodeFromString(DiagnosticRecord.serializer(), encoded))
assertEquals(setOf(/* exact allowlist */), descriptorElementNames(DiagnosticRecord.serializer().descriptor).toSet())

assertThrows(IllegalArgumentException::class.java) {
    DiagnosticHistoryQuery(startCompletedAtEpochMillis = 201L, endCompletedAtEpochMillis = 200L)
}
```

**Phase application:** change exact descriptor allowlists to the minimal summary and configuration/query/result branches. Add tests for namespace and correlation validation, redacted code/message, and `Unavailable` serialization. Preserve explicit serialization and exact public surface assertions rather than only behavioral tests.

---

### `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt` (test, CRUD/event-driven)

**Analog:** same file's Robolectric arrangement (lines 1-77).

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticHistoryStorageTest {
    private val databaseName = "java-diagnostic-history-${UUID.randomUUID()}.db"
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun tearDown() { context.deleteDatabase(databaseName) }
}
```

**Core test pattern** (lines 52-66): insert deterministic timestamped records, request page size 1, insert a later row after page one, continue with cursor, and assert snapshot stability plus typed invalid-cursor behavior.

**Phase application:** replace Java-store tests with controller/Room tests for disabled-no-open, client route reconfiguration, shared versus isolated namespace, bounded transactional trim, combined filters (including correlation ID), fixed redaction, overflow/failure fail-open behavior, and close flush deadline. Retain unique DB names + cleanup and deterministic fixed timestamps/IDs.

---

### `agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt` (instrumentation test, migration/file-I/O)

**Analog:** same file's `MigrationTestHelper` → reopen → public-history assertion structure (lines 27-104).

```kotlin
val helper = MigrationTestHelper(
    InstrumentationRegistry.getInstrumentation(),
    requireNotNull(DiagnosticHistoryDatabase::class.java.canonicalName),
    FrameworkSQLiteOpenHelperFactory(),
)
helper.createDatabase(databaseName, 1).apply {
    execSQL("INSERT INTO diagnostic_records (...)")
    close()
}
helper.runMigrationsAndValidate(databaseName, 2, true, DiagnosticHistoryDatabase.MIGRATION_1_2).close()

val storage = DiagnosticHistoryStorage.open(context, databaseName)
val legacy = storage.history(100).records.single()
```

**Phase application:** replace stale imports with the actual private Room database/store; seed each supported pre-Room legacy schema (v1 and v2), run every explicit migration to the current Room version, close/reopen through real client/store query path, and assert valid redacted history survives. Add a forced migration-failure test that verifies the old database remains readable and diagnostics become unavailable. Update schema-asset assertions to prohibit payload/provenance/detail columns and assert only the new fixed summary/indexes.

## Shared Patterns

### Public portability

**Source:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` lines 116-160 and `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` lines 1-20.

All public diagnostics values stay in `agent-sdk-api`, use `kotlinx.serialization`, and must not name Android, App Functions transport, or Room. Extend the existing source-boundary assertions when adding lifecycle/history results.

### Terminal observation is one-way and fail-open

**Source:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` lines 694-730.

The atomic terminal gate chooses the outcome first. The observer is called after selection, catches all its own errors, and cannot return an outcome. Controller observation must be non-suspending and bounded.

### Stable history cursor

**Source:** `agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaDiagnosticHistoryStore.java` lines 48-82 and `DiagnosticHistoryStorageTest.kt` lines 52-66.

Normalize once; bind an authenticated token to all query selectors; freeze `historySequence`; seek by newest-first `(terminalCompletedAtEpochMillis, recordId)`; fetch one extra row; issue continuation from the returned final row. Extend—not replace—this integrity shape with namespace and correlation ID.

### Failure boundaries

**Source:** `AppFunctionSdk.kt` lines 270-292 and Java store lines 31-68.

Diagnostic init/write/query/close errors are caught at the diagnostics boundary. Phase 20 differs only in result mapping: diagnostics failure is typed `Unavailable`, while an invocation outcome/dispatch count stays unchanged.

### Migration evidence

**Source:** `DiagnosticHistoryPersistenceTest.kt` lines 27-104; build catalog `gradle/libs.versions.toml` lines 11 and 42-45.

Use `MigrationTestHelper` with exported Room schemas, then reopen using the production storage path and assert data semantics. Schema validation alone is insufficient.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `internal/diagnostics/DiagnosticController.kt` | controller | bounded event-driven/file-I/O | No existing client-lifecycle controller or bounded channel exists; compose the configuration/observer seam from `AppFunctionSdk.kt`. |
| Private Room database/DAO implementation | database/model | Room CRUD/migration | Existing history is direct `SQLiteOpenHelper`; generated Room files/assets exist, but no checked-in Room source implementation exists. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, `gradle`, Phase 19 artifacts  
**Files scanned:** 16 source/build/test/schema candidates  
**Pattern extraction date:** 2026-08-04
