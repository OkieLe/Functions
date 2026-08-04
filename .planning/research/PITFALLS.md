# Domain Pitfalls

**Domain:** Functions Todo v2.4 — SDK cleanup and public-SDK-only privileged Explorer migration
**Researched:** 2026-08-04
**Overall confidence:** MEDIUM — the risks and required behavior are corroborated by the current source tree and official Android/AOSP documentation. The clean-slate cutover is an intentional unpublished-product decision that must be verified in this repository.

## Critical Pitfalls

### Pitfall 1: A public-looking capability remains mintable from the API module

**What goes wrong:** `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` remain public sealed types but their issuance helper (`IssuedCapabilities`) stays in `:agent-sdk-api`. The Android implementation then depends on an API-internal friend seam to create the values that authorize platform dispatch. A refactor can accidentally expose that helper, make it callable by an ordinary host, or make Explorer rely on it to recreate a choice/prepared call.

**Why it happens:** The present API uses protected sealed constructors and an API-side issuing helper; that was a practical pre-release bridge. Moving files without moving minting ownership leaves the trust boundary in the wrong module even though the surface names look staged.

**Consequences:** A host could manufacture/replay authority, bypass the intended discover → choose → prepare → immutable confirmation sequence, or bind a public descriptor to different raw metadata. The cleanup would retain an Android/test/friend dependency that cannot be supported from an artifact consumer.

**Prevention:** Keep public capability bases non-instantiable and move the concrete issuing registry/factories into `:agent-sdk-android` private implementation. Issue capabilities only while the Android client holds the raw metadata witness and opaque selection identity. A prepared call must atomically consume before exact recheck/dispatch; no public constructor, serializable token, stable selection ID, test factory, or raw descriptor witness is a substitute. Treat a portable `FunctionDescriptor` as presentation data, never as dispatch authority.

**Detection:** Add tests that an external Kotlin/JVM and Android AAR consumer can compile the supported staged workflow but cannot import/create issuer types, Android-private selection types, or raw metadata. Verify copied descriptors, a descriptor from another package/session, and a second `invoke()` produce closed local outcomes and zero extra platform dispatches. Scan public ABI/API dumps for `IssuedCapabilities`, `IssuedSelection`, AppFunctions transport, `android.*`, Room, Explorer, and test-support packages.

**Phase placement:** First: public-contract and capability-minting cleanup, before any Explorer production migration.

### Pitfall 2: File splitting changes the one-dispatch state machine

**What goes wrong:** Decomposing the roughly 1,400-line `AppFunctionSdk.kt` separates discovery, recheck, conversion, cancellation, diagnostics, and dispatch, but changes when a prepared capability is consumed or when diagnostics observe an outcome. Common regressions are dispatching twice after timeout/decode trouble, retrying from Explorer, losing cancellation propagation, treating stale metadata as a success, or recording an attempt before dispatch in a way that resurrects it after restart.

**Why it happens:** The monolith currently contains implicit ordering: identity registry lookup, portable validation, raw conversion, exact platform recheck, one execution, and a fail-open terminal observer. Extracted helpers make it easy to duplicate a boundary or turn a diagnostic record into a work queue.

**Consequences:** A consequential provider operation can run twice, a user sees an inaccurate success/failure label, cancellation no longer reaches the platform request, or an invocation is retried despite a possibly committed provider-side side effect.

**Prevention:** Write the closed transition table first: local preparation failure → no dispatch; unavailable/stale at recheck → no dispatch; accepted prepared call → consume → exactly one dispatch; timeout/cancellation/post-dispatch decode failure → terminal uncertain/cancelled outcome and no retry. Keep exactly one production call site for `executeAppFunction`, one coroutine-to-`CancellationSignal` bridge, and one terminal observation path after the dispatch boundary. Diagnostics are strictly observational/fail-open and must never alter the returned invocation outcome.

**Detection:** Preserve and extend dispatch-count tests for double tap, concurrent invoke, timeout, cancellation, provider failure, result-decoding failure, observer/database failure, stale selection, and process recreation. Assert both dispatch count and the exact typed public outcome, not merely UI state. Use a source guard that `executeAppFunction` is reachable only from the Android invocation package.

**Phase placement:** Capability cleanup and Android decomposition; this is a non-negotiable exit gate before UI work.

### Pitfall 3: Removing pre-release migrations accidentally touches the shipped Todo database or leaves old diagnostics active

**What goes wrong:** Developers delete `MIGRATION_1_4`, `MIGRATION_2_4`, `MIGRATION_3_4`, schemas, and fixtures but reuse the old SDK diagnostic database name, enable destructive fallback, or broadly delete database files. An existing old SDK database then fails to open or is silently recreated; worse, cleanup patterns touch the provider's independent Room database. Alternatively the Explorer's `explorer-history.db` remains live, so the UI shows two sources of truth.

**Why it happens:** “No compatibility needed” is mistaken for “all local persistence can be removed.” Room keys data by database name and version, while this repository deliberately has separate provider, SDK, and Explorer stores.

**Consequences:** Data loss outside the authorized pre-release diagnostic reset, first-run crashes for development installs, stale history being displayed as current SDK evidence, or a migration burden that was supposedly removed continuing through forgotten test/schema files.

**Prevention:** Make the reset surgical: choose a new SDK diagnostics database name and a version-1 schema; never open, migrate, or delete the legacy namespace in production. Remove only SDK diagnostic migration code/schema exports/fixtures and Explorer history code after Explorer renders SDK records. Do not call `fallbackToDestructiveMigration()` for the new v1 database—it would hide an accidental name/version collision. Do not change the Todo provider database or its migration policy.

**Detection:** On a device/emulator preseed old SDK and Explorer database names plus a representative Todo database, install v2.4, and assert: (1) the new SDK history starts empty, (2) the old files are untouched and undisplayed, (3) Todo data remains intact, (4) one v2.4 record survives client/database close and reopen, and (5) no legacy migration/class/schema reference remains in production source or release APK. Test fresh installs separately from upgrade-shaped local state.

**Phase placement:** Diagnostics clean-slate phase, before deleting Explorer history and before release packaging.

### Pitfall 4: Explorer retains a parallel privileged gateway or local history under an SDK-shaped UI

**What goes wrong:** Explorer adds `AppFunctionSdk.create()` but continues using `AppFunctionGateway`, raw platform metadata/forms, `executeAndRecordInvocation`, or `explorer-history.db` for one or more paths. It may translate a public failure into a direct retry or write a second history row to preserve old UI behavior.

**Why it happens:** The existing Explorer already has mature catalog, direct platform gateway, reviewed invocation, sanitization, and Room history code. Incrementally adapting screen-by-screen makes the shadow route appear harmless.

**Consequences:** The migration does not prove that an external consumer can use the SDK. The two state machines diverge in metadata freshness, authorization, timeout semantics, privacy capture, ordering, and restart behavior; users can see duplicate/conflicting history records.

**Prevention:** Assign one-way ownership: SDK owns package-scoped discovery, issued selection, portable preparation, immutable confirmation snapshot, exact recheck/dispatch, outcomes, and diagnostics persistence. Explorer owns package entry, editable form state, rendering, navigation, accessible wording, and explicit human confirmation. Each Explorer action must consume a public SDK outcome/capability; remove direct `androidx.appfunctions`, platform-manager, raw metadata, Explorer history DAO/Room, and invocation-gateway production dependencies once replacement tests exist. Do not solve a missing public API with an Explorer adapter to SDK internals.

**Detection:** Add a production-source/import gate: Explorer may depend on `:agent-sdk-android` and public `io.github.ole.agentsdk.api` types only; it may not import SDK `internal`, AppFunctions manager/request/response types, Room history APIs, `AppFunctionGateway`, or `HistoryRepository`. Add a dependency report/packaged-class check showing Explorer no longer contains its history database and no longer declares AppFunctions/Room implementation dependencies. Run public-AAR consumer tests without friend paths.

**Phase placement:** Explorer workflow migration, after public boundary and clean-slate diagnostics have passed.

### Pitfall 5: Confirmation no longer represents the exact call

**What goes wrong:** Explorer lets a user edit arguments or change package/function after `prepare`, keeps a `PreparedInvocation` through process/view-model restoration, refreshes metadata behind the confirmation screen, or reconstructs an invocation from the displayed snapshot. The Confirm button then executes something other than the package, descriptor, and canonical portable arguments the user reviewed.

**Why it happens:** The old Explorer owns `ReviewedInvocation`/authorization-token UI state; Compose restoration favors serializable screen models, while an issued SDK capability is intentionally in-memory and non-serializable.

**Consequences:** The user-consent guarantee is broken; an apparently harmless package-scoped test can execute a changed target. A rotation/process death can also turn an unrepeatable prepared call into a confusing hidden failure or accidental replay.

**Prevention:** Treat `ConfirmationSnapshot` as immutable evidence and the associated prepared capability as transient authority. Any edit, package/function change, refresh, Back-to-form change, configuration reconstruction, or process death discards it and routes the user through a fresh prepare/review. Confirm invokes only the exact prepared object once; it never calls `discover`, chooses again, or retries automatically. Clearly distinguish pre-dispatch local rejection from dispatched uncertainty, and for the latter instruct the user to inspect the target before starting a new action.

**Detection:** UI/state tests cover edits after review, package switches, descriptor refresh/staleness, back navigation, rotation, process recreation, double tap, cancellation, and an uncertain terminal outcome. For every test, assert whether dispatch is zero or one and that the target shown at confirmation matches SDK’s snapshot.

**Phase placement:** Explorer confirmation/invocation slice, with the at-most-once SDK regression suite required beneath it.

### Pitfall 6: Privileged-AOSP proof is replaced by host tests or a locally installed APK

**What goes wrong:** Gradle, Robolectric, local JVM fixtures, `adb install`, or the AOSP bundle validator is treated as proof that the migrated Explorer can discover and execute another package. The actual product misses the `/product` placement, same-partition allowlist, platform signing policy, manifest permission, user, service/flag, or package-visibility condition.

**Why it happens:** Most SDK behavior is testable without the restricted system-service authorization. The existing bundle intentionally distinguishes structural validation from a clean-image acceptance sequence.

**Consequences:** v2.4 may ship with a public-only UI that always reports unavailable/missing privilege on the only supported deployment path. Incorrect privileged allowlisting can block a product boot on Android 9+ enforcement; broadening package visibility as a silent fallback would create an unreviewed security expansion.

**Prevention:** Keep the AOSP bundle aligned with Explorer's final package name and manifest. Build it as a privileged `android_app_import` on the same partition as the `privapp-permissions` XML, grant only `android.permission.EXECUTE_APP_FUNCTIONS`, preserve the scoped `<queries>` policy, and require product-owner approval for any broader visibility. Freeze exact source/APK/bundle hashes and run the repository’s clean-image verifier only after a full selected-product build and boot.

**Detection:** The acceptance record must include Android 16 branch/revision, lunch target, build fingerprint, current user, actual installed partition paths, `pm check-permission`, App Functions service/flag state, scoped visibility result, indexed provider metadata, one human confirmation, exactly one dispatch, expected Todo correlation, SDK history after Explorer reopen, and duplicate-dispatch refusal/fresh-review proof. A successful host bundle check is labelled preparatory evidence only.

**Phase placement:** Final privileged integration/acceptance phase; do not close the milestone from emulator-only tests.

## Moderate Pitfalls

### Pitfall 1: Package-scoped discovery is silently widened or collapses distinct empty/error states

**What goes wrong:** Explorer restores its global catalog or treats an invalid name, package-not-found, visibility restriction, missing privilege, unsupported platform, and a valid package with no functions as the same empty screen.

**Prevention:** Validate/retain one explicit package input through the workflow; show the queried package on every screen and history filter. Render every closed `DiscoveryOutcome` problem distinctly from a successful empty `DiscoverySession`. Switching package starts a new SDK discovery/session and drops prior choice/prepared authority. Do not add global discovery to the SDK as a convenience.

**Detection:** Table-driven UI tests for invalid syntax, unavailable/not-found package, visibility restriction, missing permission, unsupported device, empty discoverable package, and package switch. Assert no old functions can be selected after a new package request.

**Phase placement:** Explorer entry/discovery slice.

### Pitfall 2: Android, Room, and test dependencies leak through public or Explorer boundaries

**What goes wrong:** Split files are mechanically moved but public API signatures mention `Context`, `CancellationSignal`, `AppFunctionMetadata`, `AppFunctionData`, `Bundle`, callbacks, Room entities/Flow/DAO, or a test-only scripted client. Explorer makes tests pass through `friendPaths` or `internal` access.

**Prevention:** Keep `:agent-sdk-api` Android-free and serializable/immutable. Expose only the documented Android factory from `:agent-sdk-android`, returning `AppFunctionSdkClient`; hide transport and storage implementation with package/file-private/internal visibility. Test Explorer as an ordinary binary AAR consumer with no source-set friendship. Prefer package/file decomposition inside the existing Android module over new public implementation modules.

**Detection:** Kotlin ABI validation plus a clean consumer fixture that compiles against only the API JAR/AAR; `jdeps`/source scans for forbidden packages; Gradle dependency checks that Explorer has no direct AppFunctions/Room/KSP dependency after migration.

**Phase placement:** Public boundary cleanup and final release-consumer verification.

### Pitfall 3: SDK history migration changes privacy and user expectations

**What goes wrong:** Explorer replaces its sanitized local history with SDK-owned diagnostics but assumes every dispatched attempt is available, renders missing values as failure, exposes optional payload capture, or loses the visible correlation ID/status semantics users relied on.

**Prevention:** Use only public `DiagnosticHistoryQuery`/result models and handle `Page`, `InvalidCursor`, and `Unavailable` as history states independent of invocation outcome. Default to the SDK’s safe envelope/capture policy; never enable full payload capture merely to reproduce Explorer detail. Keep bounded newest-first viewport handling and label the store as SDK diagnostic history. Do not synchronize/migrate Explorer records to the new database.

**Detection:** Insert secrets/provider messages under default configuration and assert they are absent from SDK history UI/database/logs; test unavailable store, invalid cursor, reopen persistence, filters, equal timestamps, and one invocation yielding exactly one SDK record or an explicitly shown unavailable health state.

**Phase placement:** Diagnostics adoption and Explorer History UI slice.

### Pitfall 4: Removing compatibility artifacts erases useful regression coverage

**What goes wrong:** Deleting legacy classes and migration tests also deletes the only tests for package normalization, stale recheck, conversion limits, cancellation, outcome mapping, or durable reopen. The clean source tree passes because behavior is no longer exercised.

**Prevention:** Classify every removed file as obsolete compatibility-only versus behavior evidence. Before deletion, relocate lasting assertions to tests named for the v2.4 public contract and Android-private implementation. Preserve API/ABI baseline reset deliberately: v2.4 may break unpublished source, but only after the new public-only Explorer and independent consumer compile against the new baseline.

**Detection:** Require a deletion manifest in review mapping each deleted migration/compatibility test to “obsolete” or its successor. Run coverage matrix rows for public staged workflow, one dispatch, stale/cancellation, diagnostics close/reopen, package scope, and AOSP assets before and after cleanup.

**Phase placement:** Throughout cleanup; enforce during code review before deleting suites.

### Pitfall 5: UI recovery language invites unsafe retry

**What goes wrong:** Timeout, cancellation, provider/system failure, decode failure, and stale selection are flattened into “Try again.” A user may resend an operation that completed remotely, or cannot tell whether re-discovery is required.

**Prevention:** Map each sealed SDK outcome exhaustively. For local rejection/stale-before-dispatch, offer the correct fresh discovery/preparation path. For cancellation or `UncertainAfterDispatch`, explain that execution may have occurred, direct the user to inspect the provider/SDK history, and require a new explicit action rather than providing a retry control. Make accessibility text communicate status as well as color/icon.

**Detection:** Screenshot/Compose semantics tests cover each outcome category and ensure uncertain outcomes have no direct retry action; manually include the scenario in the privileged human evidence script.

**Phase placement:** Explorer outcome/recovery slice and privileged UAT.

## Minor Pitfalls

### Pitfall 1: Constructor configuration uses an Activity context or causes duplicate SDK clients

**What goes wrong:** Explorer constructs a new client per recomposition/screen, passes an Activity context, or loses diagnostics configuration on navigation. History becomes fragmented and close/reopen behavior is mistaken for data loss.

**Prevention:** Create one configured SDK client from `applicationContext` at an application/retained composition boundary, close it predictably, and keep UI models separate from its transient issued capabilities.

**Detection:** Lifecycle test asserts a single factory call per intended host lifetime and history continuity across destination changes/recreation.

**Phase placement:** Explorer composition/root wiring.

### Pitfall 2: Dead AOSP documentation and validation assumptions survive the migration

**What goes wrong:** AOSP README, product fragment, human review template, package names, build tasks, or validator expectations describe the old Explorer behavior/history rather than the SDK-driven flow.

**Prevention:** Update code, assets, README, host validator, and installed evidence checklist as one scoped change. Retain the distinction between host structural validation and installed-product authority.

**Detection:** Run all AOSP bundle validators and review docs against a final Explorer build; have acceptance evidence use the actual visible screens/outcome/history names.

**Phase placement:** Final integration documentation/verification.

## Phase-Specific Warnings

| Suggested phase topic | Likely pitfall | Mitigation / required exit evidence |
|---|---|---|
| Public API + Android capability ownership | API-side minting, forgeable/replayable selections, internal transport leakage | Move issuer/registry Android-private; external-consumer negative compile tests; public ABI scan; copied/stale/double-invoke = zero/one dispatch as specified. |
| Android SDK file decomposition | Changed ordering, lost cancellation, duplicate dispatch, diagnostics influencing calls | Transition table; one production dispatch call site; dispatch-count fault injection for stale, timeout, cancellation, decode/store failure. |
| Diagnostics clean-slate reset | Legacy DB collision/destructive fallback, accidental Todo data impact, forgotten migration baggage | New DB name/version 1; legacy/preseed + Todo preservation test; fresh/reopen test; no legacy migrations/schemas in release source. |
| Explorer public-only migration | Shadow gateway/history, direct platform imports, confirmation drift, widened catalog | Dependency/import gate; binary AAR fixture; state tests for edit/switch/rotation/double tap; typed package-scoped UX. |
| SDK diagnostics History UI | Duplicate histories, payload leakage, unavailable history changing call outcome | Remove Explorer Room ownership; public query/result mapping; default-safe secret test; cursor/unavailable/reopen tests. |
| Privileged AOSP proof | Host evidence mistaken for authorization; partition/allowlist/visibility mismatch | Full clean AOSP image acceptance with partition paths, permission result, package visibility/indexing, one confirmation/dispatch, Todo correlation, reopened SDK history. |

## Sources

- [AndroidX AppFunctionManager API](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — cross-package discovery/execution permission requirements and current API surface. **MEDIUM** (official source retrieved through web search; corroborated by local adapter usage).
- [Android AppFunctionObserver API](https://developer.android.com/reference/android/app/appfunctions/AppFunctionObserver) — metadata/package changes require refreshed discovery/state checks. **MEDIUM** (official source retrieved through web search).
- [AOSP privileged permission allowlist](https://source.android.com/docs/core/permissions/perms-allowlist?hl=en) — same-partition privileged allowlisting, placement, and Android 9+ enforcement. **MEDIUM** (official source retrieved through web search).
- [Migrate your Room database](https://developer.android.com/training/data-storage/room/migrating-db-versions) — database name/version behavior, migration testing, and destructive-recreation implications. **MEDIUM** (official source retrieved through web search).
- [Kotlin visibility modifiers](https://kotlinlang.org/docs/visibility-modifiers.html) — `internal` is bounded to a Kotlin module. **MEDIUM** (official source retrieved through web search).
- Repository evidence: `agent-sdk-api/.../CapabilityModels.kt`, `agent-sdk-android/.../AppFunctionSdk.kt`, Explorer `invocation/InvocationIntegration.kt` and `history/HistoryDatabase.kt`, plus `aosp/packages/apps/funcexplorer/`. **HIGH** (current local implementation and acceptance assets).

## Research Limits

- Cache persistence was attempted through the required research seam but sandbox policy denied writes to the user-level research cache; the findings are documented here with source confidence instead.
- A full privileged Android 16 product build/boot was not available during research. The AOSP section therefore specifies the required acceptance proof rather than asserting that v2.4 passes it.
