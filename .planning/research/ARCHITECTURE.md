# Architecture Patterns

**Domain:** v2.4 Android App Functions SDK cleanup and Explorer migration
**Researched:** 2026-08-04
**Confidence:** MEDIUM — the existing source and v2.3 acceptance tests make the present seams high-confidence; the exact v2.4 public model names remain a roadmap decision.

## Recommended Architecture

Make the SDK the single execution-and-diagnostics owner and make Explorer a public SDK host. The public API remains Android-free and is organized by the host's staged journey rather than historic implementation categories. Android owns every capability-minting callback, raw metadata witness, exact recheck, one-dispatch bridge, and Room database. Explorer owns only presentation state, package entry, form editing, explicit confirmation, and mapping public outcomes to UI copy.

```text
Explorer Compose/UI
  package entry -> public AppFunctionSdkClient.discover(package)
       -> DiscoverySession (render immutable PackageSnapshot)
       -> ChosenFunction (explicit selected descriptor)
       -> PreparedInvocation (render immutable ConfirmationSnapshot)
       -> user confirmation -> invoke() exactly once
       -> InvocationOutcome + SDK diagnostic history query

:agent-sdk-api (portable public workflow values and handles only)
       ^
       | AppFunctionSdkClient
       |
:agent-sdk-android (private implementation)
  Android factory -> discovery adapter -> private issued-capability registry
                  -> preflight -> exact recheck -> one Android dispatch
                  -> fail-open diagnostic controller -> private Room store
```

There must be no direct Explorer route to `AppFunctionManager`, AndroidX App Functions metadata/data, `Room`, SDK `internal` packages, raw metadata, registry entries, a dispatch callback, or an authority factory. A copied `FunctionDescriptor` is render data, not a selection key: the Android implementation issues capability objects only while holding its discovery witness.

### Component Boundaries

| Component | Responsibility | Communicates With |
|---|---|---|
| `:agent-sdk-api` workflow packages | Public Android-free staged contract: client, discovery/session, selection/choice, preparation/confirmation, invocation outcomes, diagnostics query/page models, portable values and schema validation. Organize source by those workflow nouns. | Android implementation, `agent-sdk-test-support`, Explorer only through public types. |
| `:agent-sdk-api` public handles | `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are non-serializable SDK-issued authority; public snapshots/outcomes remain immutable and serializable. | Host code calls only `choose`, `prepare`, and `invoke`. |
| `:agent-sdk-android` facade | `AppFunctionSdk.create(applicationContext, configuration)` is the sole supported Android construction point. | Returns `AppFunctionSdkClient` to Explorer/other hosts. |
| Android discovery/issuance implementation | Performs one package-scoped search, normalizes AndroidX metadata to portable descriptors, retains raw metadata by identity, and mints all three public capability stages with private callbacks. | App Functions manager, private registry, staged workflow adapter. |
| Android invocation implementation | Runs portable plus Android preflight, exact original-target recheck, atomic one-shot consumption, one platform dispatch, result decoding, and cancellation/uncertainty classification. | Private issued selection/raw witness, diagnostic observer. |
| Android diagnostics implementation | Owns diagnostic configuration, fixed-redacted durable rows, cursor validation, and fail-open writes/reads. Start with one v2.4 schema: no legacy database upgrades or old namespace translation. | SDK client methods; private Room only. |
| Explorer host adapter/repository | Holds the currently issued session/choice/prepared call in memory, converts `MetadataNode`/`PortableValue` to its form and UI models, and maps SDK outcome codes to human-facing remediation. | Public API types only. |
| Explorer UI | Collects explicit package input, renders one package's functions, gathers arguments, shows the SDK confirmation snapshot, requires a human action, and renders SDK history. | Explorer adapter/view models; never AndroidX App Functions or Room. |

## Public Workflow and Data Flow

1. Explorer starts with a manually entered, syntactically valid package name. It creates one configured SDK client from the application context and calls `discover(packageName)`; it does not attempt the old global catalog scan.
2. Android validates the package and performs exactly one SDK-owned package-scoped lookup. It produces a portable immutable `PackageSnapshot`, keeps raw `AppFunctionMetadata` private, and returns an issued `DiscoverySession` or a closed `DiscoveryOutcome.Problem`.
3. Explorer renders the snapshot. When a person selects the exact descriptor instance from that session, `session.choose(descriptor)` returns an issued `ChosenFunction`. A copied, deserialized, stale, foreign, disabled, or unsupported descriptor cannot advance the workflow.
4. Explorer validates/edit forms for the portable metadata and calls `choice.prepare(arguments)`. The SDK performs portable and Android-specific preflight; success returns an independent one-shot `PreparedInvocation` carrying a serializable `ConfirmationSnapshot` for display.
5. Explorer's review screen renders only that snapshot. On explicit confirmation it calls `prepared.invoke()` once. The Android implementation consumes the authority, rechecks the original private identity/fingerprint, dispatches at most once, and maps all terminal cases into `InvocationOutcome`; it never discovers a replacement or retries.
6. After the terminal point, the SDK's fail-open diagnostic controller appends its fixed-redacted envelope. Explorer opens History by calling `client.diagnosticHistory(DiagnosticHistoryQuery(packageName = enteredPackage, ...))`; it no longer creates, recovers, clears, retains, or sanitizes a second history database.

The session/choice/prepared objects are process-local UI state. Configuration change handling may re-render public snapshots, but process death, client replacement, package change, or an abandoned review requires rediscovery and re-preparation; no capability is serialized into navigation state or durable Explorer data.

## Required Refactor Boundaries

### 1. Move authority issuance into Android

`agent-sdk-api/src/main/kotlin/.../api/internal/IssuedCapabilities.kt` currently mints the public capability subclasses and is exposed to Android/test-support through Kotlin friend paths. Remove that friend-minting seam. Keep only public handle contracts in API; move authentic concrete implementations/factories alongside the Android registry, e.g. `android/internal/workflow/AndroidIssuedCapabilities.kt`.

The Android-private issuer receives (a) the exact `PackageSnapshot` object, (b) the selected descriptor identity, (c) the raw metadata witness, and (d) the one-shot invocation closure. It creates `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` implementations without exporting constructors or factories. This requires one explicit contract change: Kotlin sealed classes defined in `:agent-sdk-api` cannot have direct subclasses in `:agent-sdk-android`. Convert the public stage declarations to minimal abstract classes or interfaces with no public factory, and treat only Android-issued objects as authentic dispatch authority because only they close over the private registry/witness. A consumer may be able to make a look-alike interface implementation, but it cannot gain platform dispatch capability. The current `agent-sdk-test-support` staged fake cannot remain a friend-based issuance exception; retire it or replace it with presentation-level fixtures, then exercise the real workflow through a public Android AAR plus an installed/Robolectric fixture provider. Do not retain a compiler-friend dependency merely for test support.

### 2. Split `agent-sdk-android/.../AppFunctionSdk.kt`

The current file contains facade creation, legacy-to-staged adaptation, discovery, platform API guards, registry, exact recheck, dispatch/callback bridge, argument encoding, metadata normalization, result decoding, and exception mapping. Split by responsibility without changing the one public factory:

| New/modified component | Extract from current file | Contract |
|---|---|---|
| `AppFunctionSdk.kt` | public factory only | Application-context construction and configured-client lifecycle. |
| `internal/workflow/AndroidStagedClient.kt` | `StagedAndroidClient` and Android-private issuer | Adapts discovery/preflight/invoke to public stages; owns issued handles. |
| `internal/discovery/AndroidDiscoveryAdapter.kt` | `AndroidDiscoverySupport`, `AndroidMetadataNormalizer`, failure mapper | Package-scoped lookup and portable snapshot/raw-witness pair. |
| `internal/selection/SelectionRegistry.kt` | `CapabilityRegistry`, `IssuedSelection` | Bounded identity-based raw metadata provenance. |
| `internal/invocation/AndroidInvocationCoordinator.kt` | exact recheck, dependencies, bridge | Original-target recheck and the sole dispatch/terminal gate. |
| `internal/transport/AndroidArgumentEncoder.kt` | encoder | AndroidX `AppFunctionData` construction/preflight. |
| `internal/transport/AndroidResultDecoder.kt` | decoder | `GenericDocument` to `ResultEnvelope`. |

Tests should target these package-private/private seams through test-source fixtures or public behavior, not new release-visible constructors. Keep a release-AAR ABI test asserting that the facade is the only supported construction route.

### 3. Organize `agent-sdk-api` around host workflow

Replace the current mixed flat model layout (`CapabilityModels`, `DiscoveryModels`, `SelectionModels`, `WorkflowOutcomes`, and API-internal issuance) with packages or files grouped as:

```text
api/client/        AppFunctionSdkClient, diagnostics configuration/lifecycle
api/discovery/     discovery outcome, session, package/function snapshots
api/selection/     chosen function and selection outcome
api/preparation/   portable arguments, validation, confirmation, prepared call
api/invocation/    invocation outcome/result algebra
api/diagnostics/   diagnostic record, filter/query, cursor page/result
api/model/         metadata tree, portable values, canonical/fingerprint utilities
```

This is a source organization cleanup, not a second façade. Hosts begin at `AppFunctionSdkClient`, then move monotonically from discovery to choice to preparation to confirmation/invocation. The API must not add compatibility aliases for removed v2.3 types or expose Android, Room, transport, provider exception, registry, or Explorer values.

### 4. Clean-slate diagnostics and migration removal

Delete `MIGRATION_1_4`, `MIGRATION_2_4`, `MIGRATION_3_4`, `ALL_MIGRATIONS`, legacy namespace constants, schema snapshots for versions 1–3, legacy SQL fixtures, and migration/reopen tests. Define the v2.4 Room database as version 1 with only the v2.4 fixed-redacted record/entity/index schema, constructed without `addMigrations`. Existing unpublished SDK diagnostic data is intentionally discarded by the breaking cleanup; do not add destructive fallback migration, compatibility table, import job, or Explorer history bridge.

Likewise remove Explorer's independent history database, DAOs/entities, sanitizer/recovery/retention code, and all `DISPATCHING`/timeout bookkeeping. The SDK now writes terminal diagnostics after the dispatch boundary, so Explorer must render only the SDK's closed, persisted diagnostic records and make disabled/unavailable history explicit.

## Explorer Migration Shape

Modify `explorer/build.gradle.kts` to depend on `project(":agent-sdk-android")` (which brings API transitively) and remove direct App Functions, Room, KSP, Room-testing, and App Functions-testing dependencies once no Explorer production/test code imports them. Retain Compose, lifecycle, coroutines, and ordinary Android package-label lookup only if UI uses labels.

Replace these current ownership areas:

| Current Explorer area | v2.4 replacement | Removal boundary |
|---|---|---|
| `platform/AppFunctionGateway.kt`, `AppFunctionDataResultDecoder.kt`, AndroidX metadata normalizer | Public SDK client plus an Explorer `SdkWorkflowRepository` that maps portable models to display/form state. | No `androidx.appfunctions` or `android.app.appfunctions` imports in Explorer. |
| `catalog/*` global provider scan and application grouping | Explicit package-entry screen plus one session snapshot catalog. | No global catalog or service-package enumeration. |
| `forms/AppFunctionArgumentSerializer.kt` and AndroidX schema types | Form mapper against SDK `MetadataNode` and `PortableValue`. | Form output is passed to `ChosenFunction.prepare`. |
| `invocation/*` gateway dispatch, revalidation, timeout and result decoder | Prepared-call review and SDK `InvocationOutcome` mapper. | Explorer never dispatches, rechecks, retries, or generates dispatch tokens. |
| `history/*` Room rows/DAO/recovery/sanitization | SDK `DiagnosticHistoryQuery` / `DiagnosticHistoryResult` view model. | Explorer has no Room dependency/database. |
| readiness smoke dispatch that uses Explorer gateway | Keep AOSP/permission readiness checks only if needed; normal discovery/invocation proof travels through SDK. | No second general execution route. |

## Build Order

1. **Lock the target public workflow.** Define final API source layout, delete public/compatibility retirement artifacts, update the API ABI baseline and public host fixture. Do not start Explorer migration against an unstable handle model.
2. **Refactor Android behind the locked API.** Extract discovery, issuance, registry, invocation transport, and diagnostics classes; move all minting from API to Android; preserve package-scoped lookup, exact recheck, at-most-once dispatch, cancellation, and fail-open diagnostics behavior.
3. **Reset SDK diagnostics.** Introduce the new version-1 private schema and remove every old migration asset/test; prove fresh persistence/query/reopen and disabled-history behavior.
4. **Migrate Explorer in one vertical flow.** Add its Android-SDK dependency; replace global catalog with package entry; bind session → choice → prepare → review → outcome; replace Explorer Room History with SDK diagnostic pages; delete obsolete gateway/database code and dependencies.
5. **Prove public-only consumption.** Run compilation/source boundary tests, API/Android release artifact checks, Explorer unit/UI tests, then stage the AOSP package and execute a privileged API-36/Android-16 package-scoped discovery-to-history UAT.

This order avoids two dangerous half-states: an Explorer adapted to internal capability factories, and a public SDK whose Android refactor is obscured by UI migration noise.

## Boundary Tests That Must Exist

| Test level | Assertion | Failure prevented |
|---|---|---|
| API compiled ABI/source test | No public or `internal` issuance factory usable by consumer code; API has no Android/Room/Explorer imports or friend-path minting contract. | Host forging authority or API depending on Android. |
| Android release-AAR test | Only `AppFunctionSdk.create(Context[, DiagnosticsConfiguration])` is the supported construction facade; no externally callable raw-metadata/registry/gateway injection route. | Alternate production client or raw witness minting. |
| Android behavior tests | Descriptor identity—not structural equality—gates choice; multiple prepares are independent; a prepared call is consumed on every invocation attempt; exact target is rechecked once and dispatch occurs at most once. | Copied descriptor selection, stale substitution, duplicate mutation. |
| Android diagnostics tests | Fresh v2.4 database persists fixed-redacted terminal records and cursor pages; diagnostic failure does not change invocation result; no legacy migration/schema fixture remains. | Accidental compatibility baggage or diagnostic-induced call failure. |
| Explorer Gradle/source guard | Explorer declares only `:agent-sdk-android` among SDK/platform-function dependencies; production and unit-test sources reject `androidx.appfunctions`, `android.app.appfunctions`, `androidx.room`, `io.github.ole.agentsdk.android.internal`, `IssuedCapabilities`, `RoomDatabase`, and old Explorer gateway/history classes. | SDK-internal, platform, or database backdoor. |
| Explorer public-host integration test | A real public Android SDK client, backed by the smoke/provider fixture, drives package input → session rendering → choice → prepare → review → invoke → diagnostic-history mapping. Presentation-only fixtures may test reducer copy, but they must not mint SDK handles. | UI quietly relying on Android transport, an internal fake, or implementation types. |
| Artifact consumer test | A separate Android consumer compiles the Explorer-style workflow against the minified release AAR/API JAR, with no project-source or test-support dependency. | Passing only because of composite-build/internal visibility. |
| Privileged AOSP UAT | The system-image Explorer enters the Todo package, discovers it, confirms exactly one call, sees the typed outcome and an SDK-owned persisted history record after relaunch. | Unproven permission/visibility/system-image integration. |

## Anti-Patterns to Avoid

### Compatibility façade or bridge database

**What:** Preserve retired direct SDK methods, the API `IssuedCapabilities` friend seam, old diagnostic migrations, or Explorer history import/dual-write code.

**Why bad:** v2.4 explicitly permits breaking cleanup. These bridges preserve ambiguous authority paths and force every future implementation to retain untested historical data shapes.

**Instead:** Make one documented break, use one new diagnostic schema, and delete old paths/fixtures/tests as part of the same change.

### Explorer “public API” that still knows Android details

**What:** Explorer calls the SDK for discovery but imports AndroidX metadata, constructs `AppFunctionData`, or invokes a parallel gateway for execution/history.

**Why bad:** This yields two sources of truth for schema, dispatch and persistence, and makes the public-only migration claim false.

**Instead:** Map public metadata/portable values in Explorer and let the staged capability own validation, recheck, dispatch and diagnostics.

### Persisting authority in navigation or history

**What:** Serialize a `DiscoverySession`, `ChosenFunction`, `PreparedInvocation`, descriptor copy, or raw selection key across recreation/relaunch.

**Why bad:** Authority is contextual and bound to Android-private witnesses; persistence permits stale/forgeable execution paths.

**Instead:** Persist only ordinary UI input if useful; rediscover and re-prepare after process loss.

### Test-only capability minting exception

**What:** Keep `agent-sdk-test-support` as a Kotlin-friend consumer of `IssuedCapabilities`, or add public test constructors/factories after moving production minting to Android.

**Why bad:** It contradicts the all-Android issuance boundary and gives non-Android artifacts a second route to create authentic invocable capabilities. The current sealed handle types also cannot be implemented by Android, so the public contract change must be intentional rather than hidden behind Kotlin friend compilation.

**Instead:** Retire the staged fake or keep testing at presentation/reducer level; use a real Android client plus fixture provider for workflow integration.

## Scalability Considerations

| Concern | At 100 users | At 10K users | At 1M users |
|---|---|---|---|
| Per-host discovery | One entered package and bounded snapshot in memory. | Same; no global app catalog. | Same; package scoping deliberately bounds work. |
| Capability retention | Keep a small bounded registry per client. | Evict old snapshots deterministically. | Keep registry private and bounded; do not add cross-process tokens. |
| Diagnostic rows | Fixed local cap and cursor page. | Same per device/app namespace. | Same; this is local SDK evidence, not a cloud telemetry system. |
| Explorer UI | One session/form/review in memory. | Same. | Same; scale is provider metadata complexity, not user count. |

## Sources

- [Project v2.4 requirements and decisions](../PROJECT.md) — authoritative scope: breaking cleanup, Android-private minting, package-scoped Explorer, public-only boundary.
- [v2.3 roadmap](../milestones/v2.3-ROADMAP.md) — staged capability, diagnostics, and release-consumer invariants inherited by the cleanup.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — current oversized Android implementation and its private witness/dispatch seams.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/{AppFunctionSdkClient.kt,CapabilityModels.kt,internal/IssuedCapabilities.kt}` — current public staged contract and cross-module minting seam.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/{DiagnosticHistoryDatabase.kt,DiagnosticStore.kt}` — current legacy migration debt.
- `explorer/src/main/java/io/github/ole/funcexplorer/{MainActivity.kt,platform,catalog,invocation,history}` and `explorer/build.gradle.kts` — current direct platform/Room ownership to remove.
- `agent-sdk-api/src/test/.../ApiBoundaryTest.kt`, `agent-sdk-android/src/test/.../AndroidSdkAbiTest.kt`, and `explorer/src/test/.../ExplorerIndependenceTest.kt` — existing boundary-test patterns to strengthen.
