# Feature Research

**Domain:** Human-operated privileged Android 16 App Functions Explorer
**Researched:** 2026-07-23
**Confidence:** MEDIUM

## Product Standard

A trustworthy developer-facing Explorer is an inspection and controlled-execution tool, not an agent. It should make the platform's current view of installed App Functions legible, tell the user exactly which schemas it can and cannot encode, require a fresh human decision before each execution, and retain only enough sanitized evidence to diagnose calls later.

The product succeeds when a platform developer can move through one auditable flow:

```text
Discover installed provider
    → inspect function metadata and current enabled state
    → see whether the input schema is supported
    → enter and validate arguments
    → review target + exact pending arguments
    → explicitly confirm one invocation
    → inspect structured success or typed failure
    → verify a sanitized durable history entry
```

AndroidX App Functions `1.0.0-alpha10` exposes search, observation, enabled-state checks, execution, function/package metadata, required parameters, nullable types, string enum values, and object properties. It also exposes schema shapes outside this milestone—arrays, references, unions, compositions, bytes, and parcelables. Therefore, “unsupported” is a normal first-class state, not an error or an invitation to guess.

## Feature Landscape

### Table Stakes (Users Expect These)

| Feature | User-Centric Expected Behavior | Complexity | Acceptance Implications |
|---------|--------------------------------|------------|-------------------------|
| Device-wide discovery | The user can see every visible App Function across queryable installed packages, grouped by owning app rather than as an undifferentiated ID list. | HIGH | On the authorized AOSP image, Functions Todo appears without Explorer-specific registration or hard-coded package data. |
| Owning-app identity | Each group shows app label when resolvable, package name, icon when available, and function count; package name remains the stable diagnostic identity. | MEDIUM | Missing label/icon degrades to package name and a neutral icon without hiding the provider. |
| Deterministic browse order | App groups and functions have stable, documented ordering so screenshots and repeated verification are comparable. | LOW | Identical metadata produces identical ordering across refresh and restart. |
| Browse search and filters | The user can filter by app label/package, function ID/description, enabled state, and Explorer support state. | MEDIUM | Filtering never changes the underlying discovery set and has an obvious clear/reset action. |
| Loading, empty, and error states | Initial loading is distinct from “no visible functions”; permission, indexing, and platform failures are actionable and retryable. | MEDIUM | Tests cover loading, zero results, recoverable search failure, and permission/unsupported-platform failure. |
| Manual refresh | The user can explicitly re-query metadata and enabled state while retaining applicable search/filter context. | MEDIUM | Refresh visibly reports progress/time; removed selections close or become stale instead of remaining invokable. |
| Live metadata updates | While the UI is active, provider install/update/removal and enabled-state changes flow into the browser. | MEDIUM | Observation updates do not duplicate rows; manual refresh remains available as recovery. |
| Metadata inspection | A function detail view shows app/package, function ID, description, enabled state, deprecation data when present, parameters, required/optional state, type, nullability, parameter descriptions, response type, and predefined schema identity when present. | MEDIUM | Values are displayed from discovered metadata, not a provider-specific catalog. Missing descriptions are labeled missing. |
| Current enabled-state visibility | Enabled/disabled is visible in list and detail views; disabled functions cannot proceed to execution. | MEDIUM | State is rechecked before confirmation/execution because discovery metadata can change. A race returns a typed disabled failure. |
| Explicit schema support classification | Every function is labeled **Supported**, **Partially supported / blocked**, or **Unsupported**, with a specific reason and the first unsupported field path/type. | HIGH | No unsupported function exposes an Invoke action; users can still inspect all metadata. |
| String input | Free strings use a text field with parameter name, description, required marker, and null/omit controls where metadata permits. | LOW | Blank, omitted, and explicit-null states remain distinguishable where the contract distinguishes them. |
| String-enum input | A complete metadata enum becomes a single-choice control; arbitrary text cannot bypass the declared values. | LOW | All and only metadata values are selectable, including values with no friendly label. |
| Integer and decimal input | `Int`/`Long` use integer parsing; `Float`/`Double` use finite decimal parsing with range/format errors shown before review. | MEDIUM | Invalid, overflow, non-finite, and required-empty values cannot reach confirmation. |
| Boolean input | Required booleans have an explicit true/false choice; optional/nullable booleans preserve an omitted or null state rather than defaulting silently. | LOW | Untouched optional booleans are not serialized as false. |
| Simple-object input | One object layer containing only supported scalar or string-enum properties is rendered as a named section; required properties and the object's qualified name are honored. | HIGH | Nested objects, arrays, references, unions, compositions, bytes, and parcelables block execution with a precise unsupported path. |
| Metadata-derived local validation | The form validates type, required/optional state, enum membership, nullability, numeric parsing, and bounded size before review; provider semantic validation still remains authoritative. | MEDIUM | The UI never claims that metadata-valid means provider-valid. Provider invalid-argument failures remain displayable. |
| Per-invocation confirmation | Every press of Invoke opens a non-skippable review screen showing owning app label/package, function ID, current enabled state, all pending arguments including omitted/null markers, and a generic consequence warning. | MEDIUM | No “remember,” batch, gesture shortcut, notification, history-row retry, or accessibility action can execute without a new confirmation. |
| Single-flight execution | After confirmation, the exact reviewed request is frozen, duplicate submits are blocked, progress is visible, and cancellation is available. | MEDIUM | Editing cannot mutate an in-flight request; cancellation resolves to a visible cancelled outcome and history status. |
| Structured success display | Success shows completion time/duration plus a labeled, bounded tree of returned fields and types. Unit/no-payload success is explicit. | HIGH | Object/collection output uses depth/item/size limits with visible truncation rather than crashing or silently dropping data. |
| Typed failure display | Failure distinguishes caller/request, provider/app, and system categories and shows the concrete App Function exception type plus safe message when present. | MEDIUM | Invalid argument, denied, disabled, function not found, cancelled, rate limited, provider not supported/permission required, entity conflicts/not-found, provider unknown, and system unknown are distinguishable. |
| Retry by reconstruction | A result or history entry can reopen the function, but arguments must be reconstructed or intentionally re-entered and every retry receives a fresh confirmation. | LOW | Retry never executes immediately and never restores redacted values from durable history. |
| Persistent sanitized history | Across process restarts, newest-first history retains timestamp, app/package, function ID, duration, terminal status, exception subtype/category, and parameter names/types/presence—but not raw argument values, response payloads, exception extras, stack traces, or provider error messages. | HIGH | Tests search the database and UI for known secret input/output strings and prove they are absent after success and failure. |
| History filtering and details | The user can filter history by package/function/outcome and inspect the exact sanitized record plus its redaction policy. | MEDIUM | Empty history and no-filter-match states are distinct; clearing history, if included, is explicitly confirmed. |
| Authorization/platform diagnostics | If the feature, permission grant, or package visibility is missing, the Explorer explains the failed prerequisite instead of presenting a misleading empty list. | HIGH | Ordinary sideloading is not treated as a supported acceptance path; the generic AOSP-authorized build is. |
| Installed proof against Functions Todo | The Explorer independently finds Functions Todo, inspects its advertised functions, invokes supported functions through confirmation, shows structured results/errors, and leaves durable sanitized evidence while provider UI/history proves the real mutation. | HIGH | Proof is run on the generic AOSP 16 image and cross-checked with `adb shell cmd app_function list-app-functions`; Explorer contains no Todo-specific adapters. |

### Required UX State Model

| Surface | States That Must Be Deliberately Designed | Trust Rule |
|---------|------------------------------------------|------------|
| Discovery | Loading, populated, no visible functions, no filter matches, refresh-in-progress, permission failure, platform/index failure | Never translate failure into an empty result. |
| Function row | Enabled-supported, enabled-unsupported, disabled, deprecated, metadata-incomplete | Status is visible before opening details. |
| Function detail | Fully inspectable, supported form available, unsupported with reason, state changed since selection | Inspection remains available even when invocation is blocked. |
| Input form | Pristine, locally invalid, valid, optional omitted, explicit null, unsupported descendant | Defaults must not fabricate caller intent. |
| Confirmation | Current, stale-enabled-state, cancelled by user | Confirmation authorizes exactly one immutable request. |
| Execution | Submitting, in flight, cancelling, success, typed failure, unexpected local failure | No duplicate execution; every terminal attempt has one history record. |
| Results | Unit success, structured success, truncated structured success, typed failure | Truncation and unavailable fields are explicit. |
| History | Empty, populated, filtered-empty, load failure | Stored fields and redacted fields are disclosed to the user. |

### Differentiators (Competitive Advantage)

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Truthful support analyzer | Developers immediately know *why* a function is not invokable and the exact schema path that exceeds v2, instead of debugging a disabled button or malformed request. | HIGH | Produce a stable reason taxonomy such as nested-object, array, reference, union, composition, bytes, parcelable, missing qualified name, or metadata inconsistency. |
| Two-source freshness model | Observation provides responsive updates while an explicit refresh and preflight state check make the tool resilient to missed/coalesced changes and discovery/execution races. | MEDIUM | AndroidX documents that observation updates may be coalesced and metadata can change between discovery and execution. |
| Confirmation as request diff | The review screen renders omitted, null, default-looking, and entered values distinctly and identifies the exact app/package/function. | MEDIUM | This is more useful than a generic “Are you sure?” dialog and remains provider-agnostic. |
| Privacy-verifiable diagnostics | The history detail explains exactly what was retained and redacted, and acceptance tests prove known secrets never reach durable storage. | HIGH | Keep full response and safe error message only in transient result state. |
| Metadata/app metadata transparency | When available, app-level metadata, localized descriptions, schema category/name/version, deprecation details, and raw type names are inspectable without influencing execution semantics. | MEDIUM | Resolve cross-package app metadata off the main thread; failure should not hide functions. |
| Reproducible installed evidence | A documented scenario correlates adb-visible metadata, Explorer discovery, confirmed execution, Explorer history, and visible Functions Todo state. | HIGH | This closes the independent-caller boundary more convincingly than unit tests or adb alone. |

### Anti-Features (Explicitly Excluded)

| Feature | Why Requested | Why Problematic | Bounded Alternative |
|---------|---------------|-----------------|---------------------|
| Autonomous AI planning or natural-language function selection | Resembles the eventual agent experience | Changes the product from a deterministic developer tool into an agent evaluation project and obscures user intent | Human browse, form entry, review, and confirmation only |
| Instant execution from list, history, deep link, keyboard shortcut, or notification | Speeds repetitive testing | Bypasses the mandatory safety boundary and can trigger consequential functions accidentally | All entry points terminate at the same fresh confirmation screen |
| “Remember confirmation,” trusted-provider allowlist, or batch execution | Reduces repetitive prompts | Converts one deliberate action into standing authority and complicates attribution | One confirmation authorizes exactly one frozen request |
| Fully recursive universal schema renderer | Sounds like a generic caller should support everything | References, unions, compositions, parcelables, arrays, and arbitrary nesting multiply validation and serialization risk | Scalars, string enums, and one shallow object layer; explicit unsupported reasons |
| Raw JSON/AppFunctionData editor as an escape hatch | Lets experts bypass renderer gaps | Makes unsupported schemas appear supported, weakens validation, and creates an unbounded serialization/debug surface | Metadata inspection plus copyable unsupported path/type |
| Guessing defaults or coercing malformed values | Makes forms feel convenient | Changes caller intent and makes failures irreproducible | Preserve omitted/null/entered states; block locally invalid encoding |
| Risk classification inferred from names/descriptions | Could reduce confirmations for “safe” functions | Provider-authored text is not a trustworthy consequence model and cannot prove harmlessness | Generic consequence warning and confirmation for every invocation |
| Function enable/disable controls for other apps | Useful for testing availability | The Explorer is a caller, not the provider owner; mutation adds authority and product scope | Read and refresh enabled state; use provider/platform tools for state control |
| Exact persistent payload logging | Makes reproduction easy | Arguments, results, exception extras, and error text can contain credentials, personal data, content, or provider internals | Persist shape and outcome metadata only; show full data transiently |
| Silent truncation or generic “failed” messages | Simplifies result UI | Misleads developers and destroys diagnostic value | Visible bounds/truncation and typed error categories |
| Todo-specific screens, labels, DTO adapters, or package allowlists | Makes the acceptance fixture easier | Invalidates the generic-device-wide claim and masks schema bugs | Functions Todo is an installed black-box fixture discovered through platform metadata |
| Cloud sync, export, or sharing of history | Helps distributed debugging | Expands the privacy and threat boundary before local trust is proven | Local persistent sanitized history only |
| Background or scheduled invocation | Enables automation scenarios | Removes immediate human review and introduces lifecycle/scheduling semantics | Foreground, user-initiated, cancellable single execution |

## Feature Dependencies

```text
Generic AOSP system inclusion + restricted permission grant + package visibility
    └──requires──> Device-wide search/observation
                       ├──requires──> App/package grouping and filters
                       ├──requires──> Metadata detail
                       └──requires──> Enabled-state visibility and refresh

Metadata detail
    └──requires──> Schema support analyzer
                       ├──supported──> Scalar/enum/shallow-object form
                       └──unsupported──> Inspect-only state with exact reason

Supported form + local validation
    └──requires──> Immutable request snapshot
                       └──requires──> Mandatory confirmation
                                          └──requires──> Single-flight execution
                                                             ├──> Structured result
                                                             └──> Sanitized history record

Installed Functions Todo provider
    └──validates──> Discovery + metadata + form + confirmation + execution
                       + result + durable sanitized history as one end-to-end flow
```

### Dependency Notes

- **AOSP authorization precedes feature acceptance:** A well-designed browser cannot prove device-wide discovery if the app is not included and granted the restricted execution permission in the system image.
- **Package visibility precedes “device-wide”:** AndroidX search only returns functions from packages the caller can query. A zero-result screen must therefore distinguish genuine emptiness from authorization/visibility failure.
- **Discovery precedes rendering:** Forms must be produced exclusively from the selected metadata snapshot; no provider-specific assumptions may fill gaps.
- **Support analysis precedes editing:** The analyzer must traverse and classify the complete input schema before enabling any input. Discovering an unsupported descendant after the user enters data is avoidable and misleading.
- **Validation precedes confirmation:** Confirmation should review an encodable request, not act as a validation dialog.
- **Preflight precedes execution:** Enabled state and selected metadata can become stale. Recheck immediately before execution, then still handle disabled/not-found races as normal typed failures.
- **Confirmation precedes every execution path:** Initial invocation, retry, history reopen, accessibility actions, and restored navigation must converge on one confirmation boundary.
- **Immutable snapshot precedes concurrency:** The reviewed request must be frozen before invoking so subsequent UI edits cannot alter what was authorized.
- **Terminal outcome precedes history:** Write one sanitized record only after success, typed failure, cancellation, or local execution failure is known; use a durable “interrupted/unknown” state only if process-death recovery is deliberately implemented.
- **Privacy policy precedes schema design:** Decide the retained field allowlist before creating the history database. Retrofitting redaction after raw payloads have been persisted cannot erase prior exposure reliably.
- **Generic flow precedes Todo proof:** End-to-end tests should use the same discovery and renderer paths as every other provider; Functions Todo is evidence, not a special integration.

## Bounded v2.0 Definition

### Launch With (v2.0)

- [ ] **Authorized generic AOSP integration** — product makefile/package inclusion and restricted-permission allowlisting make the Explorer a supported system-image caller.
- [ ] **Device-wide visible discovery** — group visible functions by owning application with stable ordering, search/filter, loading/empty/error states, observation, and manual refresh.
- [ ] **Complete metadata inspection** — expose identifiers, descriptions, enabled/deprecated state, parameter/response/schema metadata, and explicit missing metadata.
- [ ] **Bounded input renderer** — strings, string enums, `Int`, `Long`, `Float`, `Double`, booleans, nullable/optional variants, and one shallow object layer containing those types.
- [ ] **Unsupported-schema truthfulness** — arrays, nested objects, references, unions/`oneOf`, compositions/`allOf`, bytes, parcelables, unresolved component references, and inconsistent metadata are inspectable but non-invokable with exact reasons.
- [ ] **Local structural validation** — requiredness, nullability, enum membership, numeric syntax/range/finite checks, and serialization bounds are enforced before review.
- [ ] **Mandatory per-call confirmation** — exact target and arguments are reviewed for every invocation, with no bypass or remembered approval.
- [ ] **Foreground single-flight execution** — frozen request, progress, duplicate prevention, cancellation, preflight enabled-state check, and race-safe typed failure handling.
- [ ] **Structured transient outcomes** — explicit unit success, bounded typed result tree, visible truncation, and concrete typed error/category presentation.
- [ ] **Persistent sanitized history** — allowlisted metadata only, newest-first/filterable, restart-safe, and tested against raw-value leakage.
- [ ] **Installed independent proof** — adb confirms Functions Todo metadata; Explorer independently discovers it, invokes representative success and failure paths, and correlates its result/history with visible provider state/history.

### Acceptance Boundary

v2.0 is complete only when all of the following are true on an Android 16/API 36 generic AOSP image:

1. The system-built Explorer can discover Functions Todo while an ordinary unprivileged installation is not claimed as supported.
2. All six Todo functions are browseable and their metadata/enabled states are inspectable without hard-coded Todo knowledge.
3. Each Todo function is either generically invokable through the bounded renderer or blocked with a correct, testable unsupported reason.
4. At least one supported mutation and one query complete through the full form → confirmation → result flow while the Explorer activity remains the only human control surface.
5. A provider-generated typed failure is shown without collapsing it into a generic error.
6. Disabled/stale/not-found and discovery error states are exercised or deterministically simulated at the platform boundary.
7. Relaunch preserves sanitized outcome records while known secret argument, result, and error-message strings are absent from durable Explorer storage.
8. Provider UI and provider invocation history prove the independent call occurred, and adb metadata agrees with what the Explorer presented.

### Defer Beyond v2.0

- [ ] Recursive objects and arrays — add only with explicit depth/size semantics and adversarial schema tests.
- [ ] Reference/component resolution — add only after cycle detection and stable diagnostic paths are designed.
- [ ] Union, sealed hierarchy, and composition forms — require an explicit variant-selection UX and robust serialization rules.
- [ ] Bytes, URI grants, parcelables, media/file pickers, and other capability-bearing values — require separate security and permission design.
- [ ] Activity-scoped function selection — requires activity-instance discovery/state UX; v2.0 may inspect but should block it unless the selected AndroidX path proves a complete generic flow.
- [ ] Schema-aware saved presets — useful for regression testing but creates durable sensitive-input and metadata-versioning risks.
- [ ] Export/share of sanitized history — add only after an explicit export threat model.
- [ ] Multi-call scenarios, batches, scripting, background schedules, or CI remote control — all require a safety model beyond per-call foreground confirmation.
- [ ] Natural-language input, autonomous planning, function recommendation, or AI result interpretation — belongs to a separate Agent product.

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority |
|---------|------------|---------------------|----------|
| AOSP authorization and prerequisite diagnostics | HIGH | HIGH | P1 |
| Discovery, grouping, stable browse order | HIGH | HIGH | P1 |
| Loading/empty/error/refresh/observation states | HIGH | MEDIUM | P1 |
| Metadata and enabled-state inspection | HIGH | MEDIUM | P1 |
| Schema support analyzer with exact reasons | HIGH | HIGH | P1 |
| Scalar/enum/shallow-object forms | HIGH | HIGH | P1 |
| Local validation and immutable request snapshot | HIGH | MEDIUM | P1 |
| Mandatory confirmation | HIGH | MEDIUM | P1 |
| Single-flight execution and cancellation | HIGH | MEDIUM | P1 |
| Structured success and typed failure display | HIGH | HIGH | P1 |
| Sanitized persistent history with leakage tests | HIGH | HIGH | P1 |
| Installed Functions Todo proof | HIGH | HIGH | P1 |
| App icon/label and app-level metadata polish | MEDIUM | MEDIUM | P2 |
| Copy structured transient result | MEDIUM | LOW | P2 |
| History clear action | LOW | LOW | P2 |
| Saved filters | LOW | LOW | P3 |
| Presets, raw editor, recursive schemas, AI behavior | OUT OF SCOPE | HIGH | Excluded |

**Priority key:**

- **P1:** Required to claim a trustworthy generic v2.0 Explorer.
- **P2:** Useful developer ergonomics that must not delay the independent-caller proof.
- **P3:** Convenience only.
- **Excluded:** Conflicts with the confirmed safety or schema boundary.

## Comparative Landscape

| Capability | `adb shell cmd app_function` | Typical single-provider sample/test UI | v2.0 Explorer |
|------------|--------------------------------|----------------------------------------|---------------|
| Device-wide browsing | Text-oriented listing | Usually fixed provider/function | Grouped, filterable visible-device catalog |
| Metadata inspection | Raw command output | Often only fields the sample uses | Generic field/type/required/nullability/schema inspection |
| Input construction | Hand-authored command payload | Hard-coded controls | Metadata-derived bounded forms |
| Unsupported schemas | Command author discovers failure manually | Usually not encountered | First-class inspect-only reason with schema path |
| Confirmation | Shell command itself is the action | Often direct button | Mandatory exact-request review for every call |
| Result handling | Terminal text | Sample-specific | Bounded structured success plus typed error taxonomy |
| Durable history | Shell history/log capture outside API | Usually logcat or none | Local sanitized restart-safe history |
| Provider coupling | None, but low-level | High | None |
| Best role | Platform oracle/debug fallback | API demonstration | Human-operated, repeatable, trustworthy exploration |

The Explorer should not replace adb. The command-line surface remains an independent oracle for installed metadata and direct execution during acceptance; the Explorer adds human-centered browsing, bounded form construction, safety confirmation, and durable sanitized evidence.

## Confidence Assessment

| Area | Confidence | Basis |
|------|------------|-------|
| Search, observation, enabled state, execution | MEDIUM | Current official AndroidX `alpha10` reference and platform reference agree, but the library is pre-stable and API 36/37 surfaces are evolving. |
| Metadata types and bounded renderer | MEDIUM | Official type references explicitly expose scalars, enums, objects, arrays, unions, compositions, references, bytes, and parcelables; the v2 boundary is a product recommendation. |
| Typed error presentation | MEDIUM | Official AndroidX exception hierarchy is explicit and current; exact runtime propagation still needs installed proof on the target AOSP build. |
| Confirmation and history sanitization | MEDIUM | Confirmation aligns with official safety guidance, while exact Explorer UX and data-minimization policy are opinionated project requirements needing UAT. |
| Installed Functions Todo proof | MEDIUM | The fixture already exists and adb discovery/execution is officially documented; the independent installed flow still requires proof on the target AOSP image. |

## Sources

Official Android sources, checked 2026-07-23:

- [AndroidX `AppFunctionManager`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — search, observation, enabled-state checks, execution, required permissions, and update behavior.
- [AndroidX `AppFunctionSearchSpec`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec) — package/schema filters and package-query visibility.
- [AndroidX `AppFunctionMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata) — function ID, package, enabled state, descriptions, parameters, response, schema, components, and scope.
- [AndroidX `AppFunctionParameterMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionParameterMetadata) — names, descriptions, required state, and parameter type.
- [AndroidX metadata package](https://developer.android.com/reference/androidx/appfunctions/metadata/package-summary) — complete metadata type hierarchy, including unsupported-v2 shapes.
- [AndroidX `AppFunctionStringTypeMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionStringTypeMetadata) — nullability and complete string-enum values.
- [AndroidX `AppFunctionObjectTypeMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionObjectTypeMetadata) — properties, required property names, nullability, and qualified name needed for request encoding.
- [AndroidX `AppFunctionPackageMetadata`](https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionPackageMetadata) — package grouping and optional cross-package app metadata resolution.
- [AndroidX `AppFunctionException`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionException) — typed request, provider, system, and unknown failure hierarchy.
- [Add the AppFunctions API to your app](https://developer.android.com/ai/appfunctions/add-appfunctions) — safety confirmation guidance and installed `adb shell cmd app_function` listing/execution.
- [Overview of AppFunctions](https://developer.android.com/ai/appfunctions) — Android 16+ availability and authorized-caller permission boundary.

---
*Feature research for: Functions Todo v2.0 App Functions Explorer milestone*
*Researched: 2026-07-23*
