# Phase 22: Public Workflow & Authority Reset - Research

**Researched:** 2026-08-05  
**Domain:** Kotlin public SDK staged-workflow authority and ABI reset  
**Confidence:** HIGH for the local inventory; MEDIUM for the final public-interface ABI shape

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

- **D-22-01:** Replace the API-side issuer seam with opaque public interfaces for `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation`. Each interface exposes only host-visible state and the next workflow operation; Android-private implementations and registry own authentic authority.
- **D-22-02:** Keep every surviving supported public type in `io.github.ole.agentsdk.api`. Reorganize files and non-public packages around discovery → selection → preparation → invocation → diagnostics without namespace churn for host imports.
- **D-22-03:** Replace the v2.3 ABI baseline with the completed v2.4 public contract and retain ABI checking from that point forward. Remove v2.3 migration guidance and every compatibility-only assertion; no compatibility promise is carried from the unpublished v2.3 contract.

### the agent's Discretion

- Choose the exact file split and internal package names, provided they clearly follow the host workflow and preserve the required public root package.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within phase scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| SDK-01 | One staged public workflow; remove direct-operation compatibility interfaces, adapters, migration guidance, and tests. | Deletion inventory and sole workflow transition map below. |
| SDK-02 | Public host contracts follow discovery, selection, preparation, invocation, diagnostics; API artifact has no minting seam. | Interface contract and API-source/package guard recommendations below. |
| SDK-05 | Release/API checks prevent public authority minting, Android-internal invocation, and dependence on unsupported visibility. | Negative AAR compilation plus positive fake-interface and artifact-consumer checks below. |
</phase_requirements>

## Summary

[VERIFIED: codebase grep] The current public workflow is already structurally staged: `AppFunctionSdkClient.discover` returns `DiscoveryOutcome.Discovered(DiscoverySession)`, then `DiscoverySession.choose`, `ChosenFunction.prepare`, and `PreparedInvocation.invoke` form the only host-facing route to dispatch. `AppFunctionSdkClient` has no direct `invoke` method. The remaining boundary defect is that `agent-sdk-api` owns `IssuedCapabilities`, whose callbacks mint all three authority objects and are imported by Android and test-support code.

[VERIFIED: codebase grep] Phase 22 should change the three public sealed abstract classes into public interfaces with only the existing read-only snapshot/descriptor/confirmation properties and next-stage operation. Android must temporarily own the implementation classes and issuance logic inside `AppFunctionSdk.kt`; its later decomposition is Phase 23 and is not a Phase 22 task. A consumer may then compile a fake interface implementation, but it cannot make that fake authenticate against Android-private registry/transport because no minting or dispatch entry point remains in `:agent-sdk-api`.

**Primary recommendation:** Make Phase 22 an intentional v2.4 public-ABI break: replace classes with minimal interfaces, delete `IssuedCapabilities` and all v2.3-only material, migrate API/test-support/Android issuance locally, generate and review the new ABI baseline, and prove both artifact consumer behavior and the absence of an API minting seam.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Public staged workflow types | API / Backend | — | [VERIFIED: codebase grep] `:agent-sdk-api` owns Android-free host contracts and outcomes. |
| Authentic handle issuance | Android-private SDK | API contract | [VERIFIED: codebase grep] The Android adapter currently creates issued handles; Phase 22 relocates the issuer from API to this private implementation boundary. |
| Exact target and dispatch | Android-private SDK | — | [VERIFIED: codebase grep] `LegacyAndroidClient` and `AndroidInvocationDependencies` retain raw metadata and dispatch controls. Keep their behavior unchanged in this phase. |
| Binary/API consumer proof | Release fixture | API and Android artifacts | [VERIFIED: codebase grep] `agent-sdk-host-fixture` already stages artifacts and executes isolated-consumer probes. |

## Project Constraints (from AGENTS.md)

- Android 16+ remains the product platform floor.
- Todo and invocation history persistence must not be changed by this phase.
- Todo mutation identity and date semantics are unchanged.
- This repository implements the provider Todo app, not an external Agent.
- Follow the GSD workflow; this research only creates its required planning artifact.

## Source, Test, and Documentation Inventory

### Production sources to change or remove

| Path | Current role | Phase 22 action |
|------|--------------|-----------------|
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt` | [VERIFIED: codebase grep] Defines sealed classes with protected constructors for the three staged handles. | Replace with public interfaces in `io.github.ole.agentsdk.api`; preserve `snapshot`, `descriptor`, `confirmation`, `choose`, `prepare`, and suspend `invoke` only. |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt` | [VERIFIED: codebase grep] API-side internal object creates the staged handles through callbacks. Its Kotlin package declaration is still the public root package. | Delete entirely. This is the precise API-side minting seam prohibited by SDK-02. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | [VERIFIED: codebase grep] Imports `IssuedCapabilities`; `StagedAndroidClient` issues session, choice, and prepared handles, including an `AtomicBoolean` one-shot guard. | Replace calls with Android-private implementations/factories in this file/package; retain current select/preflight/atomic-consumption delegation. Do not decompose unrelated Android code. |
| `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` | [VERIFIED: codebase grep] Imports `IssuedCapabilities` to script staged outcomes. | Give test support its own non-public test-support implementations of the public interfaces; it must not regain a dependency on API-side issuer code. |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` and `SelectionModels.kt` | [VERIFIED: codebase grep] Empty v2.2 retirement-marker files retained for compatibility assertions. | Delete with their compatibility-only tests; their symbols are already absent from the compiled API. |
| `build.gradle.kts` | [VERIFIED: codebase grep] `releaseReadinessCheck` is explicitly described as a v2.3 gate and depends on `checkLegacyAbi`. | Rename/update the v2.4 release-check description and ABI task dependency after confirming the generated Kotlin ABI task names. |

### Tests and fixtures to revise

| Path | Current role | Phase 22 action |
|------|--------------|-----------------|
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/StagedWorkflowTest.kt` | [VERIFIED: codebase grep] Directly calls `IssuedCapabilities` to create sessions/choices/prepared calls. | Remove API issuance helpers. Keep public value/outcome tests; move authentic transition behavior to Android or test-support tests. |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt` | [VERIFIED: codebase grep] Requires the handles to be sealed and non-subclassable. | Replace with interface-safe assertions: no constructors, no serializable/token/witness/dispatch members, and no `IssuedCapabilities` class in API artifact. Do not assert that a public interface cannot be implemented. |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` | [VERIFIED: codebase grep] Contains API isolation guards plus v2.3 baseline/migration-guide assertions and stale-source-marker checks. | Retain isolation/artifact guards; delete `legacyAbiBaseline...` and `migrationGuide...` tests; update source checks to require absence of `IssuedCapabilities`, v2.3 docs, compatibility names, and internal Android terms. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt` | [VERIFIED: codebase grep] Reads v2.3 migration documentation while checking private helper leakage. | Remove migration-doc input; retain factory-signature and no-private-helper assertions against current v2.4 docs/baseline only. |
| `agent-sdk-host-fixture/src/authority-forgery/.../ForgedAuthorityConsumer.kt` | [VERIFIED: codebase grep] Negative Kotlin compilation attempts to subclass the sealed classes. | Replace with a hostile consumer that searches/uses no API issuer and a positive fake-interface consumer. The security assertion becomes “fake implementation cannot obtain an authentic Android-issued dispatch path,” not “interfaces cannot be implemented.” |
| `agent-sdk-host-fixture/build.gradle.kts` | [VERIFIED: codebase grep] Stages `2.3.0` JAR/AAR coordinates and defines phase-21 artifact tasks. | Rename task/repository identifiers to phase 22/v2.4 and stage `2.4.0` coordinates consistently in artifacts, POMs, and negative/positive checks. |
| `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` | [VERIFIED: codebase grep] Resolves API and Android `2.3.0` artifacts. | Update all expected coordinates/resolution assertions to `2.4.0`; continue prohibiting SDK project dependencies. |
| `agent-sdk-host-fixture/src/test/.../PublicHostFlowTest.kt` and isolated probe | [VERIFIED: codebase grep] Exercise public discovery/diagnostics but not a staged fake or interface ABI shape. | Keep the artifact-only host flow; add/adjust a compile/runtime scenario using only the new public interfaces and public client types. |

### Documentation and baseline deletion/reset inventory

| Path | Action |
|------|--------|
| `docs/sdk-v2.3-migration.md` | [VERIFIED: codebase grep] Delete; it is expressly migration-only material and its test assertions must be removed. |
| `docs/sdk-release-evidence.md` | [VERIFIED: codebase grep] Rewrite/remove v2.3 claims and coordinates; retain only evidence relevant to the new v2.4 release boundary if it remains required. |
| `docs/agent-sdk-explorer-adoption.md` | [VERIFIED: codebase grep] Remove v2.3 compatibility/migration wording; do not migrate Explorer implementation in this phase. |
| `.planning/phases/21-consumer-release-readiness/21-WAVE-0.md` | [VERIFIED: codebase grep] Do not edit historic phase evidence; remove only the Phase-22 test dependency that treats it as v2.3 ABI procedure. |
| `agent-sdk-api/api/agent-sdk-api.api` | [VERIFIED: codebase grep] Replace generated v2.3 baseline with reviewed v2.4 output after final interface shape is compiled. |

## Recommended Public Contract and Kotlin ABI Analysis

### Contract shape

```kotlin
// All declarations remain in io.github.ole.agentsdk.api.
interface DiscoverySession {
    val snapshot: PackageSnapshot
    fun choose(descriptor: FunctionDescriptor): SelectionOutcome
}

interface ChosenFunction {
    val descriptor: FunctionDescriptor
    fun prepare(arguments: PortableValue.Object): PreparationOutcome
}

interface PreparedInvocation {
    val confirmation: ConfirmationSnapshot
    suspend fun invoke(): InvocationOutcome
}
```

[VERIFIED: codebase grep] This preserves the current host-visible state and operation names, while removing protected superclass constructors from the API ABI. [CITED: https://kotlinlang.org/docs/interfaces.html] Kotlin interface members with bodies affect JVM default-method generation; keep these interfaces abstract-only in Phase 22 so the v2.4 contract introduces no default-method compatibility policy.

### Authority model

```text
host discover(package)
  -> authentic Android-private DiscoverySession
  -> choose(exact issued descriptor)
  -> authentic Android-private ChosenFunction
  -> prepare(portable arguments)
  -> authentic Android-private PreparedInvocation
  -> invoke() -> existing Android-private dispatch path

host-created fake interface implementation
  -> can satisfy a Kotlin type, but has no Android registry entry,
     raw metadata witness, transport reference, or authentic dispatch path.
```

[VERIFIED: codebase grep] The existing `IssuedCapabilities` callback factory made API-side creation possible to friend/test-support consumers. [VERIFIED: codebase grep] Moving implementations to the Android module means `:agent-sdk-api` no longer contains either a constructor-based or callback-based authority issuer. Phase 23 remains responsible for the stronger Android-private registry/decomposition work; Phase 22 must not claim that it has independently redesigned raw-witness custody.

### ABI risks and controls

- [VERIFIED: codebase grep] Replacing abstract classes with interfaces is intentionally ABI-incompatible: constructors and superclass members disappear, interface methods/accessors appear, and Kotlin ABI validation must record the exact new surface.
- [VERIFIED: codebase grep] Public interfaces are intentionally consumer-implementable. A test that expects hostile source compilation to fail solely because it implements these types is invalid after D-22-01.
- [VERIFIED: codebase grep] Do not add public factory functions, public implementation classes, serialization annotations, tokens, raw descriptor/witness keys, Android types, or test-only callbacks to the API module. Any would create either a minting seam or unsupported ABI.
- [CITED: https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html] Keep Kotlin ABI validation enabled after the reset. The fresh baseline establishes the accepted v2.4 surface; later changes must be reviewed against it.

## Architecture Patterns

### Resolved artifact-coordinate convention

[VERIFIED: local fixture and milestone history] Phase 21 established a single coordinated release-fixture coordinate, `2.3.0`, for the staged API JAR path/name, Android AAR path/name, both generated POMs, the nested isolated consumer dependencies and exact-resolution assertion, and the root release aggregate. The repository's current milestone is v2.4, so Phase 22's canonical successor coordinate is `2.4.0` (milestone semantic version with an explicit patch zero), not an independently selected fixture value.

Phase 22 must declare this once as `sdkArtifactVersion=2.4.0` in `gradle.properties` and consume that property in the host-fixture staging build and nested consumer assertions. This is the acceptance coordinate for the ABI-reset artifact boundary. The prior research reference to an unqualified `2.4.0` is resolved by this local convention and does not require external version discovery.

**Evidence read:** `agent-sdk-host-fixture/build.gradle.kts`; `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts`; `settings.gradle.kts`; `build.gradle.kts`; `.planning/milestones/v2.3-phases/21-consumer-release-readiness/21-00-SUMMARY.md`; `.planning/ROADMAP.md`.

### Recommended source organization

```text
agent-sdk-api/.../api/
├── DiscoveryModels.kt             # package snapshot, discovery outcomes, DiscoverySession
├── SelectionModels.kt             # selection outcomes, ChosenFunction
├── PreparationModels.kt           # preparation outcomes, PreparedInvocation
├── InvocationModels.kt            # closed invocation outcomes
├── DiagnosticModels.kt            # diagnostics models/query
└── AppFunctionSdkClient.kt        # single public client entry point

agent-sdk-android/.../android/
└── AppFunctionSdk.kt              # Phase-22-local private interface implementations/issuance
```

[VERIFIED: codebase grep] The exact public root package must remain `io.github.ole.agentsdk.api`; file movement does not require host import churn. Non-public package/layout changes are discretionary as long as no API-side issuer returns.

### Anti-patterns to avoid

- **“Interface is unforgeable”:** [VERIFIED: codebase grep] A public Kotlin interface is implementable. Assert no fake can enter Android dispatch, not that source cannot compile.
- **Leaking an issuer through test support:** [VERIFIED: codebase grep] `ScriptedAppFunctionSdkClient` currently relies on the API issuer; give it local implementations rather than re-exporting an API minting helper.
- **Deferring ABI reset but changing sources:** [VERIFIED: codebase grep] The committed ABI file will fail or misrepresent the contract. Generate/review the v2.4 file in the same plan as the interface change.
- **Bundling Phase 23:** [VERIFIED: codebase grep] Do not refactor `LegacyAndroidClient`, `AndroidInvocationDependencies`, recheck, cancellation, or diagnostics behavior beyond the minimum necessary issuer relocation.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Public-surface drift detection | A custom reflection-only API dump | [VERIFIED: codebase grep] Existing Kotlin `abiValidation` and checked `.api` baseline | The project already has an ABI gate that models Kotlin/JVM output. |
| Binary-consumer isolation | A source-project “consumer” test | [VERIFIED: codebase grep] Existing staged JAR/AAR artifact fixture and isolated Gradle consumer | Project dependencies can conceal accidental internal visibility. |
| Authority security proof | A compile-failure assertion against an interface | [VERIFIED: codebase grep] Artifact negative checks plus Android-private dispatch/registry tests | Interfaces permit fake values; authority must be proven by inaccessible implementation state. |

## Common Pitfalls

### Public-interface fake changes the meaning of the forgery test

**What goes wrong:** Retaining `verifyAuthorityForgery` unchanged makes it fail for the correct D-22-01 interface design.  
**How to avoid:** Replace the sealed-subclass compilation failure with (1) an API artifact scan/reflection assertion that `IssuedCapabilities` is absent, (2) a positive fake-interface compilation fixture, and (3) a private Android test proving only an SDK-issued prepared object reaches the platform path. [VERIFIED: codebase grep]

### API-side issuer survives through package/file semantics

**What goes wrong:** `IssuedCapabilities.kt` lives under an `internal/` directory but declares `package io.github.ole.agentsdk.api`; filesystem layout alone does not create a package boundary.  
**How to avoid:** Delete the file and prohibit its class/name in API sources and the generated ABI file. [VERIFIED: codebase grep]

### Inconsistent v2.4 artifact coordinates

**What goes wrong:** Staged repository paths, POM dependency versions, isolated-consumer dependencies, and resolution assertions remain `2.3.0`.  
**How to avoid:** Change all as one atomic fixture update and assert the resolved set contains only the two `2.4.0` SDK artifacts. [VERIFIED: codebase grep]

### Accidental scope expansion

**What goes wrong:** The issuance relocation is used to split the oversized Android class or alter one-shot dispatch/recheck behavior.  
**How to avoid:** Limit Android code edits to implementing the three interfaces and preserving existing delegation; leave component extraction and behavioral refactors for Phase 23. [VERIFIED: codebase grep]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | [VERIFIED: codebase grep] JUnit 4; Kotlin/JVM unit tests for API; Robolectric Android unit tests for Android/fixture consumers. |
| API ABI gate | [VERIFIED: codebase grep] Kotlin Gradle `abiValidation`, checked `agent-sdk-api/api/agent-sdk-api.api`. |
| Artifact gate | [VERIFIED: codebase grep] `agent-sdk-host-fixture` stages JAR/AAR then runs `isolated-artifact-consumer`. |

### Requirement → verification map

| Req ID | Behavior | Test/command |
|--------|----------|--------------|
| SDK-01 | Only discovery → selection → preparation → invocation remains; v2.3 guidance/compatibility assertions are gone. | API source-inventory test; `rg` deletion check; API and Android unit suites. |
| SDK-02 | API contains interfaces/outcomes only, with no `IssuedCapabilities` or Android/private controls. | `ApiBoundaryTest`; ABI baseline diff/review; API JAR inspection/source guard. |
| SDK-05 | Artifact consumer uses v2.4 public contract only; fake interfaces do not provide authentic Android authority. | Host fixture’s artifact-only probe plus revised positive/negative authority fixtures and Android one-dispatch tests. |

### Concise validation commands

```bash
./gradlew :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi
./gradlew :agent-sdk-android:testDebugUnitTest
./gradlew :agent-sdk-test-support:test
./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe
./gradlew releaseReadinessCheck
rg -n 'IssuedCapabilities|sdk-v2\.3-migration|2\.3\.0|v2\.3' agent-sdk-api agent-sdk-android agent-sdk-test-support agent-sdk-host-fixture docs build.gradle.kts
```

[VERIFIED: local Gradle inventory] `checkLegacyAbi` and `updateLegacyAbi` are the configured Kotlin ABI task names and remain the ongoing ABI commands after the reset. The Phase 21 fixture names and v2.3 labels must change to Phase 22 names; retain the ABI task names because they name the configured validator, not the retired public contract.

### Planned implementation prerequisites

- [ ] Update/create the authority fixture so it positively compiles a fake interface implementation and separately proves absence of API issuance.
- [ ] Update API ABI/source guards to assert interface-only handle declarations and absent `IssuedCapabilities`.
- [ ] Update artifact staging/POM/consumer coordinates and task names to v2.4.
- [ ] Generate and review the v2.4 ABI baseline after all public contract changes.

## Security Domain

| ASVS Category | Applies | Standard control |
|---------------|---------|------------------|
| V2 Authentication | No | [VERIFIED: codebase grep] No user authentication is added. |
| V3 Session Management | Yes | [VERIFIED: codebase grep] Treat `DiscoverySession` as transient in-memory authority; do not serialize or mint it in the API artifact. |
| V4 Access Control | Yes | [VERIFIED: codebase grep] Android-private issued implementation/registry is the authority boundary; public interfaces are display/transition contracts only. |
| V5 Input Validation | Yes | [VERIFIED: codebase grep] Preserve existing selection/preparation validation; do not allow copied public descriptors to become authentic authority. |
| V6 Cryptography | No | [VERIFIED: codebase grep] This phase neither stores secrets nor introduces cryptography. |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | The configured Kotlin ABI task names remain `checkLegacyAbi` and `updateLegacyAbi` after the public-baseline reset. | Validation Architecture | A toolchain/configuration change could rename the tasks; the plan's focused Gradle commands reveal that before acceptance. |

## Resolved Questions

1. **Which exact v2.4 artifact version string is canonical?**
   - Resolved: `sdkArtifactVersion=2.4.0`, derived from the Phase 21 fixture's single coordinated `2.3.0` coordinate and the repository's current v2.4 milestone. See “Resolved artifact-coordinate convention”; no version-selection gap remains.

## Sources

### Primary (HIGH confidence)

- [22-CONTEXT.md](/Users/lxing/Projects/Functions/.planning/phases/22-public-workflow-authority-reset/22-CONTEXT.md) — locked decisions and scope.
- [CapabilityModels.kt](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt) and [IssuedCapabilities.kt](/Users/lxing/Projects/Functions/agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt) — current handle/issuer implementation.
- [AppFunctionSdk.kt](/Users/lxing/Projects/Functions/agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt) — current Android adapter issuance and one-shot behavior.
- [ApiBoundaryTest.kt](/Users/lxing/Projects/Functions/agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt) — existing isolation, ABI, migration, and fixture guards.

### Secondary (MEDIUM confidence)

- [Kotlin interfaces documentation](https://kotlinlang.org/docs/interfaces.html) — JVM default-method implications.
- [Kotlin Gradle ABI validation documentation](https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html) — ABI validation configuration.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — no new libraries or toolchain changes are in scope.
- Architecture: HIGH — current issuer and staged transition sites are directly identified.
- Kotlin interface ABI implications: MEDIUM — official documentation confirms interface/default-method behavior; final emitted baseline is the execution-time authority.

**Valid until:** Phase 22 implementation begins; re-check Gradle task names after the ABI configuration reset.
