# Phase 24: Clean-Slate SDK Diagnostics - Pattern Map

**Mapped:** 2026-08-05  
**Files analyzed:** 12 expected source/test/config/schema targets  
**Analogs found:** 11 / 12

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-android/.../DiagnosticHistoryDatabase.kt` | model / persistence | CRUD, cursor paging | same file | exact replacement seam |
| `agent-sdk-android/.../DiagnosticStore.kt` | service / repository adapter | CRUD, transform | same file | exact replacement seam |
| `agent-sdk-android/.../DiagnosticCursorCodec.kt` | utility / security | transform | same file | exact retained seam |
| `agent-sdk-android/src/test/.../DiagnosticHistoryStorageTest.kt` | unit test | CRUD, concurrency | same file | exact |
| `agent-sdk-android/src/androidTest/.../DiagnosticHistoryPersistenceTest.kt` | instrumented integration test | file-I/O, request-response | `DiagnosticHistoryMigrationTest.kt` | role-match; replace legacy assertions |
| `agent-sdk-android/src/androidTest/.../DiagnosticHistoryMigrationTest.kt` | obsolete migration test | file-I/O | `DiagnosticHistoryPersistenceTest.kt` | replace/delete; clean reopen test takes its role |
| `agent-sdk-host-fixture/.../IsolatedReleaseDiagnosticsRuntimeTest.kt` | artifact boundary test | request-response, file-I/O | same file | exact replacement seam |
| `app/build.gradle.kts` | test config | dependency wiring | `agent-sdk-android/build.gradle.kts` | role-match |
| `app/src/androidTest/.../TodoDiagnosticStoreIsolationTest.kt` (new) | instrumented integration test | file-I/O, CRUD | `TodoDatabaseMigrationTest.kt` | role-match |
| `agent-sdk-android/schemas/**/1.json` (generated) | Room schema config/artifact | schema | existing `.../4.json` | generated replacement |
| `agent-sdk-android/schemas/**/{1,2,3,4}.json` (obsolete) | Room schema artifacts | schema | same paths | remove, then regenerate only clean v1 |
| `agent-sdk-android/src/androidTest/assets/legacy-diagnostic-history/*.sql` | obsolete test fixture | file-I/O | `DiagnosticHistoryMigrationTest.kt` consumers | delete; no clean-store analogue |

`AppFunctionSdk.kt`, `DiagnosticController.kt`, `DiagnosticModels.kt`, and `AppFunctionSdkClient.kt` are intentional **non-change contracts**: their existing public API, queueing, normalized-query, and fail-open behavior should be retained.

## Pattern Assignments

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt` (Room model/DAO, CRUD + cursor paging)

**Analog:** same file, especially its entity/DAO at lines 15-30. Replace only legacy migration declarations at lines 32-60.

**Entity and newest-first snapshot-query pattern** (lines 15-30):

```kotlin
@Entity(tableName = "diagnostic_records", indices = [Index(value = ["namespaceDigest", "terminalCompletedAtEpochMillis", "correlationId"])])
internal data class DiagnosticEntity(
    @PrimaryKey(autoGenerate = true) val recordSequence: Long = 0,
    val correlationId: String, val namespaceDigest: String, val packageName: String, val functionId: String,
    val outcomeCategory: String, val terminalCompletedAtEpochMillis: Long, val diagnosticCode: String, val diagnosticMessage: String,
)

@Query("""SELECT * FROM diagnostic_records ... AND recordSequence <= :snapshotSequence ...
    ORDER BY terminalCompletedAtEpochMillis DESC, recordSequence DESC LIMIT :limit""")
suspend fun newestInSnapshot(...): List<DiagnosticEntity>
```

**Clean database declaration:** retain the database/DAO shape, but use `version = 1` and no companion migration graph:

```kotlin
@Database(entities = [DiagnosticEntity::class], version = 1, exportSchema = true)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    abstract fun records(): DiagnosticDao
}
```

Do not retain imports or symbols from lines 12-13 and 36-60 (`Migration`, `SupportSQLiteDatabase`, `LEGACY_NAMESPACE_DIGEST`, or `ALL_MIGRATIONS`). The DAO’s snapshot maximum, `limit + 1` consumer contract, per-namespace retention count, and timestamp/sequence tie-break are critical to DIA-02.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt` (private Room adapter, CRUD + transform)

**Analog:** same file lines 16-40 and 58-73.

**Atomic append and privacy-at-write-boundary pattern** (lines 16-22, 58-64):

```kotlin
suspend fun append(namespaceDigest: String, terminal: TerminalDiagnostic) {
    database.withTransaction {
        database.records().insert(redactedEntity(namespaceDigest, terminal))
        database.records().trim(namespaceDigest, RECORD_CAP)
    }
}

private fun redactedEntity(namespaceDigest: String, terminal: TerminalDiagnostic) = DiagnosticEntity(
    correlationId = terminal.correlationId, namespaceDigest = namespaceDigest,
    packageName = terminal.packageName, functionId = terminal.functionId,
    outcomeCategory = terminal.outcomeCategory.name,
    terminalCompletedAtEpochMillis = terminal.completedAtEpochMillis,
    diagnosticCode = terminal.outcomeCode.name, diagnosticMessage = fixedMessage(terminal.outcomeCode.name),
)
```

**Cursor page pattern** (lines 25-40): normalize first, reject a non-null cursor that fails decoding, capture `maxSequence` only for the first page, request `query.limit + 1`, then emit `nextCursor` only where an extra row exists. Keep `publicRecord` lines 66-71 as the entity-to-public allowlist.

**Clean open pattern:** replace lines 47-55 with a distinct private database-name constant and a bare builder:

```kotlin
fun open(context: Context, databaseName: String = DATABASE_NAME): DiagnosticStore = DiagnosticStore(
    database = Room.databaseBuilder(context.applicationContext, DiagnosticHistoryDatabase::class.java, databaseName)
        .build(),
    cursorCodec = DiagnosticCursorCodec.open(context),
)
```

There must be no `addMigrations`, destructive fallback, legacy namespace, import, deletion, or Explorer reference. Preserve the optional `databaseName` argument as the test seam used by `DiagnosticHistoryStorageTest`.

---

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticCursorCodec.kt` (security utility, transform)

**Analog:** same file, lines 15-70.

**Bound selector to cursor pattern** (lines 19-25, 28-43, 46-57): serialize a version, namespace digest, query fingerprint, snapshot/seek data; authenticate with `HmacSHA256`; use `MessageDigest.isEqual`; reject malformed, expired, namespace-mismatched, selector-mismatched, and trailing-byte tokens by returning `null`.

```kotlin
if (!MessageDigest.isEqual(mac(payload), signature)) return null
if (input.readUTF() != namespaceDigest) return null
val expected = fingerprint(query); val actual = ByteArray(expected.size); input.readFully(actual)
if (!MessageDigest.isEqual(expected, actual)) return null
```

If Phase 24 rotates the cursor preference namespace/key or codec version to prevent any legacy compatibility implication, update the companion constants and `DiagnosticHistoryStorageTest.rewriteCursor` together. Do not hand-roll a new cursor mechanism.

---

### `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt` (Robolectric storage regression)

**Analog:** same file lines 25-122.

**Test lifecycle/configuration pattern** (lines 25-34): `RobolectricTestRunner`, `@Config(sdk = [36])`, per-test UUID database name, and `@After` deletion. Continue opening the private store directly only in this SDK-internal test.

```kotlin
private val databaseName = "diagnostic-history-${UUID.randomUUID()}.db"
@After fun tearDown() { context.deleteDatabase(databaseName) }
val store = DiagnosticStore.open(context, databaseName)
```

Preserve coverage in lines 33-101: per-namespace cap, newest-first order, snapshot continuation under an intervening write, typed filter/namespace/tamper failures, combined filters, and concurrent writers. Add/adjust a clean-v1 reopen assertion here if it does not require device-only file behavior. Keep diagnostic redaction assertions in `DurableDiagnosticsInvocationTest` lines 29-47 rather than making test payloads part of the persisted entity.

---

### `agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt` (instrumented clean-store/reopen test)

**Analog:** current `DiagnosticHistoryMigrationTest.kt` test runner/lifecycle at lines 25-31, plus `PublicHostFlowTest.kt` lines 31-44 for public-only calls.

Use `@RunWith(AndroidJUnit4::class)`, `ApplicationProvider`, a unique clean database filename or cleanup of the selected new SDK filename, `runBlocking`, and `try/finally` client closure. Replace the current legacy-fixture reads in `DiagnosticHistoryPersistenceTest.kt` lines 15-27 and delete the migration-test fixture behavior rather than adapting it.

The assertion should seed obsolete SDK/Explorer-named files only as ignored inputs, construct the SDK through `AppFunctionSdk.create(...)`, assert an empty public page, append/query only through normal public/client behavior where possible, close, reopen, and assert clean-store records/restart behavior. It must never call `MigrationTestHelper`, `runMigrationsAndValidate`, legacy database SQL, or an internal `DiagnosticStore` from an artifact-facing test.

---

### `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt` (staged AAR test)

**Analog:** same file’s public-only setup and error reporting at lines 18-31 and 47-57.

```kotlin
val client = AppFunctionSdk.create(context, DiagnosticsConfiguration(LEGACY_NAMESPACE))
assertEquals(emptyList<String>(), client.historyIdsOrReleaseCause())
client.close()
```

Retain only public imports (`AppFunctionSdk`, API models) and `ShadowLog` release-failure reporting. Replace lines 34-77: remove `SQLiteDatabase`, `seedV3Database`, old database name/digest/constants, and expectations that a v3 record is visible. The replacement must prove a configured released client is empty on its clean first open and remains operable after `close()`/recreate. This is the artifact boundary; it must not reach SDK internals.

---

### `app/src/androidTest/java/io/github/ole/todo/data/TodoDiagnosticStoreIsolationTest.kt` (new Todo-isolation instrumentation test)

**Analog:** `TodoDatabaseMigrationTest.kt` lines 22-71.

**Room/repository reopen pattern:** unique database name, `@After` cleanup, `runBlocking`, production `TodoDatabase.open`, repository/DAO readback, and `finally { reopened.close() }`.

```kotlin
val reopened = TodoDatabase.open(context, databaseName)
try {
    val todos = TodoRepository(reopened.todoDao()).observeTodos().first()
    assertEquals("stable-v1-id", todos.single().id)
} finally {
    reopened.close()
}
```

For the cross-module SDK proof, use only `AppFunctionSdk` and `DiagnosticsConfiguration` in `androidTest` (not internal types); this requires an `androidTestImplementation(project(":agent-sdk-android"))` entry in `app/build.gradle.kts`. Persist a known Todo before touching obsolete diagnostic filenames and opening/closing the configured SDK client, then reopen `todo.db` and assert all Todo fields remain unchanged. Keep production modules independent—this is test-only wiring. Do not import, migrate, or delete Explorer/legacy diagnostic data as part of the test subject.

---

### `agent-sdk-android/schemas/**` and `src/androidTest/assets/legacy-diagnostic-history/**` (generated/obsolete artifacts)

**Analog:** `agent-sdk-android/build.gradle.kts` lines 35-39 configures Room schema export:

```kotlin
sourceSets { getByName("androidTest").assets.directories.add("$projectDir/schemas") }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
```

Delete every legacy diagnostic schema export and `legacy-diagnostic-history` SQL asset alongside their migration tests, then run the normal KSP/Android build to generate exactly the new private `DiagnosticHistoryDatabase` v1 JSON. Do not manually preserve old versions merely for test assets.

## Shared Patterns

### Public API boundary

**Sources:** `agent-sdk-api/.../DiagnosticModels.kt` lines 49-95; `AppFunctionSdkClient.kt` lines 7-23.

Apply to all host-facing tests and wiring: `DiagnosticRecord` is a fixed-redacted summary; `DiagnosticHistoryQuery.normalized()` owns bounds; `Page`, `InvalidCursor`, and `Unavailable` are the only history result states. No new public SDK types are needed.

### Fail-open asynchronous capture

**Source:** `DiagnosticController.kt` lines 59-79 and 97-118.

```kotlin
fun observeTerminal(route: RouteGeneration?, terminal: TerminalDiagnostic) { ... queue.trySend(queued) }

return try { withContext(Dispatchers.IO) { getStore().history(route.namespaceDigest, query) } }
catch (error: Throwable) { Log.w(LOG_TAG, "Diagnostic history is unavailable", error); markUnavailable(route); DiagnosticHistoryResult.Unavailable }
```

The store replacement cannot make invocation observation suspending or turn persistence failures into invocation failures.

### Newest-first, deterministic continuation

**Sources:** `DiagnosticHistoryDatabase.kt` lines 25-29; `DiagnosticStore.kt` lines 25-40.

Every page filters by namespace and normalized selectors, holds the initial `snapshotSequence`, seeks using `(terminalCompletedAtEpochMillis, recordSequence)`, orders descending by those same fields, and fetches one extra row. Do not replace this with offset paging.

### Private database ownership

**Source:** `TodoDatabase.kt` lines 19-25 and 80-89.

`TodoDatabase` owns `todo.db`; the SDK should similarly retain a private static `open` factory but use its new, distinct database filename and version-1 declaration. The contrasting migration configuration in Todo (`addMigrations(MIGRATION_1_2)`) is not a pattern to copy for diagnostics—its historical data remains a supported contract while diagnostic legacy data is explicitly ignored.

## No Analog Found

| File / concern | Role | Data Flow | Reason / planner guidance |
|---|---|---|---|
| Exact new database filename and cursor preference namespace | private config | file-I/O | Public contract intentionally hides names. Choose a clearly new SDK-private identifier; update storage tests if rotating cursor prefs. |
| `TodoDiagnosticStoreIsolationTest.kt` | cross-module instrumentation test | file-I/O, CRUD | No existing test opens both app Todo Room and SDK public API. Compose it from the Todo migration lifecycle and public-host boundary patterns; add SDK only as `androidTestImplementation`. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, `agent-sdk-host-fixture`, `app`, and `explorer` diagnostic/history paths  
**Files scanned:** 20  
**Pattern extraction date:** 2026-08-05
