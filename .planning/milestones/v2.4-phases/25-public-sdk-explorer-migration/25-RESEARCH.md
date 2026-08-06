# Phase 25: Public-SDK Explorer Migration - Research

**Researched:** 2026-08-05
**Domain:** Android Compose host migration from direct App Functions/Room ownership to the staged public Agent SDK
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Package-scoped discovery
- **D-01:** Require a nonblank exact package name and an explicit Discover action; do not discover while typing or retain a prior catalog during entry.
- **D-02:** Render discovered functions, no discoverable functions, and typed discovery failure as separate full-screen states. Failure recovery allows retrying the same exact package or editing the package entry only; no fallback package or global catalog. — **Reversibility:** costly — changing this later would alter the public verification journey and test state model.
- **D-03:** Show a simple package-scoped function list; selecting a function opens its supported-argument form. No metadata category grouping or intervening function-detail screen is required.

### Preparation and immutable review
- **D-04:** Validate supported form fields as they change; enable Prepare only when all required values are valid.
- **D-05:** The review screen shows the immutable SDK snapshot of package, function, and normalized arguments. Back discards the prepared call; any later approval requires a newly prepared call and new review. — **Reversibility:** one-way — retaining authority across edit/review would break the intended one-shot public SDK contract.
- **D-06:** Render only SDK-supported metadata/forms. Unsupported schemas are an explicit unavailable/typed state; no raw JSON fallback or recursive-schema renderer is in scope.

### One-shot approval and terminal recovery
- **D-07:** Disable approval immediately and transition to the terminal SDK outcome; never automatically retry, replay, select a fallback target, or reconstruct authority. — **Reversibility:** one-way — relaxing this would undermine the safety contract for a prepared SDK call.
- **D-08:** Every terminal outcome provides outcome-specific guidance back to package entry or argument editing. Cancellation, unavailable capability, and stale/invalid prepared calls consume or invalidate the snapshot; another attempt starts a fresh flow.
- **D-09:** Success shows a clear summary and may navigate to SDK diagnostic history or package entry, but never provides immediate replay.

### SDK-owned history and boundary proof
- **D-10:** Present read-only SDK history as bounded newest-first pages with distinct empty and unavailable states. Offer Refresh and package-entry navigation only; no Explorer local cache.
- **D-11:** Remove Explorer production Room history, direct platform gateway, and parallel dispatch paths entirely. Explorer uses public SDK APIs for discovery, preparation, invocation, and history. — **Reversibility:** costly — restoring a parallel owner would reintroduce an unsupported authority and persistence boundary.
- **D-12:** Enforce the public boundary with build and source guards that reject SDK internals, App Functions transport, Room, raw metadata, and retired Explorer history/dispatch types. — **Reversibility:** costly — guard removal would make forbidden dependencies regress silently.

### the agent's Discretion
- Exact screen composition, Compose component names, navigation implementation, and outcome-copy wording may follow existing Explorer patterns, provided all distinct states and recovery limits above remain visible and accessible.
- The planner may choose the narrowest public SDK test seams needed to prove the source/build boundary and one-shot behavior.

### Deferred Ideas (OUT OF SCOPE)

- Global cross-package catalog discovery remains out of scope.
- Raw JSON fallback and arbitrary recursive schema rendering remain out of scope.
- Any local Explorer history cache or authority/dispatch fallback remains out of scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| EXP-01 | A verifier enters an exact package name and explicitly discovers that package’s functions through the SDK, with distinct empty and typed failure states. | `AppFunctionSdkClient.discover(packageName)` returns `DiscoveryOutcome.Discovered(session)` or typed `Problem`; `session.snapshot` is already package-scoped. [VERIFIED: codebase grep] |
| EXP-02 | Explorer renders supported SDK metadata/forms, prepares portable arguments through the SDK, and displays an immutable SDK confirmation snapshot. | `FunctionDescriptor.metadata`, `ChosenFunction.prepare(PortableValue.Object)`, and `PreparedInvocation.confirmation` are all public; unsupported `MetadataNode` shapes must map to unavailable UI. [VERIFIED: codebase grep] |
| EXP-03 | One Explorer approval consumes exactly one prepared SDK invocation; all closed SDK outcomes have accessible recovery UI without retry, replay, fallback selection, or reconstructed authority. | `PreparedInvocation.invoke()` is the sole public dispatch method and returns the closed `InvocationOutcome` hierarchy. [VERIFIED: codebase grep] |
| EXP-04 | Explorer uses SDK diagnostic history directly and retires its caller-side Room history, direct platform gateway, and parallel dispatch path. | `diagnosticHistory(DiagnosticHistoryQuery)` returns typed bounded pages; current Explorer Room, AndroidX gateway, serializer/decoder, and invocation recorder are isolated legacy owners. [VERIFIED: codebase grep] |
| EXP-05 | Build and source guards prove Explorer depends only on supported public SDK APIs, never SDK internals, Android App Functions transport, Room, or raw metadata. | Explorer’s Gradle file currently declares App Functions and Room, and production sources import them in `platform`, `catalog`, `forms`, and `history`; source/build checks can reject all of these deterministically. [VERIFIED: codebase grep] |
</phase_requirements>

## Summary

Phase 25 is a consumer migration, not an SDK change. The public route is complete today: create `AppFunctionSdk` in Android, call `discover`, choose the *instance* issued in `session.snapshot.functions`, prepare portable arguments, render `PreparedInvocation.confirmation`, call `invoke` once, then query `diagnosticHistory`. Explorer must retain only presentation state; it must never persist an authorization token, reconstruct a choice, invoke AndroidX transport, or mirror SDK history. [VERIFIED: codebase grep]

The current Explorer owns exactly the layers that the phase forbids. `MainActivity` composes `AndroidXAppFunctionGateway`, `CatalogRepository`, legacy form metadata/serialization, `executeAndRecordInvocation`, and `HistoryRepository.open`. The `platform/` package imports `androidx.appfunctions` and the `history/` package imports Room; `catalog/MetadataNormalizer` consumes raw AndroidX metadata and `forms/AppFunctionArgumentSerializer` creates `AppFunctionData`. Delete these production paths and their tests rather than adapting them into a fallback. [VERIFIED: codebase grep]

**Primary recommendation:** Replace the readiness/global-catalog/detail flow with one SDK-client-owned state holder and linear routes: package entry → explicit discovery result → selected SDK descriptor form → prepared immutable confirmation → one terminal outcome → SDK history. Make test fakes implement only public SDK interfaces; add an Explorer Gradle/source boundary gate; remove Explorer’s direct App Functions/Room dependencies and production code.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Exact package input and state rendering | Explorer Compose client | — | Explorer owns human interaction but does not start discovery until explicit action. [VERIFIED: context] |
| Scoped discovery, issued descriptor/session witness | Android SDK backend | Public SDK API | The client returns a public session while private Android code retains raw metadata and authority. [VERIFIED: codebase grep] |
| Supported-form projection and field validation | Explorer Compose client | Public SDK metadata | Explorer may project only a safe subset of `MetadataNode`; SDK preparation remains authoritative. [VERIFIED: codebase grep] |
| Portable argument validation and staged-call issuance | Android SDK backend | Public SDK API | `ChosenFunction.prepare` validates and creates `PreparedInvocation`; Explorer cannot mint one. [VERIFIED: codebase grep] |
| Confirmation snapshot and one dispatch | Public SDK API | Android SDK backend | Explorer renders `confirmation` then consumes only `invoke()`. [VERIFIED: codebase grep] |
| Terminal outcome classification/recovery copy | Explorer Compose client | Public SDK API | SDK owns outcome type; Explorer maps it to accessible no-replay routes. [VERIFIED: codebase grep] |
| Durable diagnostic history/paging | Android SDK storage | Public SDK API | Explorer reads `Page`, `InvalidCursor`, or `Unavailable`; it owns no cache/database. [VERIFIED: codebase grep] |

## Project Constraints (from AGENTS.md)

- Android 16+ is the required platform floor.
- Todo state and invocation history must persist locally across reopening.
- Existing Todo mutations accept opaque stable IDs only.
- Due dates are calendar dates only.
- This repository implements the provider Todo app, not an external Agent.
- Use GSD workflows for repo edits; phase implementation should run through `$gsd-execute-phase`.

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `agent-sdk-android` project artifact | current v2.4 source | `AppFunctionSdk.create(context[, DiagnosticsConfiguration])` | It is the supported Android factory and exposes only `AppFunctionSdkClient`. [VERIFIED: codebase grep] |
| `agent-sdk-api` transitively via Android artifact | current v2.4 source | staged public contracts and diagnostics models | It supplies discovery, selection, preparation, invocation, portable values, metadata, and history types without Android transport types. [VERIFIED: codebase grep] |
| Existing Compose/Material3, Lifecycle, coroutines | existing project versions | screen state and asynchronous client calls | Already used by Explorer; no framework migration is needed. [VERIFIED: codebase grep] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|-------------|-------------|
| `agent-sdk-test-support` (test only, if needed) | current v2.4 source | public-interface scripted fake client | Prefer a local fake when it keeps the test smaller; never introduce test-only authority into production. [VERIFIED: codebase grep] |
| Robolectric + Compose JUnit | existing project versions | state, navigation, and source-boundary tests | Retain for fast public-consumer verification. [VERIFIED: codebase grep] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Public staged SDK | Existing `AndroidXAppFunctionGateway` | Direct `AppFunctionManager` search/execute and raw metadata violate the Phase 25 boundary. AndroidX itself requires discovery/execution permissions for those APIs. [VERIFIED: Context7 official AndroidX API] |
| SDK history pages | Existing Explorer Room history | Creates a second history owner and unsupported cache/clear behavior. [VERIFIED: context and codebase grep] |
| Explicit package-entry state | Existing global `CatalogViewModel` autoload/filter flow | Global discovery and retaining stale catalog data contradict the locked package-scoped journey. [VERIFIED: context and codebase grep] |

**Installation:** No external package installation. Replace Explorer’s direct AndroidX App Functions and Room dependencies with the local `agent-sdk-android` project dependency; remove App Functions/Room KSP/test dependencies. [VERIFIED: codebase grep]

## Architecture Patterns

### System Architecture Diagram

```text
package text -- explicit Discover --> Explorer workflow ViewModel
                                          |
                                          v
                                  AppFunctionSdkClient.discover(package)
                                   | discovered session       | typed problem
                                   v                          v
                 package-scoped descriptor list          failure screen
                                   |
             choose(the issued descriptor instance)
                                   v
                     ChosenFunction + public MetadataNode
                                   |
                  safe supported-form projection / local validation
                                   |
                         PortableValue.Object
                                   v
                            chosen.prepare(arguments)
                         | prepared             | typed rejection/unavailable
                         v                      v
        PreparedInvocation.confirmation      edit/form recovery
                         |
                   immutable review; Back discards reference
                         |
                   one disabled approval -> prepared.invoke()
                         |
                         v
             closed InvocationOutcome -> terminal recovery screen
                         |
                         v
  client.diagnosticHistory(query) -> Page / InvalidCursor / Unavailable

Explorer production code --X--> AppFunctionManager, AppFunctionData, AndroidX metadata, Room, raw results, local history, dispatch
```

### Recommended Project Structure

```text
explorer/src/main/java/io/github/ole/funcexplorer/
├── MainActivity.kt                 # constructs public SDK client, linear navigation/lifecycle close
├── workflow/                       # package entry, discovery state, selected descriptor, public staged handles
├── forms/                          # MetadataNode subset -> PortableValue draft/form; unavailable projection
├── invocation/                     # public confirmation/outcome rendering; no dispatcher/state-machine authority
└── history/                        # read-only SDK-page view model/screen only
```

Retire `catalog/`, `platform/`, legacy `history` Room files, `readiness/`, raw form serializer/normalizer, and legacy invocation dispatch/revalidation files to the extent they import or preserve retired authority. Retire their production-only tests with them. The `explorer-smoke-provider` module is not an Explorer production transport fallback; keep Phase 26 acceptance assets scoped separately. [VERIFIED: codebase grep; INFERENCE from roadmap boundary]

### Pattern 1: Keep public witnesses in memory only

**What:** Workflow UI state may hold the public `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` only while the user progresses. Never persist them in a `SavedStateHandle`, database, navigation argument, or reconstructed descriptor.

**When to use:** Discovery success, function selection, preparation, review, terminal transitions, lifecycle recreation.

**Example:**

```kotlin
// Source: agent-sdk-api public interfaces
when (val discovered = client.discover(packageName)) {
    is DiscoveryOutcome.Discovered -> state.value = List(discovered.session)
    is DiscoveryOutcome.Problem -> state.value = DiscoveryFailure(discovered.code, discovered.summary)
}

val choice = session.choose(descriptor) // descriptor must be from session.snapshot.functions
val prepared = (choice as? SelectionOutcome.Chosen)
    ?.function?.prepare(PortableValue.Object(fields))
```

### Pattern 2: Public metadata allow-list, not a schema renderer

**What:** Project only the simple SDK `MetadataNode` shapes the UI can safely edit (the existing scalar/enum and finite nested-object pattern if retained). Treat `Array`, `Reference`, `AllOf`, `OneOf`, `Parcelable`, `Unit`, `Cycle`, `Truncated`, `Unsupported`, any collection truncation, unsupported scalar kind, or unrepresentable constraints as explicit unavailable form state.

**When to use:** Before rendering any selected function form.

**Why:** `MetadataNode` intentionally represents loss, cycles, recursive references, and unfamiliar platform shapes. `ValueSchemaValidator` will reject unsupported values, but it is not a UI renderer. [VERIFIED: codebase grep]

### Pattern 3: Prepare creates the review snapshot

**What:** On every form change validate the local allow-listed projection. On Prepare, build `PortableValue.Object` and call `ChosenFunction.prepare`; only `PreparationOutcome.Prepared.invocation.confirmation` feeds review. Back clears the prepared reference and returns to editing.

**When to use:** D-04 through D-06.

### Pattern 4: Consume exactly once, then abandon the handle

**What:** Confirm disables synchronously before launching a coroutine. Call `PreparedInvocation.invoke()` once, replace the entire review state with the terminal outcome, and never retain the prepared object on any terminal path (including cancellation).

**When to use:** D-07 through D-09.

### Pattern 5: Read-only bounded SDK history

**What:** Request `DiagnosticHistoryQuery(limit = fixedBound, cursor = nextCursor)`. Render `Page.records` newest-first, retain only the paging cursor/UI list for the active screen, and surface `InvalidCursor` as a fresh-first-page state and `Unavailable` separately. Provide Refresh and package-entry navigation only; no filter persistence, clear action, or Room fallback.

**When to use:** D-10.

### Anti-Patterns to Avoid

- **Rechoosing from an equal descriptor:** Selection requires the exact descriptor instance issued in `snapshot.functions` (`===` check), so save/pass that instance rather than rebuilding by ID. [VERIFIED: codebase grep]
- **A hand-made confirmation token or old `InvocationStateMachine`:** A public prepared invocation is the only invocation authority; old tokens and dispatchers are parallel authority. [VERIFIED: codebase grep]
- **Reusing the catalog during a new package entry/retry:** The explicit state model requires a blank entry and distinct new result, not stale/global rows. [VERIFIED: context]
- **Generic metadata/JSON rendering:** It makes recursive/truncated/unfamiliar metadata appear callable, contrary to D-06. [VERIFIED: context and codebase grep]
- **History clear/filter/cache:** SDK history is bounded, private, and read-only to Explorer; a clear or Room cache reintroduces a second owner. [VERIFIED: context and codebase grep]
- **Catching cancellation as a normal terminal result:** Let coroutine cancellation propagate; SDK cancellation outcomes are returned by `invoke` only when the call reaches its controlled terminal path. [VERIFIED: codebase grep]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| AndroidX discovery/visibility/error translation | `AppFunctionManager` gateway | `AppFunctionSdkClient.discover` | SDK already converts private platform concerns into typed public outcomes. [VERIFIED: codebase grep] |
| Metadata conversion and Android `AppFunctionData` serialization | `MetadataNormalizer`/`AppFunctionArgumentSerializer` | `MetadataNode` + `PortableValue.Object` + `ChosenFunction.prepare` | It preserves SDK authority and the private Android conversion/recheck seam. [VERIFIED: codebase grep] |
| Approval authority/at-most-once dispatch | `AuthorizationToken`/dispatcher/state machine | `PreparedInvocation.invoke` | The SDK owns one-shot consumption and closed outcomes. [VERIFIED: codebase grep] |
| Invocation persistence/redaction/retention | Explorer Room `HistoryRepository` | `diagnosticHistory` | SDK owns restart-safe, privacy-safe diagnostics. [VERIFIED: codebase grep] |

## Runtime State Inventory

| Category | Items Found | Action Required |
|----------|-------------|-----------------|
| Stored data | Explorer owns `explorer-history.db` through Room; Phase 24 SDK history uses the SDK-private store; Todo uses independent `todo.db`. [VERIFIED: codebase grep] | Delete Explorer history code without import, migration, cleanup, or fallback. Do not alter SDK/Todo stored data. |
| Live service config | Explorer manifest declares `EXECUTE_APP_FUNCTIONS` and service-scoped visibility. [VERIFIED: codebase grep] | Preserve only what the SDK-host/AOSP contract still requires; Phase 26 validates real privileged configuration. |
| OS-registered state | No Explorer OS registrations beyond Android manifest/package installation found. [VERIFIED: codebase grep] | Rebuild/reinstall for manual acceptance only; no data migration. |
| Secrets/env vars | None found in Explorer. [VERIFIED: codebase grep] | None. |
| Build artifacts | Explorer KSP-generated Room artifacts and compiled AndroidX transport references result from current dependencies; local history tests compile against Room. [VERIFIED: codebase grep] | Remove KSP/Room/App Functions dependencies and retired source/tests, then clean/rebuild to prove absence. |

## Common Pitfalls

### Pitfall 1: Treating a copied descriptor as selectable

**What goes wrong:** The UI rebuilds a descriptor from identity or after a recomposition and `session.choose` returns `NOT_ISSUED`.

**Why it happens:** Android-private authority associates selection with the exact discovery-issued descriptor object, not its value equality. [VERIFIED: codebase grep]

**How to avoid:** Store the descriptor object selected from the current session snapshot only in ephemeral workflow state; a new discover action creates a fresh selection path.

### Pitfall 2: Reusing a prepared invocation after navigation

**What goes wrong:** Back, rotation/recreation, error recovery, or a second tap attempts to invoke an old call.

**How to avoid:** Clear the prepared reference before leaving review; synchronously disable confirmation; terminal UI contains only recovery navigation. Test repeated tap, back/edit, cancellation, stale/choice-unavailable, and recreation paths.

### Pitfall 3: Partial deletion leaves a forbidden compile path

**What goes wrong:** MainActivity no longer calls the gateway but retained form/history/platform classes still import App Functions or Room, preserving the forbidden dependency and a possible fallback.

**How to avoid:** Delete retired production packages/tests and add a guard that scans every Explorer `src/main` Kotlin file plus `explorer/build.gradle.kts` for forbidden imports/dependencies and retired type names.

### Pitfall 4: Mapping SDK history empty and unavailable together

**What goes wrong:** A diagnostics configuration/store failure looks like a clean empty history, hiding an important verifier condition.

**How to avoid:** `Page(records = emptyList())` is empty; `Unavailable` is a distinct typed unavailable screen; `InvalidCursor` restarts explicit first-page refresh. [VERIFIED: codebase grep]

### Pitfall 5: Pulling Phase 26 proof into Phase 25

**What goes wrong:** Planning blocks implementation on an authorized AOSP image, final package permissions, or artifact-style external consumer project.

**How to avoid:** Phase 25 proves the in-repo Explorer source/build/public-client seam and unit/Robolectric behavior. Phase 26 owns final binary-consumer verification, AOSP assets/privileges, and device package-entry-to-reopened-history acceptance. [VERIFIED: roadmap and requirements]

## Code Examples

### Typed terminal outcome recovery

```kotlin
// Source: agent-sdk-api InvocationOutcome
val outcome = prepared.invoke()
state.value = when (outcome) {
    is InvocationOutcome.Success -> Success(outcome.result, outcome.diagnosticCorrelationId)
    is InvocationOutcome.CancelledBeforeDispatch -> RecoverFromPackage(outcome.recovery)
    is InvocationOutcome.CancelledAfterDispatch -> CheckTargetThenRestart(outcome.recovery)
    is InvocationOutcome.LocalRejection -> EditArguments(outcome.code, outcome.diagnostic)
    is InvocationOutcome.AvailabilityOrPolicy -> RecoverFromPackage(outcome.summary)
    is InvocationOutcome.ProviderFailure -> RecoverFromPackage(outcome.message)
    is InvocationOutcome.SystemFailure -> RecoverFromPackage(outcome.message)
    is InvocationOutcome.UncertainAfterDispatch -> CheckTargetThenRestart(outcome.reason)
}
// No branch retains `prepared` or invokes again.
```

### Read-only history paging

```kotlin
// Source: agent-sdk-api DiagnosticModels
when (val result = client.diagnosticHistory(DiagnosticHistoryQuery(limit = 20, cursor = cursor))) {
    is DiagnosticHistoryResult.Page -> showPage(result.records, result.nextCursor)
    DiagnosticHistoryResult.InvalidCursor -> showInvalidCursorRefresh()
    DiagnosticHistoryResult.Unavailable -> showHistoryUnavailable()
}
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Explorer directly called `AppFunctionManager` and normalized Android metadata | SDK private adapter converts platform operations to a staged public API | Phases 22–23 | Explorer becomes an ordinary host and cannot access raw metadata/transport. [VERIFIED: codebase grep] |
| Explorer persisted dispatch attempts in `explorer-history.db` | SDK-owned fresh diagnostic history API | Phase 24 | Explorer must display, not duplicate or clear, history. [VERIFIED: codebase grep] |
| Global automatic catalog and detail page | Exact package entry and simple scoped function list | Phase 25 locked context | Makes discovery intent explicit and prohibits global fallback. [VERIFIED: context] |

**Deprecated/outdated:** `AndroidXAppFunctionGateway`, identity/readiness platform gateways, raw metadata normalizer, Android `AppFunctionData` serializer/result decoder, `HistoryRepository`/Room entity/DAO/database/sanitizer/recovery/destination, and legacy invocation dispatcher/revalidator/state-machine/review token are all Explorer production paths to retire rather than preserve. [VERIFIED: codebase grep]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `explorer-smoke-provider` can remain untouched because it is not Explorer production transport and Phase 26 owns acceptance assets. | Recommended Project Structure | If it is coupled to deleted Explorer source, its module must be separated/replanned before deletion. |
| A2 | Existing simple scalar/nested-object form controls can be adapted to public `MetadataNode` without a new SDK API. | Architecture Patterns | If needed metadata constraints do not fit safely, mark more functions unavailable rather than expanding schema scope. |

## Open Questions (RESOLVED)

1. **Which public metadata subset is currently needed by the Todo provider for manual Explorer verification?**
   - What we know: `MetadataNode` exposes the scalar/object model needed for an allow-list, while it also exposes arrays, references, unions, truncation, and unsupported shapes. [VERIFIED: codebase grep]
   - Resolution: the current Todo provider arguments are required/optional string scalars (description, ISO date, opaque Todo ID, and query) with no array, union, reference, parcelable, recursive, or custom-object input requirement. Explorer will project exactly public string scalar fields and finite objects composed solely of those fields; every other MetadataNode shape is unavailable.

2. **Should Explorer enable diagnostics with a fixed local namespace at SDK creation?**
   - What we know: diagnostics are disabled when `DiagnosticsConfiguration.namespace` is null and history can report `Unavailable`; Phase 25 requires a distinct unavailable UI. [VERIFIED: codebase grep]
   - Resolution: MainActivity creates the client through ExplorerSdkComposition with `DiagnosticsConfiguration(namespace = "io.github.ole.funcexplorer.sdk-history.v1")`. It is a stable opaque public host identifier, never editable in UI. Explorer retains an unavailable screen for disabled/failing public fakes, and a deterministic public-only composition regression appends one fixed-redacted record then proves a recreated client returns the same correlation ID. The authorized provider/device proof remains Phase 26.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Node.js | GSD guards/tooling | ✓ | v24.8.0 | — |
| Gradle wrapper | Explorer compile/test | ✗ sandbox cannot create its lock file under global Gradle cache | 9.5.0 requested | Run the approved Gradle commands outside sandbox during execution. |
| Android SDK/API 36 device | final privileged proof | not checked; Phase 26 scope | — | Unit/Robolectric checks only in Phase 25. |

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4, Robolectric, Compose UI tests, Kotlin coroutines test |
| Config file | `explorer/build.gradle.kts` |
| Quick run command | `./gradlew :explorer:testDebugUnitTest` |
| Full suite command | `./gradlew :explorer:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| EXP-01 | explicit valid package discovery; list, empty, and each typed failure are distinct; retry/edit do not retain old rows | unit + Compose | `./gradlew :explorer:testDebugUnitTest` | ❌ Wave 0 |
| EXP-02 | public metadata allow-list, live form validity, prepare failure, immutable confirmation, back discard | unit + Compose | `./gradlew :explorer:testDebugUnitTest` | ❌ Wave 0 |
| EXP-03 | confirm disables once, invokes exactly once, outcomes have recovery and no replay/reconstruction | unit + Compose | `./gradlew :explorer:testDebugUnitTest` | ❌ Wave 0 |
| EXP-04 | SDK history page/empty/unavailable/invalid-cursor screens; no cache/clear | unit + Compose + source guard | `./gradlew :explorer:testDebugUnitTest` | ❌ Wave 0 |
| EXP-05 | Gradle and all `src/main` source deny direct AndroidX transport, Room, raw metadata, SDK internal, and retired paths | source/build guard | `./gradlew :explorer:testDebugUnitTest` | partial: `ExplorerIndependenceTest` |

### Sampling Rate

- **Per task commit:** `./gradlew :explorer:testDebugUnitTest`
- **Per wave merge:** `./gradlew :explorer:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Phase gate:** Explorer unit tests and the explicit public-boundary guard pass before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] New public-SDK Explorer workflow/fake-client tests for discovery, selection, preparation, outcomes, and history.
- [ ] Replace legacy catalog/form/invocation/history tests as their source owners are deleted.
- [ ] Expand `ExplorerIndependenceTest` or introduce a dedicated `ExplorerPublicSdkBoundaryTest` to assert the only SDK imports are `io.github.ole.agentsdk.api.*` plus `io.github.ole.agentsdk.android.AppFunctionSdk`, reject `androidx.appfunctions`, `androidx.room`, `io.github.ole.agentsdk.android.internal`, raw metadata, and retired local type names, and deny the matching Gradle aliases/KSP.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No accounts/authentication scope. |
| V3 Session Management | yes | Treat discovery/selection/prepared handles as ephemeral SDK capability state; do not persist/recreate them. |
| V4 Access Control | yes | SDK alone owns platform privilege and exact target authority; Explorer has no direct transport dependency. |
| V5 Input Validation | yes | Require nonblank package entry; allow-listed form conversion; SDK `prepare` validates portable values. |
| V6 Cryptography | no | No cryptographic material is introduced in Explorer; SDK diagnostics owns its private cursor integrity. |

### Known Threat Patterns for Explorer host boundary

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Stale/reconstructed selected target | Tampering | Hold issued public witnesses only in memory; fresh discovery after recovery. |
| Double approval/replay | Repudiation/Tampering | Disable confirmation synchronously, invoke once, drop prepared handle, and provide navigation-only recovery. |
| SDK-private/transport dependency regression | Elevation of privilege | Source/build deny-list plus a direct public-SDK consumer fake. |
| Raw arguments/results in caller database | Information disclosure | Delete Explorer Room history; render SDK fixed-redacted diagnostics read-only. |

## Sources

### Primary (HIGH confidence)
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt`, `DiscoveryModels.kt`, `SelectionModels.kt`, `PreparationModels.kt`, `ConfirmationSnapshot.kt`, `InvocationModels.kt`, `WorkflowOutcomes.kt`, `DiagnosticModels.kt`, `MetadataNodes.kt`, and `PortableValues.kt` — final public host workflow and public data contracts. [VERIFIED: codebase grep]
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` and internal composition — supported Android factory and private one-shot/issued-witness implementation. [VERIFIED: codebase grep]
- Explorer production/build/test sources — exact paths, dependencies, legacy state machines, and existing boundary test seam. [VERIFIED: codebase grep]
- [AndroidX AppFunctions API reference via Context7](https://github.com/platform/frameworks/support/blob/androidx-main/appfunctions/appfunctions/api/current.txt) — direct search/execute APIs are permission-gated AndroidX transport, confirming why they must stay behind the SDK. [VERIFIED: Context7 official AndroidX API]

### Secondary (MEDIUM confidence)
- `.planning/ROADMAP.md`, `.planning/REQUIREMENTS.md`, `.planning/STATE.md`, and Phase 25 `CONTEXT.md` — phase scope, acceptance criteria, reversibility gates, and Phase 26 fence. [VERIFIED: planning artifacts]

### Tertiary (LOW confidence)
- None.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — uses existing local public SDK and Explorer dependencies only.
- Architecture: HIGH — public interfaces and current forbidden paths are directly inspected.
- Pitfalls: HIGH — derived from exact instance issuance, one-shot prepared invocation, and typed history contracts in source.

**Research date:** 2026-08-05
**Valid until:** 2026-09-04 (local project APIs are the controlling source; recheck if Phase 22–24 contracts change).
