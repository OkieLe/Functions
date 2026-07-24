# Phase 7: Provider-Neutral Function Catalog - Research

**Researched:** 2026-07-24
**Domain:** AndroidX App Functions discovery, metadata normalization, and Compose catalog state
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

The following text is copied verbatim from `07-CONTEXT.md`; it is the binding phase contract. [VERIFIED: `.planning/phases/07-provider-neutral-function-catalog/07-CONTEXT.md`]

### Locked Decisions

DATA_Q7M2K9PX_START
- **D-01:** The main catalog is one application-grouped list with expandable application sections rather than an application-first drill-down or split-pane layout.
- **D-02:** Application groups are expanded when the catalog first loads; developers may collapse them manually.
- **D-03:** Applications are ordered by application label, with package name as the deterministic tie-breaker.
- **D-04:** Functions within an application are ordered by function identifier.
- **D-05:** Each function row shows the function identifier, a short description, and current enabled-state badge; tapping anywhere on the row opens full details.

### Search and Filtering
- **D-06:** Filtering updates immediately as the developer types and operates only on the currently loaded catalog. Typing never performs a platform re-query.
- **D-07:** Matching is case-insensitive literal substring matching across application label, package name, function identifier, and description. Only leading and trailing query whitespace is ignored.
- **D-08:** While filtering, only matching functions remain, applications with no matches are hidden, and matching application groups are forced expanded.
- **D-09:** Zero matches produce a dedicated `No matching functions` state that shows the active query, total unfiltered catalog count, and a Clear filter action. It must not be conflated with a genuinely empty device catalog.

### Function Detail Presentation
- **D-10:** Full function metadata opens on a dedicated detail screen with owning-application identity and normal back navigation.
- **D-11:** Detail content is ordered summary first, then identity and current status, parameters, response schema, and scope/deprecation information.
- **D-12:** Parameters and response schemas use read-only hierarchical rows that expose metadata paths, types, required/optional state, nullable state, and nested children.
- **D-13:** Expected metadata sections remain visible when values are absent and show `Not advertised`; absent metadata is not silently hidden or rendered as raw nulls.
- **D-14:** Deprecation is prominent when advertised rather than buried in raw metadata.

### Refresh, Changes, and Staleness
- **D-15:** Discovery runs automatically once when the catalog is opened. Later discovery runs only from an explicit Refresh action; there is no polling, foreground refresh, or package-broadcast-driven silent refresh in this phase.
- **D-16:** During manual refresh, the last successful catalog remains visible with a refresh indicator. A successful result replaces the catalog atomically.
- **D-17:** When refresh changes the catalog, show a transient summary with added, removed, and updated counts; the new snapshot immediately becomes authoritative.
- **D-18:** If refresh fails after a successful load, retain the last good catalog and mark it clearly `Stale`, with the bounded failure category, remediation, and Retry action.
- **D-19:** An initial-load failure has no stale snapshot and uses its dedicated permission, visibility, stale-metadata, or platform-error presentation. Loading, empty catalog, no-match filtering, stale snapshot, and terminal errors remain distinct states.

### Acceptance and Verification Boundary
- **D-20:** Continue the Phase 6 fail-closed scoped-visibility policy. The catalog must not introduce `QUERY_ALL_PACKAGES`, provider-specific exceptions, or hidden execution routes.
- **D-21:** For any verification performed against newly integrated AOSP/device behavior, pause and ask the user directly before each verification step. Local host tests and source inspection do not substitute for installed behavior.
DATA_Q7M2K9PX_END

### the agent's Discretion

DATA_R4V8N1CZ_START
- Exact Compose component decomposition, spacing, typography, icons, animation, and transient change-summary duration within the established Material developer-tool identity.
- Internal immutable catalog snapshot models, metadata normalization seams, and diff algorithm, provided all user-visible ordering, matching, and state distinctions above remain exact.
- Exact expand/collapse controls, schema-tree indentation, and copy affordances.
- Whether manually collapsed group state survives a successful refresh within the current screen session; matching groups must still expand while filtering.
DATA_R4V8N1CZ_END

### Deferred Ideas (OUT OF SCOPE)

DATA_B6H3T8WY_START
None — discussion stayed within Phase 7. Metadata-driven form controls remain Phase 8, general review and execution remain Phase 9, durable history remains Phase 10, and Functions Todo end-to-end proof remains Phase 11.
DATA_B6H3T8WY_END
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| DISC-01 | A developer can browse visible installed App Functions grouped by owning application. | Use one unfiltered alpha10 search, normalize by `(packageName, id)`, resolve each package label once, and sort label → package → function ID. [VERIFIED: `.planning/REQUIREMENTS.md`; local alpha10 AAR inspection] |
| DISC-02 | A developer can search or filter the catalog by application label, package, function identifier, or description. | Derive the filtered projection synchronously from the immutable snapshot; use trimmed, case-insensitive literal `contains` checks and never call the gateway from query changes. [VERIFIED: D-06–D-09] |
| DISC-03 | A developer can manually refresh the catalog and receive live updates when installed App Functions change. | Model initial load separately from manual refresh; retain the prior snapshot during refresh/failure, atomically replace on success, and diff normalized records by stable key. [VERIFIED: D-15–D-19] |
| DISC-04 | A developer can inspect identifiers, descriptions, parameters, response schema, scope, deprecation information, and enabled state. | Normalize all alpha10 public metadata/type subclasses into Explorer-owned detail rows. The alpha10 return object has no public scope property, so show the required Scope section as `Not advertised`, never infer it. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata] [VERIFIED: local alpha10 AAR inspection] |
| DISC-05 | A developer sees distinct loading, empty, permission, visibility, stale-metadata, and platform-error states. | Use a closed UI-state model that distinguishes no-snapshot failures from stale-snapshot failures and distinguishes successful-empty from visibility/precondition failure. [VERIFIED: D-18–D-20; existing Phase 6 readiness model] |
</phase_requirements>

## Summary

Phase 7 should deepen the existing `AndroidXAppFunctionGateway`, not create a second platform client. One call to `searchAppFunctions(AppFunctionSearchSpec())` supplies every currently visible alpha10 `AppFunctionMetadata`; the no-argument search specification has no active package/schema/function filters, while empty *sets* are treated by the implementation as an empty result. Returned metadata already includes `isEnabled`, so the catalog should build one coherent snapshot from that search rather than issue an N+1 enabled-state query for every row. [VERIFIED: local `appfunctions-1.0.0-alpha10.aar` bytecode/API inspection] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec] [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata]

The key planning unit is an immutable `CatalogSnapshot`: Explorer-owned application identity plus fully normalized function metadata and schema rows, sorted once and keyed by `(packageName, functionId)`. Filtering, expansion, detail lookup, and snapshot diffing operate only on that model. Preview AndroidX types must stop at the gateway/normalizer boundary; passing `AppFunctionMetadata` into Compose would couple UI state to an alpha API and undermine deterministic equality/diff tests. [VERIFIED: `AppFunctionGateway.kt`; `.planning/research/PITFALLS.md`; D-06 and agent-discretion normalization seam]

Refresh must be a state transition over the last successful snapshot, not a list replacement with a spinner. Initial `Loading` can end in `Ready(empty/non-empty)` or a terminal categorized error. Manual refresh preserves the snapshot, sets `isRefreshing`, then either atomically installs the new snapshot plus a transient diff or retains the old snapshot as `Stale(failure)`. A successful zero-result refresh is authoritative and reports removals; it is not an error. [VERIFIED: D-15–D-19]

**Primary recommendation:** Plan four slices in order: (1) alpha10 gateway + metadata normalization, (2) repository snapshot/diff/filter logic, (3) catalog/detail UI and in-activity back navigation, and (4) exhaustive JVM/Compose state coverage; schedule installed/AOSP verification only as an explicit user-approval checkpoint. [VERIFIED: D-21; existing Explorer architecture and tests]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Visible App Function search and failure normalization | API / Backend (local platform gateway) | Android system AppSearch boundary | Only the gateway imports preview AndroidX APIs and converts them to bounded Explorer outcomes. [VERIFIED: `AppFunctionGateway.kt`; local alpha10 implementation inspection] |
| Application label/package identity | API / Backend (local PackageManager gateway) | Android package manager | Package name is stable identity; label is display metadata resolved once per distinct package. [CITED: https://developer.android.com/health-and-fitness/health-connect/ui/data] |
| Metadata/schema normalization | API / Backend (local repository/domain) | — | Type trees, paths, cycle handling, sorting, and equality must be deterministic before presentation. [VERIFIED: D-12 and agent-discretion normalization seam] |
| Snapshot ownership, filtering, refresh, and diff | Browser / Client (Android ViewModel) | Local repository | This is screen state over an immutable local snapshot, not provider persistence or a background service. [CITED: https://developer.android.com/topic/libraries/architecture/saving-states] |
| Grouped catalog and detail rendering | Browser / Client (Compose) | — | Compose owns expansion, rows, semantic states, and normal back UI; it does not query the platform. [VERIFIED: existing `ReadinessScreen.kt` pattern] |
| Installed visibility/index authority | Android platform service boundary | AOSP product configuration | Local tests can prove mappings and state transitions but not installed indexing or scoped visibility. [VERIFIED: `06-VERIFICATION.md`; D-21] |

## Project Constraints (from AGENTS.md)

- Keep Android 16+ as the runtime floor and use the standard App Functions API integration. [VERIFIED: `AGENTS.md`]
- Keep the Explorer independent of the Functions Todo provider; do not add Todo package names, DTOs, Gradle dependencies, or provider-specific catalog logic. [VERIFIED: `AGENTS.md`; `ExplorerIndependenceTest.kt`; D-20]
- Keep AndroidX App Functions at `1.0.0-alpha10`, compile SDK 37, target/min 36, AGP 9.3.0, Gradle 9.5.0, and Java 17 production bytecode. [VERIFIED: `AGENTS.md`; `gradle/libs.versions.toml`; `explorer/build.gradle.kts`]
- Keep preview App Functions APIs behind narrow gateways and expose Explorer-owned immutable models to Compose. [VERIFIED: `AGENTS.md`; existing gateway comment and architecture]
- Use lightweight constructor/factory wiring; do not add Hilt for this phase. [VERIFIED: `AGENTS.md`; `MainActivity.kt`]
- Preserve the scoped `AppFunctionService` visibility query and fail closed; do not add `QUERY_ALL_PACKAGES`. [VERIFIED: `AGENTS.md`; `AndroidManifest.xml`; D-20]
- Use existing JUnit/Robolectric/Compose testing patterns; Robolectric SDK 36 tests run with a Java 21 test launcher while production remains Java 17 bytecode. [VERIFIED: `explorer/build.gradle.kts`; Phase 6 state decisions]
- Do not claim installed behavior from host tests. For every AOSP/device verification, stop and request user approval first. [VERIFIED: `AGENTS.md`; D-21; task constraint]
- GSD artifacts must remain synchronized through the active phase workflow. This research file is the requested phase-research artifact. [VERIFIED: `AGENTS.md`; orchestrator task]

No project-local skills exist under `.codex/skills/` or `.agents/skills/`; there are no additional skill rules for the planner. [VERIFIED: local project skill discovery]

## Standard Stack

### Core

| Library / API | Version | Purpose | Why Standard |
|---------------|---------|---------|--------------|
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10, released 2026-07-01 | `AppFunctionManager`, search spec, metadata and schema types | Already pinned and used by Phase 6; alpha10 introduced the current search surface. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] [VERIFIED: local AAR] |
| Jetpack Compose foundation/UI | 1.11.4 | Grouped `LazyColumn`, state-driven catalog/detail UI | Already present in `:explorer`; no UI dependency change is needed. [VERIFIED: `gradle/libs.versions.toml`; `explorer/build.gradle.kts`] |
| Material 3 | 1.4.0 | App bars, cards, search field, badges, progress/error surfaces | Reuses the Phase 6 developer-tool visual language. [VERIFIED: `gradle/libs.versions.toml`; `ReadinessScreen.kt`] |
| Lifecycle ViewModel + runtime-compose | 2.11.0 | Screen-level `StateFlow`, lifecycle-aware collection, automatic first load | Existing Explorer pattern and dependency. [VERIFIED: `gradle/libs.versions.toml`; `ReadinessViewModel.kt`] |
| Kotlin coroutines | 1.10.2 | Suspend search on `Dispatchers.IO`, cancellable refresh jobs | Existing gateway/ViewModel pattern. [VERIFIED: `gradle/libs.versions.toml`; `ReadinessViewModel.kt`] |

### Supporting

| Library / API | Version | Purpose | When to Use |
|---------------|---------|---------|-------------|
| Android `PackageManager` | API 36 runtime | Resolve application label and package visibility identity | Resolve once per package during snapshot creation; fall back to package name when the label cannot be loaded. [CITED: https://developer.android.com/health-and-fitness/health-connect/ui/data] |
| JUnit 4 | 4.13.2 | Pure snapshot/filter/diff/normalizer/ViewModel tests | Make this the fast per-task verification tier. [VERIFIED: `gradle/libs.versions.toml`] |
| Robolectric | 4.16.1 | API-36 PackageManager and Activity/back-stack tests | Use for host-side Android behavior only, not platform index claims. [VERIFIED: `gradle/libs.versions.toml`; `ExplorerIndependenceTest.kt`] |
| Compose UI test | 1.11.4 | Group expansion, no-match/empty/stale/error semantics, detail hierarchy, large-font reachability | Follow the existing `ReadinessScreenTest` fixture-driven style. [VERIFIED: `ReadinessScreenTest.kt`] |

### Alternatives Considered

Locked decisions remove discovery and layout alternatives. The remaining implementation choice is navigation:

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Activity-owned sealed screen state plus `BackHandler`/top-app-bar back | Add Navigation Compose | Navigation Compose is valuable for a larger graph, but Phase 7 has only catalog → detail and the project currently has no navigation dependency. Keep a deep root composable and pass only `FunctionKey`; add navigation later when the graph actually expands. [VERIFIED: current dependency catalog and `MainActivity.kt`; D-10] |
| One snapshot search | Per-function enabled queries after search | The returned alpha10 metadata already contains current `isEnabled`; N extra calls create partial-failure and latency complexity without adding a documented catalog requirement. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata] |
| Explicit manual refresh | `observeAppFunctions` flow | Alpha10 exposes observation, but D-15 explicitly forbids polling/foreground/package-driven silent refresh for this phase. Do not collect it. [VERIFIED: local AAR inspection; D-15] |

**Installation:** No new dependency is required. [VERIFIED: current `explorer/build.gradle.kts` satisfies the recommended stack]

## Package Legitimacy Audit

Not applicable: the phase should add no external package. All recommended libraries are already pinned in the repository. [VERIFIED: `gradle/libs.versions.toml`; Standard Stack]

## Architecture Patterns

### System Architecture Diagram

```text
Catalog route opens
        |
        v
CatalogViewModel (automatic load once)
        |
        v
CatalogRepository.loadSnapshot()
        |
        +--> prerequisite/readiness outcome
        |      +--> permission / visibility / unsupported --> bounded failure
        |
        +--> AppFunctionGateway.searchCatalog()
        |      +--> AndroidX AppFunctionManager
        |             +--> searchAppFunctions(AppFunctionSearchSpec())
        |             +--> visible metadata + enabled state
        |
        +--> ApplicationIdentityGateway
        |      +--> PackageManager label for each distinct package
        |
        +--> MetadataNormalizer
               +--> stable FunctionKey(package, id)
               +--> schema rows / paths / cycle-safe references
               +--> deterministic app/function ordering
        |
        v
Immutable CatalogSnapshot
        |
        +--> query projection (local only) --> grouped CatalogScreen
        |                                      |
        |                                      +--> tap FunctionKey
        |                                              |
        |                                              v
        |                                      FunctionDetailScreen
        |
        +--> explicit Refresh
               |
               +--> success --> atomic replacement + snapshot diff
               |
               +--> failure --> retain snapshot + Stale banner/retry
```

This flow keeps external service boundaries in the gateway and all presentation decisions over Explorer-owned data. [VERIFIED: established Phase 6 architecture; D-06, D-15–D-19]

### Recommended Project Structure

```text
explorer/src/main/java/io/github/ole/funcexplorer/
├── MainActivity.kt                    # wiring + Catalog/Detail route state
├── platform/
│   ├── AppFunctionGateway.kt          # alpha10 search and bounded failures
│   └── ApplicationIdentityGateway.kt  # package label resolution
└── catalog/
    ├── CatalogModels.kt               # FunctionKey, snapshot, schemas, failures
    ├── MetadataNormalizer.kt           # AndroidX -> Explorer immutable model
    ├── CatalogRepository.kt            # load, sort, label, snapshot assembly
    ├── CatalogReducer.kt               # filter, diff, expansion projection
    ├── CatalogViewModel.kt             # initial/manual refresh state machine
    ├── CatalogScreen.kt                # grouped catalog and state surfaces
    └── FunctionDetailScreen.kt         # read-only metadata hierarchy

explorer/src/test/java/io/github/ole/funcexplorer/catalog/
├── MetadataNormalizerTest.kt
├── CatalogRepositoryTest.kt
├── CatalogReducerTest.kt
└── CatalogViewModelTest.kt

explorer/src/androidTest/java/io/github/ole/funcexplorer/catalog/
├── CatalogScreenTest.kt
└── FunctionDetailScreenTest.kt
```

This structure deepens the existing gateway/ViewModel/screen seams and keeps the preview API out of Compose. [VERIFIED: `AppFunctionGateway.kt`, `ReadinessViewModel.kt`, `ReadinessScreen.kt`]

### Pattern 1: One Coherent Alpha10 Snapshot

**What:** Search once with a no-filter spec and normalize the returned `isEnabled` together with metadata:

```kotlin
// Source: official alpha10 API + locally inspected alpha10 AAR
suspend fun searchCatalog(): List<PlatformFunction> {
    val metadata = requireManager().searchAppFunctions(AppFunctionSearchSpec())
    return metadata.map(normalizer::normalize)
}
```

`AppFunctionSearchSpec()` is the correct unfiltered construction. Do not pass `emptySet()` explicitly for package or function filters: the alpha10 implementation returns an empty list for an active empty set. [VERIFIED: local alpha10 `AppSearchAppFunctionReader.searchAppFunctionsMetadata` bytecode]

### Pattern 2: Explorer-Owned Schema Tree

**What:** Convert every public alpha10 type into a display model with an explicit metadata path:

```kotlin
data class SchemaRow(
    val path: String,
    val type: String,
    val required: Boolean?,
    val nullable: Boolean,
    val description: AdvertisedText,
    val depth: Int,
    val note: String? = null,
)

sealed interface AdvertisedText {
    data class Value(val text: String) : AdvertisedText
    data object NotAdvertised : AdvertisedText
}
```

Handle `Unit`, `Boolean`, `Bytes`, `Int` (including enum values), `Long`, `Float`, `Double`, `String` (including enum values), `Array`, `Object`, `Reference`, `AllOf`, `OneOf`, and `Parcelable`. Object properties come from a map, so sort property names before emitting rows; derive child requiredness from the object `required` list. Resolve references through `components.dataTypes`, record the target, and use a visited-reference stack to emit an explicit cycle row instead of recursing forever. [VERIFIED: local alpha10 AAR public API inspection] [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionDataTypeMetadata] [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionObjectTypeMetadata]

### Pattern 3: Closed Catalog State, Snapshot Preserved Across Refresh

```kotlin
sealed interface CatalogContent {
    data object Loading : CatalogContent
    data class Ready(
        val snapshot: CatalogSnapshot,
        val query: String = "",
        val collapsedPackages: Set<String> = emptySet(),
        val isRefreshing: Boolean = false,
        val staleFailure: CatalogFailure? = null,
        val changeSummary: CatalogDiff? = null,
    ) : CatalogContent
    data class Failed(val failure: CatalogFailure) : CatalogContent
}

enum class CatalogFailure {
    PERMISSION,
    VISIBILITY,
    STALE_METADATA,
    PLATFORM_ERROR,
}
```

Represent empty and no-match as derived presentations of `Ready`, not as failures: `snapshot.functions.isEmpty()` means genuine successful empty; non-empty snapshot plus an empty filtered projection means no match. A stale snapshot is still `Ready` with `staleFailure`, keeping rows and detail navigation available. [VERIFIED: D-09 and D-16–D-19]

### Pattern 4: Stable-Key Diff

```kotlin
data class FunctionKey(val packageName: String, val functionId: String)

fun diff(old: CatalogSnapshot, new: CatalogSnapshot): CatalogDiff {
    val oldByKey = old.functions.associateBy { it.key }
    val newByKey = new.functions.associateBy { it.key }
    return CatalogDiff(
        added = (newByKey.keys - oldByKey.keys).size,
        removed = (oldByKey.keys - newByKey.keys).size,
        updated = (oldByKey.keys intersect newByKey.keys).count { key ->
            oldByKey.getValue(key) != newByKey.getValue(key)
        },
    )
}
```

Include app label and every normalized advertised field/enabled state in immutable equality so visible changes count as updates. Emit no summary when all counts are zero. Replace the snapshot before presenting the summary so detail lookup and filtering use the new authority immediately. [VERIFIED: D-17 and agent discretion]

### Pattern 5: Detail Navigation by Key

Hold only `FunctionKey` in route state. Resolve the detail record from the current snapshot and use `BackHandler` plus an app-bar back action to return to catalog; never serialize or pass AndroidX metadata through navigation. If a later successful refresh removes the selected key, show a bounded “Function no longer present in the current snapshot” state with Back, not stale detail masquerading as current. [CITED: https://developer.android.com/topic/libraries/architecture/saving-states] [VERIFIED: D-10, D-17]

### Anti-Patterns to Avoid

- **Platform types in UI state:** Alpha API churn and map/reference semantics leak into Compose; normalize at the gateway boundary. [VERIFIED: `.planning/research/PITFALLS.md`]
- **A platform call from query updates:** Violates D-06 and makes result ordering race with typing. [VERIFIED: D-06]
- **N+1 enabled checks:** Produces partial snapshots and unnecessary platform calls when `AppFunctionMetadata.isEnabled` is already returned. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata]
- **Inferring scope from an ID or package shape:** Alpha10 exposes scope constants but no public scope property on returned metadata. Display `Not advertised`. [VERIFIED: local AAR inspection] [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]
- **Treating empty search as visibility failure:** A successful zero-result search is the empty catalog; visibility requires explicit failed prerequisite/evidence. [VERIFIED: D-19; Phase 6 fail-closed diagnostics]
- **Collecting `observeAppFunctions`:** It contradicts the locked explicit-refresh-only behavior. [VERIFIED: D-15]
- **Rendering metadata via `toString()`:** Loses paths, required/nullability, hierarchy, absence semantics, and future-proof fallback behavior. [VERIFIED: D-11–D-14]
- **Adding execution affordances:** Forms and dispatch belong to Phases 8 and 9. [VERIFIED: phase boundary and deferred ideas]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Installed function registry | Package scan plus provider XML parser | AndroidX `AppFunctionManager.searchAppFunctions` | The platform/AndroidX search owns indexing, runtime enabled merge, permissions, and package visibility. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| App label lookup | Manifest/resource parsing | `PackageManager.getApplicationInfo` + `getApplicationLabel` | Resource localization and package disappearance are PackageManager concerns. [CITED: https://developer.android.com/health-and-fitness/health-connect/ui/data] |
| Lifecycle collection | Raw Activity coroutine and mutable callbacks | ViewModel `StateFlow` + lifecycle-aware Compose collection | Reuses the established screen-state seam. [VERIFIED: `ReadinessViewModel.kt`; `ReadinessScreen.kt`] |
| Detail payload transport | Parcelable/serialization of full metadata | Stable `FunctionKey` lookup in current snapshot | Keeps route state small and prevents stale alpha objects becoming authority. [CITED: https://developer.android.com/topic/libraries/architecture/saving-states] |
| Regex/fuzzy search | Regex engine or ranking algorithm | Trimmed literal `contains(ignoreCase = true)` over four locked fields | The exact matching contract is deliberately simple and deterministic. [VERIFIED: D-06–D-09] |

**Key insight:** The custom work is not discovery; it is the lossless, deterministic normalization and state machine around the official discovery result. [VERIFIED: alpha10 API surface and locked phase behavior]

## Common Pitfalls

### Pitfall 1: Empty, Filtered, and Failed Collapse Into One Blank Screen

**What goes wrong:** Permission denial, visibility failure, successful zero-result discovery, and a non-empty catalog with zero filter matches look identical. [VERIFIED: DISC-05 and D-09/D-19 identify these as distinct]

**How to avoid:** Make prerequisite/search failure a typed result; derive `Empty` only from a successful empty snapshot and `NoMatch` only from a non-empty snapshot plus active query. Test every state independently. [VERIFIED: Phase 6 bounded failure pattern]

**Warning signs:** A single `List.isEmpty()` branch chooses all empty/error UI, or exception handling writes `emptyList()`. [VERIFIED: state-model analysis]

### Pitfall 2: Refresh Destroys the Last Good Evidence

**What goes wrong:** Rows disappear during refresh or after an error, preventing inspection of the last observed state. [VERIFIED: D-16/D-18 explicitly forbid this]

**How to avoid:** Keep snapshot and filtered query in `Ready`; toggle `isRefreshing`; on error add a stale category/remediation and retry while retaining rows. [VERIFIED: D-16–D-18]

**Warning signs:** Refresh first assigns `Loading`, or catch replaces state with `Failed` even when a snapshot exists. [VERIFIED: recommended reducer invariant]

### Pitfall 3: Partial or Non-Deterministic Metadata Trees

**What goes wrong:** Object properties change order, references disappear, recursive components loop, or unknown types crash the detail screen. [VERIFIED: alpha10 includes maps, references, compositions, and multiple concrete type subclasses]

**How to avoid:** Sort map keys, preserve declared parameter order, emit explicit reference/composition rows, detect cycles by reference name, and use an `Unknown(typeName)` fallback for future subclasses. [VERIFIED: local AAR type inventory]

**Warning signs:** Recursive rendering directly over AndroidX objects; exhaustive `when` without a safe future-type fallback; object rows created from raw map iteration. [VERIFIED: preview-API compatibility analysis]

### Pitfall 4: Scope Is Invented

**What goes wrong:** The UI labels a function global/activity-scoped based on its ID or service naming even though alpha10 search metadata does not expose scope publicly. [VERIFIED: local AAR/API reference]

**How to avoid:** Always render the Scope section; show `Not advertised` for alpha10 results. Service-backed functions are documented as global, but the catalog cannot reliably prove implementation origin for every provider from the returned public object. [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]

**Warning signs:** String parsing of `#`, service-class names, or use of API-37 platform getters in the API-36 path. [VERIFIED: Android 16 compatibility boundary]

### Pitfall 5: App Labels Become Identity

**What goes wrong:** Two packages share a label, labels change with locale/update, or a misleading label hides the true target. [VERIFIED: D-03 requires package tie-breaker; package is returned identity]

**How to avoid:** Group using `(label, packageName)`, display package name prominently in group/detail, and use `(packageName, id)` as the only function key. [VERIFIED: D-03/D-10 and alpha10 fields]

**Warning signs:** Detail lookup by label, `associateBy(label)`, or package omitted from accessibility/copy text. [VERIFIED: identity analysis]

### Pitfall 6: Raw Cross-App Text Enters Logs or Rich Actions

**What goes wrong:** Provider descriptions/deprecation messages are logged, interpreted as links, or treated as trusted instructions. [VERIFIED: cross-app metadata is external input; project privacy conventions]

**How to avoid:** Render as plain selectable text, keep stable local labels/remediation separate, and never log raw metadata or exception messages. [VERIFIED: Phase 6 bounded evidence pattern]

**Warning signs:** `Log.e(..., throwable)`, automatic linkification, or snackbar-only provider messages. [VERIFIED: `.planning/research/PITFALLS.md`]

## Code Examples

### Exact Local Filtering

```kotlin
// Source: D-06–D-09
fun CatalogSnapshot.filtered(query: String): List<CatalogApplication> {
    val needle = query.trim()
    if (needle.isEmpty()) return applications

    return applications.mapNotNull { app ->
        val appMatches =
            app.label.contains(needle, ignoreCase = true) ||
                app.packageName.contains(needle, ignoreCase = true)
        val functions = app.functions.filter { function ->
            appMatches ||
                function.key.functionId.contains(needle, ignoreCase = true) ||
                function.description.orEmpty().contains(needle, ignoreCase = true)
        }
        app.copy(functions = functions).takeIf { functions.isNotEmpty() }
    }
}
```

Only `trim()` changes the query; internal whitespace remains literal, and this function has no gateway dependency. [VERIFIED: D-06/D-07]

### Atomic Refresh With Stale Retention

```kotlin
// Source: D-15–D-19 and existing ReadinessViewModel refresh pattern
fun refresh() {
    val ready = state.value as? CatalogContent.Ready ?: return
    refreshJob?.cancel()
    state.value = ready.copy(isRefreshing = true, staleFailure = null)
    refreshJob = viewModelScope.launch(workerDispatcher) {
        try {
            val next = repository.loadSnapshot()
            val change = diff(ready.snapshot, next).takeUnless(CatalogDiff::isEmpty)
            state.value = ready.copy(
                snapshot = next,
                isRefreshing = false,
                staleFailure = null,
                changeSummary = change,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: CatalogLoadException) {
            state.value = ready.copy(
                isRefreshing = false,
                staleFailure = failure.category,
            )
        }
    }
}
```

The real implementation should use a repository result/sealed exception carrying only a stable category and remediation, never raw exception text. [VERIFIED: existing Phase 6 error normalization]

### Metadata Path Emission

```kotlin
// Source: official alpha10 metadata types + D-12
fun objectRows(
    path: String,
    type: AppFunctionObjectTypeMetadata,
    depth: Int,
): List<SchemaRow> =
    type.properties.toSortedMap().flatMap { (name, child) ->
        rows(
            path = "$path.$name",
            type = child,
            required = name in type.required,
            depth = depth + 1,
        )
    }
```

Keep this AndroidX-specific traversal inside `MetadataNormalizer.kt`; expose only `SchemaRow` to the UI. [VERIFIED: gateway isolation rule]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Alpha09 provider/caller examples without the current search surface | Alpha10 `searchAppFunctions` and `functionNames` filter | 1.0.0-alpha10, 2026-07-01 | Phase 7 can use one official AndroidX search instead of custom registry access. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| API-37 platform `android.app.appfunctions` discovery APIs | AndroidX `androidx.appfunctions.AppFunctionManager` compatibility path | AndroidX alpha10 for the API-36 project runtime | Production code must not import API-37-only platform search types. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] [VERIFIED: project minSdk 36] |
| Live observation as a possible catalog mechanism | Explicit one-shot snapshot plus manual refresh | Locked Phase 7 decision | Although alpha10 has `observeAppFunctions`, this phase intentionally does not collect it. [VERIFIED: local AAR; D-15] |

**Deprecated/outdated:**

- Alpha09 snippets that omit alpha10 search/metadata changes are not a planning authority. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
- Direct API-37 platform metadata/search code is outside the Android 16 acceptance path. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]
- The milestone research suggestion to introduce `QUERY_ALL_PACKAGES` is superseded by locked D-20 and the completed Phase 6 scoped policy. [VERIFIED: D-20; `06-CONTEXT.md`]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| — | None. All implementation recommendations are derived from locked decisions, repository inspection, local artifact inspection, or current official Android documentation. | — | — |

## Open Questions (RESOLVED)

1. **Does installed API-36 AppSearch surface every planned terminal error as the expected exception/result code?**
   - What we know: alpha10 uses AppSearch on the API-36 path, and AppSearch exposes security/denied, not-found, invalid-schema, I/O, internal, and unknown result codes. [VERIFIED: local alpha10 and AppSearch 1.1.0 AAR inspection]
   - What's unclear: host/source inspection cannot prove which codes the newly integrated product emits for permission, index race, malformed/stale metadata, and visibility failures. [VERIFIED: D-21 acceptance boundary]
   - Resolution: adopt bounded deterministic mappings and fake-driven tests locally, then collect separately approved installed evidence for each emitted error-code observation. Each installed interaction remains an independent D-21 checkpoint; local mappings do not claim installed-code authority. [RESOLVED: D-21]

2. **Can Phase 7 claim an actual function scope value?**
   - What we know: the alpha10 public returned `AppFunctionMetadata` exposes no scope property, despite publishing global/activity constants. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata] [VERIFIED: local AAR]
   - What's unclear: a future alpha version or API-37 path may expose scope, but upgrading or crossing the runtime boundary is outside this phase. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
   - Resolution: for alpha10, Scope is `Not advertised`. Do not infer a value or cross the pinned runtime/version boundary. [RESOLVED: D-13]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Gradle wrapper | Builds/tests | ✓ | 9.5.0 | — [VERIFIED: `./gradlew --version`, 2026-07-24] |
| Java test launcher | Robolectric API 36 | ✓ | OpenJDK 21.0.12 shell; wrapper uses Android Studio JBR 21.0.10 | Existing `javaLauncher` configuration [VERIFIED: local version probes; `explorer/build.gradle.kts`] |
| Java production target | Explorer bytecode | ✓ | Java 17 source/target configured | — [VERIFIED: `explorer/build.gradle.kts`] |
| AndroidX AppFunctions AAR | Discovery/metadata | ✓ | 1.0.0-alpha10 in Gradle cache | Pinned repository dependency [VERIFIED: local cache; version catalog] |
| API-36 installed product/emulator | Final visibility/index proof | Not probed by instruction | — | Explicit user-approved verification checkpoint only [VERIFIED: task constraint; D-21] |

**Missing dependencies with no fallback:** None for local planning/implementation. [VERIFIED: environment audit]

**Missing dependencies with fallback:** Installed behavior was deliberately not probed; fake/host tests cover local logic but do not replace the later approved installed gate. [VERIFIED: D-21]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + coroutines-test 1.10.2 + Robolectric 4.16.1 + Compose UI test 1.11.4 [VERIFIED: version catalog] |
| Config file | `explorer/build.gradle.kts` (`includeAndroidResources`, Java 21 test launcher, API 36 Robolectric annotations) [VERIFIED: build file/tests] |
| Quick run command | `./gradlew :explorer:testDebugUnitTest --tests 'io.github.ole.funcexplorer.catalog.*'` |
| Full local suite command | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug` |

The full local command intentionally compiles but does not execute Android tests; any device/emulator execution requires a separate direct user approval under D-21. [VERIFIED: task constraint]

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| DISC-01 | Group by app; label/package/function deterministic order; stable keys; label fallback | unit + Robolectric | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogRepositoryTest'` | ❌ Wave 0 |
| DISC-02 | Exact trimmed case-insensitive literal filtering; local-only; forced expansion; no-match vs empty | unit + Compose | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogReducerTest'` | ❌ Wave 0 |
| DISC-03 | Automatic first load once; explicit refresh only; atomic success; diff counts; stale retention | unit/ViewModel | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` | ❌ Wave 0 |
| DISC-04 | All alpha10 metadata types, paths, required/nullability, reference cycles, absent sections, deprecation, enabled badge, detail back | unit + Compose | `./gradlew :explorer:testDebugUnitTest --tests '*MetadataNormalizerTest'` | ❌ Wave 0 |
| DISC-05 | Loading, empty, no-match, permission, visibility, stale-metadata, platform error, stale snapshot all distinct/actionable | unit + Compose | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` | ❌ Wave 0 |

### Required Fixture Matrix

- Gateway results: success non-empty, success empty, permission, visibility, stale-metadata, platform error, cancellation. [VERIFIED: DISC-05/D-19]
- Snapshot refresh: no change; added; removed; metadata update; enabled-only update; label update; success-to-empty; failure after success. [VERIFIED: D-16–D-18]
- Filter: blank/edge whitespace; mixed case; regex metacharacters treated literally; internal whitespace retained; app-label/package/id/description match; no match; clear. [VERIFIED: D-06–D-09]
- Metadata: every alpha10 concrete type; missing descriptions/schema/deprecation; object required/optional; nullable; nested object; known/unknown/cyclic reference; oneOf/allOf; enum; unknown future subtype fallback. [VERIFIED: local AAR inventory; D-11–D-14]
- Compose: all groups initially expanded; manual collapse; filter forces expand; entire row clickable; disabled badge semantics; stale banner does not hide rows; large font/landscape scrolling; detail back. [VERIFIED: D-01–D-05, D-08, D-10, D-18; existing Compose test conventions]

### Sampling Rate

- **Per task commit:** focused catalog unit class, normally under 30 seconds after Gradle warm-up. [VERIFIED: existing focused-test workflow pattern]
- **Per wave merge:** full local suite command above. [VERIFIED: current module build/test tasks]
- **Phase gate:** full local suite green, then stop and ask before each installed AOSP/device verification step. Local green alone cannot close installed discovery/visibility/index claims. [VERIFIED: D-21]

### Wave 0 Gaps

- [ ] `catalog/MetadataNormalizerTest.kt` — fixtures for every alpha10 metadata type, paths, absence, unknowns, and cycles.
- [ ] `catalog/CatalogRepositoryTest.kt` — unfiltered search, labels, ordering, and bounded failure mapping.
- [ ] `catalog/CatalogReducerTest.kt` — deterministic filtering, expansion, diff, and no-match semantics.
- [ ] `catalog/CatalogViewModelTest.kt` — initial/refresh/stale/terminal state transitions and cancellation.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogScreenTest.kt` — runnable API-36 Robolectric Compose coverage for grouped list, semantic states, refresh indicator, badges, full-row click, and large font.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/FunctionDetailScreenTest.kt` — runnable API-36 Robolectric Compose coverage for ordered sections, hierarchical rows, absent metadata, prominent deprecation, and back.
- [ ] Extend `ExplorerIndependenceTest.kt` so new catalog production sources still contain no Todo package/identifier coupling and do not add `QUERY_ALL_PACKAGES`.

No test-framework installation is needed. [VERIFIED: existing Explorer dependencies]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No user authentication is introduced in discovery. [VERIFIED: phase boundary] |
| V3 Session Management | no | No session/token state is introduced. [VERIFIED: phase boundary] |
| V4 Access Control | yes | Reuse Phase 6 support, restricted execution-permission, and scoped package-visibility prerequisites; fail closed before discovery. [VERIFIED: `ReadinessRepository.kt`; D-20] |
| V5 Input Validation | yes | Treat filter text as literal; normalize all external metadata as plain data; handle unknown/cyclic schema types explicitly. [VERIFIED: D-07/D-12; untrusted-input boundary] |
| V6 Cryptography | no | No cryptographic operation or secret storage is introduced. [VERIFIED: phase boundary] |

### Known Threat Patterns for Android App Functions Catalog

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Misleading application label impersonates another package | Spoofing | Always display and key by package name; label is secondary presentation. [VERIFIED: D-03/D-10] |
| Raw provider description/deprecation text becomes an action/instruction | Spoofing / Elevation | Render plain text only, do not linkify/execute, and keep actions locally defined. [VERIFIED: untrusted-input boundary] |
| Permission/visibility failure is presented as empty | Repudiation | Typed prerequisite failures and distinct evidence/remediation; never convert exceptions to empty results. [VERIFIED: DISC-05/D-19] |
| Deep/cyclic component references exhaust traversal | Denial of Service | Resolve iteratively or with a visited-reference stack; emit cycle markers and use lazy flattened rows. [VERIFIED: alpha10 reference/component model] |
| Cross-app metadata leaks to production logs/clipboard | Information Disclosure | No raw metadata/exception logging; copy only by explicit user action and label source. [VERIFIED: Phase 6 bounded evidence pattern] |
| Broad package permission expands inventory beyond policy | Information Disclosure | Preserve service-scoped `<queries>` and forbid `QUERY_ALL_PACKAGES`. [VERIFIED: D-20; manifest] |

## Sources

### Primary (HIGH confidence)

- Local `appfunctions-1.0.0-alpha10.aar` public API and bytecode — exact search overloads, no-filter constructor, returned metadata fields, type subclasses, observation surface, empty-set behavior, and lack of a public returned scope property.
- Local `appsearch-1.1.0.aar` — result-code inventory used by the AndroidX API-36 reader.
- `explorer/` production and test sources — established gateway, readiness, ViewModel, Compose, factory, independence, API-36 Robolectric, and UI-test patterns.
- `.planning/phases/07-provider-neutral-function-catalog/07-CONTEXT.md` — locked Phase 7 behavior.
- `.planning/phases/06-authorized-explorer-foundation/06-VERIFICATION.md` — verified local/installed authority boundary.

### Secondary (MEDIUM confidence)

- https://developer.android.com/jetpack/androidx/releases/appfunctions — alpha10 release date and search API changes.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager — AndroidX manager contract.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec — search filters and visibility.
- https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionMetadata — returned metadata fields and enabled state.
- https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionDataTypeMetadata — public schema type hierarchy and nullable/description fields.
- https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionObjectTypeMetadata — object properties/required/qualified name.
- https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionDeprecationMetadata — deprecation message.
- https://developer.android.com/reference/kotlin/androidx/appfunctions/metadata/AppFunctionPackageMetadata — package metadata/app metadata resolution.
- https://developer.android.com/topic/libraries/architecture/saving-states — ViewModel vs small saved route state.
- https://developer.android.com/health-and-fitness/health-connect/ui/data — PackageManager label/icon resolution pattern.

### Tertiary (LOW confidence)

- None.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — no new dependencies; versions are pinned and locally present. [VERIFIED: version catalog and Gradle cache]
- Architecture: HIGH — follows locked decisions and verified Phase 6 seams. [VERIFIED: context and source inspection]
- Alpha10 metadata mapping: HIGH — current official reference cross-checked against local AAR bytecode. [VERIFIED: AAR] [CITED: official reference]
- Installed failure taxonomy: MEDIUM — deterministic local mappings are plan-ready, but exact product-emitted codes require the prohibited-until-approved installed check. [VERIFIED: D-21]
- Pitfalls: HIGH for local state/normalization; MEDIUM for installed indexing behavior. [VERIFIED: code/context and authority boundary]

**Research date:** 2026-07-24
**Valid until:** 2026-08-07 — App Functions is alpha and changed materially in alpha10; re-check release notes before any dependency upgrade. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
