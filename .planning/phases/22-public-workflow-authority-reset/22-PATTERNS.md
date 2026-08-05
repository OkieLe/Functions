# Phase 22: Public Workflow & Authority Reset - Pattern Map

**Mapped:** 2026-08-05  
**Files classified:** 21 implementation/release-boundary files (including 3 deletions)  
**Analogs found:** 18 / 21; the three intentional deletions have no replacement file

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match |
|---|---|---|---|---|
| `agent-sdk-api/.../CapabilityModels.kt` | public model | staged request-response | existing staged contract in same file | exact, shape reset |
| `agent-sdk-api/.../internal/IssuedCapabilities.kt` | authority issuer | staged request-response | `StagedAndroidClient` issuance | relocate then delete |
| `agent-sdk-android/.../AppFunctionSdk.kt` | adapter/service | staged request-response | its own `StagedAndroidClient` (lines 273-336) | exact |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` | test service | scripted staged request-response | its existing callbacks (lines 56-78) | exact, local implementations |
| API staged-workflow and ABI tests | tests | reflection/source/artifact boundary | `ApiBoundaryTest`, `DiscoveryWitnessAbiTest` | exact |
| Android staged tests | tests | staged request-response | `StagedWorkflowTracerTest` and `AndroidInvocationNoRetryTest` | exact, preserve behavior |
| host authority fixture/build | artifact test/config | compile + artifact request-response | existing `verifyAuthorityForgery` and staging tasks | exact, invert fake-compilation assertion |
| isolated consumer build/probe | artifact test/config | artifact resolution | existing staged repository/probe | exact |
| root `settings.gradle.kts`, `build.gradle.kts` | config | build dependency graph | existing Phase-21 aggregate/staging wiring | exact, rename/reset |
| `docs/sdk-release-evidence.md`, adoption guide | release docs | evidence/documentation | `ReleaseReadinessDocumentationTest` | exact |
| `AppFunctionClient.kt`, `SelectionModels.kt`, `docs/sdk-v2.3-migration.md` | retired compatibility | none | n/a | delete |
| `agent-sdk-api/api/agent-sdk-api.api` | generated ABI baseline | ABI transform | Kotlin ABI `updateLegacyAbi` output | generated reset |

## Pattern Assignments

### Public API contract: `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt`

**Analog/source:** existing staged declarations, lines 4-22. Preserve the exact host-visible names and operation signatures while switching each declaration from sealed class + protected constructor to an abstract-only `interface`.

```kotlin
// Current properties/operations to retain; remove constructor-based issuance.
sealed class DiscoverySession protected constructor(val snapshot: PackageSnapshot) {
    abstract fun choose(descriptor: FunctionDescriptor): SelectionOutcome
}
sealed class ChosenFunction protected constructor(val descriptor: FunctionDescriptor) {
    abstract fun prepare(arguments: PortableValue.Object): PreparationOutcome
}
sealed class PreparedInvocation protected constructor(val confirmation: ConfirmationSnapshot) {
    abstract suspend fun invoke(): InvocationOutcome
}
```

**Dependency edges:** `WorkflowOutcomes.kt` lines 17, 29, and 45 transport these types; `AppFunctionSdkClient.discover` at lines 7-8 begins the only public workflow. Do not add a client `invoke`, factory, token, serializer, Android type, or callback issuer.

### Android-private issuance: `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`

**Analog:** `StagedAndroidClient`, lines 273-336. Put private interface implementations/factories alongside this adapter for Phase 22; do not extract/decompose `LegacyAndroidClient`, `CapabilityRegistry`, diagnostics, recheck, or bridge internals (Phase 23/24 scope).

```kotlin
private fun issuedPrepared(...): PreparedInvocation {
    val consumed = AtomicBoolean(false)
    return IssuedCapabilities.prepared(ConfirmationSnapshot(descriptor, arguments)) {
        if (!consumed.compareAndSet(false, true)) {
            InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
        } else {
            legacy.invoke(selection, arguments)
        }
    }
}
```

Copy the lambda delegation exactly into private `DiscoverySession`/`ChosenFunction`/`PreparedInvocation` implementations, replacing only `IssuedCapabilities.*`. `legacy.select` authenticates the descriptor (lines 294-302); `legacy.validateArguments` controls preparation (304-318); the `AtomicBoolean` preserves one-shot dispatch (320-332). Remove the `IssuedCapabilities` import (current line 62).

### API issuer deletion: `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt`

**Action:** delete after consumers have local implementations. Its callback factory is the prohibited API-side minting seam:

```kotlin
internal object IssuedCapabilities {
    fun session(snapshot: PackageSnapshot, choose: (FunctionDescriptor) -> SelectionOutcome): DiscoverySession
    fun chosen(descriptor: FunctionDescriptor, prepare: (PortableValue.Object) -> PreparationOutcome): ChosenFunction
    fun prepared(confirmation: ConfirmationSnapshot, invoke: suspend () -> InvocationOutcome): PreparedInvocation
}
```

Although placed under `internal/`, it declares `package io.github.ole.agentsdk.api`; source/package guards must assert absence by class name and source token.

### Test-support workflow: `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt`

**Analog:** existing scripted transition chain, lines 56-78. Retain call recording, identity check (`snapshot.functions.none { it === descriptor }`), local `consumed` boolean, `attempts` map, and outcome scripting; replace imported `IssuedCapabilities` with private nested/local interface implementations owned by test-support.

```kotlin
prepared = IssuedCapabilities.prepared(confirmation) {
    attempts[prepared] = invocationAttempts(prepared) + 1
    calls += Call.Invoke(descriptor)
    if (consumed) return@prepared InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
    consumed = true
    invocationOutcome
}
```

Keep only the existing `:agent-sdk-api` dependency and the portable-import restrictions enforced by `ApiBoundaryTest` lines 535-553.

### API boundary tests: `StagedWorkflowTest.kt`, `DiscoveryWitnessAbiTest.kt`, `ApiBoundaryTest.kt`

**Analogs:**

- `StagedWorkflowTest` lines 34-60 tests immutable confirmation plus independent/one-shot preparations. Keep value/outcome assertions but replace its API-issued helper methods (lines 87-108) with simple fake interfaces for API-only behavior, or move authentic issuance assertions to Android/test-support.
- `DiscoveryWitnessAbiTest` lines 24-35 is the reflection guard. Change `type.isSealed` to `type.isInterface`; continue asserting no public constructors, `copy`, `serializer`, parcel, token, witness, or `dispatch` members, and preserve the suspend `invoke(Continuation)` signature check.
- `ApiBoundaryTest` lines 240-270 establishes source-token boundary checks. Extend its `publicSources`/forbidden-seam list to reject `IssuedCapabilities`; retain Android-free import checks.

Delete the v2.3 procedure/migration tests at `ApiBoundaryTest` lines 311-370. Retain the ABI-file existence/configuration assertions, but make them v2.4 contract checks: all three entries must be `public abstract interface class` with getter + next operation and no synthetic constructor. Do not retain a dependency on historic `.planning/phases/21.../21-WAVE-0.md`.

### Android behavioral tests: `StagedWorkflowTracerTest.kt` and `AndroidInvocationNoRetryTest.kt`

**Analog:** the public stage traversal in `StagedWorkflowTracerTest` lines 26-38 and one-shot/stale checks in `AndroidInvocationNoRetryTest` lines 81-105. These should remain behavior anchors after the local implementation swap. Add only the smallest assertion needed to prove an Android-issued prepared call reaches existing dispatch; do not change recheck/retry/cancellation behavior or diagnostics.

### Host artifact authority fixture: `agent-sdk-host-fixture/build.gradle.kts` and `src/authority-forgery/.../ForgedAuthorityConsumer.kt`

**Analog:** current isolated Kotlin compiler setup, build lines 37-63. Keep the released API JAR compiler classpath and explicit `-no-stdlib`, `-no-reflect` compilation. Invert the expectation: the source must now successfully compile `object : DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` implementations with the required properties/methods. It must not import/find/call `IssuedCapabilities` or Android internals.

```kotlin
doLast {
    check(executionResult.get().exitValue != 0) {
        "Hostile consumer unexpectedly compiled staged authority implementations"
    }
}
```

Replace this expected-failure assertion with a positive fake-interface check plus a separate API-artifact/source absence check. A fake is legal at the Kotlin type layer; it is not authentic dispatch authority. Rename task/source labels from “forgery” only if that improves the two distinct assertions; preserve the existing producer-before-consumer `tasks.matching { ... }.configureEach { dependsOn(...) }` wiring at lines 109-111.

### Artifact version/reset configuration: host fixture, isolated consumer, root build, settings

**Analogs:**

- `agent-sdk-host-fixture/build.gradle.kts` lines 66-123 stages only `:agent-sdk-api:jar` and `:agent-sdk-android:bundleReleaseAar`, writes Maven POMs, then runs an independent nested build. Rename the Phase-21 repository/task symbols, repository directory, and every `2.3.0` coordinate as one atomic update to `2.4.0`.
- `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` lines 18-50 must use the same two `2.4.0` coordinates in `implementation`, `directApiArtifacts`, and the exact runtime-resolution set; it must continue have no SDK `project(...)` dependency.
- `settings.gradle.kts` line 12 must point at the renamed fixture repository; the nested `isolated-artifact-consumer/settings.gradle.kts` line 18 should receive the matching Phase-22 root name.
- root `build.gradle.kts` lines 10-23 is the release aggregate pattern: rename the v2.3 description and depend on the renamed Phase-22 artifact probe, while retaining `:agent-sdk-api:checkLegacyAbi`, API tests, Android tests, and fixture tests. Kotlin 2.2.10's actual ABI task names remain `dumpLegacyAbi`, `updateLegacyAbi`, and `checkLegacyAbi`; reset the baseline using `updateLegacyAbi`, then run `checkLegacyAbi` separately.

### ABI baseline: `agent-sdk-api/api/agent-sdk-api.api`

**Analog:** existing records at lines 163-167, 859-863, and 2104-2108. This is generated data, not hand-authored API design. After the interface implementation is final, run:

```bash
./gradlew :agent-sdk-api:updateLegacyAbi
./gradlew :agent-sdk-api:checkLegacyAbi
```

Review that each old `public abstract class` entry and synthetic `<init>` is replaced by `public abstract interface class`; outcomes continue to reference the same root-package types.

### Docs and compatibility removals

**Modify:** `docs/sdk-release-evidence.md` (lines 1-43) and `docs/agent-sdk-explorer-adoption.md` (lines 1-29) to remove v2.3 migration/compatibility claims and use the Phase-22 task/coordinate names. Preserve the explicit “does not migrate Explorer” scope fence, which `ReleaseReadinessDocumentationTest` lines 62-92 checks.

**Delete:**

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — only a v2.2 retirement marker.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — v2.3 implementation-private authority marker.
- `docs/sdk-v2.3-migration.md` — migration-only material.

Update `ApiCompatibilityTest` lines 43-58 so its `publicDocs` input excludes the deleted migration guide, while retaining checks that `IssuedSelection`, test discovery, and invocation dependencies stay private.

## Shared Patterns

### Public package and authority boundary

**Sources:** `AppFunctionSdkClient.kt` lines 6-24; `WorkflowOutcomes.kt` lines 15-55; `AppFunctionSdk.kt` lines 273-336.  
**Apply to:** all three handle interfaces, their Android/test-support implementations, and fixture tests.

The public root package contains display state plus next-step operations only. Authentic identity/raw metadata remains in Android-private `LegacyAndroidClient`/`CapabilityRegistry`; a copied descriptor is rejected at `legacy.select`, and only a consumed authentic prepared object calls `legacy.invoke`.

### Build/artifact isolation

**Sources:** host fixture build lines 66-111; isolated consumer build lines 18-50; `ApiBoundaryTest` lines 504-554.  
**Apply to:** all 2.4 artifact checks.

Stage only built API JAR and Android AAR with generated POM metadata; nested consumer resolves exact published coordinates; source-project, test-support, Android-internal, product/UI, and persistence edges remain forbidden.

### Documentation scope fence

**Source:** `ReleaseReadinessDocumentationTest.kt` lines 62-92.  
**Apply to:** the adoption guide/evidence rewrite.

The guide may describe the public host workflow and its evidence, but must not migrate Explorer or claim privileged AOSP execution.

## No Analog Found

| File/action | Role | Data Flow | Planner direction |
|---|---|---|---|
| deletion of `IssuedCapabilities.kt` | authority reset | staged request-response | delete only after Android and test-support own local private implementations |
| deletion of marker files/migration guide | compatibility cleanup | none | remove references/tests; do not replace with a compatibility shim |
| reviewed v2.4 ABI baseline | generated contract | ABI transform | use Kotlin ABI generator, then review/check; do not hand-edit as a source pattern |

## Dependency Edges and Verification

```text
CapabilityModels interfaces
  <- WorkflowOutcomes transport wrappers
  <- StagedAndroidClient private handles -> LegacyAndroidClient select/preflight/invoke
  <- ScriptedAppFunctionSdkClient local handles
  <- API reflection/source guards and artifact consumers

API JAR + Android AAR (2.4.0)
  -> Phase-22 fixture repository -> isolated consumer resolution assertion
  -> root releaseReadinessCheck
```

Recommended post-change commands (the new fixture task name follows the implementation rename):

```bash
./gradlew :agent-sdk-api:updateLegacyAbi
./gradlew :agent-sdk-api:checkLegacyAbi
./gradlew :agent-sdk-api:test :agent-sdk-test-support:test :agent-sdk-android:testDebugUnitTest
./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe
./gradlew releaseReadinessCheck
rg -n 'IssuedCapabilities|sdk-v2\.3-migration|2\.3\.0|v2\.3|phase21' agent-sdk-api agent-sdk-android agent-sdk-test-support agent-sdk-host-fixture docs build.gradle.kts settings.gradle.kts
```

## Metadata

**Analog search scope:** API, Android adapter, test-support, host artifact fixture, nested consumer, root Gradle configuration, release docs, and Phase-21 ABI/task evidence.  
**Files scanned:** 29 relevant production/test/config/document files.  
**Excluded by phase boundary:** Android implementation decomposition, diagnostics persistence/reset, and Explorer module migration.
