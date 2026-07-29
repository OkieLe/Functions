# Phase 12: SDK Contract & Scoped Discovery - Research

**Researched:** 2026-07-29  
**Domain:** Portable Kotlin SDK contract and Android 16+/API-37 App Functions discovery boundary  
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Public SDK shape
- **D-01:** Ship two independently publishable modules: pure Kotlin `agent-sdk-api` and Android `agent-sdk-android`.
- **D-02:** Hosts create the Android implementation through `AppFunctionSdk.create(context)`; the returned public client exposes only portable interfaces and models.
- **D-03:** Public contracts use matching SDK binaries for compatibility; do not add embedded DTO schema versions in this release.
- **D-04:** Expose public portable interfaces so host apps can provide custom fakes.
- **D-05:** Publish only completed discovery and selection operations in Phase 12; do not reserve an unfinished invocation API.
- **D-06:** Discovery is a suspending one-shot operation returning immutable data, not a stream.
- **D-07:** Public models use Kotlinx Serialization annotations; hosts own JSON encoding, storage, and transport choices.

### Discovery outcomes
- **D-08:** Expected discovery conditions are sealed, serializable results rather than exceptions.
- **D-09:** A visible package with no advertised App Functions returns `Success(emptyList())`.
- **D-10:** Canonical function identity, not provider display text, determines deterministic ordering.
- **D-11:** When absence and package-visibility filtering cannot be proven apart, report conservative `PackageUnavailable`; never claim a visibility restriction without evidence.
- **D-12:** Failures contain a stable closed code plus a bounded, non-sensitive developer-readable message; provide neither retry hints nor retry behavior.
- **D-13:** A package snapshot may succeed partially: valid descriptors coexist with rejected-function entries.
- **D-14:** Rejected entries carry identity when available, a closed rejection category, and a bounded reason.
- **D-15:** Reject blank or syntactically invalid package names locally. Reject duplicate package/function identities instead of choosing or merging a descriptor.
- **D-16:** Include enabled state as snapshot-scoped advisory data only; dispatch must recheck it in Phase 14.

### Selection validity
- **D-17:** `SelectedFunction` uses an opaque SDK-owned fingerprint over the full normalized callable contract.
- **D-18:** Fingerprint mismatch produces a structured stale-selection result; the SDK never refreshes, replaces, or substitutes a target.
- **D-19:** Selections are minimal portable tokens: package name, function ID, scope, and fingerprint only.
- **D-20:** A serialized selection may survive a process restart but must be explicitly matched/revalidated against fresh discovery before later use. Revalidation returns only `Valid` or `Stale`.
- **D-21:** Discover activity-scoped and unknown-scope functions, but mark them unselectable (`UnsupportedScope` where applicable). Only enabled global functions can produce a v2.1 selection.

### Descriptor detail
- **D-22:** Expose the full normalized metadata tree through a typed portable node algebra, not raw AndroidX objects or schema blobs.
- **D-23:** Full metadata is loss-aware and bounded: cycles, oversized trees, and oversized provider text use explicit cycle/truncation markers, never silent loss or unbounded traversal.
- **D-24:** Provider text uses explicit `NotAdvertised`, `Value`, and `Truncated` states.
- **D-25:** Canonicalize every metadata collection for stable serialization and fingerprints.
- **D-26:** Preserve named-schema identity, parameter/response trees, scalar constraints, reference/composition identity, and resolved children where available.
- **D-27:** New or unknown AndroidX metadata becomes an explicit unsupported/unknown node containing its path and category.
- **D-28:** Return a package-level snapshot containing package/app metadata, valid functions, and rejection entries.

### the agent's Discretion

- Exact portable type names, node-budget values, canonical encoding mechanics, module coordinates, and internal AndroidX adapter structure remain for research and planning, provided they honor the locked public semantics above.

### Deferred Ideas (OUT OF SCOPE)

- Persistent diagnostic history, full request/result capture controls, and viewport querying — later milestone scope.
- Privileged AOSP host-integration proof and release hardening — later milestone scope.
- Explorer migration — later milestone scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| SDKD-01 | Scoped deterministic serializable discovery. | One-shot gateway, sorted snapshot, canonical normalizer, immutable models. |
| SDKD-02 | Closed availability/visibility/absence outcomes. | Android permission/visibility matrix and conservative error classifier. |
| SDKD-03 | Immutable explicit selection from a descriptor. | Fingerprint, scope gate, and revalidation contract. |
| SDKI-05 | SDK remains independent of Todo and Explorer. | One-way API → Android dependency graph and ABI checks. |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Android 16+ is the product floor; local persistence and opaque Todo IDs are project constraints, but this phase must not depend on the Todo app. [VERIFIED: AGENTS.md]
- Start file-changing work through a GSD workflow; this research is produced by the Phase 12 planning workflow. [VERIFIED: AGENTS.md]
- Add no reverse dependency from either SDK module to `:explorer`, `:app`, or `:explorer-smoke-provider`; Explorer migration is deferred. [VERIFIED: 12-CONTEXT.md]

## Summary

Build the SDK as a strict two-tier dependency graph: `agent-sdk-api` is a Kotlin/JVM library containing every host-visible interface, result, descriptor, node, selection, and fake seam; `agent-sdk-android` is an Android library that depends on the API module and contains `AppFunctionSdk.create(Context)`, AndroidX/platform callers, availability mapping, and normalization. The API module must not import Android, AndroidX App Functions, Bundle, Parcelable, Room, Explorer, or Todo types. [VERIFIED: 12-CONTEXT.md] [CITED: https://kotlinlang.org/docs/serialization.html]

The actual alpha10 caller API is suitable for one-shot package filtering: `AppFunctionManager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName)))` is suspend and returns a list. Cross-package results are constrained both by the privileged discovery/execute permission and `PackageManager.canPackageQuery`; an empty search alone cannot prove whether no functions exist or the package was filtered. Explicitly probe package visibility only when the platform can provide evidence; otherwise return the locked conservative `PackageUnavailable`. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec] [CITED: https://developer.android.com/reference/android/content/pm/PackageManager]

The primary implementation risk is scope. Android platform `AppFunctionMetadata.getScope()` is an API-37 property, but alpha10's public `androidx.appfunctions.metadata.AppFunctionMetadata` exposes only scope constants, not a per-function getter; its source adapter maps the platform metadata to the wrapper without retaining scope. The Android adapter must therefore use the API-37 platform search path to obtain `Global`/`Activity` scope, and represent alpha10-only/API-36 scope as `Unknown` and unselectable. Never infer global scope from a service-looking descriptor. [VERIFIED: local alpha10 source artifact] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]

**Primary recommendation:** Create portable API models and canonical fingerprinting first; behind a single Android-internal gateway, prefer API-37 platform discovery for scope, use alpha10 only to normalize metadata where needed, and return `UnknownScope` rather than accidentally issuing a selectable target.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Public descriptors, results, selections, fingerprints | Kotlin SDK API | — | Must remain portable, serializable, fakeable, and Android-free. [VERIFIED: 12-CONTEXT.md] |
| Android App Functions search, permission and visibility probing | Android SDK adapter | Android platform | The platform owns access control and package visibility. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Scope extraction | Android SDK adapter | Android API 37 | Platform metadata owns the per-function scope getter. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] |
| Normalization, budget enforcement, canonical bytes | Kotlin SDK API | Android SDK adapter | Result models and determinism are portable; adapter maps vendor objects at the boundary. [VERIFIED: 12-CONTEXT.md] |
| Package/app display metadata lookup | Android SDK adapter | PackageManager | It reads another package's resources and can fail/return absent. [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionPackageMetadata] |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Kotlin JVM + Kotlin serialization compiler plugin | Match repository Kotlin 2.2.10 | Compile the pure API module and generate `@Serializable` serializers. | Kotlin documentation requires the serialization plugin for generated serializers. [CITED: https://kotlinlang.org/docs/serialization-get-started.html] |
| `org.jetbrains.kotlinx:kotlinx-serialization-core` | 1.8.1 (existing repository pin) | Portable `@Serializable` annotations and sealed-model serializers. | Core is the documented dependency when the SDK itself must not dictate host JSON/CBOR/Proto format. [VERIFIED: gradle/libs.versions.toml] [CITED: https://kotlinlang.org/docs/serialization.html] |
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10 | Internal Android metadata adapter for API-36 compatibility and typed metadata trees. | Official alpha10 release supplies the caller/metadata wrapper used by the existing Explorer. [VERIFIED: gradle/libs.versions.toml] [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Android platform App Functions API | compileSdk 37; guarded API 37 path | Authoritative per-function scope and package-scoped search on the current platform surface. | `getScope()` and platform `searchAppFunctions` are API-37 APIs. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|-------------|-------------|
| `kotlinx-coroutines-core` | repository 1.10.2 | `suspend` API and cancellation propagation. | Discovery API and Android bridge. [VERIFIED: gradle/libs.versions.toml] |
| JUnit 4 + Robolectric | repository 4.13.2 / 4.16.1 | Fast unit and Android adapter tests. | Pure model/fingerprint tests plus adapter failure mapping. [VERIFIED: gradle/libs.versions.toml] |
| `androidx.appfunctions:appfunctions-testing` | 1.0.0-alpha10 | Alpha10 discovery behavior tests where test helpers fit. | Keep it test-only inside `agent-sdk-android`. [VERIFIED: gradle/libs.versions.toml] [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| API + Android modules | One Android-only SDK module | Violates D-01 and makes fake hosts/public ABI depend on Android. [VERIFIED: 12-CONTEXT.md] |
| API-37 scope gateway plus `Unknown` fallback | Alpha10 wrapper scope constants | The wrapper has no per-metadata scope getter, so constants cannot classify a returned function. [VERIFIED: local alpha10 source artifact] |
| SHA-256 of canonical UTF-8 serialization | Kotlin `hashCode()` / ad-hoc concatenation | Runtime hash codes and delimiter-free concatenation are not portable serialized identities. [ASSUMED] |

**Installation:**

```kotlin
// agent-sdk-api/build.gradle.kts
implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1")

// agent-sdk-android/build.gradle.kts
implementation(project(":agent-sdk-api"))
implementation(libs.appfunctions)
```

The Android module may apply the Android library plugin; the API module should apply Kotlin JVM plus Kotlin serialization and must not apply an Android plugin. The publication group/artifact coordinates are discretionary; use a single shared group and explicit `agent-sdk-api`/`agent-sdk-android` artifact IDs. [VERIFIED: 12-CONTEXT.md] [ASSUMED]

## Package Legitimacy Audit

Maven is outside the supported `package-legitimacy` seam ecosystems (npm, PyPI, crates), so its automatic gate cannot issue a Maven verdict. The recommended artifacts are already pinned in this repository and are confirmed by their official Kotlin/Android documentation. [VERIFIED: package-legitimacy seam usage] [VERIFIED: gradle/libs.versions.toml]

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| `org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1` | Google Maven/Maven Central | existing pin | — | Kotlin | Official documentation confirms artifact family; use existing pin. [CITED: https://kotlinlang.org/docs/serialization.html] | Approved |
| `androidx.appfunctions:appfunctions:1.0.0-alpha10` | Google Maven | released 2026-07-01 | — | AndroidX | Official AndroidX release notes confirm artifact/version. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] | Approved |

**Packages removed due to [SLOP] verdict:** none.  
**Packages flagged as suspicious [SUS]:** none.

## Architecture Patterns

### System Architecture Diagram

```text
Host application
  │ AppFunctionSdk.create(context)
  ▼
agent-sdk-android ──────► Internal PlatformGateway
  │                              │
  │ portable AppFunctionClient    ├─ API 37 platform search: identity + scope
  ▼                              ├─ alpha10 metadata adapter: callable graph
agent-sdk-api                       └─ PackageManager: evidence-only visibility/app metadata
  │
  ├─ validate package → Availability / PackageUnavailable / Success
  ├─ normalize & bound metadata → valid descriptors + rejected entries
  ├─ canonical UTF-8 representation → SHA-256 fingerprint
  └─ explicit descriptor selection / fresh-snapshot revalidation
```

The gateway must return one internal raw snapshot per request and must not publish Android objects outside the adapter. Cancellation is rethrown unchanged; all expected availability and malformed-metadata cases map to portable results. [VERIFIED: explorer AppFunctionGateway.kt] [VERIFIED: 12-CONTEXT.md]

### Recommended Project Structure

```text
agent-sdk-api/
└── src/main/kotlin/.../api/
    ├── AppFunctionClient.kt       # public fakeable interface
    ├── DiscoveryModels.kt         # sealed results, snapshot, rejected entries
    ├── SelectionModels.kt         # token, create/revalidate results
    ├── MetadataNodes.kt           # portable typed node algebra
    └── CanonicalFingerprint.kt    # internal canonical encoding/digest
agent-sdk-android/
└── src/main/kotlin/.../android/
    ├── AppFunctionSdk.kt          # Context factory only public Android entry
    ├── AndroidDiscoveryClient.kt
    ├── PlatformGateway.kt          # API checks, platform/AndroidX calls
    ├── AndroidMetadataNormalizer.kt
    └── DiscoveryFailureMapper.kt
```

### Pattern 1: Closed portable client contract

**What:** Publish a minimal `AppFunctionClient` with only `suspend fun discover(packageName)` plus selection and revalidation operations; all return types are immutable `@Serializable` data/sealed models. [VERIFIED: 12-CONTEXT.md]

**When to use:** Every host integration and fake. Do not put `Context`, `Flow`, AndroidX types, or a future invocation method on this interface. [VERIFIED: 12-CONTEXT.md]

```kotlin
@Serializable
sealed interface DiscoveryResult {
    @Serializable data class Success(val snapshot: PackageSnapshot) : DiscoveryResult
    @Serializable data class PackageUnavailable(val message: BoundedText) : DiscoveryResult
    @Serializable data class Unavailable(val code: AvailabilityCode, val message: BoundedText) : DiscoveryResult
    @Serializable data class InvalidRequest(val code: RequestCode, val message: BoundedText) : DiscoveryResult
}

interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult
    fun select(descriptor: FunctionDescriptor): SelectionResult
    fun revalidate(selection: SelectedFunction, snapshot: PackageSnapshot): SelectionValidity
}
```

The names above are recommended discretionary names, not a replacement for the locked semantics. [ASSUMED]

### Pattern 2: Two-source scope-aware raw discovery

**What:** On API 37, call the platform manager once for the requested package and use each platform metadata object's `name`/`scope` as the scope authority; independently map the alpha10 metadata graph by `(packageName, id)`. On API 36 where the direct platform getter does not exist, normalize alpha10 data but assign `Unknown` scope. [VERIFIED: local alpha10 source artifact] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata]

**When to use:** The Android adapter only. Reconcile duplicate/missing identities explicitly: a duplicate is a rejected entry; a platform/alpha mismatch is either an `Unknown`-scope descriptor or rejected with a bounded adapter reason, never silently merged. [VERIFIED: 12-CONTEXT.md]

### Pattern 3: Loss-aware normalizer with deterministic traversal

**What:** Recursively convert alpha10 parameters, response, and `components.dataTypes` into a sealed `MetadataNode` algebra: scalar (with nullable and enum constraints), array, object (sorted properties and sorted required names), reference (identity plus resolved child when available), all-of/one-of (preserve declared order or sort by canonical child bytes), parcelable, unit, `Cycle`, `Truncated`, and `Unsupported(path, category)`. [VERIFIED: local alpha10 source artifact] [VERIFIED: MetadataNormalizer.kt] [VERIFIED: 12-CONTEXT.md]

**When to use:** Every platform metadata conversion before computing a fingerprint or returning a descriptor. Maintain an active reference stack, not a global visited set, so repeated non-cyclic components remain represented while genuine back-edges emit `Cycle`. [VERIFIED: MetadataNormalizer.kt]

### Pattern 4: Canonical callable-contract fingerprint

**What:** Canonically encode only normalized callable data: identity, scope, enabled advisory state, schema/deprecation/text states, ordered parameters, response, named components, and every marker. Use fixed field names/type tags, UTF-8, length-prefixed strings, sorted maps/sets, and deterministic list ordering; digest the bytes with SHA-256 and expose lowercase hexadecimal as the opaque fingerprint. [ASSUMED]

**When to use:** Once per accepted descriptor and again while revalidating it against a fresh snapshot. Never include app label, wall-clock data, object identity, platform class name, or `toString()` output. [ASSUMED]

### Anti-Patterns to Avoid

- **Treating empty scoped search as no functions:** filtered visibility and absence can produce the same empty result; return `Success(emptyList())` only after the package is demonstrably visible, otherwise use `PackageUnavailable`. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec] [VERIFIED: 12-CONTEXT.md]
- **Using `observeAppFunctions`:** it is a `Flow` and conflicts with D-06 one-shot discovery. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [VERIFIED: 12-CONTEXT.md]
- **Assuming alpha10 metadata's `isEnabled` is a live dispatch guarantee:** discovery metadata can become stale and alpha10 source notes the static enabled configuration may be changed at runtime. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [VERIFIED: local alpha10 source artifact]
- **Flattening references/compositions:** it destroys identity and changes future conversion semantics; retain the reference/composition node and attach a separately bounded resolved child. [VERIFIED: 12-CONTEXT.md]
- **Leaking platform exceptions/messages:** map to a closed code and bounded non-sensitive text; preserve `CancellationException` only. [VERIFIED: 12-CONTEXT.md] [VERIFIED: explorer AppFunctionGateway.kt]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| App Function discovery | Manifest/XML/AppSearch crawler | `AppFunctionManager.searchAppFunctions` behind the adapter | It enforces the platform's permissions, scoped filters, and metadata inventory. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Package visibility policy | Guessed installed-package lists | `PackageManager.canPackageQuery` plus package lookup as evidence | Android filters package queries; both availability and visibility may produce `NameNotFoundException`. [CITED: https://developer.android.com/reference/android/content/pm/PackageManager] |
| Serialization transport | SDK-owned JSON singleton | `kotlinx-serialization-core` annotations only | D-07 leaves host encoding/storage/transport choices to hosts. [VERIFIED: 12-CONTEXT.md] [CITED: https://kotlinlang.org/docs/serialization.html] |
| Metadata traversal | Unbounded recursive mapping | Bounded normalizer with explicit marker nodes | Provider metadata may be cyclic, oversized, or unknown. [VERIFIED: 12-CONTEXT.md] |

**Key insight:** The SDK should own portable meaning and canonicalization, while Android owns discovery authority and package visibility; crossing that boundary must be explicit and one-way. [VERIFIED: 12-CONTEXT.md]

## Common Pitfalls

### Pitfall 1: Scope loss through the alpha10 wrapper
**What goes wrong:** A descriptor is assumed global because the alpha10 wrapper exposes `SCOPE_GLOBAL`/`SCOPE_ACTIVITY` constants, but no per-result scope property.  
**Why it happens:** The alpha10 wrapper's public metadata API does not expose `getScope()`; its platform mapping does not retain the source scope. [VERIFIED: local alpha10 source artifact] [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]  
**How to avoid:** Make API-37 platform metadata the scope source and emit `Unknown` scope on the fallback. `select()` must accept only `Global` + snapshot-enabled descriptors. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] [VERIFIED: 12-CONTEXT.md]  
**Warning signs:** An adapter test can construct/receive activity metadata but returns a selectable token, or the selection test passes without an API-level scope fixture. [ASSUMED]

### Pitfall 2: Overclaiming package visibility
**What goes wrong:** An empty result is labelled “visibility restricted,” or a `NameNotFoundException` is labelled “package absent.”  
**Why it happens:** Android package filtering hides packages and package APIs can report not found when a package is unavailable to the caller. [CITED: https://developer.android.com/training/package-visibility] [CITED: https://developer.android.com/reference/android/content/pm/PackageManager]  
**How to avoid:** Only emit a distinct visibility outcome when an evidence probe establishes it; otherwise report `PackageUnavailable`. [VERIFIED: 12-CONTEXT.md]  
**Warning signs:** Outcome mapping has no “cannot distinguish” branch. [ASSUMED]

### Pitfall 3: Fingerprinting an incomplete or nondeterministic graph
**What goes wrong:** Stable selections become stale spuriously, or materially different callable contracts share a fingerprint.  
**Why it happens:** Maps/sets, provider text, components, resolved references, or loss markers are omitted or iterated nondeterministically. [VERIFIED: 12-CONTEXT.md]  
**How to avoid:** Normalize first, include every callable-contract field/marker, sort all unordered collections, and digest a specified byte grammar. Golden tests must verify equality across insertion orders and inequality for every semantic change. [ASSUMED]  
**Warning signs:** Hash input uses `toString()`, `hashCode()`, reflection order, or mutable AndroidX values. [ASSUMED]

### Pitfall 4: Treating metadata as trusted instructions
**What goes wrong:** Provider descriptions are rendered or used as instructions without bounds and may carry hostile/unbounded text.  
**Why it happens:** App metadata is cross-package input and descriptions are designed for agent guidance. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionAppMetadata]  
**How to avoid:** Treat provider text as data; truncate by a documented character/code-point limit into `Truncated(originalLength, prefix)` and never execute/interpret it. [VERIFIED: 12-CONTEXT.md]

## Code Examples

### Scoped one-shot bridge

```kotlin
// Android-internal; never part of agent-sdk-api's public ABI.
private suspend fun searchPackage(packageName: String): List<AppFunctionMetadata> {
    return requireNotNull(androidxManager).searchAppFunctions(
        AppFunctionSearchSpec(packageNames = setOf(packageName)),
    )
}
```

The alpha10 method is suspend and its `AppFunctionSearchSpec` package filter is conjunctive with other criteria. Keep the explicit post-filter `metadata.packageName == packageName` as a defensive invariant before normalization. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec]

### Explicit selection and revalidation

```kotlin
fun select(descriptor: FunctionDescriptor): SelectionResult = when {
    descriptor.scope != FunctionScope.Global -> SelectionResult.UnsupportedScope
    !descriptor.enabledAtDiscovery -> SelectionResult.DisabledAtDiscovery
    else -> SelectionResult.Selected(
        SelectedFunction(
            packageName = descriptor.packageName,
            functionId = descriptor.functionId,
            scope = descriptor.scope,
            fingerprint = descriptor.fingerprint,
        ),
    )
}

fun revalidate(selection: SelectedFunction, snapshot: PackageSnapshot): SelectionValidity {
    val current = snapshot.functions.singleOrNull {
        it.packageName == selection.packageName && it.functionId == selection.functionId &&
            it.scope == selection.scope
    }
    return if (current?.fingerprint == selection.fingerprint) SelectionValidity.Valid else SelectionValidity.Stale
}
```

This deliberately does no refresh, re-ranking, fallback, retry, or invocation. [VERIFIED: 12-CONTEXT.md]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Alpha09/provider examples | Alpha10 caller/metadata API plus `AppFunctionServiceEntryPoint` provider change | alpha10, 2026-07-01 | Do not copy alpha09 package/service samples into this SDK boundary. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| API-36 platform metadata | API-37 platform metadata has explicit `getScope()` | API 37 | Scope-aware selections must be guarded or conservatively unknown on API 36. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] |

**Deprecated/outdated:**
- Using Explorer's `AndroidXAppFunctionGateway` as an SDK dependency is out of scope; reuse its narrow-boundary ideas only. [VERIFIED: 12-CONTEXT.md]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A SHA-256, length-prefixed UTF-8 canonical byte grammar is the best fingerprint implementation. | Architecture Patterns | Fingerprints could be incompatible with future planned persistence if later changed. |
| A2 | Recommended public type names and SDK publication group should be adopted. | Architecture Patterns / Standard Stack | Renaming churn, not semantic divergence. |
| A3 | A conservative Java-style package-name grammar is sufficient for D-15. | Validation Architecture | May reject a valid Android package or admit an invalid one; specify and test before implementation. |

## Open Questions

1. **API-36 scope fulfillment**
   - What we know: API-37 platform metadata exposes scope; alpha10 public metadata does not expose it per function. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata] [CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]
   - What's unclear: Whether v2.1 must issue global selections on Android 16/API 36, where scope cannot be established through the alpha10 public caller surface.
   - Recommendation: Plan an API-37 scope-aware path and API-36 `Unknown`/unselectable fallback. If API-36 selection is mandatory, stop before implementation and obtain an approved platform/API solution rather than guessing scope.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK | Gradle/Kotlin compilation | ✓ | 21 for existing test task; project production target is 17 | — [VERIFIED: explorer/build.gradle.kts] |
| Gradle wrapper | build/test tasks | ✓, but sandbox lock-file write was denied | 9.5.0 | Run verification in normal workspace/execution environment. [VERIFIED: gradle wrapper failure] |
| AndroidX appfunctions artifact | Android adapter | ✓ | 1.0.0-alpha10 source/AAR cached | Google Maven if cache absent. [VERIFIED: local Gradle cache] |
| Android API 37 compile surface | scope-aware platform bridge | ✓ in repository configuration | compileSdk 37 | API-36 fallback returns unknown scope. [VERIFIED: explorer/build.gradle.kts] |

**Missing dependencies with no fallback:** none identified.  
**Missing dependencies with fallback:** Gradle test execution could not acquire its user-cache lock in this sandbox; use the normal approved Gradle environment. [VERIFIED: Gradle wrapper failure]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2, Robolectric 4.16.1, AndroidX App Functions testing alpha10. [VERIFIED: gradle/libs.versions.toml] |
| Config file | Module Gradle files; existing Explorer enables Android resources for unit tests. [VERIFIED: explorer/build.gradle.kts] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-android:test` |
| Full suite command | `./gradlew testDebugUnitTest` plus API-37 instrumented discovery tests when a privileged image is available. [ASSUMED] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SDKD-01 | One-package input emits immutable, serializable descriptors sorted by `(packageName, functionId)`; equivalent graph insertion order yields identical fingerprint. | unit | `./gradlew :agent-sdk-api:test --tests '*Discovery*'` | ❌ Wave 0 |
| SDKD-01 | Adapter passes exactly one package-name filter and post-filters foreign responses. | Robolectric/unit | `./gradlew :agent-sdk-android:test --tests '*AndroidDiscovery*'` | ❌ Wave 0 |
| SDKD-02 | Expected failures map to closed outcomes; cancellation escapes; unproven absence/visibility maps to `PackageUnavailable`. | unit | `./gradlew :agent-sdk-android:test --tests '*FailureMapper*'` | ❌ Wave 0 |
| SDKD-02 | API-37 device/privileged host distinguishes permission/visibility evidence and scoped discovery. | instrumented/manual authority | `./gradlew :agent-sdk-android:connectedDebugAndroidTest` | ❌ Wave 0 |
| SDKD-03 | Only enabled global descriptors select; unknown/activity/disabled reject; fresh snapshot returns only `Valid` or `Stale`. | unit | `./gradlew :agent-sdk-api:test --tests '*Selection*'` | ❌ Wave 0 |
| SDKI-05 | Public API jar has no forbidden Android/AndroidX/Explorer/Todo/Room symbols and module graph is API ← Android only. | build/ABI test | `./gradlew :agent-sdk-api:test :agent-sdk-android:test` plus a bytecode/forbidden-import check | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** `./gradlew :agent-sdk-api:test :agent-sdk-android:test`
- **Per wave merge:** `./gradlew testDebugUnitTest`
- **Phase gate:** Full unit suite green; API-37 privileged-device scope/visibility proof is recorded before claiming real-host completion. [VERIFIED: 12-CONTEXT.md]

### Wave 0 Gaps

- [ ] `agent-sdk-api/src/test/.../CanonicalFingerprintTest.kt` — canonical ordering, marker inclusion, and change sensitivity.
- [ ] `agent-sdk-api/src/test/.../SelectionTest.kt` — selection gate and two-outcome revalidation.
- [ ] `agent-sdk-api/src/test/.../MetadataNodeSerializationTest.kt` — polymorphic sealed-model round trips and immutable collections.
- [ ] `agent-sdk-android/src/test/.../AndroidMetadataNormalizerTest.kt` — reference cycles, unknown types, text/node budgets, duplicate identity rejection.
- [ ] `agent-sdk-android/src/test/.../DiscoveryFailureMapperTest.kt` — conservative availability/visibility outcomes and cancellation.
- [ ] `agent-sdk-android/src/androidTest/.../ScopedDiscoveryTest.kt` — API-37 platform scope against a controlled provider/privileged host.
- [ ] Add a JVM/bytecode dependency-direction test or equivalent Gradle task before publishing SDK artifacts.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | Host/platform privilege is configured externally; do not model identity in the portable API. [VERIFIED: 12-CONTEXT.md] |
| V3 Session Management | no | Phase 12 has no session or invocation state. [VERIFIED: 12-CONTEXT.md] |
| V4 Access Control | yes | Delegate discovery authorization to App Functions permissions plus package visibility; map evidence conservatively. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| V5 Input Validation | yes | Locally validate package input; validate normalized metadata budgets, duplicate identities, and bounded text. [VERIFIED: 12-CONTEXT.md] |
| V6 Cryptography | yes | Use a standard SHA-256 implementation for an opaque integrity/change fingerprint; do not hand-roll a digest. [ASSUMED] |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Malicious/oversized provider metadata | Denial of service | Bounded traversal/text with explicit `Truncated`/`Cycle`/`Unsupported` nodes. [VERIFIED: 12-CONTEXT.md] |
| Provider prose interpreted as agent instruction | Tampering | Treat descriptions as inert data, not executable instructions; cap and serialize them. [VERIFIED: 12-CONTEXT.md] |
| Visibility oracle / wrong absence claim | Information disclosure | Use `PackageUnavailable` whenever filtering vs absence is not evidenced. [VERIFIED: 12-CONTEXT.md] |
| Stale descriptor selected later | Tampering | Full-contract fingerprint and fresh snapshot revalidation; do not substitute. [VERIFIED: 12-CONTEXT.md] |

## Sources

### Primary (HIGH confidence)
- [AndroidX AppFunctionManager](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — actual alpha10 caller permissions, suspend search, metadata race warning.
- [AndroidX AppFunctionSearchSpec](https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec) — package/function filter behavior and package-query restriction.
- [Android platform AppFunctionMetadata](https://developer.android.com/reference/android/app/appfunctions/AppFunctionMetadata) — API-37 `getScope`, scope constants, and service-global behavior.
- [AndroidX AppFunctionMetadata](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — public alpha10 metadata getters and lack of a public scope getter.
- [AndroidX alpha10 release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — current artifact/version and alpha10 changes.
- Local `appfunctions-1.0.0-alpha10-sources.jar` — exact alpha10 adapter implementation and metadata shapes. [VERIFIED: local Gradle cache]

### Secondary (MEDIUM confidence)
- [Android package visibility guidance](https://developer.android.com/training/package-visibility) and [declaring visibility](https://developer.android.com/training/package-visibility/declaring) — filtered package behavior and `<queries>` guidance.
- [Kotlin serialization documentation](https://kotlinlang.org/docs/serialization.html) — core-only API dependency and host-chosen formats.

### Tertiary (LOW confidence)
- No third-party sources used; all remaining assumptions are listed explicitly.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — existing pins and official Android/Kotlin documentation.
- Architecture: HIGH — locked context plus inspected alpha10 source; API-36 scope limitation is explicit.
- Pitfalls: HIGH — official visibility/scope behavior and existing Explorer containment patterns.

**Research date:** 2026-07-29  
**Valid until:** 2026-08-05, because App Functions alpha APIs can change quickly.
