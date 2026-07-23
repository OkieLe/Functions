# Architecture Research

**Domain:** Independent privileged Android 16 App Functions Explorer with reusable generic-AOSP integration
**Researched:** 2026-07-23
**Confidence:** HIGH for application boundaries and AOSP privilege layout; MEDIUM for preview App Functions API details that may change after `1.0.0-alpha10`

## Architectural Recommendation

Add a second Android application module, `:explorer`, beside the shipped `:app` Todo provider. Keep the Explorer a provider-independent metadata interpreter: the only knowledge it may have about an installed function comes from `AppFunctionMetadata`, package metadata, enabled state, and the eventual execution response. The existing Todo provider is an installed end-to-end fixture, not a compile dependency and not a source of form definitions.

Use the AndroidX `androidx.appfunctions.AppFunctionManager` facade for Android 16. Its `1.0.0-alpha10` API supplies suspend discovery, state checks, execution, metadata, and `AppFunctionData` conversion across the Android 16 platform/extension boundary. Do not let these preview classes escape the platform adapter package. This is especially important because the platform `android.app.appfunctions.AppFunctionManager.searchAppFunctions` reference is now documented as API 37, while the AndroidX facade supplies the compatibility path required by this Android 16 milestone.

The central safety rule is that three states must remain different types:

1. **Discovered metadata** describes what the provider advertised and may become stale.
2. **Editable draft** is untrusted, incomplete UI input and can change at any time.
3. **Confirmed invocation** is an immutable, validated, encoded snapshot of the exact target and arguments shown on the confirmation screen.

Never execute from a live draft or reconstruct arguments by rereading editable UI state after confirmation.

## Standard Architecture

### System Overview

```text
┌──────────────────────────── Existing provider fixture ────────────────────────────┐
│ :app / Functions Todo                                                             │
│ generated AppFunctionService → Todo repository → provider Room DB → Todo UI       │
└───────────────────────────────▲────────────────────────────────────────────────────┘
                                │ Android App Functions system service / IPC
┌───────────────────────────────┴──── New :explorer app ─────────────────────────────┐
│                                                                                   │
│  Compose screens                                                                  │
│  Catalog → Metadata detail → Generated form → Confirmation → Result → History     │
│      │              │                │               │          │          │        │
│  ViewModels / state machines                                                      │
│      │              │                │               │          │          │        │
│  Stable Explorer models                                                          │
│  DiscoveredFunction   FormSchema + Draft   ConfirmedInvocation   ResultNode        │
│      ▲                    ▲                      ▲                   ▲               │
│      │                    │ normalize/validate   │ freeze/encode      │ decode       │
│  ┌───┴────────────────────┴──────────────────────┴───────────────────┴───────────┐   │
│  │ Platform boundary: AndroidXAppFunctionGateway + SchemaMetadataAdapter         │   │
│  │ All AndroidX App Functions metadata, AppFunctionData, requests, responses     │   │
│  └──────────────────────────────┬────────────────────────────────────────────────┘   │
│                                 │                                                    │
│  HistorySanitizer → SanitizedHistoryRepository → Explorer Room DB                  │
└─────────────────────────────────┼────────────────────────────────────────────────────┘
                                  │ privileged permission
┌─────────────────────────────────┴──── Generic AOSP integration ─────────────────────┐
│ android_app_import + prebuilt_etc permission XML + product makefile fragment       │
│ product/priv-app APK and product/etc/permissions allowlist stay on same partition  │
└─────────────────────────────────────────────────────────────────────────────────────┘
```

The Explorer owns no provider data and binds to no provider service directly. Discovery and invocation both go through the system API. The two apps may be built in one Gradle workspace for convenience, but there must be no Gradle dependency from `:explorer` to `:app`.

### Component Responsibilities

| Component | Responsibility | Must Not Own |
|-----------|----------------|--------------|
| `AppFunctionCatalogGateway` | Search device-wide metadata, expose enabled state, and resolve package display information | Compose state, form policy, Todo-specific rules |
| `AndroidXAppFunctionGateway` | Contain `AppFunctionManager`, `AppFunctionSearchSpec`, `AppFunctionData`, request/response, and exception APIs | UI models or Room entities |
| `SchemaNormalizer` | Resolve metadata references and convert only supported, bounded shapes to `FormSchema` | Editable values or Android UI widgets |
| `SchemaSupportPolicy` | Decide supported scalar/enum/simple-object shapes and return a reason/path for unsupported shapes | Silent coercion or best-effort execution |
| `DraftValidator` | Validate requiredness, numeric parsing/ranges, enums, nullability, and object fields | IPC request construction |
| `InvocationPreparer` | Deep-copy validated values, bind them to target identity and metadata fingerprint, and encode an opaque argument payload | Reading mutable Compose state after creation |
| `ConfirmationViewModel` | Render one immutable `ConfirmedInvocation`; allow execute or back-to-edit | Mutating the snapshot |
| `ExecutionCoordinator` | Enforce one active call, propagate cancellation, map one terminal success/failure/cancelled outcome | Sanitization policy or persistence SQL |
| `ResultDecoder` | Decode response metadata plus `AppFunctionData` into bounded `ResultNode` trees | Provider DTO classes or raw `toString()` dumps |
| `HistorySanitizer` | Convert execution facts into a persistence-safe whitelist before any DAO call | Raw arguments, results, error messages, stack traces |
| `SanitizedHistoryRepository` | Persist and stream already-sanitized history | Accepting platform responses or arbitrary strings |
| AOSP integration assets | Install the APK as privileged, install the permission allowlist on the same partition, and include both in a product | Device-specific product names or signing secrets |

## Stable Models and Ownership

### Catalog Models

```kotlin
data class FunctionTarget(
    val packageName: String,
    val functionId: String,
)

data class DiscoveredFunction(
    val target: FunctionTarget,
    val appLabel: String,
    val functionDescription: String,
    val enabled: Boolean,
    val deprecation: DeprecationInfo?,
    val normalizedSchema: SchemaAssessment,
    val metadataFingerprint: String,
)

sealed interface SchemaAssessment {
    data class Supported(val form: FormSchema) : SchemaAssessment
    data class Unsupported(val path: FieldPath, val reason: UnsupportedReason) : SchemaAssessment
}
```

`FunctionTarget` is the durable identity. Labels and descriptions are presentation metadata and may change. `metadataFingerprint` is a deterministic digest of the normalized callable contract, not a security signature; it lets the UI explain that the metadata changed between catalog load and confirmation.

Do not persist the raw AndroidX metadata catalog. It is system-owned, can become stale after app updates, and can be re-queried. Keep it in the gateway/cache for the active process and expose stable Explorer models upward.

### Form Schema and Editable Draft

The normalizer should produce a small closed model:

```kotlin
sealed interface FormType {
    data object Text : FormType
    data object BooleanValue : FormType
    data class IntegerNumber(val width: Int) : FormType
    data class DecimalNumber(val width: Int) : FormType
    data class EnumChoice(val allowed: List<String>) : FormType
    data class SimpleObject(val fields: List<FormField>) : FormType
}

data class FormField(
    val path: FieldPath,
    val label: String,
    val description: String,
    val required: Boolean,
    val nullable: Boolean,
    val type: FormType,
)

data class InvocationDraft(
    val target: FunctionTarget,
    val values: Map<FieldPath, DraftValue>,
)
```

In v2, support booleans; strings; string enums; `Int`, `Long`, `Float`, and `Double`; and acyclic simple objects composed only of those types. Resolve `AppFunctionReferenceTypeMetadata` through `components` only when it resolves to that supported shape. Reject arrays, bytes, parcelables, `oneOf`, `allOf`, unresolved references, cycles, and depth/node limits with an explicit path and reason. Never flatten an unsupported object into strings.

`InvocationDraft` is screen state only. Draft values preserve the user's text until validation so a partially typed number such as `-` is not prematurely coerced. It is neither executable nor persistable.

### Immutable Confirmation Snapshot

```kotlin
data class ConfirmedInvocation(
    val invocationId: String,
    val target: FunctionTarget,
    val appLabelSnapshot: String,
    val functionDescriptionSnapshot: String,
    val arguments: ArgumentObject,          // immutable deep copy
    val argumentDisplay: List<DisplayField>,// derived from the same copy
    val encodedArguments: EncodedArguments, // opaque platform-bound payload
    val metadataFingerprint: String,
    val confirmedAt: Instant,
)
```

`EncodedArguments` is an opaque type owned by the platform boundary; its implementation may wrap `AppFunctionData`, but no UI code can inspect or change it. `InvocationPreparer` must validate and build both `argumentDisplay` and `encodedArguments` from the same deep-copied `ArgumentObject` in one operation. Navigation passes the snapshot (or a ViewModel-scoped ID resolving to it), never a mutable draft map.

Immediately before execution, the gateway should recheck enabled state. A false state stops locally with a typed disabled outcome. A provider update can still race with this check, so stale metadata, missing function, disabled function, and invalid-argument responses remain ordinary mapped outcomes. Do not silently re-query metadata and rebuild the confirmed request; that would execute something different from what the user confirmed.

### Result and Error Models

```kotlin
sealed interface ExecutionOutcome {
    data class Success(val result: ResultNode) : ExecutionOutcome
    data class Failure(val error: ExplorerError) : ExecutionOutcome
    data object Cancelled : ExecutionOutcome
}

sealed interface ExplorerError {
    data object Denied : ExplorerError
    data object Disabled : ExplorerError
    data object FunctionNotFound : ExplorerError
    data class InvalidArguments(val safeMessage: String?) : ExplorerError
    data class ProviderFailure(val category: String, val safeMessage: String?) : ExplorerError
    data object SystemFailure : ExplorerError
    data class UnsupportedSchema(val path: FieldPath, val reason: String) : ExplorerError
}
```

Map AndroidX typed exception subclasses explicitly. Do not use localized message parsing to classify failures. The current alpha10 hierarchy distinguishes denied, disabled, invalid argument, function not found, cancellation, limits/permission-required, provider-app failures, system failures, and unknown failures.

Decode successful `AppFunctionData` using the advertised response metadata and the same bounded traversal policy used for inputs. `ResultNode` should have scalar, object, list, null/unit, and unsupported/truncated nodes. Unsupported result subtrees are displayed honestly; they do not turn a successful provider execution into a fake failure.

## Recommended Repository Structure

```text
Functions/
├── app/                                      # EXISTING shipped Todo provider; no Explorer dependency
├── explorer/                                 # NEW independent Android application
│   ├── build.gradle.kts
│   ├── schemas/...                           # Room schema exports
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/io/github/ole/appfunctionsexplorer/
│       │       ├── ExplorerApplication.kt
│       │       ├── platform/
│       │       │   ├── AndroidXAppFunctionGateway.kt
│       │       │   ├── AndroidXMetadataAdapter.kt
│       │       │   ├── AppFunctionRequestEncoder.kt
│       │       │   ├── AppFunctionResultDecoder.kt
│       │       │   └── AppFunctionErrorMapper.kt
│       │       ├── catalog/
│       │       │   ├── FunctionTarget.kt
│       │       │   ├── DiscoveredFunction.kt
│       │       │   ├── CatalogRepository.kt
│       │       │   └── PackageLabelResolver.kt
│       │       ├── schema/
│       │       │   ├── FormSchema.kt
│       │       │   ├── SchemaNormalizer.kt
│       │       │   ├── SchemaSupportPolicy.kt
│       │       │   └── DraftValidator.kt
│       │       ├── execution/
│       │       │   ├── ConfirmedInvocation.kt
│       │       │   ├── InvocationPreparer.kt
│       │       │   ├── ExecutionCoordinator.kt
│       │       │   ├── ExecutionOutcome.kt
│       │       │   └── ResultNode.kt
│       │       ├── history/
│       │       │   ├── HistorySanitizer.kt
│       │       │   ├── SanitizedHistoryRecord.kt
│       │       │   ├── HistoryEntity.kt
│       │       │   ├── HistoryDao.kt
│       │       │   ├── ExplorerDatabase.kt
│       │       │   └── SanitizedHistoryRepository.kt
│       │       └── ui/
│       │           ├── catalog/
│       │           ├── detail/
│       │           ├── form/
│       │           ├── confirmation/
│       │           ├── result/
│       │           ├── history/
│       │           └── theme/
│       ├── test/...                           # Pure schema/state/sanitizer/gateway contract tests
│       └── androidTest/...                    # Room, Compose, installed API tests
├── aosp/                                      # NEW copyable integration bundle
│   ├── packages/apps/FunctionsExplorer/
│   │   ├── Android.bp
│   │   ├── prebuilt/FunctionsExplorer.apk     # staged release artifact; policy decides tracking
│   │   └── permissions/
│   │       └── privapp-permissions-io.github.ole.appfunctionsexplorer.xml
│   ├── product/functions-explorer.mk
│   └── README.md
├── scripts/
│   ├── stage-explorer-aosp.sh                 # NEW deterministic APK staging/checksum helper
│   └── verify-explorer-installed.sh           # NEW permission/discovery/execution E2E
├── settings.gradle.kts                        # MODIFIED: include(":explorer")
├── gradle/libs.versions.toml                   # MODIFIED only for Explorer dependencies not already cataloged
├── build.gradle.kts                            # MODIFIED only if a root plugin alias/task is required
└── README.md                                   # MODIFIED: two-app build and AOSP integration entry points
```

### New Versus Modified Boundaries

| Status | Area | Change |
|--------|------|--------|
| New | `explorer/` | Entire independent caller application, its database, tests, and resources |
| New | `aosp/` | Soong prebuilt import, same-partition permission XML module, product inclusion fragment, integration instructions |
| New | Explorer scripts | Artifact staging and installed-device E2E verification |
| Modified | `settings.gradle.kts` | Add `include(":explorer")` |
| Modified | version catalog/root build | Reuse pinned App Functions, Compose, coroutines, Lifecycle, Room, and test libraries; add only missing aliases |
| Modified | root documentation | Explain provider vs Explorer packages, build outputs, image integration, and verification |
| Unchanged | `app/src/main/**` | The Todo provider remains an independent installed fixture |
| Unchanged | provider Room database | Explorer history has a separate package and database; no cross-app database access |

Do not extract a shared Kotlin module between provider and Explorer in this milestone. Sharing provider DTOs or contracts would hide whether generic metadata interpretation actually works. Small duplicated presentation utilities are safer than coupling the verifier to its fixture.

## Architectural Patterns

### Pattern 1: Anti-Corruption Layer Around Preview APIs

**What:** Put every AndroidX App Functions class behind `AppFunctionCatalogGateway` and `AppFunctionExecutionGateway`.
**When to use:** At discovery, metadata conversion, request encoding, result decoding, and error mapping.
**Trade-offs:** More adapters and model mapping, but alpha changes remain localized and pure UI/domain tests need no device service.

The gateway interface should return stable models and sealed results rather than throw arbitrary platform exceptions:

```kotlin
interface AppFunctionCatalogGateway {
    suspend fun discoverAll(): List<DiscoveredFunction>
    suspend fun isEnabled(target: FunctionTarget): Boolean
}

interface AppFunctionExecutionGateway {
    suspend fun execute(invocation: ConfirmedInvocation): ExecutionOutcome
}
```

### Pattern 2: Parse, Validate, Freeze, Then Execute

**What:** Treat metadata and user input as untrusted. Normalize a bounded schema, validate a draft, create an immutable snapshot, show that snapshot, then execute exactly it.
**When to use:** Every invocation, including zero-argument functions.
**Trade-offs:** One explicit preparation step and extra immutable objects; in exchange, confirmation has a provable relationship to execution.

Zero-argument functions still require a `ConfirmedInvocation` and confirmation screen showing “No arguments.”

### Pattern 3: Closed Support Policy With Budgeted Traversal

**What:** Traverse metadata with maximum depth, maximum fields/nodes, cycle detection, resolved-reference tracking, and closed supported types.
**When to use:** Both input normalization and output decoding.
**Trade-offs:** Some technically representable functions are intentionally unavailable in v2, but unsupported functions are safe and diagnosable instead of producing malformed calls or UI hangs.

The support result must include the first unsupported path and a stable reason enum. Do not catch all conversion failures and label them “unsupported”; distinguish malformed metadata, unsupported type, cycle, and exceeded budget for tests and diagnostics.

### Pattern 4: Single-Flight Execution State Machine

**What:** One coordinator owns one coroutine/job and one invocation ID:

```text
Idle → Confirming(snapshot) → Running(snapshot, job)
                              ├→ Succeeded
                              ├→ Failed
                              └→ Cancelled
```

**When to use:** Across confirmation, execution, cancellation, rotation, and duplicate taps.
**Trade-offs:** Slightly more state-machine code; prevents duplicate consequential calls and late callbacks overwriting a newer screen.

Cancellation is a request, not proof that a provider rolled back work. The AndroidX suspend call propagates coroutine cancellation to the platform cancellation mechanism, but a remote function may already have committed a side effect. The result screen and history should say “cancellation requested/call cancelled,” never “action undone.”

### Pattern 5: Sanitize Before Persistence

**What:** Only `SanitizedHistoryRecord` can cross into `SanitizedHistoryRepository`; the DAO has no overload accepting arguments, `AppFunctionData`, results, exceptions, or arbitrary provider messages.
**When to use:** On every terminal outcome.
**Trade-offs:** Persistent history contains less forensic detail, but arbitrary cross-app user data cannot accidentally become a durable privacy leak.

Recommended durable fields:

- Explorer-generated invocation ID, start time, duration, and terminal status.
- Package name, app-label snapshot, and function ID.
- Argument field paths, declared types, and present/omitted/redacted markers — not values.
- Result top-level type/shape and truncation marker — not result contents.
- Stable error class/category/code — not stack traces or raw provider error messages.

The live result screen may show structured values from the in-memory outcome. Navigating away discards them. If future requirements demand retaining values, that is a new privacy/storage decision with explicit per-field redaction policy and migrations.

## Data Flow

### Discovery and Grouping

```text
Catalog refresh
    ↓
AndroidX AppFunctionManager.searchAppFunctions(empty/device-wide spec)
    ↓
AndroidXMetadataAdapter
    ├─ FunctionTarget(package, id)
    ├─ package label/icon via PackageManager
    ├─ enabled metadata state
    └─ SchemaNormalizer(metadata.parameters, components)
           ├─ Supported(FormSchema)
           └─ Unsupported(path, reason)
    ↓
CatalogRepository sorts by app label/package, then function ID
    ↓
Compose grouped catalog and metadata detail
```

Discovery is a refreshable snapshot, not a database. Package visibility is part of the caller contract: the privileged execution permission does not exempt the app from the packages it is allowed to query. For a device-wide developer Explorer, declare an explicit broad package-query strategy appropriate to the system image (for example `<queries>`/`QUERY_ALL_PACKAGES` only if the platform product approves it) and verify `PackageManager.canPackageQuery` behavior on the target build. Do not interpret an empty result as “no functions” until permission and package visibility diagnostics pass.

### Draft to Confirmation

```text
Supported FormSchema + user edits
    ↓
InvocationDraft (strings/booleans/selections; incomplete allowed)
    ↓ user taps Review
DraftValidator
    ├─ errors → stay on form with field paths
    └─ ArgumentObject
          ↓
InvocationPreparer
    ├─ deep immutable copy
    ├─ metadata fingerprint
    ├─ display rows
    └─ AppFunctionRequestEncoder → EncodedArguments
          ↓
ConfirmedInvocation → confirmation screen
```

Returning from confirmation discards the snapshot and resumes editing the draft. Any edit requires a new snapshot and a new confirmation.

### Execution, Cancellation, and Result

```text
User confirms immutable snapshot
    ↓
ExecutionCoordinator atomically enters Running
    ↓
gateway.isEnabled(target) ─ false → Disabled outcome
    ↓ true
ExecuteAppFunctionRequest(target package, function ID, encoded arguments)
    ↓
AndroidX AppFunctionManager.executeAppFunction
    ├─ user cancel → cancel coroutine/platform signal → Cancelled outcome
    ├─ Error(exception) → AppFunctionErrorMapper → Failure
    └─ Success(data) → ResultDecoder(response metadata) → ResultNode
    ↓
HistorySanitizer → sanitized Room transaction
    ↓
live structured result + persistent redacted history row
```

Disable the execute control as the coordinator enters `Running`, before suspension. Tag all callbacks/outcomes with `invocationId`; ignore a late outcome that is not the coordinator's current call. Record exactly one terminal history row with a database uniqueness constraint on `invocationId`.

### Process Death

- Catalog metadata is re-discovered.
- Drafts, confirmation snapshots, encoded arguments, and raw live results are not restored from Room.
- Sanitized terminal history is restored.
- If the process dies during an external call, no reliable terminal result exists. At most, persist a sanitized “started” marker before IPC and reconcile it to “interrupted/unknown” on next launch; never claim success or failure. For v2 simplicity, prefer persisting only terminal rows and accept that process-killed in-flight calls are absent.

## Persistence Seams

Use a separate Room database inside the Explorer package. A minimal schema:

```text
invocation_history
├── invocation_id TEXT PRIMARY KEY
├── started_at_epoch_millis INTEGER
├── duration_millis INTEGER
├── package_name TEXT
├── app_label_snapshot TEXT
├── function_id TEXT
├── argument_shape_json TEXT       # schema-owned serializer, values redacted
├── outcome_kind TEXT              # success/failure/cancelled
├── result_shape TEXT NULL
├── error_category TEXT NULL
├── error_code TEXT NULL
└── was_truncated INTEGER
```

Use a versioned serializer for argument/result shape fields or normalized child tables; never serialize `AppFunctionData`, exceptions, Bundles, Parcelables, or platform metadata directly. Cap row count or age from the first schema version and provide a clear-history action. Deletion is local and recoverability is not promised.

The data dependency must point one way:

```text
platform response
    → ExecutionOutcome
        → HistorySanitizer
            → SanitizedHistoryRecord
                → repository
                    → DAO/entity
```

No persistence class may import `androidx.appfunctions.*`.

## AOSP 16 Integration Layout

Recommend a prebuilt integration rather than rebuilding the Gradle/Compose application under Soong. The repository remains the source of truth; CI produces the Explorer release APK, records its SHA-256, and stages it into the copyable AOSP bundle.

Conceptual `Android.bp`:

```bp
android_app_import {
    name: "FunctionsExplorer",
    apk: "prebuilt/FunctionsExplorer.apk",
    privileged: true,
    product_specific: true,
    certificate: "platform", // developer-image default; product owner may replace
    required: ["privapp-permissions-functions-explorer"],
}

prebuilt_etc {
    name: "privapp-permissions-functions-explorer",
    src: "permissions/privapp-permissions-io.github.ole.appfunctionsexplorer.xml",
    filename_from_src: true,
    sub_dir: "permissions",
    product_specific: true,
}
```

Conceptual permission file:

```xml
<permissions>
    <privapp-permissions package="io.github.ole.appfunctionsexplorer">
        <permission name="android.permission.EXECUTE_APP_FUNCTIONS"/>
    </privapp-permissions>
</permissions>
```

Conceptual product fragment:

```make
PRODUCT_PACKAGES += \
    FunctionsExplorer
```

The `android_app_import` and `prebuilt_etc` modules both use `product_specific: true`, so the APK lands under `/product/priv-app` and the allowlist under `/product/etc/permissions`. AOSP explicitly requires a privileged-permission allowlist to be on the same partition as its privileged app; under enforcement, missing entries can prevent the image from booting. Do not place the APK on `product` and its XML on `system`.

`certificate: "platform"` is appropriate only for a controlled developer image and is not intrinsically required by this architecture. A production integrator should choose a dedicated product-owned certificate or configured known signer consistent with its security policy; no signing key belongs in this repository. The decisive Android 16 permission facts are privileged placement and same-partition allowlisting because `EXECUTE_APP_FUNCTIONS` is documented as `internal|privileged|knownSigner`.

The product fragment must remain generic: it adds module names but does not inherit a specific device product or edit a device tree. Integration instructions tell a platform builder to copy/link the bundle into its tree and inherit the fragment from its own product makefile.

### Installed-Image Verification Gates

1. Confirm the Explorer APK path is a `priv-app` path on the intended partition.
2. Confirm `dumpsys package io.github.ole.appfunctionsexplorer` reports `android.permission.EXECUTE_APP_FUNCTIONS` granted.
3. Confirm package visibility includes the installed Todo provider.
4. Confirm device-wide discovery returns the Todo package and six metadata-defined functions without hardcoded IDs.
5. Confirm one create/query/mutation flow executes through generated forms and the provider UI visibly changes.
6. Confirm cancellation and each reachable typed error category map once and create only sanitized history.
7. Reboot and confirm Explorer history and provider state persist independently.
8. Verify the staged APK SHA-256 matches the APK used for evidence.

## Test Architecture

### Pure JVM Tests

| Seam | Test Focus |
|------|------------|
| `SchemaNormalizer` | Every supported scalar, enums, nested simple objects, optional/nullable fields, reference resolution, cycles, depth/node budgets, all unsupported types |
| `DraftValidator` | Requiredness, blank vs omitted, numeric overflow/format, enum membership, nested field paths |
| `InvocationPreparer` | Deep immutability, display and encoded payload derived from the same values, metadata fingerprint, zero-argument calls |
| `ExecutionCoordinator` | Single flight, duplicate taps, cancellation races, stale outcomes, exactly one terminal result |
| `AppFunctionErrorMapper` | Exhaustive typed subclass mapping with unknown fallback |
| `ResultDecoder` | Scalars/objects/lists/unit, unsupported and truncated subtrees |
| `HistorySanitizer` | Adversarial secrets in every argument/result/error field never reach the record |

### Android/Robolectric Tests

- Adapter contract tests against real alpha10 metadata classes and `AppFunctionData.Builder`.
- Room migration, retention, uniqueness, clear-history, and process-recreation tests.
- Compose tests for grouped catalog, unsupported-schema blocking, validation, mandatory confirmation, disabled execute button, cancellation messaging, and redacted history.
- Package label/icon fallback when an app is updated or removed.

### Installed API 36 Tests

Local fakes cannot prove indexing, restricted permission grant, package visibility, system-mediated IPC, provider process wakeup, or cancellation propagation. Run final tests on a generic API 36 AOSP emulator/device image containing both independent APKs. The existing Todo provider is the deterministic fixture, but verification must first discover its package and function IDs from metadata.

## Scaling and Robustness

| Concern | Small developer image | Many packages/functions | Hostile or malformed metadata |
|---------|-----------------------|-------------------------|-------------------------------|
| Discovery | Full refresh is sufficient | Background dispatcher, grouped immutable snapshots, optional debounced refresh | Per-function normalization failure; do not drop the whole catalog |
| Schema rendering | Direct Compose form | Lazy groups and stable field keys | Depth/node/string-length budgets and cycle detection |
| Execution | One in-flight call | Keep single-flight for safety; queueing is out of scope | Request size limits, typed failures, timeout policy only if platform contract supports it |
| Results | In-memory tree | Lazy rendering and truncation | Never call arbitrary parcelable/string dumps |
| History | Bounded Room rows | Retention/pruning and indexed newest-first query | Sanitization before persistence and maximum field lengths |

The first practical bottleneck is schema/result complexity, not user count. Put traversal budgets in one injected policy so tests can force limits and future milestones can adjust them without changing UI types.

## Anti-Patterns

### Anti-Pattern 1: Todo-Aware Explorer

**What people do:** Import provider DTOs, key off `createTodo`, or special-case due dates.
**Why it is wrong:** It proves a coupled demo rather than device-wide metadata interoperability.
**Do this instead:** Test the normalizer and encoder against generic synthetic metadata; use Todo only for installed E2E evidence.

### Anti-Pattern 2: One Mutable “Function Form” Object

**What people do:** Reuse the same map for metadata, editing, confirmation, and request construction.
**Why it is wrong:** Edits, recomposition, or stale callbacks can change what executes after the user confirmed.
**Do this instead:** Use distinct `DiscoveredFunction`, `InvocationDraft`, and immutable `ConfirmedInvocation` types.

### Anti-Pattern 3: Recursive Renderer With a Default Text Field

**What people do:** Render unknown metadata as a text box or recursively follow references without bounds.
**Why it is wrong:** It can create malformed requests, stack overflows, huge UIs, or misleading confirmation.
**Do this instead:** Closed support policy, cycle/budget checks, and explicit unsupported-schema UI that cannot execute.

### Anti-Pattern 4: Persist Then Redact

**What people do:** Store raw requests/responses and redact when displaying history.
**Why it is wrong:** Secrets already exist in backups, database files, logs, and migrations.
**Do this instead:** Make the sanitizer the only constructor path to the repository's accepted record type.

### Anti-Pattern 5: Cancellation Equals Rollback

**What people do:** Display “cancelled, nothing happened.”
**Why it is wrong:** Cross-process cancellation may arrive after a provider committed its side effect.
**Do this instead:** Report the call as cancelled/cancellation requested and tell the verifier to inspect provider state when consequence matters.

### Anti-Pattern 6: APK/XML Partition Mismatch

**What people do:** Install a product privileged app but copy its allowlist to system.
**Why it is wrong:** AOSP only grants privileged permissions from an allowlist on the app's partition and may fail boot under enforcement.
**Do this instead:** Give both Soong modules the same partition property and make the APK require the XML module.

## Dependency-Aware Build Order

1. **Platform privilege walking skeleton**
   - Create `:explorer`, package/manifest, AndroidX manager gateway shell, and generic AOSP `android_app_import` plus same-partition permission XML.
   - Build an image early and prove permission grant, package visibility, discovery, and one temporary hardcoded smoke execution.
   - Remove the temporary target constants before the next phase; this phase retires the highest-risk authorization/API assumptions.

2. **Provider-independent catalog**
   - Implement `FunctionTarget`, catalog gateway, AndroidX metadata adapter, package label fallback, grouping/sorting, refresh, and metadata detail.
   - Test empty/denied/stale/removed-package states.

3. **Bounded schema normalization and forms**
   - Implement closed schema models, reference resolution, support policy, traversal budgets, draft state, validation, and generic Compose controls.
   - Block unsupported functions before any execution code is reachable.

4. **Immutable preparation and confirmation**
   - Implement typed argument tree, alpha10 request encoder, metadata fingerprint, deep-copy snapshot, mandatory confirmation navigation, and edit/reconfirm behavior.
   - Prove zero-argument functions and rotation cannot bypass confirmation.

5. **Execution, cancellation, error, and result pipeline**
   - Implement single-flight coordinator, enabled-state recheck, suspend execution/cancellation, exhaustive error mapping, bounded result decoding, and live result UI.
   - Test stale metadata and provider-update races as expected typed outcomes.

6. **Sanitized persistent history**
   - Define the sanitizer whitelist first, then Room entity/DAO/repository, retention/clear behavior, and history UI.
   - Run adversarial leakage tests before enabling database writes in production code.

7. **Reproducible AOSP packaging and full E2E**
   - Finalize release APK staging/SHA, Soong assets, generic product fragment, integration guide, and installed verification script.
   - Validate discovery and all representative form/result/error/cancellation flows against the existing Todo provider with no Explorer compile dependency.

**Ordering rationale:** authorization and compatibility are external blockers, so they are spiked first. Catalog metadata is required before schema normalization; normalized schema and draft validation are required before a truthful immutable confirmation; a confirmed encoded request is required before execution; terminal execution facts are required before sanitized history. Final AOSP packaging depends on the finished APK, while the minimal AOSP skeleton must exist in phase 1 to avoid discovering privilege failures at the end.

## Research Flags for Planning

- **Phase 1 needs a device-specific spike:** Verify exactly which Android 16 AOSP branch/extension supplies AndroidX alpha10 discovery and execution on the chosen image, and verify package visibility policy. Official current docs span API 36, AndroidX compatibility, and newer API 37 platform additions.
- **Phase 3 needs API-surface tests:** Pin exact alpha10 metadata subclasses and builder/getter behavior from the artifact; do not plan from older alpha08/alpha09 examples.
- **Phase 5 needs cancellation UAT:** The local caller can prove signal propagation and terminal mapping, but only installed provider behavior can show whether a side effect committed before cancellation.
- **Phase 7 needs signing-policy confirmation:** `certificate: "platform"` is a practical developer-image default, not a universal production recommendation.

## Sources

- [AndroidX AppFunctionManager API reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — alpha10 compatibility facade, search, enabled-state checks, execution permission (official; MEDIUM because preview)
- [Android platform AppFunctionManager API reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — API levels, platform execution/cancellation contract, metadata freshness (official; HIGH for platform contract)
- [AndroidX AppFunctionMetadata API reference](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — callable identity, parameters, response, components, schema, enabled state (official; MEDIUM because preview)
- [AndroidX metadata package reference](https://developer.android.com/reference/androidx/appfunctions/metadata/package-summary) — scalar, object, array, reference, parcelable, all-of, and one-of metadata hierarchy (official; MEDIUM because preview)
- [AndroidX AppFunctionData.Builder API reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder) — metadata-validated typed request construction (official; MEDIUM because preview)
- [AndroidX AppFunctionException API reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionException) — typed alpha10 error hierarchy (official; MEDIUM because preview)
- [Platform AppFunctionException API reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionException) — Android 16 error codes and cancellation semantics (official; HIGH)
- [Android Manifest permission reference](https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS) — `EXECUTE_APP_FUNCTIONS` protection and grant policy (official; HIGH)
- [App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16 availability, metadata indexing, caller permission, and ADB verification (official; MEDIUM because experimental feature)
- [AOSP privileged permission allowlist](https://source.android.com/docs/core/permissions/perms-allowlist) — same-partition rule and enforcement behavior (official; HIGH)
- [AOSP Android.bp format](https://source.android.com/docs/setup/reference/androidbp) — Soong module structure (official; HIGH)
- [AOSP privileged app/permission Soong example](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-12.1.0_r2/tests/privapp-permissions/Android.bp) — `privileged`, `product_specific`, `required`, and `prebuilt_etc` co-location pattern (official source; HIGH)
- [AOSP product configuration guide](https://source.android.com/docs/setup/create/new-device) — `PRODUCT_PACKAGES` inclusion (official; HIGH)
- Locally inspected `androidx.appfunctions:appfunctions:1.0.0-alpha10` AAR public classes — verified sealed response, metadata subclasses, builders/getters, and suspend facade used by this repository (artifact evidence; HIGH for the pinned binary)

---
*Architecture research for: Functions Todo v2.0 independent privileged App Functions Explorer*
*Researched: 2026-07-23*
