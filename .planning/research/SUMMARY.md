# Project Research Summary

**Project:** Functions Todo — v2.0 App Functions Explorer
**Domain:** Independent privileged Android 16 App Functions discovery and controlled-execution tool with reusable generic-AOSP integration
**Researched:** 2026-07-23
**Confidence:** MEDIUM

## Executive Summary

v2.0 should add a second, independent `:explorer` Android application beside the shipped Todo provider. The Explorer is a human-operated platform verification tool: it discovers visible installed App Functions, presents provider-neutral metadata and enabled state, renders only a deliberately bounded set of input schemas, requires a fresh confirmation for every call, displays structured outcomes, and retains sanitized evidence. Functions Todo remains an installed black-box fixture; the Explorer must not import its DTOs, know its package or function IDs, or read its database.

Build the application with `compileSdk 37` but keep `minSdk` and `targetSdk` at 36. On the Android 16/API 36 acceptance image, discovery must use Jetpack AppFunctions `1.0.0-alpha10` (`searchAppFunctions`) rather than API-37-only platform search/state/observer APIs. Integrate the Gradle-built APK as a product-partition privileged prebuilt with the exact Android 16 `android.permission.EXECUTE_APP_FUNCTIONS` manifest request and a same-partition privapp allowlist. Package visibility is a separate gate: begin with the App Function service intent query, prove queryability for arbitrary providers, and add broader product-controlled visibility only if installed evidence shows the scoped query is insufficient.

The largest risks are privilege/configuration mistakes, stale metadata between review and execution, guessed schema conversion, duplicate or replayed calls, and retaining cross-app payloads. Mitigate them through an AndroidX anti-corruption layer, closed schema policy, immutable request snapshots, targeted metadata/fingerprint revalidation, single-flight execution, sanitized pre-dispatch attempt records that can end as `unknown` but are never retried automatically, and a release gate run on one clean API 36 image. Host tests support these guarantees but cannot replace image placement, permission grant, package visibility, platform indexing, cold-provider IPC, persistence, and SHA-bound installed proof.

## Key Findings

### Recommended Stack

Create a standalone Gradle `:explorer` application and isolate every preview App Functions class behind gateway/adaptor interfaces. Use stable internal catalog, schema, draft, confirmation, outcome, and history models so AndroidX alpha churn cannot spread into Compose or Room.

**Core technologies:**

- **Android SDK:** `compileSdk 37`, `minSdk/targetSdk 36` — alpha10 requires the API 37 compile surface, while v2 acceptance remains Android 16/API 36.
- **Kotlin 2.2.10, AGP 9.3.0, Gradle 9.5.0, JDK 17** — matches the repository’s validated toolchain.
- **Jetpack AppFunctions 1.0.0-alpha10** — API-36-compatible search, metadata, enabled-state, typed request/result, and execution facade; pin the version.
- **Compose 1.11.4 and Material 3 1.4.0** — metadata browser, generated forms, confirmation, result, and history UI.
- **Room 2.8.4** — bounded, sanitized, migration-tested local history; Room KSP is the Explorer’s only symbol processor.
- **JUnit/Robolectric/Compose tests plus API-36 instrumentation and AOSP image tests** — local tests cover pure policy; installed tests establish the actual platform boundary.

**Exact Android 16 integration contract:**

- Request only `android.permission.EXECUTE_APP_FUNCTIONS` for the API 36 path. The tagged Android 16 manifest defines it as `internal|privileged`; later documentation/source may describe evolved API 37 permission models.
- Install the APK under `/product/priv-app` using `android_app_import`, and install its dedicated allowlist under `/product/etc/permissions` using `prebuilt_etc`. Both modules must use `product_specific: true`.
- Grant only `EXECUTE_APP_FUNCTIONS` in the privapp XML. Do not substitute or add API-37-era `DISCOVER_APP_FUNCTIONS`, `EXECUTE_APP_FUNCTIONS_SYSTEM`, or `EXECUTE_APP_FUNCTIONS_TRUSTED`.
- Include the app through a generic product `.mk` fragment; make the APK require the permission XML. `certificate: "platform"` is a developer-image default, not the reason the API-36 grant works and not a universal production signing policy.
- Treat package visibility independently. Prefer a `<queries>` intent for `android.app.appfunctions.AppFunctionService`; verify `canPackageQuery` against more than the Todo fixture. Use `QUERY_ALL_PACKAGES` only as a documented, product-approved exception if the scoped mechanism cannot satisfy the real device-wide inventory.

### Expected Features

**Must have (table stakes):**

- Device-wide visible discovery grouped by stable package identity, with deterministic ordering, filter/search, refresh/observation, and distinct loading, empty, visibility, permission, and platform-error states.
- Full metadata and current enabled-state inspection, including missing/deprecated/unsupported states; disabled or unsupported functions remain inspectable but cannot execute.
- A closed input boundary: strings, string enums, `Int`, `Long`, `Float`, `Double`, booleans, nullable/optional states, and exactly one simple-object layer whose leaves are those common types.
- Truthful blocking for arrays/lists, deeper objects, unions, compositions, bytes, Parcelables, unresolved or cyclic references, activity-scoped requirements, and unknown future metadata types.
- Local structural validation followed by exact target-and-argument review, fresh confirmation for every call, single-flight execution, cancellation without a rollback claim, structured success, and typed failure categories.
- Persistent sanitized history with attempt identity, target, timing, presence/type/shape summaries, outcome/error category, retention, clear behavior, migration tests, backup policy, and proof that raw values/messages never reach Room or production logs.
- Generic AOSP product integration and independent installed proof against all six Functions Todo functions, including success, query, mutation, typed failure, closed-provider execution, and provider UI/Diagnostics correlation.

**Should have (competitive):**

- Exact unsupported-schema reason and field path rather than a generic disabled action.
- A two-source freshness model: observation/manual refresh for responsiveness plus targeted pre-confirmation revalidation.
- Confirmation rendered as a request diff that distinguishes entered, omitted, explicit-null, and default-looking values.
- History details that disclose the retention/redaction policy and make privacy testable.
- Reproducible evidence tied to the AOSP fingerprint and hashes of both APKs and integration assets.
- App labels/icons and package metadata as secondary presentation, while package name remains the trusted diagnostic identity.

**Defer beyond v2.0:**

- Recursive objects/arrays, union/composition UI, capability-bearing bytes/URIs/Parcelables, and activity-scoped invocation.
- Raw payload editor, saved value presets, export/share, batch/script/background execution, and remembered confirmation.
- Provider enable/disable controls, Todo-specific adapters, natural-language selection, autonomous planning, and AI interpretation.

### Architecture Approach

Use separate platform, catalog, schema, execution, history, and UI boundaries. The platform adapter converts AndroidX metadata into stable models; the schema policy classifies the whole input before editing; validation produces a canonical immutable argument tree; confirmation and execution operate on a unique attempt rather than mutable Compose state; the sanitizer is the only route into Room. The provider and Explorer communicate only through the system App Functions service.

**Major components:**

1. **AndroidX App Functions gateway** — owns alpha10 search, targeted lookup/state check, request encoding, execution, response decoding, and exception mapping.
2. **Catalog repository and metadata adapter** — groups stable package/function identities, resolves presentation metadata, sorts deterministically, observes/refreshes, and fingerprints execution-relevant contracts.
3. **Schema normalizer/support policy and draft validator** — resolves metadata indirection within the bounded v2 shape, enforces depth/node limits, and returns supported forms or exact blocked reasons.
4. **Invocation preparer, confirmation state, and execution coordinator** — deep-copies canonical values, binds target and fingerprint, enforces one fresh confirmation and one in-flight attempt, and maps cancellation/races without retry.
5. **Bounded result decoder** — displays unit/scalar/object/list output with explicit unsupported/truncated nodes and preserves the original execution outcome.
6. **History sanitizer and Room repository** — accepts only allowlisted records, marks interrupted work `unknown`, applies retention/migrations, and cannot represent raw platform payloads.
7. **Generic AOSP bundle and verification scripts** — stage the release APK, install app/XML on one partition, include them from a reusable product fragment, and capture installed-image evidence.

**Reconciled schema boundary:** References/components are metadata indirection, not an additional supported user-facing shape. A reference may be resolved only when the effective input remains one object layer of supported scalar/enum leaves, within cycle/depth/node budgets. Everything else is inspect-only. Output decoding may display broader bounded trees or explicit unsupported/truncated nodes; an unrenderable success payload must not be rewritten as an execution failure.

**Reconciled confirmation/TOCTOU guarantee:** The review must be derived from one immutable canonical target-and-argument tree. Immediately before confirmation, perform targeted metadata and enabled-state refresh and compare the execution-contract fingerprint. After the user confirms, recheck enabled state and fingerprint before encoding/dispatch; encode only from the frozen canonical values against matching fresh metadata. Any contract change aborts the attempt and requires review again—never silently rebuild or auto-retry. The final check cannot eliminate a provider-update race, so disabled/not-found/invalid-argument responses remain explicit typed outcomes.

**Reconciled history guarantee:** Persist a sanitized attempt identity before IPC, then update that same row exactly once to success, typed failure, cancellation, or local failure. On restart, an incomplete row becomes `interrupted/unknown`; it is evidence, not a work queue, and must never trigger re-execution. This is safer than terminal-only persistence because a provider side effect and the Explorer database cannot share one transaction.

### Critical Pitfalls

1. **Privileged-looking but unauthorized build** — require exact API 36 permission, privileged placement, same-partition allowlist, clean boot, `dumpsys` grant proof, and a real cross-package call.
2. **API 37 leakage into the Android 16 path** — keep discovery/execution behind pinned alpha10, guard optional newer APIs, and run the required flow on API 36.
3. **Stale metadata or unbound confirmation** — fingerprint and refresh the contract, freeze exact values/target, enforce single flight, and invalidate rather than rebuild when state changes.
4. **Best-effort schema rendering** — use a closed common-type matrix, bounded traversal, explicit omission/null semantics, metadata-bound builders, and fail closed with path/reason.
5. **Privileged cross-app data lake** — sanitize before persistence and logging; bound size/retention; exclude history from backup; never store raw requests, responses, exception extras, messages, or stack traces.
6. **Host tests mistaken for product proof** — require a clean generic image, correct human-user install, permission and visibility evidence, no sideload/manual-copy acceptance, all-six-function interoperability, and artifact hashes.

## Implications for Roadmap

The prior milestone ended at Phase 05.1, so v2.0 should continue with Phase 6.

### Phase 6: API-36 Explorer and AOSP Authorization Foundation

**Rationale:** Retire external blockers before investing in UI: alpha10 runtime compatibility, feature availability, package visibility, privileged placement, and the exact grant.
**Delivers:** Independent `:explorer` shell; AndroidX gateway seam; manifest permission/query policy; Gradle release APK; initial `android_app_import`, same-partition `prebuilt_etc`, and generic product fragment; clean-image capability diagnostics and one disposable cross-package smoke path.
**Addresses:** Authorized AOSP integration, platform diagnostics, visible discovery prerequisite.
**Avoids:** Unauthorized privileged caller, package-visibility blind spots, API 36/37 confusion, partition mismatch.

### Phase 7: Provider-Independent Catalog and Metadata

**Rationale:** Every downstream form and invocation must start from a stable, refreshable, provider-neutral contract.
**Delivers:** Discovery/observation/manual refresh, package grouping, deterministic ordering, filtering, app identity fallback, metadata detail, enabled/deprecated/support states, targeted lookup, and contract fingerprints.
**Addresses:** Device-wide browse, metadata inspection, freshness, actionable empty/error states.
**Avoids:** Todo coupling, stale navigation metadata, misleading “no functions” states, label spoofing.

### Phase 8: Closed Schema Policy and Metadata-Driven Forms

**Rationale:** The Explorer must know the complete supported/unsupported boundary before execution becomes reachable.
**Delivers:** Sealed normalized schema, bounded reference resolution, cycle/depth/node budgets, exact unsupported taxonomy/path, scalar/enum/one-layer-object controls, omission/null handling, numeric validation, and metadata-bound conversion tests.
**Addresses:** Common-type forms, truthful unsupported handling, local validation.
**Avoids:** Guessed schemas, silent defaults/coercion, recursive renderer failures, malformed `AppFunctionData`.

### Phase 9: Immutable Review and TOCTOU-Safe Confirmation

**Rationale:** Confirmation is a security state transition, not presentation polish, and must bind what the next phase can execute.
**Delivers:** Canonical argument tree, deep immutable attempt snapshot, target/fingerprint review, fresh targeted revalidation, edit invalidation, rotation/process-restoration safety, and exactly-one-confirm action.
**Addresses:** Mandatory per-call confirmation and request-diff UX.
**Avoids:** Changed targets/values, stale confirmation, duplicate taps, restored/replayed execution.

### Phase 10: Single-Flight Execution and Structured Outcomes

**Rationale:** Execution can be added only after supported inputs and exact confirmation are provable.
**Delivers:** Final pre-dispatch checks, alpha10 encoding/execution, one-call coordinator, cancellation semantics, exhaustive typed error mapping, bounded structured result decoding, and transient full result UI.
**Addresses:** Foreground invocation, typed failures, structured successes, safe retry-by-reconstruction.
**Avoids:** Auto-retry of consequential calls, cancellation-as-rollback claims, flattened errors, late callback corruption.

### Phase 11: Sanitized Durable History

**Rationale:** Persistence must be designed from an allowlist before any cross-app value is written.
**Delivers:** Sanitized pre-dispatch attempt and terminal/unknown state model, Room schema and migrations, uniqueness, retention, clear-history, backup exclusion, history UI/filtering, process-death handling, and adversarial database/log leakage tests.
**Addresses:** Restart-safe sanitized diagnostics and privacy-verifiable history.
**Avoids:** Raw payload retention, destructive migration, missing evidence, replay from pending rows, unbounded storage.

### Phase 12: Reproducible Generic-AOSP Integration and Installed Proof

**Rationale:** Only the finished APK can establish the claimed independent system behavior and reusable integration package.
**Delivers:** Final staged APK/checksum, hardened Soong/product assets and signing guidance, clean AOSP 16/API 36 build, exact installed proof bundle, all-six Todo flow, provider update/staleness tests, reboot/migration/privacy checks, and accessibility/configuration matrix.
**Addresses:** Generic product inclusion and the complete independent-caller acceptance boundary.
**Avoids:** Sideload-only evidence, device-specific assets, missing human-user install, host-only confidence, fixture-specific production code.

### Phase Ordering Rationale

- Phase 6 establishes that the target product can authorize and expose the API before application features depend on it.
- Phase 7 creates the stable metadata/fingerprint source consumed by Phase 8’s forms and Phase 9’s confirmation.
- Phase 8 fails closed before Phase 10 introduces any execution route.
- Phase 9 makes the exact-request invariant an input to Phase 10 rather than a late UI addition.
- Phase 11 persists only the stable attempt/outcome taxonomy produced by Phases 9–10.
- Phase 12 repeats the early platform gates with the final artifact and proves the whole system on one clean, hash-bound installed image.

### Research Flags

Phases likely needing deeper research during planning:

- **Phase 6:** Use `$gsd-plan-phase --research-phase 6` to verify the chosen Android 16 branch’s feature flag, alpha10 compatibility behavior, scoped package visibility, product/user-type policy, and exact Soong integration.
- **Phase 8:** Use research to inspect the pinned alpha10 metadata subclasses and `AppFunctionData.Builder` behavior; older alpha examples are unsafe planning inputs.
- **Phase 10:** Use research/UAT planning for exact exception propagation, cancellation ambiguity, provider-update races, and response decoding on API 36.
- **Phase 12:** Use research for the selected generic/Cuttlefish product, signing and namespace conventions, preinstalled human-user policy, clean-image commands, and evidence capture.

Phases with established patterns (skip dedicated research-phase unless dependencies change):

- **Phase 7:** Repository-backed catalog models, immutable sorting/filtering, and Compose metadata screens are standard once the Phase 6 gateway is proven.
- **Phase 9:** Immutable state machines, one-shot events, deep snapshots, and confirmation navigation are well-established application patterns.
- **Phase 11:** Room migrations, retention, clear operations, and allowlisted persistence are standard; threat-model review and adversarial tests remain mandatory.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Tagged Android 16 source, official AndroidX/API references, inspected alpha10 artifact metadata, and the repository toolchain agree on the API-level split and versions. |
| Features | MEDIUM | The product boundary is coherent and grounded in official metadata/error capabilities, but exact UX and runtime exception behavior require installed UAT. |
| Architecture | HIGH | Module boundaries and safety invariants are established patterns; preview API details are contained behind one adapter. |
| Pitfalls | MEDIUM | Core risks are well supported, while signing, feature-flag, package-visibility, multi-user, and partition behavior vary by concrete product. |

**Overall confidence:** MEDIUM

### Gaps to Address

- **Target AOSP product/branch:** Confirm the Android 16 release configuration enables the App Functions service and identify the actual generic/Cuttlefish product used for acceptance.
- **Visibility breadth:** Prove whether the scoped App Function service query exposes every standard provider on that image; approve `QUERY_ALL_PACKAGES` only if evidence requires it.
- **Permission evolution:** Re-audit the exact grant set when moving beyond the tagged Android 16 baseline; do not copy API 37/main-branch permissions backward or forward blindly.
- **Alpha10 runtime behavior:** Verify targeted search, metadata/reference conversion, typed exception propagation, and cancellation on the selected installed image.
- **Schema fixtures:** Functions Todo may not exercise every scalar, enum, shallow-object, unsupported, and malformed case; add generic synthetic providers/fixtures without production coupling.
- **TOCTOU limit:** No client check can lock a remote provider version. Acceptance must prove abort/reconfirm on detectable changes and truthful typed outcomes for residual races.
- **History fault boundary:** Define the exact pre-dispatch/terminal update protocol and injected failures; remote side effects and local history can never be atomic.
- **Signing/user policy:** Confirm product certificate, Soong namespace, preinstalled user types, and human-user availability with the target integrator.
- **Installed evidence environment:** The milestone remains open until one clean API 36 image produces fingerprint/SHA-bound proof; Gradle, Robolectric, and sideload runs are insufficient.

## Sources

### Primary (HIGH confidence)

- [Android 16 r7 `AppFunctionManager`](https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/java/android/app/appfunctions/AppFunctionManager.java) — API 36 manager boundary and AppSearch-backed discovery context.
- [Android 16 r7 framework manifest](https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/res/AndroidManifest.xml) — exact `EXECUTE_APP_FUNCTIONS` definition.
- [Android 16 r7 App Functions service](https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/services/appfunctions/) — caller validation and service behavior.
- [Android 16 r7 App Functions flag](https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/java/android/app/appfunctions/flags/flags.aconfig) — fixed feature gate.
- [AndroidX AppFunctions releases](https://developer.android.com/jetpack/androidx/releases/appfunctions) — alpha10 version and changes.
- [AndroidX `AppFunctionManager`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — API 36-compatible search, observation, state, and execution.
- [AndroidX metadata package](https://developer.android.com/reference/androidx/appfunctions/metadata/package-summary) — complete scalar/object/reference/array/composition type family.
- [AndroidX `AppFunctionData.Builder`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder) — metadata-bound request construction.
- [AndroidX `AppFunctionException`](https://developer.android.com/reference/androidx/appfunctions/AppFunctionException) — typed caller/provider/system failure hierarchy.
- [App Functions integration guide](https://developer.android.com/ai/appfunctions/add-appfunctions) — confirmation, security, and installed adb verification guidance.
- [AOSP privileged permission allowlists](https://source.android.com/docs/core/permissions/perms-allowlist) — same-partition allowlisting and enforcement.
- [AOSP product partitions](https://source.android.com/docs/core/architecture/partitions/product-partitions) — product partition placement.
- [Soong `android_app_import` tests](https://android.googlesource.com/platform/build/soong/+/master/java/app_import_test.go) — import, certificate, and privileged module behavior.
- [AOSP product configuration](https://source.android.com/docs/setup/create/new-device) — `PRODUCT_PACKAGES` inclusion.
- [Android package visibility](https://developer.android.com/training/package-visibility) — queryability rules and broad visibility policy.
- [Android Auto Backup](https://developer.android.com/identity/data/autobackup) — default backup behavior and exclusion requirements.

### Secondary (MEDIUM confidence)

- Locally inspected `androidx.appfunctions:appfunctions:1.0.0-alpha10` AAR — pinned binary metadata classes, builders/getters, and facade shape; recheck when upgrading.
- Cross-document synthesis of the four v2.0 research tracks — phase boundaries and the closed schema/privacy policy are project recommendations requiring installed validation.

---
*Research completed: 2026-07-23*
*Ready for roadmap: yes*
