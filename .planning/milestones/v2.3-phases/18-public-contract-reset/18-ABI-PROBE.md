# Kotlin ABI Probe — `:agent-sdk-api`

**Probed:** 2026-08-03  
**Toolchain:** checked-in Kotlin Gradle Plugin 2.2.10 (`libs.versions.toml`)  
**Status:** verified with the repository's installed Kotlin plugin; no third-party compatibility plugin is required.

## Observed mechanism

Gradle's `:agent-sdk-api:tasks --all` listed the Kotlin JVM plugin tasks
`dumpLegacyAbi`, `updateLegacyAbi`, and `checkLegacyAbi`. `help --task dumpLegacyAbi`
identified the task as `KotlinLegacyAbiDumpTaskImpl`, registered by
`org.jetbrains.kotlin.jvm`.

The Kotlin 2.2.10 ABI validation DSL is experimental, so the module build script
must opt in and enable it before the tasks do work:

```kotlin
@file:OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)

kotlin {
    jvmToolchain(17)
    abiValidation {
        enabled.set(true)
    }
}
```

Configuration
: Add the file-level `ExperimentalAbiValidation` opt-in and the `abiValidation { enabled.set(true) }` block to `agent-sdk-api/build.gradle.kts`. The task listing exists without this block, but the built-in tasks are disabled by default.

Gradle task
: `:agent-sdk-api:dumpLegacyAbi` generates the actual dump; `:agent-sdk-api:updateLegacyAbi` copies it to the checked-in reference; `:agent-sdk-api:checkLegacyAbi` compares the current dump to that reference.

Baseline path
: `agent-sdk-api/api/agent-sdk-api.api` (relative to the repository root). The disposable probe produced its actual dump at `agent-sdk-api/build/kotlin/abi-legacy/agent-sdk-api.api` and its reference baseline at this path.

Generation command
: `./gradlew :agent-sdk-api:updateLegacyAbi`

Check command
: `./gradlew :agent-sdk-api:checkLegacyAbi`

## Explicit API mode

No explicit API mode is required by this ABI mechanism. The successful probe used
the configuration above without `explicitApi()` or `explicitApiWarning()`; those
settings are a separate source-declaration policy, not a prerequisite for ABI dump
or comparison.

## Probe evidence

1. With the temporary configuration enabled, `dumpLegacyAbi`, `updateLegacyAbi`,
   and a **separate** `checkLegacyAbi` invocation completed successfully. They must
   be separate Gradle invocations: Gradle 9.5 rejects a combined update/check
   invocation because `checkLegacyAbi` consumes `updateLegacyAbi`'s output without
   a declared ordering dependency.
2. A temporary public declaration, `ABI_PROBE_DISPOSABLE_MARKER`, was added to
   `AppFunctionClient.kt`. The check failed with `<<<ABI has changed>>>` and showed
   the added `AppFunctionClientKt.ABI_PROBE_DISPOSABLE_MARKER` field.
3. Running the generation command followed by the check command succeeded with
   that deliberate declaration present. The declaration, temporary build-script
   configuration, and disposable `api/` baseline were then removed, leaving no
   product-source or ABI-baseline change in this Wave 0 commit.

Plan 18-05 must add the recorded configuration, run the generation command after
the intentional v2.3 reset, and commit exactly the baseline path above. Its
verification must run the recorded check command in a separate Gradle invocation.
