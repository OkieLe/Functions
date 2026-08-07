---
quick_id: 260807-fzq
description: Reorganize agent-sdk-api public types into purpose packages while intentionally breaking old root imports
status: complete
---

# Quick Task Plan

## Objective

Make `io.github.ole.agentsdk.api` contain only `AppFunctionSdkClient`; move every other public SDK declaration to its stage/domain package and migrate every in-repository consumer. This is an approved public API break: do not leave root-package typealiases, forwarding declarations, compatibility shims, or migration-only imports.

The package mapping is fixed:

| Destination | Declarations / source ownership |
| --- | --- |
| `api.discovery` | `DiscoveryModels.kt`; `DiscoveryOutcome` and `DiscoveryOutcomeCode` split from `WorkflowOutcomes.kt` |
| `api.selection` | `SelectionModels.kt`; `SelectionOutcome` and `SelectionOutcomeCode` split from `WorkflowOutcomes.kt` |
| `api.preparation` | `PreparationModels.kt`, `ConfirmationSnapshot.kt`; `PreparationOutcome` and `PreparationOutcomeCode` split from `WorkflowOutcomes.kt` |
| `api.invocation` | `InvocationModels.kt`; `ResultValue` and `ResultEnvelope` split from `ValueConversionModels.kt` |
| `api.diagnostics` | `DiagnosticModels.kt` |
| `api.schema` | `MetadataNodes.kt`, `JsonPointer.kt`, `ValueSchemaValidator.kt` |
| `api.value` | `PortableValues.kt`; `ConversionLimits`, conversion reason/limit/structural types, and `ConversionDiagnostic` split from `ValueConversionModels.kt` |
| `api.contract` | `CanonicalFingerprint.kt` |
| `api` | `AppFunctionSdkClient` only |

`discovery`, `schema`, and `contract` have type-level cross references (for descriptors, metadata, and fingerprints). They remain one Gradle module, so ordinary Kotlin imports resolve those references without a package-layout exception.

## Task 1 — Move and split the public declarations

**Files:**
`agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt`; all existing public source files under `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/`; new files under `api/discovery/`, `api/selection/`, `api/preparation/`, `api/invocation/`, `api/diagnostics/`, `api/schema/`, `api/value/`, and `api/contract/`.

1. Physically relocate the single-purpose files to the fixed destinations and update their `package` declarations plus every needed cross-package import. Retain `AppFunctionSdkClient.kt` at the root, importing discovery and diagnostics types rather than re-declaring them.
2. Split `WorkflowOutcomes.kt` by workflow stage and split `ValueConversionModels.kt` so conversion limits/diagnostics live in `value` while result envelope/tree declarations live in `invocation`. Preserve declaration names, visibility, serialization annotations, validation, and behavior; this is a namespace-only change except for the approved binary/source break.
3. Delete the old root-package source files after their declarations have been relocated. Do not add compatibility aliases or keep declarations under `io.github.ole.agentsdk.api`.

**Verify:** `./gradlew :agent-sdk-api:compileDebugKotlin :agent-sdk-api:compileDebugUnitTestKotlin`, then `rg -n '^package io\.github\.ole\.agentsdk\.api$' agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api` reports only `AppFunctionSdkClient.kt`.

## Task 2 — Migrate every production, test, fixture, and consumer import

**Files:** every Kotlin/Java reference currently found by `rg -l 'io\.github\.ole\.agentsdk\.api'`:

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/**`
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/**`, `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/**`, and `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/testsupport/**`
- `agent-sdk-api/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt`
- `agent-sdk-host-fixture/src/authority-forgery/kotlin/**`, `agent-sdk-host-fixture/src/test/kotlin/**`, and `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/**`
- `explorer/src/main/java/io/github/ole/funcexplorer/**` and `explorer/src/test/java/io/github/ole/funcexplorer/**`
- `app/src/androidTest/java/io/github/ole/todo/data/TodoDiagnosticStoreIsolationTest.kt`

1. Replace each explicit root import and fully-qualified use with its mapped package, including nested sealed result references and Java-source snippets compiled by `AndroidAarConsumerCompileTest`.
2. Update package-local API tests to their new package declarations/directories where appropriate, then adjust imports for cross-domain tests. Keep public boundary tests asserting permitted public packages and Android-private exclusion; they must no longer assume all contract types share the root package.
3. Update hostile/isolated release fixtures and Explorer consumers to use only the reorganized public packages. Preserve their existing authority privacy, artifact-only resolution, deterministic workflow, and diagnostics assertions; this refactor must not widen Android/internal or test-support access.

**Verify:** `rg -n 'io\.github\.ole\.agentsdk\.api\.(?!AppFunctionSdkClient(?:[; )]|$))' --pcre2 --glob '*.kt' --glob '*.java' agent-sdk-api agent-sdk-host-fixture explorer app` exits zero; `./gradlew :agent-sdk-api:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest :explorer:testDebugUnitTest` passes.

## Task 3 — Refresh release ABI/artifact expectations and run the full gate

**Files:** `agent-sdk-api/api/agent-sdk-api.api`; ABI/facade and packaged-AAR tests under `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/`; `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/**`; `agent-sdk-host-fixture/build.gradle.kts`; `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts`; `docs/sdk-release-evidence.md` only if it names old package paths.

1. Review the generated public ABI move as the approved breaking change, run `:agent-sdk-api:updateLegacyAbi`, and commit the generated baseline rather than editing it manually. Update reflection/string assertions in ABI and AAR-consumer tests so facade signatures retain root `AppFunctionSdkClient` but parameter and return types assert their new packages.
2. Keep the staged coordinate (`sdkArtifactVersion`) and AAR/POM staging route unchanged. Update only package-name expectations, generated consumer source, and artifact probes needed to compile and exercise the relocated public API; do not change publication identity or introduce a second artifact.
3. Run ABI update and ABI check in separate Gradle invocations, then run the repository release aggregate. Inspect the baseline diff to confirm root `api` has only `AppFunctionSdkClient` and every other public declaration is emitted under the fixed destination package.

**Verify:**

```text
./gradlew :agent-sdk-api:updateLegacyAbi
./gradlew :agent-sdk-api:checkLegacyAbi
./gradlew releaseReadinessCheck
git diff --check
```

## Completion Criteria

- Root package source and generated ABI expose only `AppFunctionSdkClient`; there are no root compatibility aliases.
- Every one of the 76 current Kotlin/Java/Gradle/docs references has been migrated or, for root `AppFunctionSdkClient`, deliberately retained.
- The staged AAR and isolated consumer compile against the new packages without gaining private Android/test-support access.
- ABI validation, unit/device-backed release readiness, and whitespace validation pass.

## Execution Deviation

The planned `:agent-sdk-api:updateLegacyAbi` and `:agent-sdk-api:checkLegacyAbi` tasks are not configured in this repository. Under explicit user authorization, the checked-in ABI baseline was mechanically migrated by the fixed package map, preserving every member and signature except package names. The baseline is verified by package-layout assertions and existing compiled release-AAR reflection tests; no generator or replacement Gradle task was introduced.
