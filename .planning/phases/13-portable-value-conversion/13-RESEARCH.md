# Phase 13: Portable Value Conversion - Research

**Researched:** 2026-07-30
**Domain:** Portable Kotlin value algebra, schema-directed AndroidX App Functions conversion, bounded loss-aware decoding
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Canonical value semantics
- **D-01:** Object fields have three request states: omitted, explicitly null, and present with a non-null value. Conversion must preserve this distinction.
- **D-02:** Results preserve explicit null object fields distinctly from absent fields. Lists may also contain explicit null elements.
- **D-03:** The portable algebra preserves `Int`, `Long`, `Float`, and `Double` as distinct numeric types; descriptor matching requires the exact numeric type and never widens or narrows implicitly.
- **D-04:** Non-finite request numbers (`NaN`, positive infinity, negative infinity) are rejected before conversion. Non-finite platform result numbers become explicit loss nodes.
- **D-05:** Byte arrays are a distinct portable value type, not encoded strings. Each byte array counts as one node plus its contained bytes toward the conversion budget.
- **D-06:** Result payloads are top-level objects, matching the structured platform response model.
- **D-07:** Object keys must be nonblank strings. Object ordering is non-semantic and is normalized to deterministic key order for equality, diagnostics, and any later persistence.

### Validation and diagnostics
- **D-08:** Validate canonical arguments against the immutable selected descriptor's normalized parameter schema before platform conversion or future dispatch. Unknown, missing, incompatible, malformed, unsupported, and over-budget input fails as a whole.
- **D-09:** Rejection diagnostics and result-loss nodes contain a stable machine-readable reason code and an escaped JSON Pointer path (for example, `/items/0/title`). They do not echo raw request or result values; they may report structural type and limit details.
- **D-10:** Schema mismatch in an otherwise structurally convertible platform result produces an explicit loss node at the offending path while preserving convertible siblings.

### Bounded conversion behavior
- **D-11:** Expose active conversion limits so callers can preflight inputs. Limits are fixed, versioned SDK contract values, not implementation-tunable defaults.
- **D-12:** String limits and total payload budgets are measured in UTF-8 bytes.
- **D-13:** Requests exceeding any limit are rejected before dispatch with the exact field path and limit category.
- **D-14:** Results are best-effort and loss-aware: unsupported or over-budget subtrees become explicit loss nodes while supported siblings remain available. When a budget is reached, stop at the exact offending subtree and emit one `LIMIT_EXCEEDED` loss node there.

### the agent's Discretion
- Exact public type names, fixed limit values, reason-code vocabulary, Kotlinx Serialization representation, and platform-adapter mechanics remain for fresh research and planning, provided they satisfy the locked semantics above.
- Research the current Android 16/API 36 and API 37 App Functions transport surface before choosing supported scalar/container mappings; do not rely on stale preview examples.

### Deferred Ideas (OUT OF SCOPE)
- Invocation dispatch, selection revalidation immediately before dispatch, cancellation behavior, and closed invocation outcomes — Phase 14.
- Persistent history, retained payload controls, and viewport queries — later diagnostics scope.
- Explorer migration and privileged-host hardening — later scope.
</user_constraints>

## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| SDKC-01 | Host submits a bounded serializable tree with no public Android/product types. | Put the sealed `PortableValue` algebra, result algebra, limits, and diagnostics only in `agent-sdk-api`; keep AndroidX conversion internal. |
| SDKC-02 | Convert supported requests while distinguishing omitted/null and rejecting invalid input with paths. | Validate portable data against the witnessed normalized metadata before calling the alpha10 builder; explicit null cannot be represented by alpha10's public builder and therefore has its own rejection code, never an omission fallback. |
| SDKC-03 | Convert platform results to bounded values with explicit loss/unsupported markers. | Decode result `GenericDocument` by metadata, retain supported siblings, and put a `Loss` node at each non-convertible, non-finite, schema-mismatched, or exhausted subtree. |

## Project Constraints (from AGENTS.md)

- Android 16+ is the supported platform; local persistence, opaque Todo IDs, and calendar-date semantics are product constraints. [VERIFIED: AGENTS.md]
- The provider Todo app is not the external Agent. [VERIFIED: AGENTS.md]
- Keep the SDK UI-neutral and independent of AndroidX App Functions, Room, Explorer, Todo, Bundle, and Parcelable in its public contracts. [VERIFIED: AGENTS.md and Phase 13 CONTEXT.md]
- The API module stays Kotlin/JVM; the Android module is the one-way AndroidX adapter. Existing boundary tests reject Android, Room, Explorer, Todo, Bundle, and Parcelable imports in `agent-sdk-api`. [VERIFIED: agent-sdk-api ApiBoundaryTest]
- Use current App Functions alpha10 rather than alpha09 examples. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
- Do not create an artifact-rewrite Gradle task that changes released AARs. [VERIFIED: orchestrator constraint]
- Document/test work is operating inside the active GSD planning workflow; no direct implementation edits are authorized by this research. [VERIFIED: AGENTS.md]

## Summary

Implement this phase as a portable, descriptor-directed conversion layer: a serializable sealed value algebra and validator live in `agent-sdk-api`; all `AppFunctionData`, `GenericDocument`, and AndroidX metadata use stays private in `agent-sdk-android`. This aligns with the existing API boundary test and with the Phase 12 split between normalized portable metadata and the Android adapter. [VERIFIED: agent-sdk-api ApiBoundaryTest; VERIFIED: agent-sdk-android AndroidMetadataNormalizer]

The current alpha10 public `AppFunctionData.Builder` exposes typed setters for scalar values, byte arrays, homogeneous arrays, nested `AppFunctionData`, and lists of nested data. It has no public nullable setter. Therefore, preserve omitted versus explicit-null in the portable model, but reject an explicit-null request at the Android boundary with a dedicated structural diagnostic rather than silently omitting it. This is the only semantics-preserving behavior available from the verified public alpha10 API. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder; VERIFIED: AndroidX alpha10 source artifact]

The result adapter must be schema-directed. `GenericDocument` physically exposes `long[]` and `double[]`, while alpha10 internally stores `Int` as long and `Float` as double; raw runtime type alone cannot recover the portable numeric kind. Decode according to the selected descriptor, maintain an independent output budget, and emit local loss nodes instead of broad failure. [CITED: https://developer.android.com/reference/android/app/appsearch/GenericDocument; VERIFIED: AndroidX alpha10 source artifact]

**Primary recommendation:** Add one portable canonical-value/diagnostic contract and one private Android adapter pair (request encoder + result decoder); retain raw alpha10 metadata alongside each Phase 12 discovery witness so the builder can validate and create correctly typed platform data.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Portable tree, equality order, limits, pointer paths, and diagnostics | API / Backend (portable SDK API) | — | This is host-visible contract logic with no Android transport dependency. [VERIFIED: Phase 13 CONTEXT.md] |
| Schema validation against a selection's discovered descriptor | API / Backend (SDK client authority) | Android adapter witness store | `SelectedFunction` has only identity/scope/fingerprint; the issuing Android client privately retains the descriptor and source metadata. [VERIFIED: SelectionModels.kt; VERIFIED: AppFunctionSdk.java] |
| Request conversion to `AppFunctionData` | API / Backend (Android SDK internal) | AndroidX/AppSearch transport | Alpha10 validates writes against parameter/component metadata and encodes to its transport data. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder] |
| Result conversion from platform data | API / Backend (Android SDK internal) | Android AppSearch `GenericDocument` | API 36 execution returns a result document; the conversion belongs behind the Android module boundary. [CITED: https://developer.android.com/reference/android/app/appfunctions/ExecuteAppFunctionResponse] |

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Kotlinx Serialization | existing `1.8.1` | Serialize the closed portable value/result/diagnostic models. | Already used by `agent-sdk-api`; it does not introduce Android transport types. [VERIFIED: gradle/libs.versions.toml; VERIFIED: agent-sdk-api build.gradle.kts] |
| AndroidX App Functions | existing `1.0.0-alpha10` | Private request builder and response transport adapter. | Current official alpha release; alpha10 introduced the service entry-point change and the documented `AppFunctionData` API. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Android `GenericDocument` | API 36+ platform surface | Read structured platform result documents. | The API 36 execution response uses a `GenericDocument` result document and documented property families. [CITED: https://developer.android.com/reference/android/app/appfunctions/ExecuteAppFunctionResponse; CITED: https://developer.android.com/reference/android/app/appsearch/GenericDocument] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| JUnit 4 + Robolectric | existing `4.13.2` / `4.16.1` | Fast API and Android adapter tests. | Use API JVM tests for value semantics and Android unit tests for alpha10 builder/document behavior. [VERIFIED: gradle/libs.versions.toml; VERIFIED: agent-sdk-android build.gradle.kts] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Closed portable tree | `Bundle`, JSON text, `Parcelable`, or `AppFunctionData` in public API | Violates the locked public boundary and loses either type distinctions or omission/null semantics. [VERIFIED: Phase 13 CONTEXT.md] |
| Schema-directed result decoder | Infer type from `GenericDocument.getProperty()` runtime class | Incorrect for alpha10 `Int`/`Float`, whose storage is respectively long/double. [VERIFIED: AndroidX alpha10 source artifact] |
| Explicit-null rejection on Android conversion | Treat null as omitted | Violates D-01 because it collapses two request states. [VERIFIED: Phase 13 CONTEXT.md] |

**Installation:** No new external packages. Reuse the locked, already catalogued dependencies. [VERIFIED: gradle/libs.versions.toml]

## Architecture Patterns

### System Architecture Diagram

```text
Host serializes CanonicalArguments + SelectedFunction
                  |
                  v
agent-sdk-api: PortableValue validator, limits, JSON Pointer diagnostics
                  |
        accepted | rejected (one redacted diagnostic; no dispatch)
                  v
agent-sdk-android: client witness resolves descriptor + alpha10 raw metadata
                  |
                  +--> explicit null / unsupported schema / budget -> Rejected(path, reason)
                  |
                  v
private AppFunctionData.Builder -> later Phase 14 execution seam

API 36/37 response GenericDocument/AppFunctionData
                  |
                  v
agent-sdk-android: descriptor-directed bounded result decoder
                  |
                  +--> invalid/unsupported/non-finite/exhausted child -> ResultValue.Loss(path, reason)
                  v
agent-sdk-api: top-level ResultValue.Object with supported siblings retained
```

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/
├── PortableValues.kt          # sealed canonical value algebra and sorted object invariants
├── ValueConversionModels.kt   # limits, reason codes, diagnostics, request/result outcomes
├── ValueSchemaValidator.kt    # descriptor normalization/reference/composition validation
└── JsonPointer.kt             # escaped structural paths only

agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/
├── AndroidArgumentEncoder.kt  # portable validated value -> AppFunctionData.Builder
├── AndroidResultDecoder.kt    # GenericDocument/AppFunctionData -> portable loss-aware result
└── DiscoveryWitnessStore.kt   # private descriptor -> original alpha10 metadata association
```

### Pattern 1: Canonical object presence by membership

**What:** Represent an object as a deterministically sorted map from nonblank key to `PortableValue`; a missing map entry means omitted and `PortableValue.Null` means explicitly null. A list contains values including `Null`. [VERIFIED: Phase 13 CONTEXT.md]

**When to use:** For every public argument and result model; do not create a nullable Kotlin map value whose `null` could be mistaken for a missing entry. [VERIFIED: Phase 13 CONTEXT.md]

```kotlin
@Serializable
sealed interface PortableValue {
    @Serializable data object Null : PortableValue
    @Serializable data class StringValue(val value: String) : PortableValue
    @Serializable data class IntValue(val value: Int) : PortableValue
    @Serializable data class LongValue(val value: Long) : PortableValue
    @Serializable data class FloatValue(val value: Float) : PortableValue
    @Serializable data class DoubleValue(val value: Double) : PortableValue
    @Serializable data class BooleanValue(val value: Boolean) : PortableValue
    @Serializable data class BytesValue(val value: ByteArray) : PortableValue
    @Serializable data class ListValue(val values: List<PortableValue>) : PortableValue
    @Serializable data class ObjectValue(val fields: Map<String, PortableValue>) : PortableValue
}
// Source: locked D-01..D-07; normalize ObjectValue fields to sorted key order at construction.
```

### Pattern 2: Validate portable values before transport conversion

**What:** Resolve `MetadataNode.Reference` through `CallableMetadata.components`, validate required names, nullable state, exact scalar kind, enum/constraint shape, arrays, objects, and boundedness before touching AndroidX. Treat `Parcelable`, `Unit`, cycles, truncated schema, unknown reference, and unsupported nodes as non-convertible request schema. [VERIFIED: MetadataNodes.kt; VERIFIED: Phase 13 CONTEXT.md]

**When to use:** Every request. The whole request fails at the first deterministic pointer in sorted traversal order; never partially build a platform request. [VERIFIED: locked D-08 and D-13]

```kotlin
when (value) {
    PortableValue.Null -> if (node.nullable) rejectPlatformNull(path) else reject(path, NULL_NOT_ALLOWED)
    is PortableValue.IntValue -> requireScalar(node, ScalarKind.INTEGER, path)
    is PortableValue.LongValue -> requireScalar(node, ScalarKind.LONG, path)
    is PortableValue.FloatValue -> requireFinite(value.value, path); requireScalar(node, ScalarKind.FLOAT, path)
    is PortableValue.DoubleValue -> requireFinite(value.value, path); requireScalar(node, ScalarKind.DOUBLE, path)
    // Arrays/objects recurse after reserve() and path escaping.
}
```

### Pattern 3: Descriptor-directed Android encoding and decoding

**What:** Use alpha10's typed setters only after portable validation. Retain the raw `AppFunctionMetadata` associated with the discovery witness so construction uses `AppFunctionData.Builder(metadata.parameters, metadata.components)`. On decode, interpret GenericDocument `long[]`/`double[]` using the normalized `ScalarKind`, rather than treating raw `Number` classes as authoritative. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder; VERIFIED: AndroidX alpha10 source artifact]

**When to use:** Only inside `agent-sdk-android/internal`; do not expose `AppFunctionData`, `GenericDocument`, `Bundle`, or `Parcelable` in a public type or method. [VERIFIED: agent-sdk-api ApiBoundaryTest]

```kotlin
// Android-only; after exact schema validation.
when (value) {
    is PortableValue.IntValue -> builder.setInt(key, value.value)
    is PortableValue.LongValue -> builder.setLong(key, value.value)
    is PortableValue.FloatValue -> builder.setFloat(key, value.value)
    is PortableValue.DoubleValue -> builder.setDouble(key, value.value)
    is PortableValue.BytesValue -> builder.setByteArray(key, value.value)
    else -> error("validated encoder dispatch is exhaustive")
}
// Source: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder
```

### Pattern 4: Loss is data, not an exception

**What:** Define a separate sealed `ResultValue` whose `Loss(path, reason, detail?)` is legal at any result subtree. Decode the top-level response as an object; only the failing branch becomes loss, except top-level-not-object which becomes one root loss / rejected result envelope. [VERIFIED: locked D-06, D-10, D-14]

**When to use:** Platform response decoding only. Requests are all-or-nothing and use `ConversionDiagnostic`, not loss-tree substitution. [VERIFIED: locked D-08, D-13, D-14]

### Anti-Patterns to Avoid

- **Use the Explorer decoder directly:** It flattens `Number` to text and marks bytes unsupported; it is reference-only and cannot preserve this phase's exact numeric/byte semantics. [VERIFIED: AppFunctionDataResultDecoder.kt; VERIFIED: Phase 13 CONTEXT.md]
- **Use `getProperty()` without schema:** Raw `GenericDocument` types are only arrays of a few physical types and do not express alpha10's logical `Int` versus `Long` or `Float` versus `Double`. [CITED: https://developer.android.com/reference/android/app/appsearch/GenericDocument; VERIFIED: AndroidX alpha10 source artifact]
- **Let AndroidX builder exceptions become host diagnostics:** Exception text can be unstable and can include values. Map expected failures to fixed codes and structural details; retain the throwable only internally for later diagnostics work. [VERIFIED: locked D-09]
- **Make limits constructor parameters:** D-11 makes them versioned contract constants; tests may use package-private test fixtures only if they cannot alter release behavior. [VERIFIED: locked D-11]
- **Modify AAR bytes after `bundleReleaseAar`:** The user explicitly forbids release-artifact rewrite tasks. Verify the released AAR as built, using the existing artifact-boundary tests instead. [VERIFIED: orchestrator constraint; VERIFIED: agent-sdk-android build.gradle.kts]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Android request wire format | Custom `Bundle`/reflection serializer | `AppFunctionData.Builder` with retained alpha10 metadata | Builder has typed, metadata-validated setters and bridges the app-functions transport. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder] |
| Platform response container | Custom Parcelable/Bundle parser | `GenericDocument` typed accessors behind Android adapter | API 36 response is documented as a `GenericDocument`; typed accessors define the supported transport families. [CITED: https://developer.android.com/reference/android/app/appfunctions/ExecuteAppFunctionResponse; CITED: https://developer.android.com/reference/android/app/appsearch/GenericDocument] |
| JSON Pointer escaping | Ad-hoc dot paths | One small RFC 6901-style path utility (`~` -> `~0`, `/` -> `~1`) | Required deterministic, unambiguous diagnostics for arbitrary object keys. [ASSUMED] |
| Public value serialization | JSON string blobs | Kotlinx-serializable sealed values | Keeps numeric kind, bytes, explicit null, and loss nodes structural. [VERIFIED: locked D-01..D-05; VERIFIED: agent-sdk-api build.gradle.kts] |

**Key insight:** Use the platform transport only at the Android boundary; the business contract is the portable tree plus schema, not a reimplementation of Android's storage format. [VERIFIED: Phase 13 CONTEXT.md]

## Common Pitfalls

### Pitfall 1: Collapsing explicit null into omission

**What goes wrong:** A caller's explicit null becomes an absent platform field, silently changing meaning. [VERIFIED: locked D-01]

**Why it happens:** Alpha10's documented public builder setters take non-null values and have no public null setter. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder]

**How to avoid:** Preserve `PortableValue.Null` in API models; return `PLATFORM_NULL_UNREPRESENTABLE` (or chosen equivalent) at the original pointer before any builder mutation. Omission remains map non-membership. [VERIFIED: locked D-01; VERIFIED: AndroidX alpha10 source artifact]

**Warning signs:** Tests show equal output for `{}` and `{ "x": null }`, or an explicit-null request reaches `builder.build()`. [ASSUMED]

### Pitfall 2: Numeric kind corruption

**What goes wrong:** `Int` becomes `Long`, or `Float` becomes `Double`, in results. [VERIFIED: locked D-03]

**Why it happens:** Alpha10 maps `Int` to GenericDocument long storage and `Float` to double storage. [VERIFIED: AndroidX alpha10 source artifact]

**How to avoid:** Validate/encode with `setInt`/`setFloat`, and decode by descriptor `ScalarKind`; never widen/narrow based only on raw physical storage. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder]

**Warning signs:** A raw `Number` switch or tests that only assert a numeric string instead of sealed numeric variant. [VERIFIED: Explorer AppFunctionDataResultDecoderTest]

### Pitfall 3: Spending the output budget after exhaustion

**What goes wrong:** A large or adversarial result yields many markers, allocation growth, or hides the exact failing subtree. [VERIFIED: locked D-14]

**Why it happens:** Recursive decoders often check after allocating/traversing children; the existing Explorer reference uses a global node counter but does not count UTF-8 bytes or byte payload sizes. [VERIFIED: AppFunctionDataResultDecoder.kt]

**How to avoid:** Reserve budget before reading/allocating each child. On first failed reserve, emit exactly one `LIMIT_EXCEEDED` loss at that pointer and stop traversing that subtree while siblings already admitted remain. [VERIFIED: locked D-12..D-14]

**Warning signs:** More than one budget-loss marker for the same exhausted subtree, or a loss marker with no pointer. [ASSUMED]

### Pitfall 4: Lost source metadata after discovery

**What goes wrong:** Phase 13 has only normalized `MetadataNode` and cannot construct `AppFunctionData.Builder(parameters, components)` accurately. [VERIFIED: AppFunctionData.Builder source/API; VERIFIED: AndroidDiscoverySupport.kt]

**Why it happens:** The current client records descriptor object identity for selection authority but not the original `AppFunctionMetadata`. [VERIFIED: AppFunctionSdk.java]

**How to avoid:** Extend the bounded private witness record to associate the exact descriptor with its original alpha10 metadata and clean it up with the existing 64-witness eviction. Keep that record private and never serialize it. [VERIFIED: AppFunctionSdk.java; VERIFIED: Phase 13 CONTEXT.md]

**Warning signs:** Encoder reconstructs AndroidX metadata from the portable normalized graph, or accepts a structurally equal deserialized `SelectedFunction` as metadata authority. [ASSUMED]

## Code Examples

### Redacted pointer and budget diagnostic

```kotlin
@Serializable
data class ConversionDiagnostic(
    val path: String,                 // e.g. /items/0/title; no raw values
    val reason: ConversionReason,
    val structuralType: String? = null,
    val limit: ConversionLimitKind? = null,
)

internal fun pointer(parent: String, key: String): String =
    "$parent/${key.replace("~", "~0").replace("/", "~1")}" 
```

Source: D-09 requires escaped JSON Pointer and value-redacted diagnostics. [VERIFIED: Phase 13 CONTEXT.md]

### Schema-directed physical result decode

```kotlin
private fun decodeScalar(raw: Any?, expected: ScalarKind, path: String): ResultValue = when (expected) {
    ScalarKind.INTEGER -> (raw as? LongArray)?.singleOrNull()
        ?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }
        ?.let { ResultValue.IntValue(it.toInt()) }
        ?: loss(path, ConversionReason.SCHEMA_MISMATCH)
    ScalarKind.FLOAT -> (raw as? DoubleArray)?.singleOrNull()
        ?.takeIf { it.isFinite() && it in -Float.MAX_VALUE.toDouble()..Float.MAX_VALUE.toDouble() }
        ?.let { ResultValue.FloatValue(it.toFloat()) }
        ?: loss(path, ConversionReason.SCHEMA_MISMATCH)
    else -> TODO("other exact descriptor mappings")
}
```

Source: `GenericDocument` transport types plus verified alpha10 storage implementation. [CITED: https://developer.android.com/reference/android/app/appsearch/GenericDocument; VERIFIED: AndroidX alpha10 source artifact]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Preview snippets that predate alpha10 | Alpha10 `AppFunctionData`/`AppFunctionServiceEntryPoint` API | Alpha10 released 2026-07-01 | Plan against the current builder/reference API and do not copy alpha09 service examples. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Explorer's transient raw result model | Independent SDK result algebra with exact numeric/bytes semantics and loss nodes | Phase 13 | Explorer remains reference-only; SDK must not depend on it. [VERIFIED: Phase 13 CONTEXT.md; VERIFIED: AppFunctionDataResultDecoder.kt] |

**Deprecated/outdated:** Treat alpha09 App Functions integration samples as stale for this SDK's alpha10 adapter surface. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | Adopt candidate fixed limits: depth 16, total nodes 512, object/list entries 128, key UTF-8 bytes 256, string UTF-8 bytes 16 KiB, byte-array bytes 64 KiB, and total payload UTF-8/byte budget 128 KiB. | Standard Stack / Patterns | Host compatibility and denial-of-service posture; choose and document final numbers in the plan before implementation. |
| A2 | Use RFC 6901 escaping exactly (`~0`, `~1`) for the requested JSON Pointer diagnostics. | Don't Hand-Roll | Incorrect escaping would make diagnostics ambiguous for keys containing `~` or `/`. |
| A3 | Use deterministic first failure by lexicographic object-key traversal and list index order. | Pattern 2 | Tests and caller diagnostics could be nondeterministic if traversal order differs. |
| A4 | A top-level non-object platform return should be represented by a root loss/rejected result envelope because D-06 requires top-level objects. | Pattern 4 | Public result type shape requires a final naming/representation choice. |

## Open Questions (RESOLVED)

1. **Fixed contract limits**
   - What we know: Limits must be fixed, versioned, exposed, UTF-8-aware, and count byte-array payloads. [VERIFIED: locked D-05, D-11, D-12]
   - **Decision:** `ConversionLimits.V1` is the public fixed contract: depth 16, total nodes 512, object/list entries 128, key UTF-8 bytes 256, string UTF-8 bytes 16 KiB, byte-array bytes 64 KiB, and total UTF-8/byte payload 128 KiB. Boundary tests cover every category. [RESOLVED: plan revision]

2. **Public preparation outcome name and Phase 14 handoff**
   - What we know: Android `AppFunctionData` cannot be public, while Phase 14 must eventually dispatch exactly the validated arguments. [VERIFIED: Phase 13 CONTEXT.md; VERIFIED: agent-sdk-api ApiBoundaryTest]
   - **Decision:** `AppFunctionClient.validateArguments(selection, arguments)` returns the public serializable `ArgumentPreflightResult`. It exposes no Android transport and retains no prepared AppFunctionData. Phase 14 calls this preflight and re-encodes immediately before its single exact dispatch using the issuer-bound private witness. [RESOLVED: plan revision]

3. **Alpha10 explicit-null compatibility**
   - What we know: The current public builder surface has no null setter, while `containsKey` distinguishes presence from absence. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData; CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder]
   - **Decision:** A schema-valid explicit `PortableValue.Null` is rejected at Android conversion with `PLATFORM_NULL_UNREPRESENTABLE` at its original JSON Pointer before any builder mutation. It is never silently omitted, and the SDK uses neither reflection nor private Bundle internals. Re-check the alpha API at every version upgrade. [RESOLVED: plan revision]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK | Kotlin/Android builds | ✓ | OpenJDK 21.0.12 | Project toolchain targets 17; Gradle selects compatible toolchain. [VERIFIED: local `java -version`; VERIFIED: agent-sdk-api build.gradle.kts] |
| Gradle 9.5 wrapper | Unit tests and AAR checks | ✓, but sandbox lock-file access blocked the probe | 9.5.0 configured | Run approved Gradle tasks outside the restricted cache sandbox. [VERIFIED: gradle-wrapper.properties; VERIFIED: local probe] |
| Android SDK platform tools | Device/emulator verification | ✓ | adb 1.0.41 | Robolectric unit tests for adapter behavior. [VERIFIED: local `adb version`] |
| AndroidX App Functions alpha10 artifacts | Android request/result adapter compilation | ✓ | 1.0.0-alpha10 source/AAR cached | Existing Gradle dependency resolution. [VERIFIED: local Gradle cache; VERIFIED: gradle/libs.versions.toml] |

**Missing dependencies with no fallback:** None identified. [VERIFIED: local environment probe]

**Missing dependencies with fallback:** Gradle version probe could not acquire its cache lock inside the sandbox; use the existing approved Gradle test commands during execution. [VERIFIED: local probe]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4; Robolectric for `agent-sdk-android` [VERIFIED: build files] |
| Config file | none — Gradle defaults [VERIFIED: repository scan] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SDKC-01 | Sealed portable tree is serializable, sorted, bounded, and independent of Android/product imports. | unit / boundary | `./gradlew :agent-sdk-api:test --tests '*PortableValue*'` | ❌ Wave 0 |
| SDKC-02 | Exact schema checks; omitted/null distinction; non-finite, unsupported, and every budget path reject before builder output. | unit + Robolectric | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*Argument*'` | ❌ Wave 0 |
| SDKC-03 | Descriptor-directed GenericDocument decode preserves siblings and emits local loss markers. | Robolectric | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Result*Decoder*'` | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Per wave merge:** `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Phase gate:** Full suite green plus released-AAR API-boundary tests before `$gsd-verify-work`. [VERIFIED: agent-sdk-android build.gradle.kts]

### Wave 0 Gaps

- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt` — representation, ordering, pointer, limits, and serialization.
- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidatorTest.kt` — D-01 through D-05 and D-08 through D-13.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidArgumentEncoderTest.kt` — typed setter, explicit-null rejection, raw-metadata witness association.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt` — raw storage/numeric distinction, null/absence, loss and sibling retention.
- [ ] Extend `ApiBoundaryTest` / ABI tests to assert no public AndroidX transport type and no AAR rewrite task. [ASSUMED]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No authentication flow is added in this conversion-only phase. [VERIFIED: Phase 13 CONTEXT.md] |
| V3 Session Management | no | No session state is added. [VERIFIED: Phase 13 CONTEXT.md] |
| V4 Access Control | yes | Preserve Phase 12 issuer witness authority; only the issuing client can resolve descriptor/raw metadata for conversion. [VERIFIED: AppFunctionSdk.java; VERIFIED: STATE.md] |
| V5 Input Validation | yes | Whole-tree schema validation, finite-number checks, fixed budgets, key validation, and redacted pointers. [VERIFIED: locked D-04, D-07..D-14] |
| V6 Cryptography | no | No new cryptographic protocol; retain existing SHA-256 fingerprint behavior only. [VERIFIED: SelectionModels.kt] |

### Known Threat Patterns for portable conversion

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Oversized/deep recursive payload | Denial of service | Fixed depth/node/byte/container budgets, reserve-before-recurse, exact rejection/loss pointer. [VERIFIED: locked D-11..D-14] |
| Value disclosure through error text | Information disclosure | Stable reason codes plus structural/limit details only; never echo raw input/result values. [VERIFIED: locked D-09] |
| Crafted unknown field/type | Tampering | Descriptor-directed exact-kind validation and no implicit numeric coercion. [VERIFIED: locked D-03, D-08] |
| Forged/deserialized selection | Elevation of privilege | Reuse private bounded discovery-witness authority, not public structural equality. [VERIFIED: AppFunctionSdk.java; VERIFIED: STATE.md] |

## Sources

### Primary (HIGH confidence)

- [AndroidX AppFunctionData.Builder](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder) — alpha10 typed setters, non-null method signatures, nested/list support, metadata validation behavior.
- [AndroidX AppFunctionData](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData) — `containsKey`, typed reads, alpha10 status.
- [Android AppSearch GenericDocument](https://developer.android.com/reference/android/app/appsearch/GenericDocument) — physical property type set and missing-vs-empty behavior.
- [API 36 ExecuteAppFunctionRequest](https://developer.android.com/reference/android/app/appfunctions/ExecuteAppFunctionRequest) and [response](https://developer.android.com/reference/android/app/appfunctions/ExecuteAppFunctionResponse) — request parameters and structured result transport.
- [AndroidX App Functions release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — alpha10 release (2026-07-01) and current preview API context.
- Local resolved `appfunctions-1.0.0-alpha10-sources.jar` — verified internal physical mappings of `Int`/`Float` and absence of a public null setter.

### Secondary (MEDIUM confidence)

- Context7 `/androidx/androidx` — attempted lookup; returned generic AndroidX material rather than AppFunctions-specific source, so it was not used for a substantive claim.

### Tertiary (LOW confidence)

- None; all external API facts above were checked against official Android documentation or the resolved official AndroidX source artifact.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all dependencies are existing and checked against catalog/official Android release/API documentation.
- Architecture: HIGH — driven by locked phase decisions and existing API/Android module seam.
- Pitfalls: MEDIUM — alpha10 transport/null/numeric facts are verified; fixed numerical limits and exact public outcome naming remain product decisions.

**Research date:** 2026-07-30
**Valid until:** 2026-08-06 (App Functions is an alpha preview; re-check before dependency upgrades).
