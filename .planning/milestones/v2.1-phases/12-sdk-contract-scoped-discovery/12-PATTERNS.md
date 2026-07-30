# Phase 12: SDK Contract & Scoped Discovery - Pattern Map

**Mapped:** 2026-07-29  
**Files analyzed:** 20 proposed new/modified files  
**Analogs found:** 17 / 20

## Boundary Decision

Phase 12 must add two Gradle modules, not extend `:explorer`:

```text
agent-sdk-api (pure Kotlin/JVM; all public ABI) <- agent-sdk-android (Android factory + internal adapters)
```

Neither module may depend on `:explorer`, `:app`, or `:explorer-smoke-provider`. Explorer is reference material only. This preserves the one-way seam required by SDKI-05 and gives hosts an Android-free contract they can fake.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `settings.gradle.kts` | config | transform | existing module includes | role-match |
| `build.gradle.kts` | config | transform | existing root plugin aliases | role-match |
| `gradle/libs.versions.toml` | config | transform | current version catalog | exact |
| `agent-sdk-api/build.gradle.kts` | config | transform | `explorer/build.gradle.kts` | partial (must be JVM, not Android) |
| `agent-sdk-android/build.gradle.kts` | config | transform | `explorer/build.gradle.kts` | role-match |
| `agent-sdk-api/.../AppFunctionClient.kt` | service/interface | request-response | `explorer/.../platform/AppFunctionGateway.kt` | role-match |
| `agent-sdk-api/.../DiscoveryModels.kt` | model | transform | `explorer/.../catalog/CatalogModels.kt` | role-match |
| `agent-sdk-api/.../SelectionModels.kt` | model | transform | `explorer/.../catalog/CatalogModels.kt` + `explorer/.../invocation/InvocationRevalidator.kt` | partial |
| `agent-sdk-api/.../MetadataNodes.kt` | model | transform | `explorer/.../catalog/CatalogModels.kt` | partial (new typed algebra) |
| `agent-sdk-api/.../CanonicalFingerprint.kt` | utility | transform | deterministic sorting in `MetadataNormalizer.kt` | partial (new SHA-256 encoding) |
| `agent-sdk-android/.../AppFunctionSdk.kt` | provider/factory | request-response | `AndroidXAppFunctionGateway` construction in `MainActivity.kt` | partial |
| `agent-sdk-android/.../AndroidDiscoveryClient.kt` | service | request-response | `CatalogRepository.kt` | role-match |
| `agent-sdk-android/.../PlatformGateway.kt` | service/gateway | request-response | `AppFunctionGateway.kt` | exact |
| `agent-sdk-android/.../AndroidMetadataNormalizer.kt` | utility/service | transform | `MetadataNormalizer.kt` | exact |
| `agent-sdk-android/.../DiscoveryFailureMapper.kt` | utility | transform | `Throwable.toCatalogFailure()` in `AppFunctionGateway.kt` | role-match |
| `agent-sdk-api/.../DiscoveryModelsTest.kt` | test | transform | `CatalogRepositoryTest.kt` | role-match |
| `agent-sdk-api/.../CanonicalFingerprintTest.kt` | test | transform | `MetadataNormalizerTest.kt` | role-match |
| `agent-sdk-android/.../AndroidDiscoveryClientTest.kt` | test | request-response | `CatalogRepositoryTest.kt` | exact |
| `agent-sdk-android/.../AndroidMetadataNormalizerTest.kt` | test | transform | `MetadataNormalizerTest.kt` | exact |
| `agent-sdk-android/.../ApiCompatibilityTest.kt` | test | request-response | Robolectric `@Config(sdk = [36])` tests | role-match |

`...` above should use a new shared package root, e.g. `io.github.ole.agent.sdk.api` and `io.github.ole.agent.sdk.android`. Keep `android.platform` implementation packages `internal`.

## Pattern Assignments

### Gradle/module files (config, transform)

**Analogs:** [settings.gradle.kts](/Users/lxing/Projects/Functions/settings.gradle.kts:16), [gradle/libs.versions.toml](/Users/lxing/Projects/Functions/gradle/libs.versions.toml:1), and [explorer/build.gradle.kts](/Users/lxing/Projects/Functions/explorer/build.gradle.kts:1).

**Copy the repository conventions:** central repository policy, version-catalog aliases, `compileSdk = 37`, `minSdk = 36`, `targetSdk = 36`, Java 17 bytecode, Robolectric Android resources, and JUnit test launcher JDK 21 for the Android module.

```kotlin
// explorer/build.gradle.kts:15-41
android {
    namespace = "io.github.ole.funcexplorer"
    compileSdk = 37
    defaultConfig {
        minSdk = 36
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}
```

**Phase-specific adaptation:**

- Add `:agent-sdk-api` and `:agent-sdk-android` to settings.
- The API module applies Kotlin JVM plus Kotlin serialization, depends on `kotlinx-serialization-core` and coroutines only, and has no `android {}` block or AndroidX dependency.
- The Android module applies Android library (not application), depends on `project(":agent-sdk-api")`, `libs.appfunctions`, and `libs.coroutines.android`; keep App Functions testing test-only.
- Add explicit Kotlin JVM/serialization plugin aliases and the serialization-core catalog alias if not already available. Root currently exposes only Android application, Compose compiler, and KSP aliases; it has no reusable JVM/serialization alias.
- Keep alpha10 exact/pinned through `libs.appfunctions`; do not expose it from public API signatures.

### `agent-sdk-api/.../AppFunctionClient.kt` (public interface, request-response)

**Analog:** [AppFunctionGateway.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt:24).

**Copy the fakeable narrow-interface shape, not its Android contract:**

```kotlin
interface AppFunctionGateway {
    fun isSupported(): Boolean
    suspend fun searchCatalog(): CatalogSearchResult
    suspend fun hasTargetMetadata(packageName: String, functionIdentifier: String): Boolean
    suspend fun isTargetEnabled(packageName: String, functionIdentifier: String): Boolean
}
```

Create a public `AppFunctionClient` with only completed Phase 12 operations: suspending package discovery plus pure selection/revalidation operations. Every parameter/result is an SDK-owned portable model. Do not add `Context`, `Flow`, `AppFunctionManager`, raw metadata, or a placeholder invocation method.

### `agent-sdk-api/.../DiscoveryModels.kt` and `MetadataNodes.kt` (model, transform)

**Analog:** [CatalogModels.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt:5).

**Copy the immutable nested value/sealed-result style, upgraded to `@Serializable`:**

```kotlin
data class FunctionKey(val packageName: String, val functionId: String)

sealed interface AdvertisedText {
    data class Value(val text: String) : AdvertisedText
    data object NotAdvertised : AdvertisedText
}

enum class CatalogFailure { PERMISSION, VISIBILITY, STALE_METADATA, PLATFORM_ERROR }
```

Use `val`-only `data class`/sealed interfaces and `@Serializable` on every public model and sealed subtype. Replace Explorer's presentation-shaped `SchemaRow` with a recursive typed metadata-node algebra. Model explicit `NotAdvertised`, `Value`, and `Truncated` provider-text states; model `Cycle`, `Truncated`, and `Unsupported(path, category)` nodes rather than flattening or silently dropping data. `PackageSnapshot` owns package/app metadata, accepted descriptors, and rejected entries. Keep accepted functions and all canonical collections deterministically ordered by canonical identity, never label text.

**Result-family pattern:** mirror `CatalogSearchResult.Success` versus `Failure` at [AppFunctionGateway.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt:53), but make Phase 12's outcomes closed/serializable: successful empty snapshot is distinct from `PackageUnavailable`, availability failures, and local invalid-package failures. Rejection entries coexist with a successful snapshot.

### `agent-sdk-api/.../SelectionModels.kt` and `CanonicalFingerprint.kt` (model/utility, transform)

**Analog:** authoritative identity in [CatalogModels.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt:5) and deterministic child ordering in [MetadataNormalizer.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt:99).

```kotlin
is AppFunctionObjectTypeMetadata -> type.properties
    .toSortedMap()
    .flatMap { (name, child) -> /* normalize child */ }
```

`SelectedFunction` must remain the minimal immutable token: package name, function ID, scope, opaque fingerprint. `select` only accepts an eligible enabled global descriptor; activity/unknown scope returns structured `UnsupportedScope`. `revalidate` compares a supplied token only against a fresh caller-supplied snapshot and returns exactly `Valid` or `Stale`; it must not search, refresh, replace, or choose a descriptor.

Canonical fingerprinting is a new utility (no complete analog): canonicalize all model collections, use explicit type/field delimiters and UTF-8 length-prefixed data, then SHA-256 lowercase hex. Include full normalized callable contract and markers; exclude app label, timestamps, object identity, platform class names, and `toString()`.

### `agent-sdk-android/.../AppFunctionSdk.kt`, `AndroidDiscoveryClient.kt`, and `PlatformGateway.kt` (factory/service/gateway, request-response)

**Primary analog:** [AppFunctionGateway.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt:62).

**Copy the preview-API quarantine and cancellation policy:**

```kotlin
class AndroidXAppFunctionGateway(context: Context, ...) : AppFunctionGateway {
    private val manager = AppFunctionManager.getInstance(context.applicationContext)
    override fun isSupported(): Boolean = manager != null

    override suspend fun searchCatalog(): CatalogSearchResult = try {
        val metadata = requireManager().searchAppFunctions(AppFunctionSearchSpec())
        CatalogSearchResult.Success(metadata.map { source -> metadataNormalizer.normalize(source, source.packageName) })
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: SecurityException) {
        CatalogSearchResult.Failure(CatalogFailure.PERMISSION)
    } catch (error: Exception) {
        CatalogSearchResult.Failure(error.toCatalogFailure())
    }
}
```

`AppFunctionSdk.create(context)` is the only public Android constructor and must use `context.applicationContext`. It returns the API-module `AppFunctionClient`. Place all AndroidX/framework imports in internal Android implementation packages. `PlatformGateway` performs exactly one package-scoped search (`AppFunctionSearchSpec(packageNames = setOf(packageName))`); no unfiltered catalog scan and no Explorer dependency.

Use a two-source internal adapter: API-37 platform data is scope authority when runtime guarded; alpha10 metadata supplies the detailed type graph. On API 36, retain discovery but emit `Unknown` scope/unselectable; never infer global scope. Reconcile by `(packageName, functionId)`, reject duplicates/mismatches with bounded reasons, and retain good descriptors in the same snapshot.

Keep exception containment at this boundary. Rethrow `CancellationException`; map expected `SecurityException` and narrow known AppSearch result codes into SDK closed outcomes; map all other unexpected exceptions to a stable availability/failure code with bounded non-sensitive text. The existing reflective AppSearch containment is the appropriate locality pattern:

```kotlin
// AppFunctionGateway.kt:179-191
private fun Throwable.toCatalogFailure(): CatalogFailure {
    if (javaClass.name != APP_SEARCH_EXCEPTION) return CatalogFailure.PLATFORM_ERROR
    val resultCode = runCatching {
        javaClass.getMethod("getResultCode").invoke(this) as? Int
    }.getOrNull()
    return when (resultCode) { /* closed mapping */ else -> CatalogFailure.PLATFORM_ERROR }
}
```

Do not claim visibility filtering from an empty search. Use `PackageManager.canPackageQuery`/other platform evidence only when available; otherwise return conservative `PackageUnavailable`. A visible package with an authoritative empty scoped search is `Success(emptyList())`.

### `agent-sdk-android/.../AndroidMetadataNormalizer.kt` (service/utility, transform)

**Analog:** [MetadataNormalizer.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt:32).

**Copy concrete traversal rules:**

```kotlin
is AppFunctionObjectTypeMetadata -> type.properties.toSortedMap().flatMap { (name, child) ->
    rows(path = "$path.$name", type = child, required = name in type.required, ...)
}

if (reference in visitedReferences) {
    return listOf(/* explicit Cycle marker */)
}
val resolved = components.dataTypes[reference]
    ?: return listOf(/* explicit unknown-reference marker */)
```

Use an active reference stack (not a global visited set) so shared components may be represented repeatedly while genuine back-edges become `Cycle`. Preserve declared parameter order where it is semantic; sort maps/sets and canonicalize composition deterministically. Expand the Explorer normalizer's explicit handling for arrays, objects, refs, all-of/one-of, parcelable, unit, primitive constraints, schema/deprecation, response, and components into SDK nodes. Enforce depth/node/text budgets before allocating unbounded output; emit explicit `Truncated`, never partial silent output. Unknown AndroidX types must be `Unsupported(path, category)`, not an exception or display string.

### Test files (test, transform and request-response)

**Primary analogs:** [CatalogRepositoryTest.kt](/Users/lxing/Projects/Functions/explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogRepositoryTest.kt:18), [MetadataNormalizerTest.kt](/Users/lxing/Projects/Functions/explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt:28), and [AppFunctionDataResultDecoderTest.kt](/Users/lxing/Projects/Functions/explorer/src/test/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoderTest.kt:9).

**Copy focused value assertions and in-test fakes:**

```kotlin
@Test(expected = CancellationException::class)
fun cancellationPropagatesInsteadOfBecomingAPlatformFailure() = runTest {
    Fixture(searchFailure = CancellationException("superseded")).repository.load()
}

private class FakeAppFunctionGateway(...) : AppFunctionGateway {
    override suspend fun searchCatalog(): CatalogSearchResult { ... }
}
```

API-module tests stay plain JVM and exercise serialization, invalid package validation, immutable selection, stale revalidation, duplicate rejection, canonical order/fingerprint stability, and bounded node/text/cycle markers. Android-module tests fake the internal gateway to prove scoped one-shot discovery, empty-success versus unavailable distinction, partial acceptance/rejections, exception redaction, and cancellation propagation.

For Android compatibility, use the existing Robolectric convention:

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDiscoveryClientTest
```

Add a separate API-37 guarded-path test (or injectable scope-reader fake) that proves platform scope is used only on 37+; the API-36 test must prove no API-37 call is attempted and that results are `Unknown`/unselectable. Do not treat Robolectric fakes as privileged-system integration proof; installed privileged-host proof is deferred.

## Shared Patterns

### Preview/framework isolation

**Source:** [AppFunctionGateway.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt:59)

AndroidX alpha imports are restricted to one narrow adapter; all callers consume inert Kotlin models. Phase 12 keeps the same principle but strengthens it: AndroidX and Android framework types must not cross from `agent-sdk-android` into `agent-sdk-api` public ABI.

### Cancellation and expected failures

**Sources:** [AppFunctionGateway.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt:70), [CatalogRepository.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogRepository.kt:45).

Always rethrow `CancellationException`. Convert expected availability/visibility/package/malformed-metadata conditions into sealed serializable values. Bound developer messages and do not pass provider exception text, extras, stack traces, retry advice, or raw platform categories through the public API.

### Determinism and loss-aware normalization

**Source:** [MetadataNormalizer.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt:99), [AppFunctionDataResultDecoder.kt](/Users/lxing/Projects/Functions/explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoder.kt:8).

```kotlin
private val maxDepth: Int = 10
private val maxNodes: Int = 256
...
if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
if (depth > maxDepth) return RawInvocationValue.UnsupportedValue("result depth limit reached")
```

Retain the bounded traversal idea, but use explicit portable `Cycle`/`Truncated` nodes and planner-chosen documented budgets. Canonical function identity controls function ordering; sort maps and sets before serialization/fingerprinting.

### Independence guard

**Source:** [ExplorerIndependenceTest.kt](/Users/lxing/Projects/Functions/explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt:48).

Copy the boundary-test approach for the new modules: scan module build scripts for forbidden `project(":explorer")`, `project(":app")`, and `project(":explorer-smoke-provider")` dependencies; scan `agent-sdk-api` sources to prohibit `android.`, `androidx.`, and Explorer/Todo imports. This is the closest existing enforcement of a module-independence promise.

## No Analog Found

| File/capability | Role | Data Flow | Reason / planner direction |
|---|---|---|---|
| `CanonicalFingerprint.kt` | utility | transform | No existing canonical byte encoder or SHA-256 model fingerprint. Build a narrowly scoped internal pure-Kotlin encoder with golden tests. |
| API-37 platform scope reader | gateway | request-response | Explorer's alpha10 gateway does not inspect per-function scope. Isolate runtime-guarded platform calls behind an injectable internal port and test API 36/37 separately. |
| Serializable public SDK node algebra | model | transform | Explorer models are display-oriented/non-serializable flattened rows. Implement from Phase 12 contract, borrowing only immutable/sealed style and normalizer traversal. |

## Metadata

**Analog search scope:** root Gradle configuration; `explorer` build, catalog, platform, invocation, and unit-test sources  
**Files scanned:** 20  
**Pattern extraction date:** 2026-07-29
