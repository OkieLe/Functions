# Phase 6: Authorized Explorer Foundation - Pattern Map

**Mapped:** 2026-07-23
**Files analyzed:** 28 new/modified file targets
**Analogs found:** 22 / 28

## Independence Boundary

`:explorer` and `:explorer-smoke-provider` are independent applications. They may copy repository conventions, but neither may declare `implementation(project(":app"))`, import `io.github.ole.todo.*`, read Todo resources, or use Functions Todo as the smoke target. The only intentional cross-module knowledge is the fixed smoke fixture contract duplicated or shared without a Gradle project dependency.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `settings.gradle.kts` | config | batch | Existing `settings.gradle.kts` | exact modification |
| `.gitignore` | config | file-I/O | Existing `.gitignore` | exact modification |
| `explorer/build.gradle.kts` | config | batch + file-I/O | `app/build.gradle.kts` | role-match |
| `explorer/src/main/AndroidManifest.xml` | config | request-response | `app/src/main/AndroidManifest.xml` | role-match |
| `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` | component | event-driven | `app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt` | flow-match |
| `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` | service | request-response | No production caller exists; use `06-RESEARCH.md` Pattern 3 | none |
| `explorer/src/main/java/io/github/ole/funcexplorer/platform/AndroidIdentityGateway.kt` | service | request-response | `scripts/verify-installed-phase5.sh` | flow-match |
| `explorer/src/main/java/io/github/ole/funcexplorer/platform/ReadinessRepository.kt` | service | request-response + transform | `app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt` | partial |
| `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessModels.kt` | model | transform | `app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt` | role-match |
| `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt` | store | event-driven | `app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt` | exact |
| `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt` | component | event-driven | `app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt` | exact |
| `explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeContract.kt` | model | request-response | `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` constants/entry-point shape | partial |
| `explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeStateMachine.kt` | store | event-driven + request-response | No exactly-once authorization state machine exists | none |
| `explorer/src/main/res/**` | config | static | Existing `app/src/main/res/**` and Material usage in `DiagnosticsScreen.kt` | role-match |
| `explorer/src/test/.../ReadinessRepositoryTest.kt` | test | request-response | `app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt` | role-match |
| `explorer/src/test/.../SmokeStateMachineTest.kt` | test | event-driven | `app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt` | partial |
| `explorer/src/test/.../ExplorerIndependenceTest.kt` | test | batch | No dependency/source-boundary test exists | none |
| `explorer/src/androidTest/.../ReadinessScreenTest.kt` | test | event-driven | `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` | exact |
| `explorer-smoke-provider/build.gradle.kts` | config | batch | `app/build.gradle.kts` | role-match |
| `explorer-smoke-provider/src/main/AndroidManifest.xml` | config | request-response | `app/src/main/AndroidManifest.xml` | exact |
| `explorer-smoke-provider/src/main/java/.../SmokeAppFunctionService.kt` | service | request-response | `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` | exact |
| `explorer-smoke-provider/src/test/.../SmokeProviderContractTest.kt` | test | request-response | `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt` | exact |
| `aosp/packages/apps/funcexplorer/Android.bp` | config | batch | No Soong files exist; use `06-RESEARCH.md` Pattern 6 | none |
| `aosp/packages/apps/funcexplorer/funcexplorer-product.mk` | config | batch | No product fragment exists; use `06-RESEARCH.md` Pattern 6 | none |
| `aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml` | config | request-response | No privileged allowlist exists; use `06-RESEARCH.md` Pattern 6 | none |
| `aosp/packages/apps/funcexplorer/README.md` and `prebuilt/.gitignore`/README | docs/config | file-I/O | Root `.gitignore` plus validation-script evidence language | partial |
| `scripts/validate-phase6-aosp-bundle.sh` | test/utility | batch + file-I/O | `scripts/verify-installed-phase5.sh` | role-match |
| `scripts/verify-installed-phase6.sh` | test/utility | request-response + batch | `scripts/verify-installed-phase5.sh` | exact |

## Pattern Assignments

### Gradle registration and module build files

**Applies to:** `settings.gradle.kts`, `explorer/build.gradle.kts`, `explorer-smoke-provider/build.gradle.kts`

**Analogs:** `settings.gradle.kts`, `app/build.gradle.kts`

**Repository/module registration** (`settings.gradle.kts` lines 9-18):

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FunctionsTodo"
include(":app")
```

Extend the final include list with `":explorer"` and `":explorer-smoke-provider"`; do not add any inter-module dependency.

**Android application baseline** (`app/build.gradle.kts` lines 1-32):

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.ole.todo"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.ole.todo"
        minSdk = 36
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}
```

Use namespace/application ID `io.github.ole.funcexplorer` for Explorer. The fixture must use a distinct package. Explorer needs Compose and `implementation(libs.appfunctions)` but no KSP unless another generated feature requires it. The fixture needs `alias(libs.plugins.ksp)`, `implementation(libs.appfunctions)`, `ksp(libs.appfunctions.compiler)`, and `kspTest(libs.appfunctions.compiler)`.

**Catalog-backed dependencies** (`app/build.gradle.kts` lines 51-61, 70-89):

```kotlin
implementation(libs.activity.compose)
implementation(libs.compose.foundation)
implementation(libs.compose.ui)
implementation(libs.compose.ui.tooling.preview)
implementation(libs.material3)
implementation(libs.lifecycle.runtime.ktx)
implementation(libs.lifecycle.runtime.compose)
implementation(libs.lifecycle.viewmodel.compose)
implementation(libs.coroutines.android)
implementation(libs.appfunctions)

testImplementation(libs.junit)
testImplementation(libs.robolectric)
testImplementation(libs.androidx.test.core.ktx)
testImplementation(libs.coroutines.test)
androidTestImplementation(libs.compose.ui.test.junit4)
debugImplementation(libs.compose.ui.tooling)
debugImplementation(libs.compose.ui.test.manifest)
```

Do not copy Room or Todo-only dependencies. Implement `stageAospPrebuilts` in Explorer's build file as a generated-output task depending on both release assemblies; stable destination names must match `Android.bp`.

---

### Explorer manifest and fixture manifest

**Analog:** `app/src/main/AndroidManifest.xml`

**Launcher convention** (lines 3-19):

```xml
<application
    android:icon="@mipmap/ic_launcher"
    android:label="Todo - AI"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:supportsRtl="true">
    <activity
        android:name=".ui.MainActivity"
        android:exported="true"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
</application>
```

Explorer copies the launcher shape with its own label, icon, package, and activity. Add only:

```xml
<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />
<queries>
    <intent>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent>
</queries>
```

Never add `QUERY_ALL_PACKAGES`.

**Generated provider service contract** (`app/src/main/AndroidManifest.xml` lines 20-33):

```xml
<service
    android:name=".appfunctions.TodoAppFunctionService"
    android:exported="true"
    android:permission="android.permission.BIND_APP_FUNCTION_SERVICE">
    <property
        android:name="android.app.appfunctions.schema"
        android:value="app_functions_schema.xsd" />
    <property
        android:name="android.app.appfunctions.v2"
        android:value="todo_app_functions.xml" />
    <intent-filter>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent-filter>
</service>
```

The smoke provider must preserve exported/protected/action semantics with its generated class and metadata file. Explorer itself must not expose an App Function service.

---

### `SmokeAppFunctionService.kt`

**Analog:** `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt`

**Imports and entry point** (lines 3-9, 19-23):

```kotlin
import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService()
```

Copy only this alpha10 entry-point shape. The fixture body is a non-suspending or suspending zero-argument function returning one constant marker and doing no I/O, persistence, logging, permission work, or Todo access:

```kotlin
@AppFunction
@AppFunctionInstruction("Returns a constant marker without reading or changing device data.")
fun proveCrossPackageExecution(): String = SmokeContract.EXPECTED_RESULT
```

Do not copy the Todo application's `TodoApplication`, repositories, coordinator, or exception mapping.

---

### `ReadinessModels.kt`, `ReadinessRepository.kt`, and `ReadinessViewModel.kt`

**Analog:** `app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt`

**Immutable presentation models** (lines 24-52):

```kotlin
data class DiagnosticsUiState(
    val invocations: List<InvocationPresentation> = emptyList(),
)

data class InvocationStatusPresentation(
    val label: String,
    val icon: String,
    val role: InvocationStatusRole,
)

enum class InvocationStatusRole {
    SUCCESS,
    FAILURE,
}
```

Define Explorer-owned sealed/enumerated probe statuses and immutable evidence/remediation strings. App Functions preview types must end at `AppFunctionGateway`; do not expose them to models, ViewModel, or Compose.

**StateFlow/ViewModel convention** (lines 131-153):

```kotlin
class DiagnosticsViewModel(
    repository: InvocationHistoryRepository,
    private val clockMillis: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val nowMillis = MutableStateFlow(clockMillis())

    val uiState: StateFlow<DiagnosticsUiState> = combine(
        repository.observeNewestFirst(),
        nowMillis,
    ) { records, now ->
        presentInvocationHistory(records, now, formatter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiagnosticsUiState(),
    )
}
```

Use constructor-injected gateway interfaces and immutable state. Unlike history observation, readiness is an ordered, explicit refresh: identity → manager availability → permission → service query/known fixture visibility → targeted metadata → enabled state. Short-circuit unsafe downstream probes but retain a card result for every stage.

**Error handling:** normalize `null` manager, denied permission, empty query, `NameNotFoundException`, targeted-search empty, disabled function, and gateway exceptions into local categories. Do not surface arbitrary provider exception text or payloads.

---

### `ReadinessScreen.kt` and `MainActivity.kt`

**Analog:** `app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt`

**Lifecycle-safe collection and Material shell** (lines 50-70):

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(viewModel: DiagnosticsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        // ...
    ) { scaffoldPadding ->
        // content
    }
}
```

**Card/list semantics** (`DiagnosticsScreen.kt` lines 205-217, 230-280):

```kotlin
LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("history_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(items = state.invocations, key = InvocationPresentation::invocationId) {
        invocation -> InvocationRow(invocation)
    }
}

Card(
    modifier = Modifier.fillMaxWidth().testTag("invocation_row"),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { /* exact evidence */ }
}
```

Use one stable card per readiness gate with visible status, exact evidence, remediation, copy affordance, semantic state/content description, and stable test tag. The dashboard remains visible in blocked and ready states. Only the fixed smoke review becomes available when every gate passes.

---

### `SmokeContract.kt` and `SmokeStateMachine.kt`

**Analog status:** no exactly-once authorization state machine exists. Use `06-RESEARCH.md` Patterns 3–5 as the canonical design.

Freeze package name, generated function identifier, expected marker, zero-argument fact, and harmless behavior text. Model explicit transitions:

```text
Blocked -> Ready -> Reviewing(frozen request)
        -> Dispatching(token consumed) -> Passed | Failed(stage, category)
```

The authorization handler must compare-and-transition from the current `Reviewing` instance to `Dispatching` before starting the suspend call. Ignore repeated callbacks/taps, disable controls while dispatching, never retry an execution, and require a fresh review for a new call. Recreation must not restore an armed authorization.

---

### Unit, metadata, and Compose tests

**Unit analog:** `app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt`

**Deterministic injected inputs and table cases** (lines 19-49):

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvocationPresentationTest {
    private val now = Instant.parse("2026-07-22T12:00:00Z").toEpochMilli()

    @Test
    fun allSixFunctionsHaveUnambiguousExactInputSummaries() {
        val cases = listOf(/* input to expected output */)
        cases.forEach { (record, expected) ->
            assertEquals(expected, formatter.present(record, now).inputSummary)
        }
    }
}
```

Use fake gateways and deterministic evidence. Assert each failure category separately, assert unsafe later probes were not invoked, and enumerate duplicate/recreation/repeated-authorization cases for the state machine.

**Provider contract analog:** `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt`

**Generated inventory checks** (lines 19-34, 47-50):

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class TodoContractMetadataTest {
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()

    @Test
    fun `generated inventory exactly matches the six function catalog`() {
        assertEquals(
            contracts.map { PREFIX + it.name },
            inventory.functionIdToMetadataMap.keys.toList(),
        )
        assertTrue(metadata.isEnabledByDefault)
    }
}
```

Fixture assertions reduce this to exactly one enabled-by-default global function with zero parameters and the frozen identifier.

**Protected generated service check** (`TodoContractMetadataTest.kt` lines 135-151):

```kotlin
val serviceInfo = application.packageManager.getServiceInfo(component, 0)
assertTrue(serviceInfo.exported)
assertEquals(BIND_PERMISSION, serviceInfo.permission)

val providers = application.packageManager.queryIntentServices(
    Intent(APP_FUNCTION_ACTION).setPackage(application.packageName),
    PackageManager.MATCH_ALL,
)
assertEquals(1, providers.size)
```

**Compose test analog:** `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt`

**Rule and semantic assertions** (lines 53-68):

```kotlin
@RunWith(AndroidJUnit4::class)
class DiagnosticsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun todoActionUpSystemBackAndReentryAlwaysStartOnExactEmptyHistory() {
        setTodoAppContent(invocations = emptyList())
        composeRule.onNodeWithText("No App Function calls yet").assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag("invocation_row")).assertCountEquals(0)
    }
}
```

Follow the same `testTag`, displayed/clickability, semantics, 48dp touch-target, light/dark, and fake-state patterns. Add blocked-route assertions and real clipboard assertions for copied evidence.

---

### AOSP bundle files

**Analog status:** no repository Soong/product integration exists. Copy the exact research-led pattern from `06-RESEARCH.md` Pattern 6, not provider Gradle configuration:

```bp
android_app_import {
    name: "AppFunctionsExplorer",
    apk: "prebuilt/AppFunctionsExplorer-unsigned.apk",
    certificate: "platform",
    privileged: true,
    product_specific: true,
}

android_app_import {
    name: "AppFunctionsExplorerSmokeProvider",
    apk: "prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk",
    certificate: "platform",
    product_specific: true,
}

prebuilt_etc {
    name: "privapp-permissions-funcexplorer.xml",
    src: "permissions/privapp-permissions-funcexplorer.xml",
    filename_from_src: true,
    relative_install_path: "permissions",
    product_specific: true,
}
```

```xml
<permissions>
    <privapp-permissions package="io.github.ole.funcexplorer">
        <permission name="android.permission.EXECUTE_APP_FUNCTIONS" />
    </privapp-permissions>
</permissions>
```

```make
PRODUCT_PACKAGES += \
    AppFunctionsExplorer \
    AppFunctionsExplorerSmokeProvider \
    privapp-permissions-funcexplorer.xml
```

Both APK imports and the allowlist are `/product`-specific; only Explorer is privileged. Staged APKs are unsigned; Soong applies the platform certificate. The README must call the provider verification-only and require product owners to review signing/fixture inclusion.

---

### `validate-phase6-aosp-bundle.sh` and `verify-installed-phase6.sh`

**Analog:** `scripts/verify-installed-phase5.sh`

**Fail-fast shell structure** (lines 1-38):

```bash
#!/usr/bin/env bash
set -Eeuo pipefail

readonly PACKAGE_NAME="io.github.ole.todo"
readonly EXPECTED_API="36"

fail() {
    printf 'ERROR: %s\n' "$*" >&2
    exit 1
}

require_command() {
    command -v "$1" >/dev/null 2>&1 || fail "Required command not found: $1"
}
```

**Installed preflight** (`verify-installed-phase5.sh` lines 286-319):

```bash
require_command adb
require_command awk
require_command grep
require_command mktemp
require_command python3
require_command shasum

devices="$(adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
[[ "$device_count" == "1" ]] || fail "Expected exactly one connected target"
api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$api_level" == "$EXPECTED_API" ]] || fail "API $EXPECTED_API is required"
fingerprint="$(adb -s "$serial" shell getprop ro.build.fingerprint | tr -d '\r')"
```

Preserve exact target selection, boot/API/fingerprint checks, bounded metadata polling, hashes, and normalized evidence reports. Phase 6 adds final `/product` path assertions, distinct packages/UIDs, permission XML path/hash, `pm check-permission`, service presence, scoped visibility evidence, exact single-function inventory, and the manual review/authorization checkpoint. Do not automate around or bypass the production confirmation UI.

The host bundle validator should refuse mismatched filenames/package IDs, signed staged APKs, missing `product_specific`, a privileged fixture, wrong allowlist contents, tracked APKs, `QUERY_ALL_PACKAGES`, checkout-absolute paths, device codenames, or Todo identifiers.

## Shared Patterns

### Preview API isolation

**Source:** `06-RESEARCH.md` Pattern 3  
**Apply to:** `AppFunctionGateway.kt` only

Only the gateway imports `androidx.appfunctions` caller/search/response types. UI, repository, and state machine consume Explorer-owned interfaces and normalized models. Do not use API-37 `android.app.appfunctions` search APIs on the API-36 runtime path.

### Authorization and fail-closed routing

**Source:** locked D-12/D-16 and `06-RESEARCH.md` Patterns 1 and 5  
**Apply to:** repository, ViewModel, screen, and state machine

Support, privileged grant, package visibility, targeted discovery, and enabled state are independent gates. Block the smoke route on any non-pass state. Authorization is ephemeral, single-use, consumed before dispatch, and never retried.

### Error handling and untrusted data

**Source:** `BaseTodoAppFunctionService.kt` lines 46-63 for typed boundary conversion; Phase 6 research security rules  
**Apply to:** gateways and smoke state machine

Catch at the boundary and map to bounded local categories. Display stable stage/category/remediation evidence, not raw provider payloads, labels as identity, or arbitrary exception messages. Compare a successful return only with the bounded expected marker.

### Compose state and accessibility

**Source:** `DiagnosticsViewModel.kt` lines 131-153; `DiagnosticsScreen.kt` lines 50-70 and 205-280  
**Apply to:** ViewModel and readiness dashboard

Expose immutable `StateFlow`, collect with lifecycle, use Material cards, stable keys/tags, explicit semantics, minimum 48dp actions, large-text-safe scrolling, and visible status text rather than color alone.

### Build/config centralization

**Source:** `gradle/libs.versions.toml` lines 1-52 and `app/build.gradle.kts`  
**Apply to:** both new modules

Use existing aliases and versions. Do not hard-code duplicate library versions and do not copy Room/provider-only dependencies into Explorer.

## No Analog Found

| File | Role | Data Flow | Planner Guidance |
|---|---|---|---|
| `AppFunctionGateway.kt` | service | request-response | Implement the narrow alpha10 adapter from Research Pattern 3; fixed smoke target only. |
| `SmokeStateMachine.kt` | store | event-driven | Implement Research Pattern 5 and test atomic token consumption/no retry. |
| `ExplorerIndependenceTest.kt` | test | batch | Inspect Gradle dependencies and source strings; reject `project(":app")`, `io.github.ole.todo`, and Todo identifiers. |
| `Android.bp` | config | batch | Use Research Pattern 6 verbatim, with stable names shared by the staging validator. |
| `funcexplorer-product.mk` | config | batch | Use one `PRODUCT_PACKAGES` fragment containing the two APK modules and allowlist module. |
| `privapp-permissions-funcexplorer.xml` | config | request-response | Grant exactly `EXECUTE_APP_FUNCTIONS` to `io.github.ole.funcexplorer`; same `/product` partition. |

## Metadata

**Analog search scope:** `app/src/main`, `app/src/test`, `app/src/androidTest`, root Gradle/version catalog, and `scripts/`  
**Files scanned:** 89 non-build, non-APK repository files  
**Strong analog families:** Gradle config, Android manifest, App Function provider, ViewModel/Compose diagnostics, tests, installed verifier  
**Pattern extraction date:** 2026-07-23
