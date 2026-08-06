---
phase: quick
plan: 260806-nkw
type: execute
wave: 1
depends_on: []
files_modified:
  - settings.gradle.kts
  - build.gradle.kts
  - agent-sdk-api/build.gradle.kts
  - agent-sdk-api/proguard-rules.pro
  - agent-sdk-api/src/main/AndroidManifest.xml
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/
  - agent-sdk-api/src/test/kotlin/
  - agent-sdk-api/src/androidTest/kotlin/
  - agent-sdk-api/schemas/
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/
  - agent-sdk-test-support/
  - app/build.gradle.kts
  - explorer/build.gradle.kts
  - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt
  - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerPublicSdkBoundaryTest.kt
  - docs/sdk-release-evidence.md
  - scripts/verify-phase-17.sh
  - agent-sdk-android/
autonomous: true
requirements: [QUICK-260806-NKW]
must_haves:
  truths:
    - "Hosts compile and run the complete staged SDK workflow from one Android AAR, `:agent-sdk-api`, without a second SDK module or artifact coordinate."
    - "The existing portable `io.github.ole.agentsdk.api` contracts and Android `io.github.ole.agentsdk.android.AppFunctionSdk` facade remain usable from the consolidated artifact."
    - "The release fixture continues to prove public-facade access, private-authority denial, diagnostics behavior, and artifact-only resolution after the artifact contract becomes singular."
    - "No Gradle include, project dependency, staging task, test, script, document, or source tree retains the retired `agent-sdk-android` or `agent-sdk-test-support` module boundary."
  artifacts:
    - path: "agent-sdk-api/build.gradle.kts"
      provides: "The sole Android library build, including App Functions, Room/KSP, release shrinking, and SDK verification tasks."
    - path: "agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt"
      provides: "The established Android factory, packaged in the sole SDK AAR."
    - path: "agent-sdk-host-fixture/build.gradle.kts"
      provides: "One-coordinate staged AAR repository and public/private boundary probes."
  key_links:
    - from: "explorer/build.gradle.kts and app/build.gradle.kts"
      to: ":agent-sdk-api"
      via: "Direct Android-library dependency; callers keep existing public package imports."
      pattern: "project(\":agent-sdk-api\")"
    - from: "agent-sdk-host-fixture/build.gradle.kts"
      to: "agent-sdk-api/build/outputs/aar/agent-sdk-api-release.aar"
      via: "Staging publishes the one released AAR and its complete runtime dependency POM."
      pattern: "agent-sdk-api-release.aar"
    - from: "agent-sdk-api/src/test and src/androidTest"
      to: "agent-sdk-api/build/outputs/aar/agent-sdk-api-release.aar"
      via: "ABI, consumer-compile, authority-privacy, workflow, and persistence tests inspect and execute the consolidated release output."
      pattern: "agent-sdk-api-release.aar"
---

<objective>
Collapse the Android adapter and portable API into the single `agent-sdk-api` Android library, then migrate every build, artifact-fixture, test, and documentation reference to the one-module contract.

Purpose: A host should consume one SDK coordinate while preserving the reviewed staged public API, Android authority privacy, and release-quality diagnostics behavior.
Output: One `agent-sdk-api` Android AAR; no `agent-sdk-android` or `agent-sdk-test-support` Gradle modules/directories.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@AGENTS.md
@.planning/STATE.md
@settings.gradle.kts
@agent-sdk-api/build.gradle.kts
@agent-sdk-android/build.gradle.kts
@agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
@agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
@agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
@agent-sdk-host-fixture/build.gradle.kts
@agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
</context>

<tasks>

<task type="tracer" tdd="true">
  <name>Task 1: Make agent-sdk-api the complete Android SDK artifact</name>
  <files>settings.gradle.kts, build.gradle.kts, agent-sdk-api/build.gradle.kts, agent-sdk-api/proguard-rules.pro, agent-sdk-api/src/main/AndroidManifest.xml, agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/, agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/, agent-sdk-api/schemas/, agent-sdk-api/src/test/kotlin/, agent-sdk-api/src/androidTest/kotlin/, agent-sdk-android/</files>
  <behavior>
    - A release build of `:agent-sdk-api` emits one AAR that contains the portable public contracts and `io.github.ole.agentsdk.android.AppFunctionSdk` with exactly its two supported factories.
    - The staged client still performs discovery, selection, preparation, one-shot invocation, diagnostic append/history, cancellation, and exact target recheck through the existing Android-private implementation.
    - The former portable-only ABI checks are replaced or retargeted so they validate the public contract from the sole Android release artifact without permitting private Android authority types.
  </behavior>
  <action>Start by moving the complete production Android implementation from `agent-sdk-android` into `agent-sdk-api`: the manifest, release ProGuard rule, Room schema, facade, and every `internal/authority`, `internal/diagnostics`, and `internal/invocation` source. Retain public Kotlin package names exactly (`io.github.ole.agentsdk.api` for contracts and `io.github.ole.agentsdk.android` for the documented factory) so host source imports do not change; only the Gradle/artifact boundary changes. Convert `agent-sdk-api` from Kotlin/JVM to the Android library configuration used by the retired module, merging Android API-36/37, KSP/Room, App Functions, coroutine, serialization, release-minification, unit-test-resource, and instrumentation-test settings with the portable contract dependencies. Move all API and Android unit/instrumentation tests into the consolidated module, retarget paths and AAR names, and preserve the existing ABI, release-facade, private-source inventory, invocation, persistence, and diagnostics assertions. Remove both `:agent-sdk-android` and `:agent-sdk-test-support` from settings after absorbing the scripted public fake and its tests into `agent-sdk-api` test sources; remove their directories only after the new tests compile. Update root readiness aggregation to use the consolidated module's release/unit/instrumentation checks and never retain a dependency edge from the sole SDK module to a retired module.</action>
  <verify>
    <automated>./gradlew :agent-sdk-api:assembleRelease :agent-sdk-api:testDebugUnitTest :agent-sdk-api:connectedDebugAndroidTest --no-daemon</automated>
  </verify>
  <done>`agent-sdk-api` is the sole SDK Android-library module and its release AAR contains the established public contracts and two-factory Android facade; all migrated SDK tests pass, while `settings.gradle.kts` no longer includes either retired module.</done>
</task>

<task type="auto" tdd="true">
  <name>Task 2: Migrate all consumers and staged-artifact verification to one coordinate</name>
  <files>app/build.gradle.kts, explorer/build.gradle.kts, explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt, explorer/src/test/java/io/github/ole/funcexplorer/ExplorerPublicSdkBoundaryTest.kt, agent-sdk-host-fixture/build.gradle.kts, agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts, agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/, agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt, build.gradle.kts</files>
  <behavior>
    - App and Explorer consume only `project(":agent-sdk-api")`; their current public package imports compile unchanged.
    - The host fixture stages, resolves, and tests only `io.github.ole.agentsdk:agent-sdk-api:$sdkArtifactVersion` as an AAR, including every runtime dependency formerly declared across the JAR and AAR POMs.
    - Public-fake, unauthorized-issuer/minter, isolated consumer, release diagnostics, and Explorer workflow checks still reject private Android implementation access while accepting the documented facade.
  </behavior>
  <action>Replace every source-project and Maven dependency on `agent-sdk-android` with the sole `agent-sdk-api` AAR dependency, keeping source-level imports of `AppFunctionSdk` and the portable contracts unchanged. Rewrite the host fixture's repository staging, POM generation, AAR extraction, expected resolution set, direct-artifact configuration, and negative compile probes around one `agent-sdk-api` release AAR; its POM must expose serialization/coroutines plus the Android/App Functions/Room runtime dependencies needed by real consumers. Update the isolated nested consumer to resolve exactly that artifact and retain its public-only source guards. Revise API-boundary and Explorer-boundary tests from a one-way/two-artifact assertion to a single-artifact assertion that still enforces public facade-only use, portable public types, private authority denial, and no product dependency leakage. Update the root release readiness task to run the consolidated artifact checks without obsolete task paths.</action>
  <verify>
    <automated>./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe :explorer:testDebugUnitTest :app:compileDebugAndroidTestKotlin --no-daemon</automated>
  </verify>
  <done>Every in-repository consumer and isolated staged consumer resolves one `agent-sdk-api` AAR, and the complete artifact privacy/public-facade regression suite passes without a second SDK coordinate.</done>
</task>

<task type="auto">
  <name>Task 3: Close the retired-module trail and prove repository-wide consolidation</name>
  <files>docs/sdk-release-evidence.md, scripts/verify-phase-17.sh, settings.gradle.kts, build.gradle.kts, agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt, agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt, agent-sdk-android/, agent-sdk-test-support/</files>
  <action>Update SDK release evidence and the legacy phase verification script to name the single consolidated AAR and its current Gradle tasks. Add or update a repository-boundary regression that fails when settings, Gradle dependencies, artifact staging, scripts, documentation, or active source paths reintroduce `agent-sdk-android` or `agent-sdk-test-support`; scope intentional historical planning records out of that source/build scan. Delete the two retired module directories, including their build scripts, production/test sources, schemas, manifest, ProGuard configuration, API baseline, and generated build directories only after their contents have been migrated. Run a final tracked-file search and Gradle project listing to establish that no old module is included, published, staged, or consumed.</action>
  <verify>
    <automated>./gradlew projects releaseReadinessCheck --no-daemon &amp;&amp; test ! -d agent-sdk-android &amp;&amp; test ! -d agent-sdk-test-support &amp;&amp; ! rg -n --glob '!**/build/**' 'agent-sdk-android|agent-sdk-test-support' settings.gradle.kts build.gradle.kts app explorer agent-sdk-api agent-sdk-host-fixture scripts docs</automated>
  </verify>
  <done>Documentation and verification commands describe the one-AAR topology; retired module directories are absent; and project, release-readiness, and scoped reference checks prove no active path can resolve, stage, or depend on the old modules.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| Host application → SDK AAR | Consumers receive only the documented factory and portable staged workflow contracts. |
| Public AAR → Android implementation | Metadata witnesses, dispatch controls, Room diagnostics internals, and authority minters remain inaccessible. |
| Local build → staged fixture repository | The fixture must consume the release AAR and its declared dependencies, not source-project outputs. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|----------|----------|-----------|----------|-------------|-----------------|
| T-quick-nkw-01 | Elevation of Privilege | Consolidated AAR authority seams | high | mitigate | Preserve and retarget released-AAR private-type compile-denial tests, ProGuard facade policy, and unauthorized issuer/minter probes. |
| T-quick-nkw-02 | Tampering | Artifact staging/POM metadata | high | mitigate | Stage exactly one release AAR, assert one-coordinate resolution, and declare all runtime dependencies in its generated POM. |
| T-quick-nkw-03 | Denial of Service | Invocation/diagnostic migration | medium | mitigate | Move existing cancellation, exact-recheck, one-dispatch, fail-open diagnostic, Room persistence, and history tests unchanged in behavior. |
| T-quick-nkw-04 | Information Disclosure | Release implementation graph | medium | mitigate | Keep the supported facade narrow and retain tests that reject Android internal imports/reflection from public consumers. |
</threat_model>

<verification>
- `./gradlew :agent-sdk-api:assembleRelease :agent-sdk-api:testDebugUnitTest :agent-sdk-api:connectedDebugAndroidTest --no-daemon`
- `./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe --no-daemon`
- `./gradlew :explorer:testDebugUnitTest :app:compileDebugAndroidTestKotlin releaseReadinessCheck --no-daemon`
- `./gradlew projects --no-daemon`
- Scoped `rg` removal check for both retired module names after excluding build output and historical planning records.
</verification>

<success_criteria>
- `agent-sdk-api` is the only SDK module and produces the only SDK AAR/coordinate.
- Existing host public imports compile, while private Android implementation and authority seams remain unavailable to consumers.
- All fixture, ABI, release-AAR, Android, diagnostics, and Explorer regression checks pass against the single AAR.
- `agent-sdk-android` and `agent-sdk-test-support` are deleted, unreferenced by active build/source/docs/scripts, and absent from `./gradlew projects`.
</success_criteria>

<source_audit>
SOURCE | ID | Feature/Requirement | Plan | Status | Notes
--- | --- | --- | --- | --- | ---
GOAL | QUICK-260806-NKW | Merge `agent-sdk-android` into `agent-sdk-api` | 260806-nkw | COVERED | Tasks 1–3 establish one Android SDK module/AAR and delete both obsolete module boundaries.
REQ | — | No ROADMAP requirement is assigned to this ad-hoc quick task | — | EXCLUDED | This is a structural cleanup requested outside the archived milestone roadmap.
RESEARCH | STACK | Android App Functions and Room require the Android/KSP build surface | 260806-nkw | COVERED | Task 1 moves that build surface into the retained module without changing the public Kotlin contracts.
CONTEXT | STATE | Preserve staged API, private authority, one dispatch, diagnostics, and public-only Explorer behavior | 260806-nkw | COVERED | Tasks 1–2 migrate the existing checks and artifact-only fixture rather than dropping their guarantees.
</source_audit>

<output>
Create `.planning/quick/260806-nkw-merge-agent-sdk-android-into-agent-sdk-a/260806-nkw-SUMMARY.md` with `status: complete` when implementation finishes.
</output>
