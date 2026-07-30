# Phase 14: Exact Explicit Invocation - Pattern Map

**Mapped:** 2026-07-30  
**Files analyzed:** 9 planned new/modified files  
**Analogs found:** 9 / 9

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-api/.../AppFunctionClient.kt` | API contract | request-response | `agent-sdk-api/.../AppFunctionClient.kt` | exact-extension |
| `agent-sdk-api/.../InvocationModels.kt` | model | transform | `agent-sdk-api/.../DiscoveryModels.kt` | exact-pattern |
| `agent-sdk-android/.../AppFunctionSdk.java` | factory/client | request-response | same file’s selection witness and `validateArguments` | exact-extension |
| `agent-sdk-android/.../internal/AndroidInvocationBridge.kt` | service/bridge | event-driven | `AndroidDiscoverySupport.Api37ScopeReader` | role-match |
| `agent-sdk-android/.../internal/AndroidInvocationFailureMapper.kt` (or bridge-private mapper) | utility | transform | `internal/DiscoveryFailureMapper.kt` | exact-pattern |
| `agent-sdk-api/.../InvocationModelsTest.kt` | test | transform | `agent-sdk-api/.../DiscoveryModelsTest.kt` | role-match |
| `agent-sdk-android/.../AndroidInvocationBridgeTest.kt` | test | event-driven | `AndroidDiscoveryClientTest.kt` | role-match |
| `agent-sdk-android/.../AndroidSdkAbiTest.kt` | ABI test | batch | same file | exact-extension |
| `agent-sdk-android/.../PackageSpoofAdversaryTest.kt` | adversarial test | batch | same file | exact-extension |

Paths abbreviated above share these roots: `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/` and `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/`.

## Pattern Assignments

### `agent-sdk-api/.../AppFunctionClient.kt` (API contract, request-response)

**Analog:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt`

Extend the existing Android-free interface with one `suspend invoke(selection, arguments)` method. Keep it alongside `discover`, `select`, `revalidate`, and `validateArguments`; it must take only portable `SelectedFunction` and `PortableValue.Object`, and return the new portable sealed outcome—never an AndroidX type.

**Existing seam and default compatibility pattern** (lines 7-24):

```kotlin
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult

    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult

    fun revalidate(selection: SelectedFunction, freshSnapshot: PackageSnapshot): RevalidationResult =
        revalidateSnapshot(selection, freshSnapshot)

    fun validateArguments(selection: SelectedFunction, arguments: PortableValue.Object):
        ArgumentPreflightResult = ArgumentPreflightResult.Unavailable
}
```

**Apply:** Add the operation as an interface member (not an extension or a public Android gateway). If a default is needed to retain fake source compatibility, use a closed local rejection/unavailable result; production overrides it from the factory-owned client.

---

### `agent-sdk-api/.../InvocationModels.kt` (model, transform)

**Analog:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt`

Use this file’s closed code enum + `@Serializable sealed interface` structure for the public outcome algebra. Make provider/system messages constructor-validated, bounded, and static/sanitized; do not pass platform exception text through.

**Closed code and bounded-message pattern** (lines 5-12, 14-70):

```kotlin
private const val maxReasonLength = 160

private fun requireBoundedMessage(message: String) {
    require(message.isNotBlank() && message.length <= maxReasonLength)
}

@Serializable
enum class DiscoveryCode { SUCCESS, INVALID_PACKAGE, PACKAGE_UNAVAILABLE, UNSUPPORTED_PLATFORM, MISSING_PRIVILEGE }

@Serializable
sealed interface DiscoveryResult {
    val code: DiscoveryCode
    val message: String

    @Serializable
    data class PackageUnavailable(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.PACKAGE_UNAVAILABLE
    }
}
```

**Success preserves loss evidence pattern** (from `ValueConversionModels.kt`, lines 122-133):

```kotlin
@Serializable
data class ResultEnvelope(
    val payload: ResultValue.Object = ResultValue.Object(emptyMap()),
    val rootLoss: ResultValue.Loss? = null,
)
```

**Apply:** Define one closed `InvocationCode` vocabulary and `InvocationOutcome` variants exactly matching D-08: `Success(ResultEnvelope)`, `LocalRejection`, `AvailabilityOrPolicy`, `ProviderFailure`, `SystemFailure`, and `UncertainAfterDispatch`. `Success` has no conversion-failure reclassification: decoder loss remains in its `ResultEnvelope`.

---

### `agent-sdk-android/.../AppFunctionSdk.java` (factory-owned client, request-response)

**Analog:** `agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java`

All production authority stays in this private nested client. Add `invoke` here so it can resolve the exact `SelectedFunction` from its identity maps and raw metadata witness before performing revalidation/encoding. Do not add a public constructor, gateway injection, or public raw transport access.

**Issuer-witness selection pattern** (lines 39-60):

```java
private final IdentityHashMap<PackageSnapshot, SnapshotWitness> discoveries = new IdentityHashMap<>();
private final IdentityHashMap<SelectedFunction, FunctionDescriptor> selectedDescriptors = new IdentityHashMap<>();

@Override public SelectionResult select(DiscoveryResult.Success snapshot, FunctionDescriptor descriptor) {
    SnapshotWitness witness = discoveries.get(snapshot.getSnapshot());
    if (witness == null || !witness.metadata.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable.INSTANCE;
    if (!descriptor.getEnabledAtDiscovery()) return SelectionResult.Disabled.INSTANCE;
    if (descriptor.getScope() != FunctionScope.GLOBAL) return new SelectionResult.UnsupportedScope(descriptor.getScope());
    SelectedFunction selection = new SelectedFunction(descriptor.getPackageName(), descriptor.getFunctionId(), descriptor.getScope(), descriptor.getFingerprint());
    witness.selections.add(selection);
    selectedDescriptors.put(selection, descriptor);
    return new SelectionResult.Selected(selection);
}
```

**Phase 13 portable + transport preflight pattern** (lines 63-76):

```java
FunctionDescriptor descriptor = selectedDescriptors.get(selection);
if (descriptor == null) return ArgumentPreflightResult.Unavailable.INSTANCE;
// Resolve its raw metadata only from a retained discovery witness.
ArgumentPreflightResult portable = ValueSchemaValidator.INSTANCE.validate(descriptor.getMetadata(), arguments, ConversionLimits.Companion.getV1());
if (!(portable instanceof ArgumentPreflightResult.Accepted)) return portable;
ConversionDiagnostic diagnostic = AndroidArgumentEncoder.preflight(raw, arguments);
return diagnostic == null ? ArgumentPreflightResult.Accepted.INSTANCE : new ArgumentPreflightResult.Rejected(diagnostic);
```

**Bounded witness eviction pattern** (lines 97-118): raw metadata is recorded only after successful discovery, capped at 64 records, and eviction removes issued selection mappings. Invocation must treat absent mapping/witness as a local rejection and must never mint/accept a structural selection.

**Apply:** factor a private exact recheck that searches only `selection.packageName + selection.functionId`, re-normalizes with the existing normalizer, and compares its fingerprint/enabled state. A changed, absent, duplicate, foreign, or invalid selection is rejected; never call broad discovery and choose another match.

---

### `agent-sdk-android/.../internal/AndroidInvocationBridge.kt` (callback bridge, event-driven)

**Analog:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`, `AndroidDiscoverySupport.Api37ScopeReader` (lines 98-118).

The closest current callback bridge supplies `Runnable::run`, converts callback results once, and lets cancellation propagate only from the waiting continuation:

```kotlin
private object Api37ScopeReader {
    suspend fun search(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> =
        suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val spec = android.app.appfunctions.AppFunctionSearchSpec.Builder().setPackageNames(setOf(packageName)).build()
            manager.searchAppFunctions(spec, Runnable::run,
                object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionMetadata>, Exception> {
                    override fun onResult(result: List<android.app.appfunctions.AppFunctionMetadata>) = continuation.resume(...)
                    override fun onError(error: Exception) = continuation.resumeWithException(error)
                },
            )
        }
}
```

**Apply with Phase 14 changes:** this bridge is the *only* direct platform execute site. Build the request from the original selection and `AndroidArgumentEncoder.encode(...)`; provide a `CancellationSignal` but never register host cancellation to cancel it. Guard terminal callback handling with `AtomicBoolean.compareAndSet(false, true)`. Catch pre-call setup/throw as `SystemFailure`; once platform execution returns normally, all callback/decode/timeout/lost-completion ambiguity is `UncertainAfterDispatch`, with no retry.

Use `AndroidDiscoverySupport.discover` (lines 42-84) as the error boundary example: rethrow `CancellationException`, map expected errors deliberately, and do not let a `Throwable` escape the Android adapter.

---

### `agent-sdk-android/.../internal/AndroidInvocationFailureMapper.kt` or bridge-private mapping (utility, transform)

**Analog:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiscoveryFailureMapper.kt` (lines 1-13).

```kotlin
internal object DiscoveryFailureMapper {
    fun map(error: Throwable): DiscoveryResult {
        if (error is CancellationException) throw error
        return when (error) {
            is SecurityException -> DiscoveryResult.MissingPrivilege("Discovery privilege is unavailable")
            else -> DiscoveryResult.PackageUnavailable("Platform discovery is unavailable")
        }
    }
}
```

**Apply:** make mapping exhaustive and closed: known pre-dispatch unsupported/security/package conditions become `AvailabilityOrPolicy`; known callback provider errors become `ProviderFailure`; static bounded messages only. Preserve cancellation as cancellation for the host waiter, rather than manufacturing an outcome. Never include `error.message`, `toString()`, request data, response data, or provider payload.

---

### `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` and `AndroidResultDecoder.kt` (existing utilities, request/response transform)

**Analog:** the current implementations must be reused—not reimplemented.

**Encoder result contract** (`AndroidArgumentEncoder.kt`, lines 22-47):

```kotlin
internal object AndroidArgumentEncoder {
    internal sealed interface Result {
        data class Encoded(internal val data: AppFunctionData) : Result
        data class Rejected(internal val diagnostic: ConversionDiagnostic) : Result
    }

    fun encode(metadata: AppFunctionMetadata, arguments: PortableValue.Object): Result { ... }
}
```

**Decoder result contract** (`AndroidResultDecoder.kt`, lines 15-22):

```kotlin
internal object AndroidResultDecoder {
    fun decode(document: GenericDocument, response: MetadataNode): ResultEnvelope =
        Decoder().decodeRoot(document, response)
}
```

**Apply:** after witness authorization, use `encode` once to obtain the private `AppFunctionData` for the sole request; convert `Rejected` to `LocalRejection` using its structural diagnostic. On a successful platform callback, call the existing decoder with the raw response document and retained descriptor response metadata; wrap every `ResultEnvelope`, including one with `rootLoss` or nested `Loss`, in `InvocationOutcome.Success`.

---

### Cancellation-safe terminal logging (bridge-private behavior, event-driven)

**Closest project analog:** `AndroidDiscoverySupport.discover` preserves cancellation at lines 81-84, while `ResultValue.BytesValue.toString` uses value-redacting output at `ValueConversionModels.kt` lines 85-94.

```kotlin
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Throwable) {
    DiscoveryFailureMapper.map(error)
}

override fun toString(): String = "BytesValue(size=${bytes.size})"
```

**Apply:** in the new bridge, a cancelled host continuation receives cancellation and must not receive the eventual result. The one terminal callback instead emits one `Log.d`/`Log.w` entry with only category, stable code, `selection.packageName`, `selection.functionId`, and elapsed duration. Its formatter must consume closed outcome metadata, never `outcome.toString()` (because success may contain payload values) and never an exception string.

---

### Invocation tests (test, request-response/event-driven)

**Primary analog:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt`.

It uses a test-only gateway/client, a call-counting fake, `runTest`, and a Robolectric API 36 fixture:

```kotlin
internal interface TestGateway {
    val apiLevel: Int
    fun discoverySupport(): Boolean
    suspend fun searchPackage(packageName: String): List<TestRawFunction>
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDiscoveryClientTest {
    @Test fun invalidPackageNeverCallsGateway() = runTest {
        val gateway = FakeGateway()
        val result = TestDiscoveryClient(gateway).discover("not a package")
        assertEquals(0, gateway.searchCalls)
    }
}
```

**API outcome test analog:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt` lines 20-34 and 115-145. Use compact fakes plus assertions against stable codes/classes; add serialization and bounded-message/redaction assertions for `InvocationModels`.

**Phase 13 conversion assertions to reuse:** `AndroidArgumentEncoderTest.kt` lines 57-67 proves omission/null rejection; `AndroidResultDecoderTest.kt` lines 74-105 proves losses remain structural and values do not leak. Invocation tests should prove those existing results reach `LocalRejection`/`Success(ResultEnvelope)` unchanged.

**Apply:** make a test-only injectable bridge behind the private factory authority (not in release AAR). Cover: foreign/malformed/stale/disabled/argument rejection before zero dispatches; exact package/function plus fingerprint-only recheck; one dispatch after confirmation; no retry/substitution; callback provider mapping; pre-boundary system vs post-boundary uncertain mapping; decoder loss remains success; cancelled waiter does not cancel signal and produces one redacted terminal log; duplicate callback is gated; watchdog/lost callback becomes one uncertain outcome.

---

### `AndroidSdkAbiTest.kt` and `PackageSpoofAdversaryTest.kt` (ABI/adversarial tests, batch)

**Analogs:** existing self-contained release-AAR inspections.

`AndroidSdkAbiTest.kt` lines 17-41 asserts the nested client/capability are non-public and the factory is the only public construction route. `PackageSpoofAdversaryTest.kt` lines 15-40 compiles hostile same-package Java snippets against the assembled AAR and verifies only `AppFunctionSdk.create(Context)` succeeds.

**Apply:** extend these exact tests to ensure the new invocation seam does not publish `AndroidInvocationBridge`, `CancellationSignal`, `OutcomeReceiver`, `ExecuteAppFunctionRequest`, raw metadata, a gateway constructor, or test injection types. The normal factory client must expose the portable `invoke` inherited from `AppFunctionClient` without exposing Android transport.

## Shared Patterns

### Factory-only witness authority

**Sources:** `AppFunctionSdk.java` lines 39-76 and 97-118.  
**Apply to:** public invoke implementation and its test seam.

Selections are trusted only by `IdentityHashMap<SelectedFunction, FunctionDescriptor>` plus a retained `SnapshotWitness` raw-metadata entry. Do not authorize a deserialized/equal-looking token, a later discovery result, or any public helper.

### Exact freshness, no substitution

**Sources:** `SelectionModels.kt` lines 78-91; `AppFunctionSdk.kt` lines 52-80.

```kotlin
val matching = freshSnapshot.functions.firstOrNull {
    it.packageName == selection.packageName &&
        it.functionId == selection.functionId && it.scope == selection.scope
}
return if (matching?.fingerprint == selection.fingerprint) RevalidationResult.Valid
else RevalidationResult.Stale
```

The Android recheck may use current platform metadata, but it must retain this exact identity/fingerprint comparison and enabled check. It is evidence for the original target only; no refresh/alternative selection is permitted.

### Closed, bounded, Android-free public contracts

**Sources:** `DiscoveryModels.kt` lines 5-70; `ValueConversionModels.kt` lines 73-133; `ApiBoundaryTest.kt` lines 49-78.

All API models are `@Serializable`, and API code may not import `android.*`, `androidx.*`, AppSearch, Room, Todo, or Explorer types. Messages are bounded; error categories/codes are closed; payload loss remains explicit data rather than raw exception text.

### One irreversible dispatch boundary

**Sources:** `AndroidArgumentEncoder.kt` lines 29-47, `AndroidResultDecoder.kt` lines 15-22, and `AppFunctionSdk.kt` lines 81-84.

Pre-boundary: witness lookup, portable validation, encoder rejection, exact recheck, and request construction. One direct platform execute call is the boundary. After it returns, do not retry/replay or label outcomes safe failures; terminal response conversion maps to success/provider failure/uncertain as required.

## No Analog Found

| File/Concern | Role | Data Flow | Reason / planner instruction |
|---|---|---|---|
| `AndroidInvocationBridge.kt` direct execution callback | bridge | event-driven | No current execution bridge exists. Copy `Api37ScopeReader` callback shape, then apply the Phase 14 required non-cancelling signal/atomic terminal gate behavior from research. |
| Redacted cancelled-wait log formatter | utility | event-driven | No existing platform debug logging convention. Keep it bridge-private and log only closed category/code, identity, and elapsed timing. |
| Invocation outcome taxonomy | model | transform | No invocation precedent. Copy discovery sealed/bounded model conventions; do not reuse discovery’s semantic codes. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, existing phase 12/13 source and tests  
**Files scanned:** 16  
**Pattern extraction date:** 2026-07-30
