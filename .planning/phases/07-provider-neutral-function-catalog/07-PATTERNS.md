# Phase 7: Provider-Neutral Function Catalog - Pattern Map

**Mapped:** 2026-07-24
**Files analyzed:** 17 new/modified files
**Analogs found:** 16 / 17

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` | route / config | event-driven | same file, lines 17-49 | exact modification seam |
| `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` | service / gateway | request-response | same file, lines 18-61 | exact modification seam |
| `explorer/src/main/java/io/github/ole/funcexplorer/platform/ApplicationIdentityGateway.kt` | service / gateway | request-response | `platform/AndroidIdentityGateway.kt`, lines 24-64 | exact role/data-flow |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt` | model | transform | `readiness/ReadinessModels.kt`, lines 5-50 | exact role |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt` | utility | transform | none; use `07-RESEARCH.md` metadata patterns | no close analog |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogRepository.kt` | service | request-response + transform | `platform/ReadinessRepository.kt`, lines 9-107, 128-213 | exact role/data-flow |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogReducer.kt` | utility | transform | `smoke/SmokeStateMachine.kt`, lines 40-58, 74-93 | partial role-match |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogViewModel.kt` | store / ViewModel | event-driven | `readiness/ReadinessViewModel.kt`, lines 41-101 | exact role/data-flow |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogScreen.kt` | component | event-driven | `readiness/ReadinessScreen.kt`, lines 57-188, 304-371 | exact role/data-flow |
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/FunctionDetailScreen.kt` | component | event-driven | `readiness/ReadinessScreen.kt`, lines 71-188, 365-371 | role-match |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt` | test | transform | `smoke/SmokeStateMachineTest.kt`, lines 18-113, 156-168 | test-structure only |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogRepositoryTest.kt` | test | request-response | `platform/ReadinessRepositoryTest.kt`, lines 16-18, 19-187, 215-303 | exact role/data-flow |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogReducerTest.kt` | test | transform | `smoke/SmokeStateMachineTest.kt`, lines 18-58, 75-113 | role-match |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogViewModelTest.kt` | test | event-driven | `readiness/ReadinessViewModelTest.kt`, lines 25-115 | exact role/data-flow |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogScreenTest.kt` | test | event-driven | `readiness/ReadinessScreenTest.kt`, lines 31-131, 199-244, plus `platform/ReadinessRepositoryTest.kt`, lines 12-18 for Robolectric | exact role/data-flow |
| `explorer/src/test/java/io/github/ole/funcexplorer/catalog/FunctionDetailScreenTest.kt` | test | event-driven | `readiness/ReadinessScreenTest.kt`, lines 31-34, 89-131, 199-210, plus `platform/ReadinessRepositoryTest.kt`, lines 12-18 for Robolectric | role-match |
| `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt` | test | file-I/O / source contract | same file, lines 57-67, 95-120, 140-148 | exact modification seam |

## Pattern Assignments

### `MainActivity.kt` (route/config, event-driven)

**Analog:** existing `MainActivity.kt`

**Constructor/factory wiring** (lines 17-49):

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val readinessViewModel: ReadinessViewModel = viewModel(
                factory = ReadinessViewModelFactory(this),
            )
            ExplorerTheme {
                ReadinessScreen(viewModel = readinessViewModel)
            }
        }
    }
}

private class ReadinessViewModelFactory(
    activity: ComponentActivity,
) : ViewModelProvider.Factory {
    private val appFunctionGateway =
        AndroidXAppFunctionGateway(activity.applicationContext)
    private val repository = ReadinessRepository(
        identityGateway = PackageManagerAndroidIdentityGateway(activity.applicationContext),
        appFunctionGateway = appFunctionGateway,
    )
```

Copy the lightweight activity-owned factory style. Construct one shared
`AndroidXAppFunctionGateway`, the application-identity gateway, repository, and
catalog ViewModel without adding DI. Add a small activity-owned sealed route
(`Catalog` / `Detail(FunctionKey)`) and pass only `FunctionKey`; do not pass
AndroidX metadata. Preserve the existing readiness gate before catalog
navigation.

---

### `platform/AppFunctionGateway.kt` (service/gateway, request-response)

**Analog:** existing `AppFunctionGateway.kt`

**Preview-API isolation and search pattern** (lines 18-35, 40-55):

```kotlin
interface AppFunctionGateway {
    fun isSupported(): Boolean

    suspend fun hasTargetMetadata(
        packageName: String,
        functionIdentifier: String,
    ): Boolean
}

/**
 * Contains the preview AndroidX App Functions surface so it cannot leak into readiness or UI code.
 */
class AndroidXAppFunctionGateway(context: Context) : AppFunctionGateway, SmokeDispatcher {
    override suspend fun hasTargetMetadata(
        packageName: String,
        functionIdentifier: String,
    ): Boolean {
        val searchSpec = AppFunctionSearchSpec(/* targeted filters */)
        return requireManager().searchAppFunctions(searchSpec).any {
            it.packageName == packageName && it.id == functionIdentifier
        }
    }
}
```

Extend this interface/class instead of creating a second platform client. The
catalog method must call `searchAppFunctions(AppFunctionSearchSpec())` once
with the no-argument spec. Return a gateway-owned raw/transport shape suitable
for `MetadataNormalizer`; AndroidX metadata must not reach Compose.

**Support guard** (lines 35-38, 89-90):

```kotlin
private val manager = AppFunctionManager.getInstance(context.applicationContext)

override fun isSupported(): Boolean = manager != null

private fun requireManager(): AppFunctionManager =
    checkNotNull(manager) { "App Functions support was not established." }
```

Retain this fail-closed manager check. Do not add `observeAppFunctions`, N+1
enabled queries, execution methods, provider package exceptions, or API-37-only
platform imports.

---

### `platform/ApplicationIdentityGateway.kt` (service/gateway, request-response)

**Analog:** `platform/AndroidIdentityGateway.kt`

**Interface plus application-context implementation** (lines 24-36):

```kotlin
interface AndroidIdentityGateway {
    fun identity(): DeviceIdentity
    fun hasExecutionPermission(): Boolean
    fun visibleAppFunctionServicePackages(): Set<String>
}

class PackageManagerAndroidIdentityGateway(context: Context) : AndroidIdentityGateway {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
```

Create a narrow `ApplicationIdentityGateway` that resolves a label from a
package name. Keep package name authoritative and fall back to it if
`PackageManager` lookup fails.

**Bounded PackageManager failure** (lines 55-64):

```kotlin
override fun canQueryPackage(packageName: String): FixtureVisibility = try {
    if (packageManager.canPackageQuery(appContext.packageName, packageName)) {
        FixtureVisibility.VISIBLE
    } else {
        FixtureVisibility.NOT_FOUND_OR_FILTERED
    }
} catch (_: PackageManager.NameNotFoundException) {
    FixtureVisibility.NOT_FOUND_OR_FILTERED
}
```

Follow the same bounded catch policy: do not surface raw exception text and do
not turn labels into identity.

---

### `catalog/CatalogModels.kt` (model, transform)

**Analog:** `readiness/ReadinessModels.kt`

**Closed enums, immutable records, and constructor invariants** (lines 5-50):

```kotlin
enum class ProbeFailure {
    UNSUPPORTED,
    PERMISSION_DENIED,
    NO_VISIBLE_SERVICES,
    PLATFORM_ERROR,
}

data class ReadinessProbe(
    val stage: ReadinessStage,
    val status: ProbeStatus,
    val evidence: String,
    val remediation: String = "",
    val failure: ProbeFailure? = null,
)

data class ReadinessSnapshot(
    val identity: DeviceIdentity,
    val probes: List<ReadinessProbe>,
) {
    init {
        require(probes.map(ReadinessProbe::stage) == ReadinessStage.entries)
    }
}
```

Use immutable data/value/sealed types for `FunctionKey(packageName,
functionId)`, applications, normalized functions, schema rows, snapshot,
bounded failure, and diff. Put deterministic invariants in constructors where
useful. Include all advertised fields and `isEnabled` in equality so an
enabled-only or label-only change counts as updated.

---

### `catalog/MetadataNormalizer.kt` (utility, transform)

**Analog:** no close codebase analog.

Use the concrete algorithms in `07-RESEARCH.md`, especially “Explorer-Owned
Schema Tree” and “Metadata Path Emission.” This is the only new file that
should import AndroidX metadata types besides the platform boundary.

Required normalization pattern:

```kotlin
data class SchemaRow(
    val path: String,
    val type: String,
    val required: Boolean?,
    val nullable: Boolean,
    val description: AdvertisedText,
    val depth: Int,
    val note: String? = null,
)

fun objectRows(path: String, type: AppFunctionObjectTypeMetadata, depth: Int) =
    type.properties.toSortedMap().flatMap { (name, child) ->
        rows(
            path = "$path.$name",
            type = child,
            required = name in type.required,
            depth = depth + 1,
        )
    }
```

Cover Unit, Boolean, Bytes, Int/enum, Long, Float, Double, String/enum,
Array, Object, Reference, AllOf, OneOf, Parcelable, and an unknown fallback.
Sort object map keys, preserve parameter order, carry explicit paths, resolve
components with a visited-reference stack, and emit a cycle row instead of
recursing forever. Convert absent values to `AdvertisedText.NotAdvertised`.
Always normalize scope to not advertised for alpha10; never infer it.

---

### `catalog/CatalogRepository.kt` (service, request-response + transform)

**Analog:** `platform/ReadinessRepository.kt`

**Ordered fail-closed orchestration** (lines 9-27, 29-57):

```kotlin
class ReadinessRepository(
    private val identityGateway: AndroidIdentityGateway,
    private val appFunctionGateway: AppFunctionGateway,
) {
    suspend fun refresh(): ReadinessSnapshot {
        var identity = identityGateway.identity()
        val probes = mutableListOf<ReadinessProbe>()

        val supported = probe(
            stage = ReadinessStage.SUPPORT,
            passed = { appFunctionGateway.isSupported() },
            failed = ProbeFailure.UNSUPPORTED,
            /* bounded evidence/remediation */
        )
        probes += supported
        if (!supported.passed) return blockedSnapshot(identity, probes, supported.stage)
```

Catalog loading must first preserve the verified readiness/prerequisite
boundary, then perform one unfiltered gateway search, resolve each distinct
package label once, normalize, group, and sort. Do not re-run targeted
fixture-specific probes per returned function.

**Bounded exception handling** (lines 141-153, 203-213):

```kotlin
private suspend fun probeSuspend(/* ... */): ReadinessProbe = try {
    result(stage, passed(), passedEvidence, failed, failedEvidence, remediation)
} catch (_: Exception) {
    platformError(stage, exceptionEvidence, remediation)
}

private fun platformError(/* ... */): ReadinessProbe = ReadinessProbe(
    status = ProbeStatus.FAILED,
    failure = ProbeFailure.PLATFORM_ERROR,
    evidence = evidence,
    remediation = remediation,
)
```

Map search/prerequisite failures to the closed catalog categories
`PERMISSION`, `VISIBILITY`, `STALE_METADATA`, and `PLATFORM_ERROR`, with stable
remediation. Preserve coroutine cancellation; never expose raw exception or
provider metadata text in evidence/logs. A successful empty search is a valid
empty snapshot, not a visibility failure.

---

### `catalog/CatalogReducer.kt` (utility, transform)

**Analog:** `smoke/SmokeStateMachine.kt` for closed-state discipline only.

**Closed state and compare/replace style** (lines 40-58, 74-81):

```kotlin
sealed interface SmokeState {
    data object Blocked : SmokeState
    data object Ready : SmokeState
    data class Failed(
        val stage: SmokeStage,
        val category: SmokeFailure,
    ) : SmokeState
}

fun updateReadiness(isReady: Boolean) {
    val replacement = if (isReady) SmokeState.Ready else SmokeState.Blocked
    mutableState.compareAndSet(current, replacement)
}
```

Keep reducer operations pure and gateway-free:

- trim only query edges, then literal `contains(ignoreCase = true)` across
  label/package/id/description;
- hide groups with no matching functions and force matching groups expanded;
- derive empty and no-match from a successful snapshot rather than encoding
  either as failure;
- diff by `FunctionKey`, using complete immutable normalized equality;
- return no change summary for a zero diff.

The filter/diff algorithms in `07-RESEARCH.md` are the primary implementation
authority; the smoke analog only supplies closed-state conventions.

---

### `catalog/CatalogViewModel.kt` (store/ViewModel, event-driven)

**Analog:** `readiness/ReadinessViewModel.kt`

**Injectable suspend seam, immutable `StateFlow`, automatic first load**
(lines 48-73):

```kotlin
class ReadinessViewModel(
    private val refreshSnapshot: suspend () -> ReadinessSnapshot,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    constructor(
        repository: ReadinessRepository,
        workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(repository::refresh, workerDispatcher)

    private val mutableUiState = MutableStateFlow(ReadinessUiState())
    val uiState: StateFlow<ReadinessUiState> = mutableUiState.asStateFlow()
    private var refreshJob: Job? = null

    init {
        refresh()
    }
}
```

Copy this seam so unit tests inject a suspend loader and test dispatcher.
Initial construction loads once. Query, collapse, and detail lookup must be
local state changes and never call the repository.

**Cancellation and atomic success** (lines 75-100):

```kotlin
fun refresh() {
    refreshJob?.cancel()
    mutableUiState.value = mutableUiState.value.copy(
        isRefreshing = true,
        errorMessage = null,
    )
    refreshJob = viewModelScope.launch(workerDispatcher) {
        try {
            val snapshot = refreshSnapshot()
            mutableUiState.value = snapshot.toPresentation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutableUiState.value = /* bounded failure */
        }
    }
}
```

Adapt the failure branch: initial failure becomes `Failed`; refresh failure
from `Ready` retains the last snapshot and sets `staleFailure`. During manual
refresh retain all rows/query and only toggle the indicator. On success,
atomically install the new snapshot before its diff summary. If the selected
detail key disappears, expose a bounded not-present detail state.

---

### `catalog/CatalogScreen.kt` (component, event-driven)

**Analog:** `readiness/ReadinessScreen.kt`

**Stateful adapter over a stateless screen** (lines 57-79):

```kotlin
@Composable
fun ReadinessScreen(viewModel: ReadinessViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReadinessScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        /* event callbacks */
    )
}
```

Use the same split: lifecycle collection in a thin adapter; fixture-friendly
stateless composable receives immutable state and callbacks.

**Scaffold, refresh, stable lazy keys** (lines 80-105, 127-132):

```kotlin
Scaffold(
    topBar = {
        TopAppBar(
            title = { Text(text = "App Functions Explorer") },
            actions = {
                TextButton(onClick = onRefresh) {
                    Text(if (uiState.isRefreshing) "Checking…" else "Refresh")
                }
            },
        )
    },
) { scaffoldPadding ->
    LazyColumn(/* padded, scrollable content */) {
        items(
            items = uiState.cards,
            key = ReadinessCardPresentation::id,
        ) { card -> ReadinessCard(card) }
    }
}
```

Reuse this visual language for search, stale/error/empty/no-match surfaces, app
groups, and function rows. Use package name for app-group keys and
`FunctionKey` for row keys. Keep every row clickable, give enabled status a
semantic `stateDescription`, and keep 48dp minimum actions.

**Semantic card pattern** (lines 304-319):

```kotlin
Card(
    modifier = Modifier
        .fillMaxWidth()
        .testTag(cardTag(card.id))
        .semantics { stateDescription = card.statusLabel },
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { /* plain text evidence */ }
}
```

Render provider metadata as inert plain/selectable text; do not linkify or
interpret it. A stale banner must not hide or disable browsing of the last good
snapshot.

---

### `catalog/FunctionDetailScreen.kt` (component, event-driven)

**Analog:** `readiness/ReadinessScreen.kt` (role match; no Phase 6 detail route).

Reuse the same `Scaffold`/`TopAppBar`/scrolling list structure from lines
71-188 and the small label/value section from lines 365-371:

```kotlin
@Composable
private fun EvidenceSection(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
```

Add a top-app-bar back action plus `BackHandler`. Resolve content from the
current snapshot by `FunctionKey`. Order summary, identity/status, parameters,
response schema, then scope/deprecation. Keep every expected section visible;
render absent fields as `Not advertised`. Use flattened normalized
`SchemaRow.depth` for hierarchy. Make deprecation prominent. Provide no form,
review, or execution action.

---

### `MetadataNormalizerTest.kt` (test, transform)

**Analog:** `smoke/SmokeStateMachineTest.kt` for pure fixture/assertion style;
the required metadata matrix comes from `07-RESEARCH.md`.

**Direct construction and exact result assertions** (lines 18-33):

```kotlin
@Test
fun readyOpensOneFrozenReviewMatchingTheIndependentFixtureContract() =
    runTest(dispatcher) {
        val gateway = CountingGateway()
        val machine = SmokeStateMachine(gateway)

        machine.updateReadiness(isReady = true)
        val review = machine.openReview()

        assertEquals(expected, review)
    }
```

Construct alpha10 metadata fixtures directly and assert complete normalized
rows/equality. Cover every concrete type, absent values, property sorting,
paths, required/optional/nullability, known/unknown/cyclic references,
allOf/oneOf, enum values, and future-type fallback. Do not require a device or
real platform index.

---

### `CatalogRepositoryTest.kt` (test, request-response)

**Analog:** `platform/ReadinessRepositoryTest.kt`

**API-36 Robolectric test convention** (lines 12-18):

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadinessRepositoryTest
```

**Configurable fake gateways and call-order evidence** (lines 215-223,
261-301):

```kotlin
private class Fixture(
    identity: FakeIdentityGateway = FakeIdentityGateway(),
    appFunction: FakeAppFunctionGateway = FakeAppFunctionGateway(),
) {
    val calls = mutableListOf<String>()
    val identity = identity.also { it.calls = calls }
    val appFunction = appFunction.also { it.calls = calls }
    val repository = ReadinessRepository(this.identity, this.appFunction)
}

private class FakeAppFunctionGateway(/* outcomes/failures */) : AppFunctionGateway {
    var metadataCalls = 0
    override suspend fun hasTargetMetadata(/* ... */): Boolean {
        metadataCalls++
        metadataFailure?.let { throw it }
        return targetMetadataPresent
    }
}
```

Use fakes that record search count/spec and label lookup count/package.
Assert one no-filter search, one label resolution per distinct package,
label/package/function ordering, package fallback, stable keys, valid empty
snapshot, prerequisite short-circuiting, and closed failure mappings.

**No raw exception leakage** (lines 153-168):

```kotlin
val secret = "provider said token=raw-secret"
val snapshot = fixture.repository.refresh()
assertFalse(failed.evidence.contains(secret))
assertFalse(failed.remediation.contains(secret))
```

Repeat this for every bounded catalog failure category.

---

### `CatalogReducerTest.kt` (test, transform)

**Analog:** `smoke/SmokeStateMachineTest.kt`

Copy direct, exhaustive transition assertions such as lines 36-58 and 75-113:

```kotlin
val first = async { machine.authorize(review.token) }
testScheduler.runCurrent()
assertEquals(expectedIntermediateState, machine.state.value)
assertEquals(expectedTerminalState, machine.state.value)
```

The catalog reducer itself is synchronous, so prefer table-driven exact
assertions without coroutines. Cover blank/edge whitespace, mixed case,
regex metacharacters as literals, preserved internal whitespace, all four
fields, hidden groups, forced expansion, no-match vs true empty, and diff cases
for add/remove/metadata update/enabled-only update/label update/no change.

---

### `CatalogViewModelTest.kt` (test, event-driven)

**Analog:** `readiness/ReadinessViewModelTest.kt`

**Main dispatcher lifecycle** (lines 25-37):

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class ReadinessViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }
}
```

**Preserve content during refresh** (lines 76-99):

```kotlin
val snapshots = ArrayDeque(listOf(firstSnapshot, secondSnapshot))
val viewModel = ReadinessViewModel(
    refreshSnapshot = { snapshots.removeFirst() },
    workerDispatcher = dispatcher,
)
testScheduler.runCurrent()
val oldCards = viewModel.uiState.value.cards

viewModel.refresh()

assertTrue(viewModel.uiState.value.isRefreshing)
assertEquals(oldCards, viewModel.uiState.value.cards)
testScheduler.runCurrent()
assertFalse(viewModel.uiState.value.isRefreshing)
```

Adapt to assert automatic load exactly once, explicit refresh only, query
changes causing zero gateway calls, atomic replacement and diff, success to
empty, stale retention on refresh failure, categorized initial failures,
cancellation/replacement, collapsed-group behavior, and removed detail key.

---

### `CatalogScreenTest.kt` (test, event-driven)

**Analog:** `readiness/ReadinessScreenTest.kt` for Compose fixtures and semantics, plus `platform/ReadinessRepositoryTest.kt` lines 12-18 for the API-36 Robolectric runner/configuration.

**Stateless fixture mounting** (lines 31-34, 199-210):

```kotlin
@RunWith(AndroidJUnit4::class)
class ReadinessScreenTest {
    @get:Rule val composeRule = createComposeRule()

    private fun setContent(state: ReadinessUiState) {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                ReadinessScreen(uiState = state, /* callbacks */)
            }
        }
    }
}
```

**Accessibility and large-font reachability** (lines 89-113):

```kotlin
CompositionLocalProvider(
    LocalDensity provides Density(density.density, fontScale = 2f),
) {
    ExplorerTheme(dynamicColor = false) { /* screen */ }
}
composeRule.onNodeWithTag(lastItemTag)
    .performScrollTo()
    .assertIsDisplayed()
```

Cover initially expanded groups, manual collapse, filtering/forced expansion,
literal zero-match state and Clear, true empty, all failure categories, stale
rows plus Retry, refresh indicator, enabled/disabled semantics, full-row
navigation callback, diff summary, duplicate labels with visible packages,
large font, and landscape reachability.

---

### `FunctionDetailScreenTest.kt` (test, event-driven)

**Analog:** `readiness/ReadinessScreenTest.kt` for Compose fixtures and semantics, plus `platform/ReadinessRepositoryTest.kt` lines 12-18 for the API-36 Robolectric runner/configuration.

Reuse the same compose rule, stateless fixture helper, light/dark loop (lines
115-131), and large-font scroll technique (lines 89-113). Assert section order,
owning app/package identity, enabled badge semantics, hierarchical
path/type/required/nullability rows, `Not advertised` placeholders, prominent
deprecation, back callback/system back, and bounded removed-function state.
Assert that no form, review, authorization, or execution action exists.

---

### `ExplorerIndependenceTest.kt` (test, file-I/O/source contract)

**Analog:** same file.

**Module-wide source scan** (lines 95-120):

```kotlin
private fun assertIndependentModule(moduleRoot: Path, allowedPackageRoot: String) {
    val buildFile = moduleRoot.resolve("build.gradle.kts").readText()
    assertForbidden(buildFile, PROJECT_DEPENDENCY, moduleRoot.resolve("build.gradle.kts"))

    Files.walk(moduleRoot.resolve("src/main/java")).use { paths ->
        paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
            .forEach { sourceFile ->
                val source = sourceFile.readText()
                assertForbidden(source, TODO_PACKAGE, sourceFile)
                assertForbidden(source, TODO_IDENTIFIER, sourceFile)
            }
    }
}
```

Extend this source contract to explicitly reject `QUERY_ALL_PACKAGES` in the
manifest/new catalog sources and provider-specific package/function literals.
Keep the existing checks for Todo imports/identifiers and `:app` dependency.
Do not reject the independent Phase 6 smoke-provider fixture already allowed
by the module boundary.

## Shared Patterns

### Provider-Neutral Boundary

**Sources:** `AppFunctionGateway.kt` lines 18-35;
`ExplorerIndependenceTest.kt` lines 57-67, 95-120.

**Apply to:** gateway, normalizer, repository, all catalog presentation/tests.

- AndroidX preview types stop at gateway/normalizer.
- Presentation uses only Explorer-owned immutable models.
- Stable identity is `(packageName, functionId)`; app label is display data.
- No Todo dependency, DTO, package identifier, provider exception, or hidden
  execution route.

### Scoped Visibility and Fail-Closed Preconditions

**Sources:** `AndroidManifest.xml` lines 3-9;
`ReadinessRepository.kt` lines 17-102.

```xml
<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />
<queries>
    <intent>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent>
</queries>
```

**Apply to:** repository, activity gating, independence test.

Preserve this exact scoped query policy. Never add `QUERY_ALL_PACKAGES`.
Permission, visibility, stale-metadata, and platform failures remain typed and
must not become a successful empty catalog.

### Bounded Error Handling

**Sources:** `ReadinessRepository.kt` lines 141-153, 203-213;
`ReadinessRepositoryTest.kt` lines 153-168.

```kotlin
try {
    operation()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    CatalogFailure.PLATFORM_ERROR // stable evidence/remediation, no raw text
}
```

**Apply to:** gateway/repository/ViewModel. Never log or render raw exception
messages or raw provider text as remediation.

### Immutable State and Explicit Refresh

**Sources:** `ReadinessViewModel.kt` lines 41-101;
`ReadinessViewModelTest.kt` lines 76-115.

**Apply to:** reducer and ViewModel. Use immutable `StateFlow`; initial load
runs once; later loads only from Refresh/Retry. Cancel superseded jobs, rethrow
`CancellationException`, preserve a last-good snapshot during refresh, and
replace it atomically only on success.

### Stateless Compose and Stable Semantics

**Sources:** `ReadinessScreen.kt` lines 57-188, 304-371;
`ReadinessScreenTest.kt` lines 31-131, 199-244.

**Apply to:** both screens/tests. Keep lifecycle collection in the adapter,
render from immutable fixtures, use stable lazy keys/test tags/state
descriptions, 48dp actions, scrollable content, and large-font coverage.

### Installed-Behavior Authority

Local source inspection and host tests can validate mappings, state
transitions, rendering contracts, and source independence. They cannot prove
installed AppSearch indexing, package visibility, permission grants, or live
enabled state. Any AOSP, emulator, device, ADB, or installed-behavior
verification must pause for direct user approval before each individual step.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt` | utility | transform | Phase 6 has no recursive AndroidX metadata/schema normalization; use the concrete alpha10 type/path/cycle patterns in `07-RESEARCH.md`. |

## Metadata

**Analog search scope:** `explorer/src/main`, `explorer/src/test`,
`explorer/src/androidTest`, Phase 7 context/research/validation

**Files scanned:** 16 existing Explorer source/test/manifest files, plus all
Phase 7 inputs

**Primary analog set:** `AppFunctionGateway.kt`,
`AndroidIdentityGateway.kt`, `ReadinessRepository.kt`,
`ReadinessModels.kt`, `ReadinessViewModel.kt`, `ReadinessScreen.kt`,
`SmokeStateMachine.kt`, and their focused Phase 6 tests

**Pattern extraction date:** 2026-07-24

**Verification performed:** local source inspection only; no ADB, SSH,
emulator/device, AOSP, or installed-behavior verification
