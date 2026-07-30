# Phase 13: Portable Value Conversion - Pattern Map

**Mapped:** 2026-07-30  
**Files analyzed:** 13 proposed new/modified files  
**Analogs found:** 11 / 13

## Boundary Decision

Keep the Phase 12 seam intact:

```text
agent-sdk-api (serializable portable values + validation) <- agent-sdk-android (private AndroidX encoder/decoder + witness)
```

`agent-sdk-api` must not import Android, AndroidX, App Functions, `Bundle`, `Parcelable`, Room, Explorer, or Todo. The Android module may use App Functions only in `internal` code and must return the API module's portable models. Explorer's decoder is a traversal/bounding reference only; it cannot be reused because it flattens numeric kinds and has no byte/null/loss-tree semantics.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `agent-sdk-api/.../PortableValues.kt` | model | transform | `MetadataNodes.kt` | role-match |
| `agent-sdk-api/.../ValueConversionModels.kt` | model | request-response | `DiscoveryModels.kt`, `SelectionModels.kt` | role-match |
| `agent-sdk-api/.../JsonPointer.kt` | utility | transform | `CanonicalFingerprint.kt` | partial |
| `agent-sdk-api/.../ValueSchemaValidator.kt` | service/utility | transform | `AndroidMetadataNormalizer.kt` | partial |
| `agent-sdk-api/.../AppFunctionClient.kt` | service/interface | request-response | current `AppFunctionClient.kt` | exact |
| `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` | utility/service | transform | `AndroidMetadataNormalizer.kt` | partial |
| `agent-sdk-android/.../internal/AndroidResultDecoder.kt` | utility/service | transform | `AppFunctionDataResultDecoder.kt` | role-match |
| `agent-sdk-android/.../AppFunctionSdk.java` | provider/factory | request-response | current factory/witness record | exact |
| `agent-sdk-android/.../AppFunctionSdk.kt` | provider/internal gateway | request-response | current discovery support | exact |
| `agent-sdk-api/.../PortableValueTest.kt` | test | transform | `DiscoveryModelsTest.kt` | role-match |
| `agent-sdk-api/.../ValueSchemaValidatorTest.kt` | test | transform | `AndroidMetadataNormalizerTest.kt` | role-match |
| `agent-sdk-android/.../AndroidArgumentEncoderTest.kt` | test | transform | `AndroidMetadataNormalizerTest.kt` | partial |
| `agent-sdk-android/.../AndroidResultDecoderTest.kt` | test | transform | `AppFunctionDataResultDecoderTest.kt` | role-match |

Also modify `agent-sdk-api/.../ApiBoundaryTest.kt` and, only if the Java factory's new private members affect the release artifact, `agent-sdk-android/.../AndroidSdkAbiTest.kt` to preserve the public-ABI and dependency-boundary guarantees.

## Pattern Assignments

### `agent-sdk-api/.../PortableValues.kt` (model, transform)

**Analog:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt`.

Use a public `@Serializable` sealed interface with immutable nested variants; place construction invariants in each variant/init block. The exact model names are new, but its shape must match the existing public normalized algebra.

**Imports and sealed-model pattern** ([`MetadataNodes.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt:1)-32):

```kotlin
package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

@Serializable
sealed interface ProviderText {
    @Serializable data object NotAdvertised : ProviderText
    @Serializable data class Value(val text: String) : ProviderText {
        init { require(text.isNotBlank() && text.length <= 4_096) }
    }
}
```

**Recursive object/reference pattern** ([`MetadataNodes.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt:75)-110):

```kotlin
@Serializable
sealed interface MetadataNode {
    @Serializable data class Array(val element: MetadataNode, ...) : MetadataNode
    @Serializable data class Object(
        val properties: Map<String, MetadataNode>,
        val requiredNames: Set<String> = emptySet(),
        ...,
    ) : MetadataNode {
        init { require(requiredNames.all(properties::containsKey)) }
    }
}
```

**Phase-specific adaptation:** construct an object value through a factory/private constructor that rejects blank keys and canonicalizes `fields` with `toSortedMap()`. Map membership represents presence: absent = omitted and `PortableValue.Null` = explicitly null. Preserve distinct `Int`, `Long`, `Float`, `Double`, byte-array, list, and object variants; do not use `Number`, nullable map values, or serialized JSON blobs. `ByteArray` needs content-based equality/hash behavior (a data class alone compares arrays by identity), so write explicit equality or an immutable wrapper and lock it with tests.

### `agent-sdk-api/.../ValueConversionModels.kt` and `AppFunctionClient.kt` (model/interface, request-response)

**Analogs:** `DiscoveryModels.kt`, `SelectionModels.kt`, and `AppFunctionClient.kt`.

Use closed serializable result families with fixed enum codes and redacted, bounded structural details. Extend the existing narrow, fakeable interface with the public preflight operation recommended by research (for example `validateArguments(selection, arguments)`); it accepts and returns only SDK-owned types.

**Closed outcome pattern** ([`DiscoveryModels.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt:14)-70):

```kotlin
@Serializable
sealed interface DiscoveryResult {
    val code: DiscoveryCode
    val message: String

    @Serializable data class Success(val snapshot: PackageSnapshot) : DiscoveryResult { ... }
    @Serializable data class InvalidPackage(override val message: String) : DiscoveryResult { ... }
}
```

**Current interface seam** ([`AppFunctionClient.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt:3)-16):

```kotlin
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult
    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult
    fun revalidate(selection: SelectedFunction, freshSnapshot: PackageSnapshot): RevalidationResult =
        revalidateSnapshot(selection, freshSnapshot)
}
```

**Phase-specific adaptation:** publish fixed/versioned `ConversionLimits`, reason-code enum(s), `ConversionDiagnostic(path, reason, structuralType?, limit?)`, all-or-nothing request validation result, and a distinct loss-aware `ResultValue` tree. A successful platform response is a top-level `ResultValue.Object`; a bad branch is `ResultValue.Loss`, never a thrown platform exception. Diagnostics/losses contain RFC-6901 path plus code and structural/limit metadata only—never raw values or exception text.

### `agent-sdk-api/.../JsonPointer.kt` (utility, transform)

**Analog:** deterministic UTF-8/canonical utility conventions in `CanonicalFingerprint.kt`.

**Deterministic encoding/order pattern** ([`CanonicalFingerprint.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt:65)-72):

```kotlin
private fun string(value: String) {
    val bytes = value.toByteArray(StandardCharsets.UTF_8)
    output.write(bytes.size.toString().toByteArray(StandardCharsets.US_ASCII))
    output.write(':'.code)
    output.write(bytes)
}
private fun <T> map(values: Map<String, T>, block: (String, T) -> Unit) {
    number(values.size); values.toSortedMap().forEach { (key, value) -> block(key, value) }
}
```

**Phase-specific adaptation:** make a small pure utility with root `""`, object child `"$parent/${key.replace("~", "~0").replace("/", "~1")}"`, and list child `"$parent/$index"`. It must be the only path formatter used by validator and decoder, so diagnostics are deterministic and no request values appear in messages.

### `agent-sdk-api/.../ValueSchemaValidator.kt` (service/utility, transform)

**Analog:** bounded recursive schema traversal in `AndroidMetadataNormalizer.kt`; normalized schema algebra in `MetadataNodes.kt`.

**Resolve/branch exhaustive pattern** ([`AndroidMetadataNormalizer.kt`](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt:83)-106):

```kotlin
if (depth > maxDepth) return budget.terminal(path, TruncationKind.DEPTH_BUDGET)
if (!budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
return when (source) {
    is AppFunctionStringTypeMetadata -> ...
    is AppFunctionArrayTypeMetadata -> normalizeType("$path[]", source.itemType, components, active, depth + 1)
    is AppFunctionObjectTypeMetadata -> objectNode(path, source, components, active, depth)
    else -> ...
}
```

**Budget terminal-marker pattern** ([`AndroidMetadataNormalizer.kt`](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt:195)-210):

```kotlin
private class OutputBudget(private val limit: Int) {
    private var used = 0
    private var hasTerminalMarker = false
    fun reserve(): Boolean = !hasTerminalMarker && used < limit - 1 && run { used++; true }
    fun terminal(path: String, kind: TruncationKind): MetadataNode.Truncated { ... }
}
```

**Phase-specific adaptation:** keep validation Android-free and validate before calling any encoder. Resolve `MetadataNode.Reference` against `CallableMetadata.components`, reject unknown/cycle/truncated/unsupported/parcelable/unit schemas, validate required/unknown object keys in lexicographic key order, and recurse lists by index. Require exact `ScalarKind`—never numeric widening/narrowing—and reject non-finite float/double. Use fixed `ConversionLimits.V1`; account for UTF-8 string/key bytes, byte-array node+payload, total nodes/payload, depth, and container entries before traversal/allocation. Return first deterministic redacted diagnostic; no partial transport object.

### `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` (utility/service, transform)

**Analog:** AndroidX quarantine and exhaustive typed type branching in `AndroidMetadataNormalizer.kt`.

**Android-only imports and scalar mapping** ([`AndroidMetadataNormalizer.kt`](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt:3)-31, 87-105):

```kotlin
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.ScalarKind

return when (source) {
    is AppFunctionIntTypeMetadata -> scalarWithEnum(ScalarKind.INTEGER, ...)
    is AppFunctionLongTypeMetadata -> scalar(ScalarKind.LONG, source)
    is AppFunctionFloatTypeMetadata -> scalar(ScalarKind.FLOAT, source)
    is AppFunctionDoubleTypeMetadata -> scalar(ScalarKind.DOUBLE, source)
    is AppFunctionBytesTypeMetadata -> scalar(ScalarKind.BYTES, source)
    ...
}
```

**Phase-specific adaptation:** encoder is `internal`, takes an already-valid portable value and the exact retained alpha10 metadata, and exclusively uses `AppFunctionData.Builder(parameters, components)` plus typed setters (`setInt`, `setLong`, `setFloat`, `setDouble`, `setByteArray`, etc.). Explicit portable null must return a fixed `PLATFORM_NULL_UNREPRESENTABLE` diagnostic before any builder mutation; omitted fields are not set. Do not recreate raw metadata from `MetadataNode`, use `Bundle`, reflection/private transport implementation, or publish `AppFunctionData` in any API signature.

### `agent-sdk-android/.../internal/AndroidResultDecoder.kt` (utility/service, transform)

**Analog:** `explorer/.../platform/AppFunctionDataResultDecoder.kt`—copy traversal shape only.

**Existing bounded sorted-document traversal** ([`AppFunctionDataResultDecoder.kt`](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoder.kt:27)-62):

```kotlin
private fun decodeDocument(document: GenericDocument, depth: Int): RawInvocationValue {
    if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
    if (depth > maxDepth) return RawInvocationValue.UnsupportedValue("result depth limit reached")
    val fields = document.propertyNames.sorted().associateWith { name ->
        decodeProperty(document.getProperty(name), depth + 1)
    }
    return RawInvocationValue.ObjectValue(fields)
}
```

**Phase-specific adaptation:** build a fresh descriptor-directed decoder, do not import Explorer `RawInvocationValue`. Read `GenericDocument` only behind Android internals, sort field names, and reserve budget before reading each child. Interpret physical `LongArray` as Int vs Long and `DoubleArray` as Float vs Double only using expected `ScalarKind`; validate range/finite values. Preserve present null fields and list nulls; absent fields stay absent. Unsupported, non-finite, schema-mismatched, or exhausted branches become exactly one `ResultValue.Loss(path, reason, ...)`, while already-convertible siblings remain. Decode a non-object top-level result as a root loss/envelope per the final API naming decision.

### `agent-sdk-android/.../AppFunctionSdk.java` and `AppFunctionSdk.kt` (factory/internal gateway, request-response)

**Analog:** current identity-based discovery witness in `AppFunctionSdk.java`.

**Factory and bounded witness pattern** ([`AppFunctionSdk.java`](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java:20)-78):

```java
public static AppFunctionClient create(Context context) {
    return new AndroidDiscoveryClient(context.getApplicationContext(), new ConstructionCapability());
}
private static final int MAX_WITNESSES = 64;
private final IdentityHashMap<PackageSnapshot, IdentityHashMap<FunctionDescriptor, Boolean>> discoveries = new IdentityHashMap<>();
private final ArrayDeque<PackageSnapshot> discoveryOrder = new ArrayDeque<>();
...
if (discoveryOrder.size() >= MAX_WITNESSES) discoveries.remove(discoveryOrder.removeFirst());
```

**Cancellation/error boundary pattern** ([`AppFunctionSdk.kt`](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:44)-72):

```kotlin
return try {
    val raw = manager.searchAppFunctions(...).filter { it.packageName == packageName }
    ...
    DiscoveryResult.Success(snapshot)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Throwable) {
    DiscoveryFailureMapper.map(error)
}
```

**Phase-specific adaptation:** evolve the existing private witness record (or extract the research-proposed internal `DiscoveryWitnessStore`) to bind a discovered descriptor identity to its exact raw `AppFunctionMetadata`, evicted with the same 64-snapshot policy. The public `SelectedFunction` remains insufficient to recover this authority. The conversion client must resolve only an issuer-owned selection/witness; a deserialized or structurally equal selection cannot manufacture raw metadata. Keep App Functions preview imports on the Android side and retain cancellation propagation/closed error mapping.

### Phase 13 tests (test, transform)

**API test analog:** `DiscoveryModelsTest.kt` uses JUnit 4, direct value assertions, and a portable in-file fake client.

```kotlin
private class FakeClient(...) : AppFunctionClient {
    override suspend fun discover(packageName: String): DiscoveryResult = result
    override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult = selection(snapshot, descriptor)
}
```

**Android test analog:** `AndroidMetadataNormalizerTest.kt` creates official alpha10 metadata directly, configures a small budget, then asserts observable typed/loss results (for example [`AndroidMetadataNormalizerTest.kt`](/Users/lxing/Projects/Functions/agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt:21)-68). Android tests retain Robolectric API 36 setup:

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDiscoveryClientTest
```

Write focused new tests for: omitted versus `Null`, sorted object equality, UTF-8/key/byte/node/depth/container/total-budget boundaries, exact numeric scalar matching and non-finite rejection, escaped pointer/value redaction, reference/composition/unsupported-schema failure, typed builder setters and null refusal, raw metadata witness authority/eviction, Int/Float physical-storage decoding, result null/absence, local loss plus sibling retention, and one loss at the exact exhausted subtree.

### Boundary/ABI test updates (test, transform)

**Analog:** `ApiBoundaryTest.kt` scans actual API Kotlin source for forbidden imports ([`ApiBoundaryTest.kt`](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:74)-84):

```kotlin
Files.walk(sourceRoot).use { paths ->
    paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
        .forEach { source ->
            FORBIDDEN_IMPORTS.forEach { forbidden ->
                assertTrue("$source contains forbidden import $forbidden", !source.readText().contains(forbidden))
            }
        }
}
```

Extend it to protect new API values/results/client methods from `androidx.appfunctions`, AppSearch, and raw Android transport imports. Preserve `AndroidSdkAbiTest`'s release-AAR `javap` inspection; only adjust assertions to ensure any witness-store/encoder implementation remains non-public and the factory still exposes only `create(Context): AppFunctionClient`.

## Shared Patterns

### Serialization and immutability

**Sources:** `MetadataNodes.kt:3-157`, `SelectionModels.kt:3-48`.

Every public portable model/subtype is `@Serializable`, sealed or `val`-only, and checks construction invariants. Canonical maps are sorted before externally observable equality/diagnostics/persistence. Public types must contain no Android/product classes.

### Bounded deterministic traversal

**Sources:** `AndroidMetadataNormalizer.kt:48-75`, `:195-230`; Explorer decoder `:27-62`.

Use one conversion-scoped fixed limit object, reserve prior to descent/allocation, deterministic lexicographic object traversal and list-index traversal, UTF-8 byte measurement, and a single terminal loss at the precise failure pointer. Requests fail wholly; results retain safe siblings with local loss nodes.

### Errors and redaction

**Sources:** `DiscoveryFailureMapper.kt:6-13`, `DiscoveryModels.kt:8-12`.

Expected conditions return a closed result/code; cancellation escapes. Keep message/detail values bounded and structural. Never surface platform exception strings or raw payload values.

### Discovery authority and Android isolation

**Sources:** `AppFunctionSdk.java:24-78`, `ApiBoundaryTest.kt:65-125`.

The Android factory owns a bounded identity witness; API models cannot mint authority. Keep raw alpha10 metadata and `AppFunctionData` private to Android implementation, and enforce the one-way module boundary in tests.

## No Analog Found

| File/capability | Role | Data Flow | Reason / planner direction |
|---|---|---|---|
| `PortableValues.kt` equality-safe byte-array representation | model | transform | Existing public models contain no byte arrays. Implement a narrow explicit content-equality strategy and serialization tests. |
| `JsonPointer.kt` | utility | transform | No existing RFC-6901 utility. Implement once and test `~`/`/` escaping and root/list paths. |
| Schema-directed alpha10 value encoder/decoder | adapter | transform | Existing normalizer is metadata-only and Explorer decoder deliberately loses numeric/byte semantics. Implement fresh Android internals from Phase 13 research. |

## Metadata

**Analog search scope:** `agent-sdk-api`, `agent-sdk-android`, Explorer platform decoder, and current API/Android tests  
**Files scanned:** 14  
**Pattern extraction date:** 2026-07-30
