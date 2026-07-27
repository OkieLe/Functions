# Phase 8: Bounded Metadata-Driven Forms — Research

**Researched:** 2026-07-27  
**Domain:** AndroidX App Functions alpha10 schema inspection, bounded argument construction, Compose forms  
**Confidence:** HIGH for repository architecture and supported boundary; MEDIUM for alpha10 runtime edge cases that still require focused host tests

## Goal and Requirements

Phase 8 extends the provider-neutral catalog into a deterministic, inspection-first form flow. It must satisfy FORM-01 through FORM-06 without turning the Explorer into a raw `AppFunctionData` editor or coupling it to Functions Todo.

| Requirement | Research implication |
|---|---|
| FORM-01 | Render metadata-derived controls for `String`, `Boolean`, `Int`, `Long`, `Float`, and `Double`. |
| FORM-02 | Render an enum selector only from advertised string-enum values; never accept arbitrary values through a free-text fallback. |
| FORM-03 | Model omitted, explicit-null, and entered values as distinct states for optional/nullable fields. |
| FORM-04 | Support exactly one shallow object layer whose child fields are supported scalar or string-enum types. |
| FORM-05 | Validate requiredness, numeric syntax/range, finite floating-point values, enum membership, and serialization limits locally before review. |
| FORM-06 | Unsupported metadata must expose the exact path and bounded reason, with no review or execution route. |

The existing roadmap explicitly excludes raw payload editors, guessed defaults, silent coercion, recursive objects/arrays/references/unions/compositions/bytes/Parcelables, and activity-scoped invocation. FORM-07 is future work and must not leak into this phase.

## Existing Architecture to Extend

Phase 7 already supplies the correct seams:

- `AppFunctionGateway` is the only AndroidX App Functions import boundary. Keep execution/form metadata adapters behind this boundary; Compose should consume Explorer-owned immutable models.
- `MetadataNormalizer` flattens alpha10 metadata into `CatalogFunction`, `FunctionMetadata`, and `SchemaRow`. It currently exposes enum values only as a formatted `note` string. Phase 8 should add structured enum information to the domain model rather than parsing presentation text.
- `FunctionDetailScreen` is deliberately read-only and carries only `FunctionKey` through the activity route. The new form route should carry the key plus an immutable form session/request identity, then resolve current metadata from the retained catalog snapshot.
- `CatalogViewModel` owns the current snapshot and does not silently rediscover on query, lifecycle, rotation, or detail navigation. Form entry must use that same snapshot until a fresh metadata validation step is explicitly requested by the execution phase.
- Existing JUnit/Robolectric/Compose tests use Java 21 test execution with Java 17 production bytecode. No new UI or DI dependency is needed.

### Important model gap

`SchemaRow` has `path`, display `type`, nullable/required flags, description, depth, and a presentation `note`. This is sufficient for detail inspection but not safe for form construction. Add an internal normalized schema contract with:

- closed `SupportedInputType` (`String`, `StringEnum`, `Boolean`, `Int`, `Long`, `Float`, `Double`, `Object`),
- structured `enumValues: List<String>` (sorted and immutable),
- object child definitions and object required-field set,
- explicit `UnsupportedSchema(path, reason)` records,
- numeric metadata needed for range/serialization validation where alpha10 exposes it.

Do not infer enum values, requiredness, or object children by parsing `SchemaRow.note`.

## Alpha10 Constraints and Boundary

The repository is pinned to `androidx.appfunctions:appfunctions:1.0.0-alpha10`, compile SDK 37, min/target SDK 36. Phase 7's local AAR inspection and tests establish these public metadata subclasses:

- supported primitive metadata: `AppFunctionStringTypeMetadata`, `AppFunctionBooleanTypeMetadata`, `AppFunctionIntTypeMetadata`, `AppFunctionLongTypeMetadata`, `AppFunctionFloatTypeMetadata`, `AppFunctionDoubleTypeMetadata`;
- enum metadata is carried by string and integer type metadata, but the product contract for Phase 8 permits only advertised **string** enums;
- object metadata exposes a property map plus a required-name collection;
- arrays, references, `AllOf`, `OneOf`, bytes, Parcelables, and Unit exist in alpha10 but are outside the v2.0 form boundary;
- every data type carries nullability; parameter metadata separately carries requiredness;
- an absent response/schema description is normalized to `NotAdvertised`; the form path must use the same explicit-absence convention.

The normalizer already handles deterministic object property sorting and bounded reference traversal. Forms should reject a type as soon as traversal encounters a disallowed node, preserving the first exact path and reason (for example `payload.items`: `Array types are not supported in v2.0 forms`). A blocked function is not an empty form and must not expose Review, Confirm, or Execute.

### Shallow object interpretation

“One shallow object layer” means a root parameter may be an object and its direct properties may be supported scalar/string-enum values. A child object, array, reference, union/composition, bytes, Parcelable, or Unit makes the whole parameter unsupported. Do not silently flatten a deeper object or offer a partial form that could serialize a different contract.

## Canonical Argument Model

Use an immutable, typed model between UI and `AppFunctionData.Builder`; never pass raw text maps into the executor.

```kotlin
sealed interface ArgumentPresence {
    data object Omitted : ArgumentPresence
    data object ExplicitNull : ArgumentPresence
    data class Value<T>(val value: T) : ArgumentPresence
}

data class CanonicalField(
    val path: String,
    val type: SupportedInputType,
    val presence: ArgumentPresence,
)

data class CanonicalArguments(
    val target: FunctionKey,
    val fields: List<CanonicalField>,
)
```

The canonical representation must preserve target package/function identity, field paths, and presence. Equality should be structural and deterministic so the later confirmation phase can compare the reviewed request byte-for-byte/field-for-field without retaining raw values in history.

Recommended UI state per field:

- `Omitted`: no key is written to the builder; valid only for non-required fields;
- `ExplicitNull`: write the platform representation only when metadata says nullable; required nullable fields may still be explicit-null if the contract allows it;
- `Value`: parsed typed value, never the unvalidated input string.

Do not auto-select defaults. For required fields, initial omitted state is invalid and the form visibly identifies the exact path. For optional non-nullable fields, explicit-null is invalid and should not be offered. For required fields, the planner must decide whether omission is shown as an invalid state or omitted from the UI; either way the validator must reject it before Review.

## Typed Serialization Strategy

The provider tests demonstrate the alpha10 construction pattern:

```kotlin
val builder = AppFunctionData.Builder(metadata.parameters, inventory.componentsMetadata)
    .setString("description", description)
    .setString("dueDate", dueDate)
    .build()
```

Use `AppFunctionData.Builder` with the current function's parameter metadata and components metadata, but keep all builder calls in a gateway/serializer module. The UI should produce `CanonicalArguments`; it should not know AndroidX builder method names.

Serializer rules:

1. Validate the complete canonical model first; never rely on builder exceptions as user validation.
2. Map each supported scalar to its typed builder setter (`setString`, `setBoolean`, `setInt`, `setLong`, `setFloat`, `setDouble`) using the normalized path.
3. For shallow objects, construct the object value according to the alpha10 `AppFunctionData.Builder` object/data API discovered from the pinned AAR, preserving child paths and requiredness. Add a narrow adapter test for every supported object shape before wiring UI.
4. Encode explicit null only through the platform-supported nullable setter/API; if alpha10 has no safe setter for a particular nullable shape, mark that shape unsupported rather than coercing it.
5. Reject non-finite `Float`/`Double` (`NaN`, positive/negative infinity), overflow, underflow/serialization loss, and values outside the metadata's representable range.
6. Treat integer parsing as strict base-10 syntax with no locale separators; reject overflow before calling the builder.
7. Keep strings as entered except for the explicitly documented contract normalization. Do not trim, lowercase, or replace whitespace unless the function metadata contract requires it.

The exact alpha10 nullable/object setter signatures should be confirmed from the local AAR/API during implementation, then locked by unit tests. This is a documentation/API lookup task, not a reason to add a new dependency.

## Validation Design

Validation should be a pure function over normalized schema + draft field state:

```text
FormSchema + DraftArguments -> ValidationResult
ValidationResult.Valid(CanonicalArguments)
ValidationResult.Invalid(errors: ordered path -> reason)
ValidationResult.Unsupported(path, reason)
```

Rules:

- deterministic error ordering follows schema path order;
- required omitted values fail with `Required value missing`;
- explicit null fails when `nullable=false`;
- string-enum values are accepted only when exact membership matches the advertised set;
- boolean parsing uses an actual switch/choice, not free-form text;
- Int/Long parsing rejects syntax and overflow; Float/Double reject syntax, overflow, and non-finite values;
- serialization bounds are checked before review (including string/byte/object size limits if the alpha10 builder exposes them);
- unsupported schema produces one exact path/reason and disables all downstream actions;
- validation never performs platform discovery or execution.

The form should expose field-level errors adjacent to controls and a bounded summary at the top. Never echo provider exception messages or raw payloads into persistent state.

## UI Approach

Use the established Material 3 Compose developer-tool pattern:

- `LazyColumn` or vertically scrollable content with stable semantic tags per field path;
- one control per normalized field: text field for String/numbers, switch for Boolean, exposed dropdown for StringEnum;
- explicit presence control for optional/nullable values (`Omitted` / `Null` / `Value`) rather than a magic empty string;
- shallow objects rendered as a labeled card with indented direct child controls; deeper objects are blocked before rendering controls;
- a read-only schema summary/path and unsupported reason remain visible above or beside the form;
- Review/Confirm is enabled only for `ValidationResult.Valid`; blocked/invalid state has no execute callback;
- preserve draft state through ordinary Compose recomposition and configuration changes using a ViewModel/state holder, but do not silently restore a previously confirmed request;
- keep provider labels/descriptions inert selectable text, consistent with Phase 7 provider-neutral rules.

Do not add Navigation Compose solely for this form. The current activity-owned sealed route can add `Form(FunctionKey)` and return normally with `BackHandler`; carry only stable identity and immutable form state.

## Verification Strategy

### Pure unit tests (fast gate)

Create tests for:

1. each supported scalar control and typed canonical output;
2. string-enum membership and sorted advertised options;
3. omitted vs explicit-null vs entered values across required/optional/nullable combinations;
4. one-level object flattening, deterministic child order, and rejection of nested object/array/reference/union/composition/bytes/Parcelable/Unit;
5. invalid required, numeric syntax, integer overflow, float/double non-finite, enum, and serialization-bound cases;
6. exact unsupported path/reason and absence of Review/Execute eligibility;
7. serializer round trips for every supported scalar and approved shallow object shape using `AppFunctionData.Builder`.

### Compose/Robolectric tests

- controls are derived from metadata, not hardcoded provider names;
- field paths and error semantics are stable and accessible;
- enum dropdown exposes only advertised values;
- presence controls clearly distinguish omitted/null/value;
- invalid/unsupported states hide or disable Review and Execute;
- large-font and landscape content scroll to the final field and validation summary without clipping;
- Back returns to the current FunctionKey detail/catalog route without a discovery refresh.

### Installed verification boundary

Host tests do not prove alpha10 indexing, installed metadata, Binder serialization, or provider behavior. Any emulator/AOSP check must be a separate blocking-human approval, one bounded interaction at a time, following the Phase 7 D-21 pattern. Installed checks should use a black-box provider fixture with scalar, enum, nullable, optional, and one shallow-object functions; do not introduce Functions Todo-specific adapters.

## Pitfalls and Mitigations

| Pitfall | Mitigation |
|---|---|
| Parsing display `note` strings to recover enum values | Add structured enum metadata to the normalized domain model. |
| Treating empty string as omitted/null | Use explicit tri-state presence; preserve entered empty strings when valid. |
| Silently coercing numbers or trimming input | Strict parser + visible error; no guessed defaults or hidden normalization. |
| Rendering only a partial unsupported object | Reject the entire parameter at the first unsupported path and expose the reason. |
| Letting builder exceptions define validation | Pure preflight validator and serializer tests; builder is the final encoding step only. |
| Conflating nullable with optional | Requiredness and nullability are independent metadata dimensions. |
| Accepting integer enums as string enums | Phase 8 permits only advertised string-enum controls; integer enum metadata is unsupported unless explicitly added by a future decision. |
| Retaining raw values in logs/history | Keep raw drafts in transient ViewModel state only; later history stores presence/type/shape summaries. |
| Re-querying metadata while typing or after rotation | Form reads the current immutable snapshot; fresh validation belongs to execution/confirmation phase. |
| Reusing a confirmed request after metadata changes | Phase 9 must revalidate target metadata and enabled state before dispatch and force a new review. |

## Recommended Phase 8 Planning Slices

1. **Normalized form schema and unsupported boundary:** extend metadata normalization with structured input kinds, enum values, shallow-object children, and exact unsupported path/reason records.
2. **Draft/presence model and pure validator:** implement tri-state field state, strict scalar parsers, range/finite/enum/serialization validation, and deterministic errors.
3. **Typed alpha10 serializer seam:** adapt canonical arguments to `AppFunctionData.Builder`; lock supported scalar/object/null behavior with host tests.
4. **Compose form and route:** metadata-derived controls, object cards, unsupported/invalid surfaces, stable semantics, and normal Back.
5. **Verification closeout:** focused unit/Compose suites, then separate installed approval(s) for representative black-box metadata/form reachability. Keep execution/confirmation out of Phase 8.

## Sources and Evidence

- `.planning/REQUIREMENTS.md` — FORM-01 through FORM-06 and out-of-scope FORM-07.
- `.planning/ROADMAP.md` — Phase 8 goal, success criteria, and dependency on Phase 7.
- `.planning/phases/07-provider-neutral-function-catalog/07-RESEARCH.md` — alpha10 metadata hierarchy, normalization boundary, D-10–D-21 constraints, and testing patterns.
- `.planning/phases/07-provider-neutral-function-catalog/07-04-SUMMARY.md` and `07-05-SUMMARY.md` — established Compose detail semantics, route identity, and no-execution boundary.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt` — current Explorer-owned metadata model.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt` — alpha10 type traversal, enum extraction, object requiredness, and reference cycle handling.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` — narrow AndroidX gateway and existing `AppFunctionData.Builder` execution seam.
- `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt` and `QueryTodoAppFunctionTest.kt` — pinned alpha10 builder construction patterns (used as implementation evidence only; Phase 8 remains provider-neutral).
- AndroidX references already cited by Phase 7 research: `AppFunctionMetadata`, `AppFunctionSearchSpec`, `AppFunctionDataTypeMetadata`, `AppFunctionObjectTypeMetadata`, and App Functions alpha10 release notes.

## Research Conclusion

Phase 8 should be a closed schema compiler plus a transient Compose draft editor: normalize only the supported boundary, preserve presence and typed values explicitly, validate completely before serialization, and make unsupported metadata a first-class blocked state. The existing gateway/domain/UI seams are sufficient; no new external dependency or provider-specific integration is justified.
