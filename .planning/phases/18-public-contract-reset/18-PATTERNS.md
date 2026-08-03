# Phase 18: Public Contract Reset - Pattern Map

**Mapped:** 2026-08-03  
**Files analyzed:** 20 anticipated new/modified files or artifact groups  
**Analogs found:** 19 / 20

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-api/.../AppFunctionSdkClient.kt` (new; retire `AppFunctionClient.kt`) | public facade | staged request-response | `AppFunctionClient.kt` | role-match |
| `agent-sdk-api/.../CapabilityModels.kt` (new) | model / authority handle | staged event-driven | `SelectionModels.kt` + Android registry in `AppFunctionSdk.kt` | partial |
| `agent-sdk-api/.../WorkflowOutcomes.kt` (new) | model | request-response | `DiscoveryModels.kt`, `InvocationModels.kt` | exact |
| `agent-sdk-api/.../ConfirmationSnapshot.kt` (new) | model | transform | `DiscoveryModels.kt`, `PortableValues.kt` | role-match |
| `agent-sdk-api/.../DiscoveryModels.kt` | model | request-response | same file | exact |
| `agent-sdk-api/.../SelectionModels.kt` | model | staged request-response | same file | exact (replacement boundary) |
| `agent-sdk-api/.../InvocationModels.kt` | model | request-response | same file | exact |
| `agent-sdk-api/.../DiagnosticModels.kt` / facade diagnostics signatures | model / service API | CRUD/query | same file + `AppFunctionClient.kt` | exact |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Android adapter / factory | staged request-response | same file | exact |
| `agent-sdk-android/.../internal/CapabilityRegistry.kt` (new, if extracted) | service / authority registry | event-driven | registry inside `AppFunctionSdk.kt` | exact |
| `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` | adapter | transform | same file | exact (reuse) |
| `agent-sdk-android/.../internal/AndroidInvocationBridge.kt` | adapter | one-shot request-response | same file | exact (reuse) |
| `settings.gradle.kts` | config | build graph | same file | exact |
| `agent-sdk-test-support/build.gradle.kts` (new) | config | build graph | `agent-sdk-api/build.gradle.kts` | role-match |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` (new) | test-support service | scripted staged request-response | `PublicHostFake` in `PublicHostFlowTest.kt` | exact |
| `agent-sdk-host-fixture/build.gradle.kts` | config | build graph | same file | exact |
| `agent-sdk-host-fixture/.../PublicHostFlowTest.kt` | integration test / host fixture | staged request-response | same file | exact |
| `agent-sdk-api/.../ApiBoundaryTest.kt`, `DiscoveryWitnessAbiTest.kt` | boundary / ABI tests | build + reflection | same files | exact |
| `agent-sdk-android/.../AndroidSdkAbiTest.kt` and Android workflow tests | artifact / adapter tests | request-response | same file + `AndroidInvocationNoRetryTest.kt` | exact |
| `docs/sdk-v2.3-migration.md` (new) and ABI baseline files | documentation / compatibility config | migration / batch | `docs/agent-sdk-explorer-adoption.md`; no ABI baseline exists | role-match / none |

## Pattern Assignments

### `agent-sdk-api/.../AppFunctionSdkClient.kt` and `CapabilityModels.kt` (public facade + opaque handles, staged request-response)

**Analogs:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt`; `SelectionModels.kt`; Android’s existing private issuer registry in `agent-sdk-android/.../AppFunctionSdk.kt`.

**Facade convention** — [AppFunctionClient.kt:7-25](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt:7): a minimal Android-free interface exposes `suspend` only for operations which cross a platform/async boundary, while deterministic local transitions stay regular functions.

```kotlin
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult
    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult
    fun validateArguments(selection: SelectedFunction, arguments: PortableValue.Object): ArgumentPreflightResult
    suspend fun invoke(selection: SelectedFunction, arguments: PortableValue.Object): InvocationOutcome
}
```

**Authority boundary to preserve while changing the public shape** — [AppFunctionSdk.kt:102-152](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:102): witnesses are identity-keyed, raw metadata never leaves the adapter, and unavailable provenance becomes a closed result rather than an exception.

```kotlin
private val discoveries = IdentityHashMap<PackageSnapshot, SnapshotWitness>()
private val selectedDescriptors = IdentityHashMap<SelectedFunction, FunctionDescriptor>()

override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult {
    val witness = discoveries[snapshot] ?: return SelectionResult.ProvenanceUnavailable
    if (!witness.metadata.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable
    // validate discovery-time eligibility, then mint an issued selection
}
```

**Apply:** replace the method bag in one break with `AppFunctionSdkClient.discover(packageName)`, `DiscoverySession.choose(descriptor)`, `ChosenFunction.prepare(arguments)`, and `PreparedInvocation.invoke()`. Handles must be non-`Serializable`, have no public constructor/copy/token, and own only the next permitted operation. Keep `snapshot`, descriptor, confirmation, problems, and terminal outcomes serializable. Implementations/registries remain internal; do not let `FunctionDescriptor` equality mint authority.

**Data-flow rule:** a session is package-scoped and immutable; `choose` validates only its issued snapshot; each `prepare` creates a distinct call; `invoke` is the sole dispatch transition.

### `agent-sdk-api/.../WorkflowOutcomes.kt`, `DiscoveryModels.kt`, `SelectionModels.kt`, and `InvocationModels.kt` (closed serializable outcomes)

**Analogs:** [DiscoveryModels.kt:14-64](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt:14) and [InvocationModels.kt:16-108](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt:16).

**Closed model + bounded diagnostic convention:**

```kotlin
@Serializable
sealed interface DiscoveryResult {
    val code: DiscoveryCode
    val message: String

    @Serializable data class Success(val snapshot: PackageSnapshot) : DiscoveryResult { ... }
    @Serializable data class InvalidPackage(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.INVALID_PACKAGE
    }
}
```

```kotlin
@Serializable
sealed interface InvocationOutcome {
    val code: InvocationCode
    @Serializable data class Success(val result: ResultEnvelope) : InvocationOutcome { ... }
    @Serializable data class ProviderFailure(
        override val code: InvocationCode = InvocationCode.PROVIDER_UNKNOWN,
        val message: String = "The provider rejected the invocation",
    ) : InvocationOutcome { ... }
}
```

**Apply:** make every discovery/selection/preparation/invocation result a `@Serializable` sealed interface with a stable `@Serializable` enum code. Reuse `ResultEnvelope` for success. Carry only bounded safe English diagnostics and, for uncertainty, a safe reason plus correlation ID. Split stage-specific problems instead of retaining `SelectedFunction`/`SELECTION_UNAVAILABLE` as a universal escape hatch. No raw throwable, provider message, transport object, Android/Room type, or retry recommendation may cross this boundary.

**Existing structural authority that must be retired:** [SelectionModels.kt:6-24](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt:6) shows the v2.2 problem—`@Serializable data class SelectedFunction` can be structurally created/copied. Keep only serializable descriptive data; replace `SelectionResult.Selected(SelectedFunction)` with an issued opaque choice result.

### `agent-sdk-api/.../ConfirmationSnapshot.kt` and portable preparation (model, transform)

**Analogs:** [PackageSnapshot.create:142-169](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt:142), [PortableValues.kt:29-40](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PortableValues.kt:29), and [ValueSchemaValidator.kt:14-36](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidator.kt:14).

```kotlin
class Object private constructor(val fields: Map<String, PortableValue>) : PortableValue {
    companion object {
        operator fun invoke(fields: Map<String, PortableValue>): Object {
            require(fields.keys.all(String::isNotBlank))
            return Object(fields.toSortedMap())
        }
    }
}

object ValueSchemaValidator {
    fun validate(metadata: CallableMetadata, arguments: PortableValue.Object, ...): ArgumentPreflightResult
}
```

**Apply:** create a serializable immutable confirmation value containing the exact descriptor/identity snapshot and canonical `PortableValue.Object`; do not serialize the prepared authority. `prepare` first calls the existing portable validator against the chosen immutable descriptor, then Android-side `AndroidArgumentEncoder.preflight` against private raw metadata. A rejection returns a preparation problem; success retains its own immutable confirmation snapshot. Never rediscover/recheck at prepare time.

### `agent-sdk-android/.../AppFunctionSdk.kt` and optional `internal/CapabilityRegistry.kt` (Android adapter / private registry)

**Analog:** [AppFunctionSdk.kt:56-83](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:56), [AppFunctionSdk.kt:220-244](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:220), [AppFunctionSdk.kt:410-429](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:410).

```kotlin
@JvmStatic
fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionClient =
    AndroidDiscoveryClient(context.applicationContext, ProductionAndroidInvocationDependencies, configuration = configuration)

internal object AndroidInvocationCoordinator {
    suspend fun invoke(...): InvocationOutcome = when (val fresh = dependencies.recheckExact(context, selection)) {
        ExactRecheck.LocalRejection -> InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
        is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
        is ExactRecheck.Confirmed -> dependencies.dispatch(...)
    }
}
```

**Apply:** preserve `AppFunctionSdk.create(applicationContext, configuration)` as the only supported Android entry point, changing only its public return type to the staged facade. Adapt `AndroidDiscoveryClient` into the staged implementation or move the identity maps/lifetime eviction to an internal `CapabilityRegistry`; no Android transport types leak into API or test support. Preserve the existing bounded witness lifetime/eviction pattern. At invocation, consume the issued prepared call atomically *before* calling the exact recheck coordinator; route exactly once to the existing coordinator, which must continue to recheck the original target and never discover a replacement.

### `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` and `AndroidInvocationBridge.kt` (private transform + dispatch)

**Analogs:** [AndroidArgumentEncoder.kt:22-46](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidArgumentEncoder.kt:22) and [AndroidInvocationBridge.kt:101-156](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt:101).

```kotlin
val encoded = when (val result = AndroidArgumentEncoder.encode(rawMetadata, arguments)) {
    is AndroidArgumentEncoder.Result.Encoded -> result.data
    is AndroidArgumentEncoder.Result.Rejected -> return InvocationOutcome.LocalRejection(
        code = InvocationCode.ARGUMENT_REJECTED, diagnostic = result.diagnostic,
    )
}

val completed = AtomicBoolean(false)
fun finish(outcome: () -> InvocationOutcome) {
    if (!completed.compareAndSet(false, true)) return
    // produce one closed terminal outcome, then resume once
}
```

**Apply:** reuse, do not reproduce, private Android conversion and dispatch. Mirror the bridge’s `AtomicBoolean.compareAndSet` terminal gate for `PreparedInvocation` consumption; consumed-once must apply even if pre-dispatch validation/recheck rejects. Maintain private exception mapping and single-terminal behavior.

### `agent-sdk-test-support` and `ScriptedAppFunctionSdkClient.kt` (new pure-Kotlin test-support artifact)

**Analog:** [PublicHostFlowTest.kt:148-205](/Users/lxing/Projects/Functions/agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:148).

```kotlin
private class PublicHostFake(...) : AppFunctionClient {
    var validateCount = 0
    var invokeCount = 0

    override fun validateArguments(...): ArgumentPreflightResult {
        validateCount += 1
        return ArgumentPreflightResult.Accepted
    }
    override suspend fun invoke(...): InvocationOutcome {
        invokeCount += 1
        return invocationOutcome
    }
}
```

**Apply:** promote this deterministic fake pattern into a separate Kotlin/JVM module. Script only public discovery/choose/prepare/invoke/diagnostic outcomes and record observable public calls (including prepared-handle invocation count). It must neither import Android/AndroidX/Room/internal Android packages nor offer raw metadata witnesses, a direct dispatch callback, or a minting escape hatch. Use a build file patterned after [agent-sdk-api/build.gradle.kts](/Users/lxing/Projects/Functions/agent-sdk-api/build.gradle.kts:1): Kotlin/JVM + serialization/coroutines/JUnit as needed, with only `project(":agent-sdk-api")`.

### Host fixture, API boundary, and ABI tests (integration / compatibility tests)

**Analogs:** [PublicHostFlowTest.kt:25-85](/Users/lxing/Projects/Functions/agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:25), [ApiBoundaryTest.kt:14-104](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:14), [DiscoveryWitnessAbiTest.kt:7-22](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt:7), [AndroidSdkAbiTest.kt:16-33](/Users/lxing/Projects/Functions/agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt:16).

**Test conventions to copy:** use `runTest` for staged suspend flows; assert observable call counts and code values, not Android internals. Boundary tests inspect module source/build files and use hostile fixtures to prove forbidden imports/dependencies fail. ABI tests inspect the normally assembled AAR with `javap`, then assert Java-callable factory signatures.

**Apply:**

- Rewrite the host fixture to import only API + test-support and demonstrate discover → choose → prepare → render immutable confirmation → host approval → invoke. Assert no invocation before approval and exactly one terminal call for each prepared handle (including repeated `invoke()` returning a closed unavailable outcome).
- Update factory-construction and AAR assertions for the new facade return type while retaining the two `create(Context...)` overload checks.
- Replace structural-selection assertions with reflection/ABI absence checks: opaque handle has no public ctor, `copy`, serializer, `Parcelable`, witness/token getter, or direct facade `invoke(selection, arguments)`.
- Extend `ApiBoundaryTest`'s hostile source/build fixtures to include `:agent-sdk-test-support`; it stays Android-free and host fixture dependencies remain test-scoped/public-only.
- Establish explicit API mode and generate/check the intentional v2.3 Kotlin ABI baseline after review. No checked-in ABI analog exists; planner must first confirm the current Kotlin 2.2.10 task/plugin configuration and baseline location rather than guessing one.

### `docs/sdk-v2.3-migration.md` (new migration documentation)

**Analog:** [docs/agent-sdk-explorer-adoption.md:19-42](/Users/lxing/Projects/Functions/docs/agent-sdk-explorer-adoption.md:19) uses importable Kotlin host snippets plus explicit lifetime/authority rules.

```kotlin
fun createHostClient(context: Context): AppFunctionClient =
    AppFunctionSdk.create(context.applicationContext)
```

**Apply:** use a concise before/after mapping table for each retired direct operation, then an executable public-only staged code sample. Explicitly name: host owns confirmation, edit means re-prepare, prepared calls are consumed before all outcomes, outcomes are closed and safe to render, sessions/capabilities are nonpersistable and require rediscovery after recreation, no compatibility overload/shim exists. Do not migrate Explorer or make the document an Explorer-specific adapter guide.

## Shared Patterns

### Android-free public boundary

**Sources:** [ApiBoundaryTest.kt:96-104](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:96), [agent-sdk-api/build.gradle.kts](/Users/lxing/Projects/Functions/agent-sdk-api/build.gradle.kts:1).

All API and test-support public values use Kotlin/JVM + `kotlinx.serialization`; forbid `android.*`, `androidx.*`, product, Explorer, and Room imports. Android stays a one-way implementation dependency on API.

### Immutable canonical presentation values

**Sources:** [DiscoveryModels.kt:142-169](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt:142), [PortableValues.kt:29-40](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PortableValues.kt:29).

Factory construction validates ownership/identity, sorts collections, and does not expose mutable backing data. Apply this to package snapshots and confirmation arguments, but never confuse a serializable snapshot with authorization.

### Closed safe errors and cancellation

**Sources:** [AppFunctionSdk.kt:329-365](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:329), [AndroidInvocationBridge.kt:105-156](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt:105).

Rethrow `CancellationException`; map ordinary platform/provider failures to closed public outcomes; keep raw exception/provider text private. Dispatch remains no-retry and one-terminal-result.

### Build/module isolation

**Sources:** [settings.gradle.kts:15-20](/Users/lxing/Projects/Functions/settings.gradle.kts:15), [ApiBoundaryTest.kt:34-92](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:34).

Add the test-support module beside API/Android and keep host fixture SDK dependencies test-scoped. No app, Explorer, Compose, or Room graph edges.

## No Analog Found

| File / Artifact | Role | Data Flow | Reason / Planner Direction |
|---|---|---|---|
| Kotlin ABI baseline and its exact Gradle configuration | compatibility config | batch | No existing checked-in baseline/configuration. Probe current Kotlin 2.2.10 ABI tasks, adopt the supported configuration, then generate the approved v2.3 baseline only after source/API review. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, `agent-sdk-host-fixture`, root Gradle files, `docs/`  
**Files scanned:** 18 source/build/test/documentation files plus Phase 18 context/research and canonical roadmap/requirements inputs  
**Pattern extraction date:** 2026-08-03
