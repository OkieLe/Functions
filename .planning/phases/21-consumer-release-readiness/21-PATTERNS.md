# Phase 21: Consumer Release Readiness - Pattern Map

**Mapped:** 2026-08-04  
**Files analyzed:** 11 planned new or modified files  
**Analogs found:** 10 / 11

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `build.gradle.kts` | config | batch | `agent-sdk-android/build.gradle.kts` | partial-match |
| `agent-sdk-api/build.gradle.kts` | config | batch | existing file | exact |
| `agent-sdk-api/api/agent-sdk-api.api` | config/baseline | transform | existing file | exact |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` | test | batch | existing file | exact |
| `agent-sdk-android/build.gradle.kts` | config | batch | existing file | exact |
| `agent-sdk-host-fixture/build.gradle.kts` | config | file-I/O/batch | existing file | exact |
| `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` | test | request-response | existing file | exact |
| `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleasedArtifactSmokeTest.kt` | test | request-response | `DurableDiagnosticsInvocationTest.kt` | role-match |
| `docs/agent-sdk-explorer-adoption.md` | documentation | request-response | `docs/sdk-v2.3-migration.md` | role-match |
| `docs/sdk-release-evidence.md` (new release matrix) | documentation | batch | `19-RELIABILITY-MATRIX.md` | role-match |
| release-matrix structural check (place in `ApiBoundaryTest.kt` or a new adjacent API test) | test | batch | `ApiBoundaryTest.kt` | role-match |

`agent-sdk-api/api/agent-sdk-api.api` is a conditional modification: it changes only through an explicitly reviewed intentional API change, paired with migration-guide updates. It must not be regenerated as a routine formatting/build step.

## Pattern Assignments

### `agent-sdk-api/build.gradle.kts` (config, batch)

**Analog:** `agent-sdk-api/build.gradle.kts`

Keep the Android-free ABI contract at the Kotlin/JVM module boundary. The release aggregate should invoke the real legacy ABI check task discovered in Wave 0, rather than duplicate ABI comparison logic.

**ABI configuration** ([lines 1-13](../../../agent-sdk-api/build.gradle.kts:1)):

```kotlin
@file:OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
    abiValidation {
        enabled.set(true)
    }
}
```

**Baseline test pattern** ([`ApiBoundaryTest.kt` lines 241-256](../../../agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:241)):

```kotlin
assertTrue(buildScript.contains("ExperimentalAbiValidation"))
assertTrue(buildScript.contains("abiValidation") && buildScript.contains("enabled.set(true)"))
assertTrue("The v2.3 ABI reference must be checked in", Files.isRegularFile(baseline))
```

### `agent-sdk-api/api/agent-sdk-api.api` (config/baseline, transform)

**Analog:** existing checked baseline `agent-sdk-api/api/agent-sdk-api.api`

Treat this generated Kotlin ABI dump as a reviewed release record, not hand-authored source. Its companion migration record is [`docs/sdk-v2.3-migration.md`](../../../docs/sdk-v2.3-migration.md:1), which explicitly says v2.3 has no compatibility shim and maps retired calls to staged APIs ([lines 13-21](../../../docs/sdk-v2.3-migration.md:13)). The plan should require a reviewed diff plus migration-guide update before running the actual ABI update task.

### `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` (test, batch)

**Analog:** existing file; extend its repository-file contract tests for the artifact-only guard, guide, and matrix structure.

**Repository-root and test style** ([lines 14-28](../../../agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:14)):

```kotlin
class ApiBoundaryTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private val root: Path by lazy(::repositoryRoot)

    @Test fun sdkModulesHaveOneWayAndroidToApiDependency() {
        val settings = root.resolve("settings.gradle.kts").readText()
        assertTrue(settings.contains("include(\":agent-sdk-api\")"))
        assertSdkModuleBoundary(root.resolve("agent-sdk-api"), root.resolve("agent-sdk-android"))
    }
}
```

**Negative-fixture pattern** ([lines 68-95](../../../agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:68)):

```kotlin
writeHostFixtureBuild(fixtureRoot, """
    dependencies {
        testImplementation(project(\":agent-sdk-api\"))
        implementation(project(\":explorer\"))
    }
""".trimIndent())
assertThrows(AssertionError::class.java) { assertHostFixtureBuildIsIsolated(fixtureRoot) }
```

**Existing source-import guard** ([lines 341-354](../../../agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:341)) walks `src/test/kotlin` and rejects internal Android imports. Tighten it for D-05: no SDK `project(...)` dependency, no `agent-sdk-test-support`, and no `io.github.ole.agentsdk.android.internal` import. Keep checks text/structure-oriented and test hostile temporary fixtures as this class already does.

### `agent-sdk-android/build.gradle.kts` (config, batch)

**Analog:** existing file

The fixture must consume the minified release output, so preserve production-before-test wiring rather than substituting a debug AAR.

**Release artifact and test dependency** ([lines 17-23, 68-70](../../../agent-sdk-android/build.gradle.kts:17)):

```kotlin
buildTypes {
    release {
        isMinifyEnabled = true
        proguardFiles("proguard-rules.pro")
    }
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("bundleReleaseAar")
}
```

Use `bundleReleaseAar` as the producer dependency for the fixture configuration/task graph. Do not unzip, rewrite, or use a debug artifact.

### `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` (test, file-I/O/batch)

**Analog:** existing file; retain as the focused Android facade compatibility owner.

**AAR extraction and exact public-factory assertion** ([lines 19-35](../../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt:19)):

```kotlin
val factoryDeclarations = javap(classesJar, FACADE).lineSequence()
    .map(String::trim)
    .filter { it.startsWith("public static") && " create(" in it }
    .toList()

assertEquals(setOf(CREATE_CONTEXT, CREATE_CONFIGURED), factoryDeclarations.toSet())
assertEquals("Each documented factory must occur exactly once", 2, factoryDeclarations.size)
```

**Extraction cleanup** ([lines 52-73](../../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt:52)):

```kotlin
val directory = Files.createTempDirectory("agent-sdk-release-facade")
val classesJar = directory.resolve("classes.jar")
ZipFile(aar.toFile()).use { archive ->
    archive.getInputStream(archive.getEntry("classes.jar")).use { Files.copy(it, classesJar) }
}
...
Files.walk(classesJar.parent).use { paths ->
    paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
}
```

Do not broaden this into a whole-AAR class allowlist: its comments intentionally leave implementation bytecode unsupported ([lines 14-16, 42-46](../../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt:14)).

### `agent-sdk-host-fixture/build.gradle.kts` (config, file-I/O/batch)

**Analog:** existing fixture build plus its `verifyAuthorityForgery` task

Replace the current `testImplementation(project(...))` and test-support dependencies ([lines 64-70](../../../agent-sdk-host-fixture/build.gradle.kts:64)) with output-backed API-JAR/AAR configurations. Preserve the explicit producer dependencies and failure-on-unexpected-compilation pattern.

**Producer and negative compiler pattern** ([lines 27-57](../../../agent-sdk-host-fixture/build.gradle.kts:27)):

```kotlin
val verifyAuthorityForgery by tasks.registering(JavaExec::class) {
    dependsOn(":agent-sdk-api:jar")
    classpath = authorityForgeryCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    isIgnoreExitValue = true
    doLast {
        check(executionResult.get().exitValue != 0) {
            "Hostile consumer unexpectedly compiled staged authority implementations"
        }
    }
}

tasks.matching { it.name == "test" || it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(verifyAuthorityForgery)
}
```

Use the same configuration/task approach for generated `agent-sdk-api.jar` and `agent-sdk-android-release.aar`; assert the resulting resolved files are those outputs. The fixture remains an Android library test module (API 36 minimum; Android resources enabled) as configured at [lines 4-25](../../../agent-sdk-host-fixture/build.gradle.kts:4).

### `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` (test, request-response)

**Analog:** existing public staged-flow fixture; convert/rework it so its dependencies come from the released artifact only. It currently demonstrates the required public flow but imports `ScriptedAppFunctionSdkClient` ([line 16](../../../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:16)), which D-05 now forbids.

**Public staged workflow pattern** ([lines 101-125](../../../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:101)):

```kotlin
session = (client.discover(packageName) as DiscoveryOutcome.Discovered).session
chosen = (session.choose(descriptor) as SelectionOutcome.Chosen).function
val invocation = (checkNotNull(chosen).prepare(arguments) as PreparationOutcome.Prepared).invocation
return invocation.confirmation.also { confirmation ->
    preparedByConfirmation[confirmation] = invocation
    latestConfirmation = confirmation
}
```

Retain one named public-only scenario for each guide flow: catalog/discovery, confirmation/choose+prepare, invocation/one-shot, diagnostics/configuration, and history/query. The current tests already model confirmation before dispatch ([lines 32-45](../../../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:32)), consumed authority ([lines 47-59](../../../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:47)), and diagnostics/history ([lines 81-91](../../../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:81)).

### `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleasedArtifactSmokeTest.kt` (test, request-response)

**Analog:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt`

Use JUnit 4 + Robolectric API 36 + `runTest` for the released-AAR construction/smoke test. The test must only use supported public API types and the two factories; it is not privileged-dispatch evidence.

**Robolectric fixture shape** ([`DurableDiagnosticsInvocationTest.kt` lines 14-29](../../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt:14)):

```kotlin
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReleasedArtifactSmokeTest {
    @Test fun publicFactoryConstructsAndRunsControlledWorkflow() = runTest {
        // construct via AppFunctionSdk.create(ApplicationProvider.getApplicationContext())
    }
}
```

For assertion style, check closed public outcomes and controlled observations rather than internal implementation state. The one-shot semantic test asserts an outcome code and exact dispatch count ([`AndroidInvocationNoRetryTest.kt` lines 53-76](../../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt:53)); the fixture may only assert public behavior available from its artifact-only classpath.

### `docs/agent-sdk-explorer-adoption.md` (documentation, request-response)

**Analog:** `docs/sdk-v2.3-migration.md`

Rewrite rather than incrementally preserve the retired v2.2 API snippets. The current guide still imports `AppFunctionClient` and calls `client.select`, `validateArguments`, and `invoke` ([lines 16-24, 79-110](../../../docs/agent-sdk-explorer-adoption.md:16)); these conflict with the intentional v2.3 break.

**Correct public staged example** ([`sdk-v2.3-migration.md` lines 39-53](../../../docs/sdk-v2.3-migration.md:39)):

```kotlin
val session = (client.discover(packageName) as? DiscoveryOutcome.Discovered)?.session ?: return null
val choice = (session.choose(descriptorChosenByPerson) as? SelectionOutcome.Chosen)?.function ?: return null
val prepared = (choice.prepare(editableArguments) as? PreparationOutcome.Prepared)?.invocation ?: return null
renderConfirmation(prepared.confirmation)
return prepared

suspend fun approveOnce(prepared: PreparedInvocation) = prepared.invoke()
```

Add a five-row disposition table for catalog, confirmation, invocation, diagnostics, and history. Each row must state **directly supported**, **host adaptation required**, or **deferred/out of scope**, and link a named artifact-fixture scenario. Keep the explicit no-retry/capability lifetime wording from [lines 56-74](../../../docs/sdk-v2.3-migration.md:56).

### `docs/sdk-release-evidence.md` (documentation, batch)

**Analog:** `.planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md`

Put the release-owned matrix in `docs/` (not a transient phase artifact), with one claim × environment row/cell for local JVM, Robolectric, API-36 device/emulator, and privileged AOSP. Status vocabulary is exactly `passed`, `unrun`, `not applicable`, or `blocked`; every applicable entry needs a reason, command/evidence, prerequisite, and owner.

**Evidence non-inference language** ([`19-RELIABILITY-MATRIX.md` lines 8-16](../../19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md:8)):

```markdown
Each row can earn only the status stated here; passing a local test does
not upgrade any other row.

| Evidence area | Evidence and command | Status | What it demonstrates | What it does not demonstrate |
```

The privileged row must remain visible and `unrun`, non-blocking, with an explicit future privileged-host owner/prerequisite, following [lines 18-32](../../19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md:18).

### Root `build.gradle.kts` (config, batch)

**Analog:** `agent-sdk-android/build.gradle.kts` task wiring ([lines 68-70](../../../agent-sdk-android/build.gradle.kts:68))

The root script is intentionally minimal ([lines 1-8](../../../build.gradle.kts:1)). Add one clearly named release-readiness aggregate task here, or an equivalent root convention, that depends on: the discovered API ABI check task, Android release AAR/facade test, focused semantic contract tests, artifact-only fixture smoke/guards, and document structural check. Prefer task dependencies and explicit task names; do not shell out or duplicate test commands.

## Shared Patterns

### Release-artifact boundary

**Sources:** `agent-sdk-android/build.gradle.kts` and `AndroidSdkAbiTest.kt`  
**Apply to:** Android facade check and consumer fixture.

- Produce `bundleReleaseAar` before consumers run.
- Inspect only the documented `AppFunctionSdk.create(Context)` and `create(Context, DiagnosticsConfiguration)` factories.
- Consume produced JAR/AAR outputs; no SDK project dependency, internals, or test support.

### Public workflow and reliability semantics

**Sources:** `PublicHostFlowTest.kt`, `AndroidInvocationNoRetryTest.kt`, `DurableDiagnosticsInvocationTest.kt`  
**Apply to:** fixture scenarios, release aggregate, and evidence matrix.

- Preserve staged `discover → choose → prepare → immutable confirmation → invoke` flow.
- Assert closed outcome codes, consumed prepared invocations/no replay, and diagnostics fail-open behavior with focused SDK tests.
- Do not claim privileged runtime proof from Robolectric.

### Repository-file contract tests

**Source:** `ApiBoundaryTest.kt`  
**Apply to:** artifact dependency/import guard, release document validation, and guide test-name/disposition checks.

Use `repositoryRoot`, `Files.isRegularFile`, `readText`, `assertTrue`, and temporary hostile fixtures. Keep boundaries executable without adding a production Explorer dependency.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `docs/sdk-release-evidence.md` | documentation | batch | No version-controlled SDK release matrix exists under `docs/`; phase 19's phase-local matrix is the nearest semantic analog. |

## Metadata

**Analog search scope:** root Gradle configuration; `agent-sdk-api`, `agent-sdk-android`, and `agent-sdk-host-fixture` build/test sources; existing SDK documentation; phase 19 evidence artifacts.  
**Files scanned:** 16  
**Pattern extraction date:** 2026-08-04
