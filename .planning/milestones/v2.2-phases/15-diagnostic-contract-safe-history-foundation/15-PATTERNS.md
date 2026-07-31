# Phase 15: Diagnostic Contract & Safe History Foundation - Pattern Map

**Mapped:** 2026-07-31  
**Files analyzed:** 14 expected new or modified files  
**Analogs found:** 13 / 14

## File Classification

| New/Modified File | Role | Data flow | Closest analog | Match quality |
|---|---|---|---|---|
| `agent-sdk-api/.../DiagnosticModels.kt` | model | transform | `InvocationModels.kt` | exact |
| `agent-sdk-api/.../AppFunctionClient.kt` | service contract | request-response | existing `AppFunctionClient.kt` | exact |
| `agent-sdk-api/.../InvocationModelsTest.kt` | test | transform | existing `InvocationModelsTest.kt` | exact |
| `agent-sdk-api/.../ApiBoundaryTest.kt` | test | static boundary | existing `ApiBoundaryTest.kt` | exact |
| `agent-sdk-android/.../AppFunctionSdk.kt` | factory/service | request-response | existing `AppFunctionSdk.kt` | exact |
| `agent-sdk-android/.../internal/AndroidInvocationBridge.kt` | service | event-driven | existing `AndroidInvocationBridge.kt` | exact |
| `agent-sdk-android/.../internal/DiagnosticHistoryStorage.kt` | repository | CRUD/batch | Todo `InvocationDao.kt` + `TodoDatabase.kt` | role-match |
| `agent-sdk-android/.../internal/DiagnosticRecordEntity.kt` | model/entity | CRUD | Todo `InvocationEntities.kt` | role-match |
| `agent-sdk-android/.../internal/DiagnosticHistoryDatabase.kt` | database/config | CRUD | Todo `TodoDatabase.kt` | role-match |
| `agent-sdk-android/build.gradle.kts` | config | build/codegen | `app/build.gradle.kts` | exact |
| `agent-sdk-android/schemas/.../1.json` | generated schema | file I/O | app `schemas/` output | partial |
| `agent-sdk-android/.../AndroidInvocationBridgeTest.kt` | test | event-driven | existing bridge test | exact |
| `agent-sdk-android/.../AndroidInvocationNoRetryTest.kt` | test | event-driven | existing no-retry test | exact |
| `agent-sdk-android/src/androidTest/.../DiagnosticHistoryPersistenceTest.kt` | test | CRUD/reopen | app `TodoDatabaseMigrationTest.kt` | role-match |

`DiagnosticHistoryStorage.kt` and `DiagnosticRecordEntity.kt` are planning names, not locked names. Keep all Room types `internal` under the Android module; no public API type may expose a Room/Android transport type.

## Pattern Assignments

### `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` (model, transform)

**Analog:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt`

**Imports/serialization pattern** (lines 1-4):

```kotlin
package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable
```

**Closed, Android-free public vocabulary** (lines 13-45):

```kotlin
@Serializable
enum class InvocationCode { /* stable values */ }

@Serializable
sealed interface InvocationOutcome {
    val code: InvocationCode

    @Serializable
    data class Success(val result: ResultEnvelope) : InvocationOutcome {
        override val code: InvocationCode = InvocationCode.SUCCESS
    }
}
```

Copy the serialization style for immutable `DiagnosticsConfiguration`, a closed coarse `DiagnosticOutcomeCategory`, `CaptureProvenance`, `DiagnosticRecord`, and a bounded one-shot viewport. The persisted/public record must contain only opaque record ID, package/function IDs, selected `FunctionScope`, category, `InvocationCode`, terminal epoch millis, disabled/default-safe provenance, and `providerOrExceptionDetailAvailable: Boolean`. The Boolean reports availability only; do not retain raw detail or source/type, length, hash, or transformed surrogates. Do not reuse or serialize `InvocationOutcome`: it carries result/provider/diagnostic fields that Phase 15 must never retain.

### `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` (service contract, request-response)

**Analog:** same file.

**Source-compatible default interface methods** (lines 12-33):

```kotlin
fun revalidate(
    selection: SelectedFunction,
    freshSnapshot: PackageSnapshot,
): RevalidationResult = revalidateSnapshot(selection, freshSnapshot)

fun validateArguments(
    selection: SelectedFunction,
    arguments: PortableValue.Object,
): ArgumentPreflightResult = ArgumentPreflightResult.Unavailable

suspend fun invoke(
    selection: SelectedFunction,
    arguments: PortableValue.Object,
): InvocationOutcome = InvocationOutcome.SystemFailure()
```

Add `updateDiagnosticsConfiguration(configuration)` with a `Unit` default and a `suspend` one-shot history query with an empty bounded viewport default. This keeps existing fakes compiling and intentionally gives them no Android persistence authority. Do not add `Flow`, clear/delete, retention, expiry, health, cursor, or filtering APIs.

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` (factory, request-response)

**Analog:** same file.

**Supported public factory and non-public injectable overload** (lines 42-62):

```kotlin
object AppFunctionSdk {
    @JvmStatic
    fun create(context: Context): AppFunctionClient =
        AndroidDiscoveryClient(context.applicationContext, ProductionAndroidInvocationDependencies)

    internal fun create(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
    ): AppFunctionClient = AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery)
}
```

Keep the exact `create(Context): AppFunctionClient` source/Java ABI and delegate it to a new public `create(Context, DiagnosticsConfiguration)` safe-default overload. Use `context.applicationContext`. Keep the internal test factory injectable; extend it only enough to inject a private terminal recorder/history storage for deterministic tests. The client owns synchronized/atomic configuration; snapshot it at the beginning of `invoke`, so a later update is prospective only.

**Pre-dispatch return boundary** (lines 87-97):

```kotlin
val descriptor = selectedDescriptors[selection]
    ?: return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
if (rawMetadataFor(descriptor) == null) {
    return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
}
return when (val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)) {
    is ArgumentPreflightResult.Rejected -> InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED, portable.diagnostic)
    ArgumentPreflightResult.Accepted -> AndroidInvocationCoordinator.invoke(...)
    else -> InvocationOutcome.SystemFailure(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, "Invocation is unavailable")
}
```

Diagnostics must be attached only after coordinator reaches platform dispatch; do not decorate this outer return path, since it would incorrectly record validation/recheck failures and miss a terminal callback after host cancellation.

### `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` (event-driven terminal gate)

**Analog:** same file.

**Atomic exactly-once terminalization/cancelled-wait behavior** (lines 69-92):

```kotlin
return suspendCancellableCoroutine { continuation ->
    val completed = AtomicBoolean(false)
    // This signal intentionally has no host-wait cancellation listener.
    val signal = CancellationSignal()
    ...
    fun finish(outcome: () -> InvocationOutcome) {
        if (!completed.compareAndSet(false, true)) return
        val terminal = try { outcome() } catch (_: Throwable) { postDispatchException() }
        watchdog?.let(scheduler::cancel)
        if (continuation.isActive) continuation.resume(terminal)
        else logCancelledWait(...)
    }
```

Pass a private terminal observer/recorder into this bridge path and invoke it exactly once from the winning `finish` gate after `terminal` is formed, before resume/cancelled-wait branching. The observer receives only allowlisted package/function identity, selected `FunctionScope`, mapped category/code, timestamp, snapshot provenance, and an availability-only Boolean calculated from transient provider/exception detail before discarding it—not request, response, outcome object, message, throwable, raw detail, or a detail surrogate. Wrap observer construction/enqueue/insert in `try/catch(Throwable)` locally; failure is silent, never changes `terminal`, never cancels dispatch, and never retries/replays.

**No second dispatch/winning callback guard** (lines 93-120):

```kotlin
executor.execute(request, signal, object : OutcomeReceiver<...> {
    override fun onResult(result: ExecuteAppFunctionResponse) = finish { ... }
    override fun onError(error: AppFunctionException) = finish { providerFailureForCode(error.errorCode) }
})
...
if (!completed.get()) {
    watchdog = Runnable { finish(::terminalTimeout) }
    scheduler.schedule(TERMINAL_TIMEOUT_MILLIS, watchdog!!)
}
```

Preserve this single `execute` and `AtomicBoolean` gate. Duplicate/late callbacks and timeout races must remain ignored and produce no second record.

### `agent-sdk-android/.../internal/DiagnosticRecordEntity.kt`, `DiagnosticHistoryStorage.kt`, and `DiagnosticHistoryDatabase.kt` (entity/repository/database, CRUD)

**Analogs:** `app/src/main/java/io/github/ole/todo/data/local/InvocationEntities.kt`, `InvocationDao.kt`, and `TodoDatabase.kt`.

**Entity + primary key/index convention** (`InvocationEntities.kt` lines 9-22):

```kotlin
@Entity(
    tableName = "app_function_invocations",
    indices = [Index(value = ["capturedAtMillis"])],
)
data class InvocationEntity(
    @androidx.room.PrimaryKey
    val invocationId: String,
    val functionName: String,
    val status: String,
    val capturedAtMillis: Long,
)
```

Create one internal `diagnostic_record` entity with only Phase 15 allowlisted columns. Make the random opaque string record ID the primary key and query newest-first by terminal time plus record ID; add a corresponding composite index. Do not copy Todo’s payload/error/detail columns or foreign-key tables.

**Suspend DAO and deterministic ordering** (`InvocationDao.kt` lines 10-33):

```kotlin
@Dao
interface InvocationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvocation(invocation: InvocationEntity)

    @Transaction
    @Query(
        "SELECT * FROM app_function_invocations " +
            "ORDER BY capturedAtMillis DESC, invocationId DESC",
    )
    fun observeNewestFirst(): Flow<List<InvocationWithDetails>>
}
```

Use `@Insert(ABORT)` and a suspend `SELECT ... ORDER BY terminalCompletedAtEpochMillis DESC, recordId DESC LIMIT :limit`; map its list to public Android-free records. Unlike the Todo UI DAO, return a one-shot `List`, not `Flow`.

**Room database factory/export discipline** (`TodoDatabase.kt` lines 9-18, 80-89):

```kotlin
@Database(entities = [/* entity */], version = 2, exportSchema = true)
abstract class TodoDatabase : RoomDatabase() { ... }

fun open(context: Context, name: String = DEFAULT_NAME): TodoDatabase =
    Room.databaseBuilder(context.applicationContext, TodoDatabase::class.java, name)
        .addMigrations(MIGRATION_1_2)
        .build()
```

Use a version-1, `exportSchema = true` private database and a process-safe repository/database owner. There is no prior SDK history to migrate, so no migration is needed in Phase 15; do not configure destructive migration. Check in KSP-generated v1 schema JSON only—never hand-write it.

### `agent-sdk-android/build.gradle.kts` (Gradle/KSP config)

**Analog:** `app/build.gradle.kts` lines 1-5, 34-49, and 66-85.

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

sourceSets {
    getByName("androidTest").assets.directories.add("$projectDir/schemas")
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

implementation(libs.room.runtime)
implementation(libs.room.ktx)
ksp(libs.room.compiler)
androidTestImplementation(libs.room.testing)
```

The Android SDK module currently has only the Android-library plugin and test dependencies. Mirror this KSP/schema configuration using `alias(libs.plugins.ksp)`; use existing `room-*` aliases from `gradle/libs.versions.toml` lines 42-45. Keep Room entirely out of `agent-sdk-api`.

### Tests (API boundary, factory compatibility, bridge/no-retry, persistence)

**Portable fake/default test pattern** (`InvocationModelsTest.kt` lines 44-53):

```kotlin
val fake = object : AppFunctionClient {
    override suspend fun discover(packageName: String): DiscoveryResult = ...
    override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult = ...
}

val outcome = fake.invoke(selection(), PortableValue.Object(emptyMap()))
assertEquals(InvocationOutcome.SystemFailure(), outcome)
```

Extend this minimal fake to exercise default configuration update and empty bounded history. Add model serialization/mapping tests that ensure no forbidden request/result/provider/exception/message fields occur in `DiagnosticRecord` encoding.

**Boundary scanner pattern** (`ApiBoundaryTest.kt` lines 50-68, 108-116):

```kotlin
writeSourceFile(fixtureRoot, "import androidx.room.Room")
assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

Files.walk(sourceRoot).use { paths ->
    paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
        .forEach { source -> FORBIDDEN_IMPORTS.forEach { forbidden ->
            assertTrue(..., !source.readText().contains(forbidden))
        }}
}
```

Extend acceptance assertions for new public models/client methods while retaining Android/AndroidX/Room/Todo/Explorer import rejection and the one-way module dependency.

**No-retry/cancellation test pattern** (`AndroidInvocationNoRetryTest.kt` lines 32-54):

```kotlin
val invocation = async { client.invoke(selection, PortableValue.Object(emptyMap())) }
yield()
assertEquals(1, platform.calls)
invocation.cancel()
assertFalse(checkNotNull(platform.signal).isCanceled)
platform.succeed(successResponse())
yield()
assertTrue(invocation.isCancelled)
assertEquals(1, platform.calls)
```

Use this seam with injected private storage/recorder to prove one eventual envelope after cancellation, exactly one after competing callbacks, separate rows for separate explicit dispatches, no row for all pre-dispatch outcomes, recorder failure unchanged terminal result, and execute count always one.

**Migration/reopen pattern** (`TodoDatabaseMigrationTest.kt` lines 22-36, 49-70):

```kotlin
@RunWith(AndroidJUnit4::class)
class TodoDatabaseMigrationTest {
    private val databaseName = "todo-migration-${UUID.randomUUID()}.db"
    @After fun tearDown() { context.deleteDatabase(databaseName) }
    ...
    val reopened = TodoDatabase.open(context, databaseName)
    try { /* assert persisted rows */ } finally { reopened.close() }
}
```

For the new v1 database, write/reopen/query newest-first with a temporary database name and bounded limit. Add `MigrationTestHelper` wiring/assets now as a future-version scaffold only if it does not fabricate a v1-to-v1 migration; use it for every actual v2+ transition.

## Shared Patterns

### Android-free public boundary

**Source:** `agent-sdk-api/.../ApiBoundaryTest.kt` lines 99-116 and 149-159.  
**Apply to:** all `agent-sdk-api` models and client changes.

Public API may use Kotlin serialization, primitive types, strings, enum values, lists, and existing portable SDK types. It may not import Android, AndroidX (including Room), Todo, Explorer, or Android transport classes.

### Terminal observation has no dispatch authority

**Source:** `AndroidInvocationBridge.kt` lines 69-120.  
**Apply to:** recorder/decorator/bridge integration.

The existing bridge owns one `execute` call and one `AtomicBoolean` winner. Diagnostic code observes only the winner, schedules storage on private IO, and cannot invoke an executor, signal cancellation, resume host continuations, or call the bridge again.

### Silent fail-open persistence

**Source:** bridge’s terminal outcome isolation at lines 76-84.  
**Apply to:** record construction, enqueue, DAO insert, and history read mapping.

Catch all diagnostic-only failures inside the diagnostic implementation. Do not change the established terminal outcome, block its continuation, emit a host-visible health signal, or retry/replay. Query failure must resolve to the safe empty/default viewport rather than leaking a persistence failure.

### Schema evolution

**Source:** `app/build.gradle.kts` lines 34-49 and `TodoDatabaseMigrationTest.kt` lines 27-54.  
**Apply to:** Android SDK Room database and future tests.

Export version-1 schema via KSP, include schemas as Android-test assets, and commit the generated output. Persist records indefinitely at SDK level; no count/age expiry, delete/clear method, or destructive-migration fallback.

## No Analog Found

| File/capability | Role | Data flow | Reason / planning guidance |
|---|---|---|---|
| Private `SupervisorJob + Dispatchers.IO` recorder queue | service | event-driven/batch | No existing SDK-owned asynchronous Room writer. Keep it internal, owned by the Android client/storage lifetime, and make all queue/write failures swallowed locally. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, existing app Room implementation, root Gradle catalog  
**Files scanned:** 18  
**Pattern extraction date:** 2026-07-31
