# Pitfalls Research

**Domain:** Independent privileged Android 16 App Functions Explorer integrated into generic AOSP
**Researched:** 2026-07-23
**Confidence:** MEDIUM

The confidence ceiling is MEDIUM because App Functions remains an experimental preview and its AndroidX client surface changed materially in `1.0.0-alpha10`. The permission, package-visibility, metadata-staleness, API-level, schema, error, and AOSP allowlist findings are cross-checked against current official Android Developers and AOSP sources. Product-specific signing, partition, user-type, and SELinux details cannot be proven until the integration assets are applied to a concrete AOSP 16 product.

## Critical Pitfalls

### Pitfall 1: Treating a Privileged APK as an Authorized App Functions Caller

**What goes wrong:**
The Explorer is installed under a `priv-app` path and launches normally, but cross-package discovery is empty or execution returns a denied error. Under stricter allowlist enforcement, the image may fail to boot because the requested privileged permission was not explicitly granted or denied.

**Why it happens:**
On API 36, cross-package discovery and execution through the AndroidX manager require `android.permission.EXECUTE_APP_FUNCTIONS`. The permission is `internal|privileged|knownSigner`; ordinary `adb install`, platform API availability, or merely setting `privileged: true` does not prove that it was granted. AOSP additionally requires permissions defined by the `android` package to be handled by a privileged-permission allowlist on the same partition as the requesting privileged app.

**How to avoid:**

- Declare exactly `android.permission.EXECUTE_APP_FUNCTIONS` in the Explorer manifest for the Android 16 acceptance path. Do not substitute API 37-only `DISCOVER_APP_FUNCTIONS` or `EXECUTE_APP_FUNCTIONS_SYSTEM` behavior.
- Install the module as privileged on one documented partition and install the matching `privapp-permissions-*.xml` on that same partition.
- Keep the allowlist narrow: grant only `EXECUTE_APP_FUNCTIONS` unless another permission has a separately justified feature and test.
- Add a startup capability diagnostic that distinguishes unsupported feature, missing permission, package-visibility filtering, and empty registry.
- Gate the phase on `pm path`, `dumpsys package`, and an actual cross-package search/execute result, not a manifest or build-file inspection alone.

**Warning signs:**
`checkSelfPermission(EXECUTE_APP_FUNCTIONS)` is denied; `dumpsys package <explorer>` omits the grant; logcat reports a privileged permission missing from the allowlist; the app sees only its own package; a sideloaded debug APK is presented as acceptance evidence.

**Recovery:**
Move or rebuild the app and allowlist onto the same partition, correct the package name and permission spelling, wipe/reflash the affected image if stale system-package state obscures the change, then rerun the grant and cross-package probes.

**Phase to address:**
Phase 1 — AOSP authorization and API-36 foundation. This is a blocking gate before generic discovery UI work.

---

### Pitfall 2: Assuming Privileged Placement Bypasses Package Visibility

**What goes wrong:**
The Explorer is authorized to execute functions but silently misses provider packages. The UI misleadingly reports “no functions installed,” while `adb shell cmd app_function` can list them.

**Why it happens:**
App Functions search is constrained to packages for which `PackageManager.canPackageQuery(caller, target)` is true. Android 11+ filters installed-package information by default. The official AndroidX search contract explicitly retains this queryability check; privileged status is not documented as a universal bypass.

**How to avoid:**

- Design device-wide visibility explicitly. For a platform developer tool whose purpose is inventory of arbitrary providers, declare and justify `QUERY_ALL_PACKAGES`, or provide a product-controlled package visibility mechanism that is proven to make every provider queryable.
- Before blaming indexing, compare the App Functions registry with `PackageManager.canPackageQuery` for a known installed fixture.
- Display “not queryable / authorization incomplete” separately from “query succeeded with zero matches.”
- Test a provider not named in Explorer source or manifest to prove the integration is genuinely generic.

**Warning signs:**
Functions appear only after adding a provider-specific `<queries><package>` entry; known fixture package returns false from `canPackageQuery`; package inventory and App Functions inventory disagree; implementation hardcodes `io.github.ole.todo`.

**Recovery:**
Correct the visibility policy, rebuild/reflash, and rerun inventory comparison. Do not add a provider-specific query entry as the final “device-wide” solution.

**Phase to address:**
Phase 1 — AOSP authorization and visibility, with a regression gate repeated in Phase 6.

---

### Pitfall 3: Crossing the Android 16 / Android 17 API Boundary Accidentally

**What goes wrong:**
Code compiles against SDK 37 and works on a newer emulator, then crashes, returns null, or lacks expected discovery/attribution behavior on the required Android 16/API 36 image.

**Why it happens:**
The current AndroidX wrapper supports API 36+, but the underlying platform surface expands at API 37. Current documentation mentions API 37-only discovery permissions, platform metadata/search APIs, attribution, and activity-scoped behavior beside API 36-compatible AndroidX methods. Compile SDK availability can hide runtime incompatibility.

**How to avoid:**

- Treat API 36 as the acceptance runtime and the AndroidX `1.0.0-alpha10` manager as the client seam.
- Keep all API 37 symbols behind explicit runtime guards and out of the v2 required path.
- Assert that `AppFunctionManager.getInstance(context)` is non-null; show “feature unavailable” if it is null instead of crashing.
- Maintain an API-36 compile/lint check plus a real API-36 installed test. Never accept an API-37-only emulator run for v2.
- Pin App Functions versions and add a dependency/API review task before any alpha upgrade.

**Warning signs:**
Use of `Build.VERSION_CODES.CINNAMON_BUN`, `DISCOVER_APP_FUNCTIONS`, `EXECUTE_APP_FUNCTIONS_SYSTEM`, API 37 attribution constructors, or direct `android.app.appfunctions` methods with no API guard; `NoSuchMethodError` on API 36.

**Recovery:**
Move the caller back behind the AndroidX compatibility boundary, replace API 37-only calls, and rerun the full API-36 installed matrix.

**Phase to address:**
Phase 1 — toolchain/API contract; repeat compatibility review in every phase that changes App Functions dependencies.

---

### Pitfall 4: Treating Search Results as an Execution Contract

**What goes wrong:**
A user reviews one package, function, schema, enabled state, and argument set, but the Explorer executes against a different installed version or stale state. The call may fail, or worse, an identically named function may now have changed semantics.

**Why it happens:**
The official search contract states that returned metadata is not guaranteed to be current because the provider may update between search and execution. Enabled state can also change. Keeping a metadata object in navigation state makes the browse-to-confirm interval a classic time-of-check/time-of-use gap.

**How to avoid:**

- Model a draft as `(packageName, functionId, metadata fingerprint, typed user values)`, not as an indefinitely valid executable request.
- Immediately before showing final confirmation, perform a fresh targeted search and fresh enabled-state check.
- Fingerprint execution-relevant metadata: package, function ID, scope, parameter names/order, type tree, required/nullable flags, enum values, response type, deprecation, and provider version identity when available.
- If the fingerprint changed, invalidate confirmation, preserve only values that can be safely remapped, and require the user to review again.
- Build `AppFunctionData` from the freshly validated metadata only after confirmation; never reuse a serialized request made on the browse screen.
- Collect `observeAppFunctions` while relevant screens are active, but still perform the final explicit check because coalesced or delayed observations are not an execution lock.

**Warning signs:**
Confirmation accepts a metadata object passed through navigation; update/reinstall during form entry does not invalidate the form; an enabled function can be confirmed after being disabled; function-not-found/invalid-argument failures spike after provider updates.

**Recovery:**
Classify stale-contract failures as recoverable, refresh targeted metadata, discard the executable request, and return the user to a clearly marked changed-contract review screen. Never auto-retry a mutation.

**Phase to address:**
Phase 2 — discovery/state model establishes fingerprints; Phase 4 — confirmation/execution enforces revalidation.

---

### Pitfall 5: Building a “Generic” Form Renderer That Guesses at Schemas

**What goes wrong:**
The form renders some nested or polymorphic schema as plausible text fields and produces semantically wrong `AppFunctionData`. Missing optional inputs become JVM defaults, enum strings are mistyped, numeric values overflow, or object/list structure is flattened incorrectly.

**Why it happens:**
Alpha10 metadata includes scalar types, string enums, arrays, objects, references/components, `allOf`, `oneOf`, byte arrays, and Parcelable shapes. The provider serialization contract also has non-obvious optional behavior: omitted non-null primitives become JVM defaults, omitted collections become empty, nullable values become null, and Kotlin constructor defaults are not used. A recursive “best effort” renderer hides unsupported semantics.

**How to avoid:**

- Define a closed v2 support matrix before writing UI:
  - supported: `String`, enum-constrained `String`, `Int`, `Long`, `Float`, `Double`, `Boolean`, plus bounded simple objects composed only of those supported leaf types;
  - unsupported unless explicitly added and tested: arrays/lists, bytes, Parcelable, references that cannot be resolved, `oneOf`, `allOf`, recursive/cyclic objects, activity-scoped invocation, URI grants, and unknown future metadata subclasses.
- Parse metadata into a sealed internal schema model with explicit `Supported` or `Unsupported(reason, metadataPath)` at every node.
- Resolve component references with cycle and depth detection before rendering.
- Use locale-independent numeric parsing, reject overflow/non-finite values, retain exact `Long` precision, and use enum pickers rather than free text.
- Represent omission separately from empty/zero/false/null. Explain optional-field semantics on the confirmation screen.
- Construct data with metadata-bound `AppFunctionData.Builder`, and treat any builder `IllegalArgumentException` as a caller conversion defect, not a provider failure.
- Never execute a function if any required input or output interpretation is unsupported.

**Warning signs:**
One text field component handles every metadata type; `toString()` output is parsed; optional numeric fields default silently to zero; unsupported metadata crashes composition; arbitrary nesting causes stack overflow; an enum accepts free-form text.

**Recovery:**
Disable execution for the affected function, persist only a sanitized unsupported-schema diagnostic, add a focused fixture/test for the shape, and expand the support matrix only in a separately reviewed change.

**Phase to address:**
Phase 3 — schema parser, conversion layer, and metadata-derived forms.

---

### Pitfall 6: Confirmation That Does Not Bind the Exact Request

**What goes wrong:**
The product technically shows a confirmation dialog, but target package, function, or values can change underneath it; a double tap sends duplicate mutations; rotation or process recreation resubmits; a background update leaves an old “Confirm” button active.

**Why it happens:**
Confirmation is treated as a visual modal rather than a state transition over an immutable request. Async metadata refresh, editable fields, Compose recomposition, and lifecycle restoration can all mutate or replay execution state.

**How to avoid:**

- Freeze an immutable, freshly validated confirmation snapshot containing app label **and package name**, function description **and stable ID**, every argument with type-aware formatting, metadata fingerprint, and a unique local attempt ID.
- Make the confirmation surface read-only; editing returns to draft and invalidates the snapshot.
- On confirm, atomically transition `Ready -> Executing`; disable repeated submission until a terminal result.
- Never execute from initialization, restoration, navigation, or an event replay. Process death must restore a draft or abandoned attempt, never an armed confirmation.
- Require confirmation for every call, including queries. Highlight mutations/destructive-looking functions without pretending metadata descriptions are trustworthy enough to classify risk perfectly.
- Cancellation must update UI/history, but never claim rollback: the provider may have committed before cancellation was observed.

**Warning signs:**
Confirm button remains enabled during execution; two history records share the same tap; rotating on the dialog sends a call; confirmation omits package name or stable function ID; values remain editable in the confirmation surface.

**Recovery:**
Mark ambiguous in-flight attempts as outcome unknown, refresh provider-visible state where possible, and require a new confirmation for any retry. Do not automatically retry timed-out, cancelled, binder-failed, or system-error mutations.

**Phase to address:**
Phase 4 — immutable confirmation and single-flight execution state machine.

---

### Pitfall 7: Flattening Structured Results and Typed Failures

**What goes wrong:**
Success is shown as an opaque `toString()`, typed provider errors collapse to “Something went wrong,” unsupported response schemas crash rendering, or a system transport failure is presented as a provider rejection.

**Why it happens:**
Input and output both use metadata-described structured data, while AndroidX exposes a typed App Function exception hierarchy. It is tempting to make one generic string/result path and lose the distinction between denied, disabled, invalid argument, not found, cancelled, limit exceeded, provider error, permission required, unsupported, and system error.

**How to avoid:**

- Decode responses with the response metadata captured by the validated attempt, using the same bounded schema interpreter as inputs.
- Preserve a stable local outcome taxonomy and map every known AndroidX exception subtype explicitly; retain unknown code/class as sanitized diagnostics.
- Show provider-supplied error messages as untrusted text: escape/render as plain text, label the source, cap length, and do not treat embedded URLs/instructions as actions.
- If execution succeeds but response decoding is unsupported or malformed, record “execution succeeded; response not renderable” instead of rewriting it as execution failure.
- Provide copy/export only for a sanitized representation and clearly distinguish request error, provider error, system error, cancellation, and unknown outcome.

**Warning signs:**
UI/history stores only `Throwable.message`; `AppFunctionData.toString()` is the public result format; unknown metadata causes a crash; cancellation is labeled failure; provider messages can create clickable links or UI markup.

**Recovery:**
Retain sanitized raw type/class diagnostics sufficient for development, add a decoder fixture, and keep the original execution outcome immutable.

**Phase to address:**
Phase 4 — execution/result model; Phase 5 — durable sanitized projection.

---

### Pitfall 8: Persisting a Privileged Cross-App Data Lake

**What goes wrong:**
The Explorer’s history accumulates arbitrary arguments, returned objects, stable identifiers, and provider error text from every app on the device. That data leaks through logcat, screenshots, backups, bug reports, clipboard, or a world-readable export and survives far longer than needed.

**Why it happens:**
“Diagnostics” is mistaken for authorization to retain exact payloads. App Function inputs and outputs can contain personal or confidential data. Auto Backup includes most private app data by default, and privileged device images often contain other privileged apps able to read logs.

**How to avoid:**

- Define sanitization as a schema-aware projection before persistence, not a UI redaction over raw stored blobs.
- Persist only: timestamp, target package, function ID, metadata fingerprint/version, outcome category, duration, supported/unsupported marker, and redacted field summaries. Do not persist full request/response payloads by default.
- Apply deterministic field-name/value redaction, value-length limits, collection counts, and total record-size bounds. Never store Parcelables, byte arrays, URIs, file descriptors, stack traces, or exception extras.
- Sanitize before any log statement. Production logcat should contain only predictable constants and non-sensitive categories.
- Set an explicit retention bound and provide clear-history with confirmation. Make deletion transactional and test it across restart.
- Decide backup behavior explicitly. For a local developer diagnostic history, exclude the Room database from cloud and device-transfer backup unless the milestone consciously requires migration.
- Protect sensitive detail screens from screenshots/screen sharing where the usability tradeoff is accepted, and avoid automatic clipboard copies.

**Warning signs:**
Room columns named `rawInput`, `rawOutput`, or `stackTrace`; unbounded TEXT/BLOB fields; `Log.e(..., throwable)` on provider errors; no `dataExtractionRules`; history has no clear/retention control; screenshots are part of routine proof and display live payloads.

**Recovery:**
Ship a migration that irreversibly deletes/redacts legacy raw payloads, rotate/remove affected backups where under product control, clear unsafe logs, and document the exposure window.

**Phase to address:**
Phase 5 — privacy model and persistent history, with schema finalized before the first installed build.

---

### Pitfall 9: Losing History or Re-executing Calls Through Storage/Lifecycle Mistakes

**What goes wrong:**
History disappears after update, clear-history leaves WAL remnants visible to the app, an execution succeeds but no history exists, or a pending database row causes an invocation to replay after restart.

**Why it happens:**
Persistence, execution, and UI state have different atomicity boundaries. Room cannot transactionally include a remote provider’s side effect. Destructive migrations and “resume pending job” patterns are especially dangerous for generic mutations.

**How to avoid:**

- Use Room migrations from the first shipped Explorer schema; prohibit destructive fallback in installed acceptance builds.
- Persist an attempt record before dispatch with a unique attempt ID and immutable sanitized request identity, then update it to a terminal category. A crash can leave `outcome unknown`, never “safe to retry.”
- Do not use the history table as a work queue. No startup worker may re-execute incomplete attempts.
- Test database migration, clear-history, process death before callback, process death after callback, and provider-side success followed by local history-write failure.
- Keep bounded retention pruning transactional and off the main thread.

**Warning signs:**
`fallbackToDestructiveMigration`; pending rows are automatically retried; remote execution and Room write are described as atomic; duplicate calls appear after force-stop; migration test assets are absent.

**Recovery:**
Mark orphaned attempts unknown, reconstruct only observable provider state without claiming causality, add a non-destructive migration, and never synthesize a success row.

**Phase to address:**
Phase 5 — history persistence and lifecycle fault tests.

---

### Pitfall 10: Shipping Product-Specific or Partition-Inconsistent AOSP Assets

**What goes wrong:**
The module builds in one local tree but is not installed in another product, the permission XML lands on a different partition, the package is omitted for a human user, or integrators must edit core platform files by hand.

**Why it happens:**
An `Android.bp` module only defines a build unit. Product configuration still determines installation through `PRODUCT_PACKAGES` and namespace visibility. Partition properties such as `product_specific: true`, privileged placement, permission XML placement, signing, and preinstalled user types must agree.

**How to avoid:**

- Supply generic, separable integration assets:
  - an `android_app` or clearly documented `android_app_import` module;
  - a same-partition `prebuilt_etc` privileged-permission allowlist module;
  - a small product `.mk` fragment adding both modules to `PRODUCT_PACKAGES`;
  - `PRODUCT_SOONG_NAMESPACES` guidance when the module is outside the root namespace;
  - signing assumptions and a source-vs-prebuilt choice;
  - optional preinstalled-user-type XML if the target product enforces it.
- Do not hardcode a device codename, absolute checkout path, vendor-private certificate, or Functions Todo fixture into reusable assets.
- Parse with `m nothing`, build the individual modules, then build and boot at least one clean generic AOSP 16/Cuttlefish product.
- Verify final image paths rather than inferring partition placement from source.

**Warning signs:**
The APK exists in `out/soong` but not the image; permission XML is under `/system/etc/permissions` while APK is under `/product/priv-app`; app exists only for user 0 on a headless-system-user product; README says “copy these files manually.”

**Recovery:**
Align module partition properties, include both modules from one product fragment, fix namespaces/user-type policy, clean affected outputs, rebuild and reflash.

**Phase to address:**
Phase 1 creates the integration skeleton; Phase 6 must prove it in a clean generic product build.

---

### Pitfall 11: Confusing Host/Unit Success with Installed-System Proof

**What goes wrong:**
Parser, Compose, and repository tests all pass, yet the final system image lacks the grant, visibility, platform index, cold-start execution, persistence, or generic provider interoperability.

**Why it happens:**
The hardest properties exist only after Soong/product assembly, boot-time permission enforcement, package installation, platform indexing, and binder execution. Robolectric and same-process fakes cannot establish them.

**How to avoid:**

- Use host tests for the schema support matrix, numeric boundaries, cycles/depth, redaction, exception mapping, and state machine.
- Use instrumented tests for lifecycle, Room migration, process recreation, and Compose accessibility.
- Reserve a blocking installed-build matrix for authorization, device-wide discovery, metadata freshness, closed-provider execution, cancellation ambiguity, sanitized persistence, and update behavior.
- Bind evidence to the AOSP build fingerprint and hashes of the Explorer APK, Functions Todo APK, permission XML, and product fragment.
- Run from a clean/reproducible product integration, not only from a modified emulator snapshot.

**Warning signs:**
Acceptance report contains only Gradle test output; Explorer APK was sideloaded after boot; no `pm path`/permission evidence; Todo is the only provider and its identifiers appear in Explorer code; reinstall/update tests are absent.

**Recovery:**
Treat the milestone as unverified, build/flash the intended image, capture the exact installed proof obligations below, and fix failures in their owning phase.

**Phase to address:**
Every phase owns local tests; Phase 6 — clean-image installed end-to-end proof is the release gate.

---

### Pitfall 12: A Developer Tool UX That Hides Risk or State

**What goes wrong:**
Users cannot tell whether a function is disabled, stale, unsupported, executing, cancelled, failed, or succeeded. Long metadata/result text becomes unusable; a package label impersonates another app; accessibility users cannot review the request.

**Why it happens:**
The happy path is designed as a demo list plus generic JSON dialog. System apps are treated as trusted, labels are treated as identities, and confirmation/results are optimized for visual density rather than auditability.

**How to avoid:**

- Group by verified package name and display label/icon only as secondary, untrusted presentation.
- Expose enabled, deprecated, unsupported-schema, stale/changed, and execution states explicitly.
- Keep function IDs and parameter metadata inspectable/copyable without requiring raw database access.
- Make confirmation and result surfaces scrollable, selectable where safe, keyboard navigable, screen-reader labeled, and resilient to large fonts/landscape.
- Preserve draft input across configuration changes, but never preserve an armed or executing action as replayable.
- Empty, permission-denied, package-filtered, unsupported, loading, and error states must be distinct and actionable.

**Warning signs:**
Only app labels identify targets; unsupported functions disappear; disabled function rows look executable; progress spinner has no target; typed errors show in snackbars that vanish; TalkBack reads unlabeled text fields.

**Recovery:**
Add explicit state models and accessibility semantics before expanding schema coverage; rerun the human verification matrix on the exact release image.

**Phase to address:**
Phases 2–5 for each surface; Phase 6 for the complete human matrix.

## Technical Debt Patterns

| Shortcut | Immediate Benefit | Long-term Cost | When Acceptable |
|----------|-------------------|----------------|-----------------|
| Hardcode the Todo package/functions | Fast demo | Falsely proves a provider-specific client, not generic discovery | Only in isolated test fixtures, never production source |
| Treat metadata classes directly as Compose state | Fewer mappings | Alpha churn, stale objects, and UI/execution coupling | Never |
| Recursive renderer with “best effort” fallback | More demos appear supported | Silent semantic corruption and unsafe calls | Never |
| Persist raw `AppFunctionData`/exception text | Easy diagnostics | Cross-app sensitive-data store and migration burden | Never |
| Use `fallbackToDestructiveMigration` | Avoid migration work | Deletes required persistent history on update | Only disposable local prototypes |
| Sideload the Explorer | Faster iteration | Does not prove privileged placement or grants | Development loop only, never acceptance |
| Put product edits in one device tree | Quick first image | Non-reusable deliverable | Temporary spike; extract before Phase 6 |
| Auto-retry transport/system errors | Smooth-looking UX | Duplicates consequential mutations | Never |

## Integration Gotchas

| Integration | Common Mistake | Correct Approach |
|-------------|----------------|------------------|
| AndroidX App Functions | Mix provider examples, API 37 platform APIs, and alpha10 client APIs | Pin alpha10 and keep Explorer calls behind one API-36-compatible adapter |
| Permission | Request `EXECUTE_APP_FUNCTIONS` but never verify grant | Same-partition privileged allowlist plus installed `dumpsys package` proof |
| Package visibility | Equate permission with device-wide discovery | Prove `canPackageQuery` for arbitrary providers; configure deliberate broad visibility |
| Metadata updates | Collect one search result forever | Observe updates and do a fresh targeted pre-confirmation check |
| `AppFunctionData.Builder` | Set values by guessed keys/types | Build against freshly validated parameter/components metadata |
| AOSP Soong/Make | Define `Android.bp` but omit product inclusion/namespace | Add modules through reusable `PRODUCT_PACKAGES` fragment and namespace guidance |
| Partitioning | APK and allowlist install to different partitions | Give both modules matching partition properties and inspect final image paths |
| Multi-user | Verify only shell/system user | Verify app availability and function discovery in the intended human user |
| Provider update | Reinstall and immediately trust cached UI | Wait for/observe index change, refresh fingerprint, invalidate drafts |

## Performance Traps

| Trap | Symptoms | Prevention | When It Breaks |
|------|----------|------------|----------------|
| Re-search and fully reparse registry on every keystroke | UI jank, binder/search churn | Observe once per screen scope; parse off main thread; filter immutable snapshots locally | Dozens of packages/functions |
| Unbounded metadata recursion | Stack overflow or frozen UI | Cycle detection, depth/node limits, explicit unsupported result | A malicious or complex schema |
| Unbounded result/history rendering | Binder/Compose memory pressure | Size/count limits, lazy lists, sanitized summaries, bounded retention | Large lists/objects or long-running test devices |
| Main-thread database/conversion work | Confirmation/result freezes | Coroutines with explicit dispatchers and cancellation-aware state | Large metadata/results |
| One observer per row | Excess work and inconsistent snapshots | One repository-level observation shared as state | Any nontrivial device inventory |

## Security Mistakes

| Priority | Mistake | Risk | Prevention |
|----------|---------|------|------------|
| CRITICAL | Broad privileged caller without mandatory bound confirmation | Arbitrary consequential cross-app actions | Immutable exact-request confirmation and no automatic/replayed execution |
| CRITICAL | Trust stale metadata at execution | User confirms different contract than executes | Fresh targeted search, enabled check, fingerprint comparison |
| HIGH | Over-grant privileged permissions | Enlarged system-app attack surface and boot enforcement failures | Least-privilege allowlist with exact installed audit |
| HIGH | Store/log raw cross-app payloads | Persistent exposure of personal/confidential data | Sanitize before persistence/logging; retention, clear, backup exclusion |
| HIGH | Guess unsupported schema | Wrong or destructive arguments | Closed support matrix and fail-closed behavior |
| HIGH | Auto-retry unknown outcomes | Duplicate mutations | Outcome-unknown state; human-confirmed new attempt only |
| MEDIUM | Trust app label/provider error text | Spoofing or social-engineering UI | Show package ID; render external text inert, labeled, and bounded |
| MEDIUM | Export/copy without warning | Data leaves app sandbox | Sanitized export only, explicit user action, no automatic clipboard |

## UX Pitfalls

| Pitfall | User Impact | Better Approach |
|---------|-------------|-----------------|
| Empty discovery conflates permission, visibility, and no providers | Debugging dead end | Separate capability diagnostics with corrective next steps |
| Unsupported functions disappear | False claim of complete discovery | Show metadata and exact unsupported path/reason; disable execution |
| Package label is primary identity | Target spoofing | Always show package name beside label/icon |
| Confirmation summarizes or truncates values silently | User cannot verify exact call | Type-aware full review with explicit redaction/truncation markers |
| Cancel implies rollback | False safety | State that cancellation may not undo provider work |
| Error shown only transiently | Evidence lost | Durable sanitized result/history entry with retry-from-draft |
| Process restore returns to live confirm | Accidental execution | Restore unarmed draft and require fresh validation/confirmation |

## Exact Installed-Build Proof Obligations

Phase 6 should not pass until one evidence bundle, bound to a single clean AOSP 16 build, proves all of the following:

- [ ] **Artifact identity:** Record AOSP build fingerprint, API level 36, AndroidX App Functions version, Explorer APK SHA-256, Functions Todo APK SHA-256, and integration asset hashes.
- [ ] **Image placement:** `pm path <explorer-package>` resolves to the intended `priv-app` partition; the allowlist XML is present on that same partition.
- [ ] **Grant:** `dumpsys package <explorer-package>` shows `android.permission.EXECUTE_APP_FUNCTIONS` granted; no unexpected privileged grants exist; boot log has no privapp allowlist violation.
- [ ] **Product integration:** A clean product build includes both Explorer and permission modules via the documented fragment; no manual post-build copy or sideload is used.
- [ ] **Human-user availability:** Explorer is installed and launchable for the intended full human user, not merely system user 0 or shell.
- [ ] **Generic visibility:** A known provider package is queryable, and the Explorer discovers it without provider package/function constants in production code.
- [ ] **Independent inventory:** Explorer’s Functions Todo inventory matches authoritative installed `adb shell cmd app_function list-app-functions` output for all six functions.
- [ ] **Metadata inspection:** Package, stable function ID, descriptions, enabled state, parameters, required/nullable/type/enum/object structure, response, deprecation/scope where present are visibly inspectable.
- [ ] **Supported forms:** Installed calls prove String, numeric, Boolean, enum, and simple-object conversion using fixtures whose expected serialized values are independently observable.
- [ ] **Unsupported schemas:** At least one array/list, polymorphic/reference-cycle/Parcelable or other declared-out-of-scope fixture is shown with a precise reason and cannot reach confirmation/execution.
- [ ] **Mandatory confirmation:** Every invocation, including queries, shows exact package, function ID, and values; back/edit cancels the snapshot; double tap, rotation, and process recreation cannot duplicate or replay.
- [ ] **Freshness/TOCTOU:** Updating or disabling a provider after form entry invalidates confirmation; the Explorer refreshes metadata and never executes the stale request.
- [ ] **Closed-UI execution:** With Functions Todo activity closed, create/query/mutate calls execute from Explorer and the Todo UI/Diagnostics later show the same stable IDs and persisted outcomes.
- [ ] **All six Todo functions:** Discovery and execution cover create, complete, delete, due-date change, deadline list, and search, including at least one typed invalid-argument or element-not-found failure.
- [ ] **Result/error taxonomy:** Structured success is readable; denied, disabled, invalid argument, function not found, cancelled/unknown outcome, provider failure, and system failure paths are distinguishable where deterministically injectable.
- [ ] **No automatic retry:** A cancelled, timed-out, process-killed, or system-error mutation remains unknown/failed and is not reissued after restart.
- [ ] **Sanitized persistence:** History survives force-stop/reboot, contains required attribution/outcome fields, contains no raw sensitive payloads or stack traces, obeys size/retention limits, and can be cleared.
- [ ] **Privacy boundaries:** Production logcat contains no entered arguments/results; backup rules exclude diagnostic history according to policy; screenshot/copy behavior matches the documented threat model.
- [ ] **Update/migration:** Explorer database upgrade preserves valid sanitized history without destructive fallback; provider update changes inventory and fingerprints without reinstalling Explorer.
- [ ] **Accessibility/configuration:** Light/dark, portrait/landscape, large font, keyboard, and TalkBack can browse metadata, fill supported forms, review confirmation, and understand results on the exact evidence build.

## “Looks Done But Isn’t” Checklist

- [ ] **Privilege:** App is under `priv-app` — verify the actual permission grant and absence of boot allowlist violations.
- [ ] **Device-wide discovery:** Todo appears — verify an arbitrary second provider and `canPackageQuery`, with no source constants.
- [ ] **API compatibility:** It builds with SDK 37 — run every required flow on API 36.
- [ ] **Metadata freshness:** Observation updates — update/disable between form and confirm and prove invalidation.
- [ ] **Generic forms:** Scalars work — prove enum/simple-object boundaries and fail-closed unsupported shapes.
- [ ] **Confirmation:** A dialog appears — prove immutable binding, single-flight, no restore replay, and edit invalidation.
- [ ] **Cancellation:** Callback says cancelled — verify no rollback claim or automatic retry.
- [ ] **Results:** Output is visible — verify structured decoding and typed error taxonomy.
- [ ] **History:** Rows persist — inspect for raw secrets, migration loss, backup inclusion, and unbounded growth.
- [ ] **AOSP assets:** Module builds — prove final image placement, product inclusion, human-user install, boot, and grant.
- [ ] **E2E:** One Todo call works — execute all six functions with stable-ID/UI/Diagnostics correlation.

## Recovery Strategies

| Pitfall | Recovery Cost | Recovery Steps |
|---------|---------------|----------------|
| Permission/allowlist mismatch | MEDIUM | Correct same-partition modules and package name, rebuild/flash, audit boot log and grant |
| Package visibility gap | MEDIUM | Implement deliberate broad queryability, rebuild, compare arbitrary-provider inventory |
| API 37 dependency on API 36 | MEDIUM | Restore AndroidX compat adapter, guard/remove newer calls, rerun API-36 matrix |
| Stale metadata execution | HIGH | Add fingerprints and final targeted refresh, invalidate drafts, prohibit automatic retry |
| Incorrect schema conversion | HIGH | Disable affected shape, introduce sealed parser/support matrix, add fixture and round-trip tests |
| Duplicate/ambiguous execution | HIGH | Add attempt IDs/single-flight state; mark historical ambiguous attempts unknown |
| Raw history leakage | HIGH | Migrate-delete/redact old payloads, add backup/log controls, document exposure |
| Destructive Room migration | HIGH | Restore from controlled backup if available, add explicit migrations; lost rows cannot be honestly recreated |
| Product-specific integration | MEDIUM | Extract generic modules/product fragment, parameterize signing/partition assumptions, prove on clean target |
| Incomplete installed proof | LOW–HIGH | Keep milestone open and rerun the exact proof bundle; cost depends on failed layer |

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Blocking Verification |
|---------|------------------|-----------------------|
| Unauthorized privileged caller | Phase 1 — AOSP authorization/API foundation | Same-partition image placement, exact grant, clean boot, first cross-package execute |
| Package visibility filtering | Phase 1 | `canPackageQuery` and discovery for non-hardcoded provider |
| API 36/37 mismatch | Phase 1 | Required flows on real API 36 with guarded newer APIs |
| Stale metadata/TOCTOU | Phase 2 + Phase 4 | Provider update/disable between draft and confirmation invalidates request |
| Unsupported/incorrect schema conversion | Phase 3 | Closed support matrix, metadata fixtures, builder round trips, fail-closed unsupported cases |
| Unbound/duplicate confirmation | Phase 4 | Exact immutable review, single-flight, rotation/process-death/no-replay tests |
| Flattened results/errors | Phase 4 | Structured success plus exhaustive known exception mapping |
| Privacy/raw history | Phase 5 | Database/log/backup inspection, retention and clear proof |
| Lifecycle/storage loss or replay | Phase 5 | Migration and fault-injection matrix; unknown attempts never retry |
| Brittle AOSP assets | Phase 1 + Phase 6 | Clean generic product integration and final image-path inspection |
| Host-only evidence | Phase 6 | SHA/fingerprint-bound installed proof bundle |
| Risk-obscuring UX | Phases 2–6 | Human accessibility/configuration matrix on release image |

**Phase ordering rule:** Phase 1 must prove authorization and visibility before the roadmap invests in browsing or forms. Phase 2 must establish a refreshable, fingerprinted discovery model before Phase 3 derives forms. Phase 3 must define fail-closed conversion before Phase 4 is allowed to execute. Phase 5 persists only a sanitized projection of Phase 4’s stable attempt/outcome model. Phase 6 integrates and proves the whole system without changing behavior to make the test pass.

## Sources

### Official Android Developers (cross-checked; MEDIUM confidence per research seam)

- [Overview of AppFunctions](https://developer.android.com/ai/appfunctions) — Android 16 availability, authorized caller model, manager support checks, installed ADB verification.
- [AndroidX AppFunctionManager](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — API 36 support, permission annotations, package queryability, observation updates, enabled checks, and explicit metadata staleness warning.
- [AndroidX AppFunctionSearchSpec](https://developer.android.com/reference/androidx/appfunctions/AppFunctionSearchSpec) — package filtering and `canPackageQuery` constraint.
- [Manifest.permission.EXECUTE_APP_FUNCTIONS](https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS) — API 36 permission and `internal|privileged|knownSigner` protection level.
- [Package visibility filtering](https://developer.android.com/training/package-visibility) — Android 11+ filtering and `QUERY_ALL_PACKAGES` policy.
- [AndroidX metadata package](https://developer.android.com/reference/androidx/appfunctions/metadata/package-summary) — full type family, including object, array, reference, `oneOf`, `allOf`, bytes, and Parcelable.
- [AppFunctionSerializable](https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable) — supported provider types and non-obvious optional/default behavior.
- [AppFunctionData.Builder](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData.Builder) — metadata-bound key/type validation and structured setters.
- [ExecuteAppFunctionRequest](https://developer.android.com/reference/androidx/appfunctions/ExecuteAppFunctionRequest) — package/function/parameter identity and defensive missing-parameter warning.
- [AppFunctionException](https://developer.android.com/reference/androidx/appfunctions/AppFunctionException) — typed AndroidX error hierarchy.
- [Add AppFunctions to your app](https://developer.android.com/ai/appfunctions/add-appfunctions) — narrow access, non-sensitive data, destructive-action confirmation, and installed ADB inspection.
- [Log information disclosure](https://developer.android.com/privacy-and-security/risks/log-info-disclosure) — sanitizing production logs and avoiding sensitive logcat data.
- [Auto Backup](https://developer.android.com/identity/data/autobackup) — most app data backed up by default and explicit database exclusion rules.
- [FLAG_SECURE](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#FLAG_SECURE) — screenshot/non-secure display control for sensitive screens.

### Official AOSP (cross-checked; MEDIUM confidence per research seam)

- [Privileged permission allowlist](https://source.android.com/docs/core/permissions/perms-allowlist) — privileged placement, same-partition allowlist requirement, enforcement, boot/log failure behavior.
- [Android.bp file format](https://source.android.com/docs/setup/reference/androidbp) — Soong modules, namespaces, and prebuilt behavior.
- [Product partitions](https://source.android.com/docs/core/architecture/partitions/product-partitions) — `product_specific` placement and product partition rules.
- [Product packages/build-system support](https://source.android.com/docs/core/architecture/vndk/build-system#product-packages) — `PRODUCT_PACKAGES` controls image installation.
- [Preinstalled system packages](https://source.android.com/docs/core/permissions/preinstalled-packages) — user-type installation policy.
- [Build Android](https://source.android.com/docs/setup/build/building) — clean product build and module-build workflow.

### Research seam note

The prescribed cache writes were attempted for all six research-plan keys but the sandbox rejected writes to `~/.gsd/research-cache` with `EPERM`. Findings and source URLs are preserved here; no cache-hit claim is made.

---
*Pitfalls research for: Functions Todo v2.0 privileged App Functions Explorer milestone*
*Researched: 2026-07-23*
