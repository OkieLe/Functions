# Phase 17: Explorer Adoption Seam & Release Validation - Research

**Researched:** 2026-07-31 (refreshed)
**Domain:** Independent Android SDK adoption documentation and release-style consumer validation
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Adoption Seam

- **D-01:** Provide no new public SDK adapter interface. The seam is an integration guide plus compile- and behavior-tested conventions over existing public SDK types. — **Reversibility:** costly — a future public adapter type would be an API addition requiring compatibility design.
- **D-02:** The guide includes a complete Kotlin-style pseudocode flow: discovery, explicit selection, confirmation inputs, invocation, outcomes, diagnostics policy, and history viewports.

### Release Validation

- **D-03:** Add a separate Gradle test-only host-fixture module that exercises the SDK public API end-to-end. It must have no Explorer, Functions Todo, Compose, Todo, or persistence dependency. — **Reversibility:** costly — the module establishes the dependency-isolation validation boundary.
- **D-04:** Release-style tests cover privacy-safe defaults, v1→v2 schema migration, bounded/filtered cursor viewports, and unchanged exact one-attempt invocation behavior.

### Carried Forward

- **D-05:** Explorer remains deferred; the SDK remains independent and no production Explorer integration is introduced in v2.2.

### the agent's Discretion

- Choose guide location, fixture module naming, and compile/behavior test mechanics consistent with the boundary.

### Deferred Ideas (OUT OF SCOPE)

- Actual Explorer migration remains outside v2.2.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| SDKE-01 | A future Explorer adopter has an explicit integration guide that maps SDK discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation/state. | The guide flow and ownership map below use the existing `AppFunctionClient`, its public selection/invocation types, `DiagnosticsConfiguration`, and `DiagnosticHistoryQuery`/`DiagnosticHistoryResult` only. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: `DiagnosticModels.kt`] |
| SDKE-02 | The SDK exposes and verifies a stable adapter-facing seam for that future adoption while retaining no dependency on Explorer, Functions Todo, Compose, or Todo/Explorer persistence and without migrating Explorer in v2.2. | Add a test-only independent host fixture that consumes only the public SDK modules; retain and extend existing API/Android boundary, migration, cursor, and no-retry tests. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
</phase_requirements>

## Summary

Phase 17 should ship an adoption guide at `docs/agent-sdk-explorer-adoption.md` and a new `:agent-sdk-host-fixture` Android-library test host with no production source set. The guide is the adoption seam: Explorer owns presentation, view-model/state, confirmation UI, and diagnostic display; it consumes the already public `AppFunctionClient` flow rather than adding an SDK adapter, UI, or Explorer dependency. Discovery results are rendered by the host, the host explicitly chooses a descriptor, and only an explicit confirmation triggers one `invoke(selection, arguments)` call. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AppFunctionClient.kt`; VERIFIED: `AppFunctionSdk.kt`]

The fixture must be an external-consumer simulation, not a second copy of the Android implementation test harness. It should have test-scoped dependencies only on `:agent-sdk-api`, `:agent-sdk-android`, JUnit, Robolectric/AndroidX test, and coroutines test as needed; it must contain no `src/main` code, no project dependency on `:app`, `:explorer`, or `:explorer-smoke-provider`, and no imports from Todo, Explorer, Compose, Room, or Android persistence packages. Gradle project dependencies add the producer and its transitive dependencies to a consumer classpath, so a module-local build/source audit is needed to make that narrow graph continuously enforceable. [CITED: https://docs.gradle.org/current/userguide/multi_project_builds.html; VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: `settings.gradle.kts`]

Release validation is a composed proof, not an excuse for fixture access to SDK internals. The host fixture runs only its `testDebugUnitTest` public-flow coverage; the SDK API boundary suite owns fixture-isolation checks, while SDK-owned Android tests remain responsible for the API-36 migration gate and actual platform-dispatch proof. The release matrix consumes normal Gradle project variants for the fixture and inspects a normally assembled `agent-sdk-android` release AAR read-only; it does not introduce a literal AAR consumer, substitution, rewrite, or transformation task. [VERIFIED: orchestrator direction; VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: `AndroidSdkAbiTest.kt`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`]

**Primary recommendation:** Add a documentation-only adoption seam plus `:agent-sdk-host-fixture`, with test-only SDK dependencies and a deterministic public-API host-flow test; orchestrate it with existing release-AAR, migration, cursor, privacy-default, and no-retry checks—without changing Explorer or adding a public adapter.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Discovery result rendering and function choice | Future Explorer client | SDK API | Host state presents a `DiscoveryResult.Success` and calls `select`; the SDK does not auto-select. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: Phase 17 CONTEXT.md] |
| Confirmation inputs and action consent | Future Explorer client | — | The guide must make confirmation host-owned; it builds `PortableValue.Object` then explicitly invokes. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AppFunctionClient.kt`] |
| Invocation transport, exact recheck, terminal outcome | SDK Android implementation | Android platform | `AppFunctionSdk` implements the public client while the bridge owns exactly one platform dispatch attempt. [VERIFIED: `AppFunctionSdk.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`] |
| Diagnostics policy and history viewport presentation | Future Explorer client | SDK API / private storage | The host updates public configuration and renders public pages; Room/cursor details remain private in the SDK. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: `DiagnosticHistoryStorage.kt`] |
| Schema migration and durable history behavior | SDK Android implementation | Database / Storage | Room schema/migration code is private and must be verified in SDK-owned instrumentation tests. [VERIFIED: `DiagnosticHistoryDatabase.kt`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| Consumer-boundary validation | Test-only host fixture | Gradle build | The fixture compiles only against public SDK types and checks its own forbidden graph/source boundary. [CITED: https://docs.gradle.org/current/userguide/multi_project_builds.html; VERIFIED: `ApiBoundaryTest.kt`] |

## Project Constraints (from AGENTS.md)

- Android 16+ is the product floor; SDK Android modules use minSdk 36 and compileSdk 37. [VERIFIED: AGENTS.md; VERIFIED: `agent-sdk-android/build.gradle.kts`]
- Todo state and invocation history persist locally; Phase 17 must preserve the already verified diagnostic-history migration behavior. [VERIFIED: AGENTS.md; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`]
- Existing Todo mutations use opaque stable IDs and due dates are calendar-only; neither is part of the independent SDK fixture or adoption guide. [VERIFIED: AGENTS.md]
- The repository supplies the provider Todo app, not the external Agent; Explorer migration is deferred. [VERIFIED: AGENTS.md; VERIFIED: Phase 17 CONTEXT.md]
- Do not make direct repo edits outside GSD workflow unless explicitly authorized; this research is a GSD planning artifact. [VERIFIED: AGENTS.md]

## Standard Stack

### Core

| Library / tool | Version | Purpose | Why Standard |
|----------------|---------|---------|--------------|
| Existing Gradle multi-project build | Wrapper 9.5.0 | Register a narrowly scoped host-fixture subproject and run only its qualified tests. | Subprojects are included from `settings.gradle.kts`; project dependencies model producer/consumer classpaths. [CITED: https://docs.gradle.org/current/userguide/multi_project_builds.html; VERIFIED: `gradle-wrapper.properties`] |
| Existing Android library plugin | AGP 9.3.0 | Give test sources an Android/Robolectric environment for consuming the Android SDK public API. | It matches the current SDK Android module and Android 16 compile contract; no app/Compose configuration is needed. [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: `libs.versions.toml`] |
| Existing SDK public artifacts | local projects `:agent-sdk-api`, `:agent-sdk-android` | The fixture's only product-facing API surface. | The API module is JVM/portable; the Android module exposes `AppFunctionSdk.create` returning `AppFunctionClient`. [VERIFIED: `agent-sdk-api/build.gradle.kts`; VERIFIED: `AppFunctionSdk.kt`] |
| Existing JUnit 4 + Robolectric + coroutines-test | catalogued versions | Deterministic consumer-flow tests without an Explorer app. | These are already used for Android SDK behavior tests and need no new dependency. [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: `libs.versions.toml`] |

### Supporting

| Library / tool | Version | Purpose | When to Use |
|----------------|---------|---------|-------------|
| Existing `room-testing` | Room 2.8.4 | Validate v1→v2 data migration from exported schemas. | Keep it in `:agent-sdk-android` instrumentation tests, not in the independent host fixture. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| Existing `AndroidSdkAbiTest` release-AAR inspection | repository test | Check the published Android factory remains portable on a normally assembled release AAR. | Run as part of the release-style matrix; do not copy AAR internals into the fixture. [VERIFIED: `AndroidSdkAbiTest.kt`] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Test-only Android host fixture | Add the adapter to `:explorer` | Rejected: it violates D-03/D-05 and would turn a future adoption seam into a production migration. [VERIFIED: Phase 17 CONTEXT.md] |
| Guide plus public-type conventions | New public `ExplorerAdapter` interface | Rejected: D-01 locks out a new adapter API until a future compatibility design is intentionally made. [VERIFIED: Phase 17 CONTEXT.md] |
| SDK-owned Room migration tests | Make fixture depend on Room/internal storage | Rejected: it violates the fixture's persistence-dependency ban and tests implementation rather than a host seam. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| Qualified module task commands | Root `test` selector | Rejected: root selectors run matching tasks across subprojects, obscuring which release proof failed. [CITED: https://docs.gradle.org/current/userguide/intro_multi_project_builds.html] |

**Installation:** No external package is required. Reuse the version catalog and existing SDK/test artifacts. [VERIFIED: `libs.versions.toml`; VERIFIED: Phase 17 CONTEXT.md]

## Architecture Patterns

### System Architecture Diagram

```text
Future Explorer-owned UI/state (documented only; not implemented)
  package input → client.discover(package)
                      │ success snapshot
                      ▼
              host renders functions/rejections
                      │ user explicitly chooses descriptor
                      ▼
           client.select(snapshot, descriptor)
                      │ SelectedFunction
                      ▼
       host validates/collects confirmation inputs
                      │ user confirms exactly once
                      ▼
    client.invoke(selection, PortableValue.Object)
                      │ one SDK platform dispatch, no retry/replay
                      ▼
               InvocationOutcome → host presentation

host updateDiagnosticsConfiguration(policy) ──────► future calls only
host diagnosticHistory(query/cursor) ◄──────────── typed bounded page / InvalidCursor

:agent-sdk-host-fixture tests the public arrows only
SDK-owned tests verify private Room migration + real bridge behavior
```

### Recommended Project Structure

```text
docs/
└── agent-sdk-explorer-adoption.md        # standalone future-adopter guide, no product migration
agent-sdk-host-fixture/
├── build.gradle.kts                      # Android library; only test-scoped SDK dependencies
└── src/test/kotlin/.../
    └── PublicHostFlowTest.kt             # discovery → select → confirm → invoke → policy/history
# Fixture isolation is enforced by the SDK API boundary suite in Plan 17-02.
settings.gradle.kts                       # includes :agent-sdk-host-fixture
agent-sdk-api/src/test/.../ApiBoundaryTest.kt
agent-sdk-android/src/test/.../AndroidSdkAbiTest.kt
agent-sdk-android/src/androidTest/.../DiagnosticHistoryPersistenceTest.kt
```

### Pattern 1: Guide the public-host flow; keep state external

**What:** Document a Kotlin-style host controller flow over `AppFunctionClient` only. It stores selected public values in host state and maps every result branch to host-owned UI; it never asks the SDK to choose, prompt, retry, or navigate. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: Phase 17 CONTEXT.md]

**When to use:** A future Explorer migration or any independent host adopter.

**Example:**

```kotlin
// Source: existing portable AppFunctionClient contract
val discovery = client.discover(packageName)
val success = discovery as? DiscoveryResult.Success ?: return renderDiscoveryFailure(discovery)
val selected = client.select(success, chosenDescriptor) as? SelectionResult.Selected
    ?: return renderSelectionFailure()

val arguments = confirmationController.collectConfirmedArguments() // host-owned UI/state
when (val preflight = client.validateArguments(selected.selection, arguments)) {
    ArgumentPreflightResult.Accepted -> Unit
    else -> return renderPreflight(preflight)
}

// This call exists only in the confirmed-action handler; do not retry/replay it.
when (val outcome = client.invoke(selected.selection, arguments)) {
    is InvocationOutcome.Success -> renderSuccess(outcome)
    else -> renderInvocationOutcome(outcome)
}

client.updateDiagnosticsConfiguration(hostDiagnosticsPolicy)
when (val history = client.diagnosticHistory(hostHistoryQuery)) {
    is DiagnosticHistoryResult.Page -> renderHistory(history.records, history.nextCursor)
    DiagnosticHistoryResult.InvalidCursor -> restartViewportFromFirstPage()
}
```

### Pattern 2: Consumer fixture uses only public types

**What:** Add an Android-library subproject with no `src/main` or `src/androidTest`. Its `testImplementation` declarations reference the two SDK project modules, while test code imports public `io.github.ole.agentsdk.api` types and the public `AppFunctionSdk` factory only. Its only fixture test task is `testDebugUnitTest`; it must not import internal SDK packages or compile a copy of `TestInvocationPlatform`. [VERIFIED: orchestrator direction; VERIFIED: `AppFunctionSdk.kt`; VERIFIED: `TestInvocationPlatform.kt`; VERIFIED: Phase 17 CONTEXT.md]

**When to use:** Compile/behavior proof that a future host can follow the documented seam without production Explorer coupling.

**Example:**

```kotlin
dependencies {
    testImplementation(project(":agent-sdk-api"))
    testImplementation(project(":agent-sdk-android"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
}
// No implementation(project(...)), no :app/:explorer dependency, no Room/Compose dependency.
```

### Pattern 3: Release-style proof is layered

**What:** Give one phase validation command a named matrix of qualified tasks: host-fixture public-flow/isolation tests, API boundary tests, Android release-AAR ABI tests, private migration tests, history cursor tests, and no-retry bridge tests. Each test stays at the tier that owns the behavior. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: `AndroidSdkAbiTest.kt`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`]

**When to use:** Before declaring SDKE-02 complete.

### Anti-Patterns to Avoid

- **Public `ExplorerAdapter` or UI state type:** This adds the API that D-01 specifically defers. Use the guide and existing public models. [VERIFIED: Phase 17 CONTEXT.md]
- **Fixture production source or `implementation(project(...))`:** This converts a test consumer into another shipped product/dependency edge. Use only test sources and test-scoped SDK dependencies. [VERIFIED: Phase 17 CONTEXT.md; CITED: https://docs.gradle.org/current/userguide/declaring_dependencies_basics.html]
- **Fixture imports of `android.internal`, SDK `internal`, Room, Todo, Explorer, or Compose:** This makes the consumer proof non-independent. Extend the existing boundary scanner with fixture-specific forbidden imports/dependencies. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: Phase 17 CONTEXT.md]
- **Testing migration through the fixture:** It needs implementation/storage access and violates D-03. Keep `MigrationTestHelper` proof in the SDK Android module. [CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`]
- **A second `invoke` in an outcome handler:** Retry/replay changes the core contract. Terminal outcomes render once; only a new explicit user action may begin a second attempt. [VERIFIED: `AndroidInvocationNoRetryTest.kt`; VERIFIED: Phase 17 CONTEXT.md]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Future host adapter API | Premature Explorer-specific interface/wrapper | Existing `AppFunctionClient` + written adoption flow | The public contract already carries discovery, selection, preflight, invocation, policy, and history; a new adapter would be an unnecessary compatibility commitment. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: Phase 17 CONTEXT.md] |
| Dependency-isolation proof | Convention-only review | Deterministic Gradle/source audit test with hostile temporary fixtures | Existing `ApiBoundaryTest` proves this pattern catches reversed/product dependencies and forbidden imports. [VERIFIED: `ApiBoundaryTest.kt`] |
| Schema migration verification | Custom SQL-only test or destructive fallback | Existing Room `MigrationTestHelper`, exported schemas, and post-migration semantic assertions | Room documents schema export and migration validation; the repository has a representative v1→v2 test. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| Invocation retry behavior | Host helper loop/retry policy | Existing explicit one-attempt call and no-retry regression | Invocation correctness includes cancellation, competing callbacks, decode failure, and timeout behavior not safely replicated in guide code. [VERIFIED: `AndroidInvocationNoRetryTest.kt`] |

**Key insight:** The stable seam is the set of public types plus a host-owned interaction protocol, not a new abstraction. The fixture proves an outsider can consume that protocol, while private storage/bridge tests prove implementation guarantees underneath it. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AppFunctionClient.kt`]

## Common Pitfalls

### Pitfall 1: The “fixture” secretly becomes an Explorer migration

**What goes wrong:** The new module adds Compose, Explorer package imports, production code, or a dependency on `:explorer`/`:app`.

**Why it happens:** A UI-looking adoption guide tempts implementation before a future migration phase.

**How to avoid:** Put only prose/pseudocode in `docs/`; give the fixture no `src/main`; assert its Gradle and test-source dependency boundary in a dedicated test.

**Warning signs:** `implementation(project(...))`, `androidx.compose`/`androidx.room` coordinates, `io.github.ole.funcexplorer`/`io.github.ole.todo` imports, or a new app manifest. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `ApiBoundaryTest.kt`]

### Pitfall 2: A public-flow test obtains private dispatch authority

**What goes wrong:** The fixture imports internal test factories or test platforms, so it no longer represents a third-party host.

**Why it happens:** Existing Android bridge tests are convenient but intentionally use internal hooks.

**How to avoid:** Keep deterministic real-bridge tests in `:agent-sdk-android`; let the fixture test only the compilable public host protocol using public fakes/types and, where appropriate, the public factory signature.

**Warning signs:** imports under `io.github.ole.agentsdk.android.internal` or reuse of `TestInvocationPlatform`. [VERIFIED: `TestInvocationPlatform.kt`; VERIFIED: `AppFunctionSdk.kt`]

### Pitfall 3: Release validation loses a behavior by assuming compilation covers it

**What goes wrong:** The fixture compiles, but privacy defaults, migration semantics, cursor snapshot/filter behavior, or one-attempt dispatch regresses.

**Why it happens:** These guarantees belong to different layers and cannot all be proven through a host fake.

**How to avoid:** Maintain an explicit matrix that invokes existing tests by qualified task and named test class, then add only missing external-consumer coverage to the fixture.

**Warning signs:** A phase validation command runs only `:agent-sdk-host-fixture:test` or no longer names `DiagnosticHistoryPersistenceTest` and `AndroidInvocationNoRetryTest`. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`]

### Pitfall 4: Guide code retries or auto-selects

**What goes wrong:** Pseudocode resolves a descriptor by heuristic, reruns on failure, or treats `InvalidCursor` as a next-page success.

**Why it happens:** UI conveniences are confused with SDK authority.

**How to avoid:** Show selection as a user action, confirmation as a host gate, a single invocation call site, distinct outcome rendering, and `InvalidCursor` restarting from an empty cursor under the unchanged filters.

**Warning signs:** `retry`, `fallback`, automatic descriptor ranking, or `invoke` inside error handling. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AppFunctionClient.kt`; VERIFIED: `DiagnosticModels.kt`]

## Code Examples

### Fixture boundary assertion

```kotlin
// Source: repository ApiBoundaryTest pattern
val build = fixtureRoot.resolve("build.gradle.kts").readText()
assertTrue(build.contains("testImplementation(project(\":agent-sdk-api\"))"))
assertTrue(build.contains("testImplementation(project(\":agent-sdk-android\"))"))
listOf(":app", ":explorer", ":explorer-smoke-provider", "androidx.room", "androidx.compose").forEach {
    forbidden -> assertFalse("Fixture must not contain $forbidden", build.contains(forbidden))
}
// Scan fixture test Kotlin sources for forbidden import prefixes as ApiBoundaryTest does.
```

### Required release-style matrix

```bash
./gradlew \
  :agent-sdk-host-fixture:testDebugUnitTest \
  :agent-sdk-api:test \
  :agent-sdk-android:bundleReleaseAar \
  :agent-sdk-android:testDebugUnitTest \
  :agent-sdk-android:connectedDebugAndroidTest
```

The fixture is never a connected-test owner: its only test task is `:agent-sdk-host-fixture:testDebugUnitTest`. The SDK-owned connected test requires an API 36 emulator/device and is the migration gate because `MigrationTestHelper` is instrumentation-based in this repository. [VERIFIED: orchestrator direction; VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Explorer was a separate product with its own implementation paths. | v2.2 exposes an Android-free SDK client plus diagnostics public models while deferring Explorer migration. | Phases 12–16, completed before Phase 17. | Phase 17 can document adoption against stable public types without coupling SDK release code to Explorer. [VERIFIED: `.planning/ROADMAP.md`; VERIFIED: Phase 17 CONTEXT.md] |
| Diagnostics only had a default-safe bounded history viewport. | v2 adds opt-in bounded payload provenance plus filtered, snapshot-bound cursor pages. | Phase 16. | The guide must include policy and cursor result branches rather than presenting history as a live/unfiltered list. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: Phase 16 VERIFICATION.md] |

**Deprecated/outdated:**

- A production Explorer adoption in v2.2: explicitly deferred; do not add it to this phase. [VERIFIED: Phase 17 CONTEXT.md]
- A new adapter interface for the future host: explicitly deferred by D-01. [VERIFIED: Phase 17 CONTEXT.md]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `:agent-sdk-host-fixture` is the best final module name. [ASSUMED] | Recommended Project Structure | Low: rename before implementation if existing naming conventions prefer another name. |
| A2 | An Android-library module with no production source and test-scoped SDK dependencies is the most practical independent consumer host for current AGP/Robolectric configuration. [ASSUMED] | Standard Stack / Pattern 2 | Low: module naming and Gradle wiring remain at agent discretion, but the fixture task is locked to `testDebugUnitTest`. |

## Resolved Planning Decisions

1. **Fixture execution:** Use `:agent-sdk-host-fixture:testDebugUnitTest` only. The fixture has no connected-test source set or connected-test command. [VERIFIED: orchestrator direction]
2. **Device proof:** Keep API-36 migration validation in `:agent-sdk-android:connectedDebugAndroidTest`, where `DiagnosticHistoryPersistenceTest` owns `MigrationTestHelper` evidence. The fixture provides no device proof. [VERIFIED: orchestrator direction; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`]
3. **Consumer/release proof:** Use normal test-scoped Gradle project variants for the fixture, then build the release AAR normally and inspect it read-only with `AndroidSdkAbiTest`. Do not add a literal AAR consumer, artifact substitution, rewrite, or transformation. [VERIFIED: orchestrator direction; VERIFIED: `AndroidSdkAbiTest.kt`]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Java runtime | Gradle compilation/tests | ✓ | OpenJDK 21.0.12 detected | Project toolchain remains JDK 17-compatible; Gradle selects configured toolchain. [VERIFIED: local `java -version`; VERIFIED: `agent-sdk-api/build.gradle.kts`] |
| Gradle wrapper distribution | qualified module tests | ✓, sandbox cannot acquire wrapper lock under `~/.gradle` | 9.5.0 configured | Run Gradle with permitted local Gradle-cache access in execution. [VERIFIED: `gradle-wrapper.properties`; VERIFIED: local wrapper probe] |
| Android API 36 emulator/device | Room migration instrumentation gate | Unknown | — | Existing unit tests can run first; device/emulator is required before final release validation. [VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |

**Missing dependencies with no fallback:**

- An API 36 emulator/device is required for the final connected migration gate.

**Missing dependencies with fallback:**

- None identified for documentation, module wiring, or local unit-test implementation.

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4, Robolectric, Kotlin coroutines-test; AndroidX instrumentation/Room testing for migration |
| Config file | Module `build.gradle.kts` files; no separate test config |
| Quick run command | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` (the last task is SDK-owned API-36 migration proof only) |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SDKE-01 | A future host can compile and execute discovery → explicit selection → confirmation → invocation outcome → policy/history viewport handling through public types. | unit/consumer contract | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests '*PublicHostFlowTest'` | ❌ Wave 0 |
| SDKE-02 | Fixture has no product/UI/persistence/internal SDK dependency and no production or connected-test source. | API unit/build-boundary | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | ✅ extend existing in Plan 17-02 |
| SDKE-02 | Public API remains Android/Todo/Explorer/Room-free and release factory ABI remains portable. | unit/release artifact | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ existing |
| SDKE-02 | v1 data migrates to v2 and retains safe envelope/payload provenance. | instrumentation migration | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ✅ existing |
| SDKE-02 | Filtered cursor pages stay bounded/snapshot-bound and changed/tampered cursors reject. | Robolectric storage | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` | ✅ existing |
| SDKE-02 | One explicit call makes one platform request; cancellation/failure/timeout never retry. | Robolectric bridge | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ existing |

### Sampling Rate

- **Per task commit:** quick run command above, narrowed to the touched named test where appropriate.
- **Per wave merge:** full unit/release matrix excluding device-only connected tests when no emulator is available.
- **Phase gate:** full suite green, including the API 36 connected migration test, before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] `agent-sdk-host-fixture/build.gradle.kts` — test-only Android host configuration with no production dependencies.
- [ ] `agent-sdk-host-fixture/src/test/kotlin/.../PublicHostFlowTest.kt` — SDKE-01 public protocol behavior.
- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — extend with real-tree and hostile-fixture isolation assertions for SDKE-02.
- [ ] `docs/agent-sdk-explorer-adoption.md` — full future-adopter guide and pseudocode.
- [ ] `settings.gradle.kts` — include test-only fixture module.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | No | No authentication surface is added. [VERIFIED: Phase 17 CONTEXT.md] |
| V3 Session Management | No | No session state is added. [VERIFIED: Phase 17 CONTEXT.md] |
| V4 Access Control | Yes | Retain explicit host selection/confirmation and no automatic fallback/retry; do not add an adapter with hidden authority. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AndroidInvocationNoRetryTest.kt`] |
| V5 Input Validation | Yes | Guide calls existing `validateArguments` before the confirmed explicit invocation and renders rejection rather than dispatching invalid arguments. [VERIFIED: `AppFunctionClient.kt`] |
| V6 Cryptography | No new use | Phase 17 adds no cryptographic material or protocol; the existing opaque cursor implementation stays internal and unchanged. [VERIFIED: `DiagnosticCursorCodec.kt`; VERIFIED: Phase 17 CONTEXT.md] |

### Known Threat Patterns for the adoption seam

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Future host silently selects/retries a different function | Elevation of Privilege / Tampering | Document and test explicit descriptor selection, host confirmation, one `invoke` call site, and distinct outcome branches. [VERIFIED: Phase 17 CONTEXT.md; VERIFIED: `AndroidInvocationNoRetryTest.kt`] |
| Fixture gains hidden production/UI/persistence coupling | Tampering | Build/source isolation test rejects forbidden project dependencies and imports; no fixture production source. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: Phase 17 CONTEXT.md] |
| Diagnostics payload/history leaks through guide defaults | Information Disclosure | Guide starts from `DiagnosticsConfiguration()` with capture disabled, displays only public record values, and exposes explicit opt-in as host policy. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: Phase 16 VERIFICATION.md] |
| Cursor mismatch is treated as a valid continuation | Tampering | Render `InvalidCursor` as a restart-from-first-page action under unchanged filters; do not fabricate a page. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: Phase 16 VERIFICATION.md] |

## Sources

### Primary (HIGH confidence)

- Repository Phase 17 context and requirements — locked scope, no-adapter/no-migration decisions, fixture requirements. [VERIFIED: `17-CONTEXT.md`; VERIFIED: `REQUIREMENTS.md`]
- SDK public/implementation/tests — public consumer API, release-AAR boundary, migration, cursor, and exact one-attempt evidence. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: `DiagnosticModels.kt`; VERIFIED: `AndroidSdkAbiTest.kt`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`; VERIFIED: `AndroidInvocationNoRetryTest.kt`]

### Secondary (MEDIUM confidence)

- [Gradle multi-project builds](https://docs.gradle.org/current/userguide/multi_project_builds.html) — module inclusion and project dependency classpath behavior.
- [Gradle testing in JVM projects](https://docs.gradle.org/current/userguide/java_testing.html) — test dependency configuration behavior.
- [Room migration guide](https://developer.android.com/training/data-storage/room/migrating-db-versions) and [MigrationTestHelper reference](https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper) — exported-schema migration verification.
- [Android AppFunctions integration guide](https://developer.android.com/ai/appfunctions/add-appfunctions) — AppFunctions remains an experimental platform integration surface.

### Tertiary (LOW confidence)

- None beyond the two explicitly logged implementation-mechanics assumptions above.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — all required dependencies already exist and no package is added; exact fixture mechanics remain an implementation decision.
- Architecture: HIGH — locked Phase 17 decisions and existing public/implementation boundaries directly determine tier ownership.
- Pitfalls: HIGH — derived from existing boundary/no-retry/migration tests and locked scope; module task choice is MEDIUM until Wave 0 compiles.

**Research date:** 2026-07-31
**Valid until:** 2026-08-30 (stable repository contracts; recheck Gradle/AGP behavior if toolchain changes).
