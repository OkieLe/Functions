# Project Research Summary

**Project:** Functions Todo v2.4 — SDK Cleanup & Explorer Migration
**Domain:** Privileged Android App Functions host SDK and verification Explorer
**Researched:** 2026-08-04
**Confidence:** MEDIUM

## Executive Summary

Functions Todo v2.4 is a boundary-cleanup and adoption milestone, not a new App Functions product or a toolchain upgrade. It must turn the existing unpublished Agent SDK into the only supported host route for a privileged Android 16+ Explorer: explicit package entry, package-scoped discovery, issued selection, portable argument preparation, immutable human confirmation, at-most-one dispatch, typed terminal outcome, and SDK-owned durable diagnostics. Experts keep that workflow Android-free in `:agent-sdk-api`, while `:agent-sdk-android` alone owns `Context`, raw metadata, capability issuance, recheck/dispatch/cancellation, and Room.

The recommended implementation is one intentional break: remove compatibility/friend-path issuance and legacy diagnostic migrations, reset SDK diagnostics to a new private version-1 database, and split the Android monolith by responsibility before changing Explorer production behavior. Then migrate Explorer as an ordinary release-AAR consumer of public SDK outcomes, retaining only Compose presentation, package input, form editing, explicit confirmation, navigation, and accessible recovery wording. This establishes a credible external-host proof rather than an SDK-shaped UI with a hidden parallel gateway or history database.

The central risks are authority forgery or replay, duplicated consequential dispatch during refactoring, accidental persistence damage during the clean-slate cutover, and treating local tests as privileged-platform evidence. Mitigate them with private Android issuance tied to raw-witness provenance, an explicit closed transition table and one dispatch call site, a distinct diagnostics database name with surgical preservation tests, dependency/import guards, artifact-consumer tests, and a final clean-image privileged-AOSP journey against the Todo provider. A timeout, cancellation, or decoding failure after dispatch is never retryable automatically: the Explorer must show uncertainty and require a new human action.

## Key Findings

### Recommended Stack

Keep the current pinned Android stack. v2.4 benefits from reducing ownership overlap, not from introducing DI, new modules, a storage technology, a UI toolkit, or an App Functions alpha/toolchain upgrade. The source organization should mirror the host journey and retain private Android implementation packages inside `:agent-sdk-android`; additional published implementation modules would create needless visibility and release seams.

**Core technologies:**

- `:agent-sdk-api` (Kotlin 2.2.10 / JDK 17): Android-free public workflow models, opaque issued handles, typed outcomes, portable metadata/values, and diagnostic query models — this is the sole host contract.
- `:agent-sdk-android` (AGP 9.3.0, compileSdk 37, minSdk 36): public `AppFunctionSdk.create(applicationContext, configuration)` facade plus Android-private discovery, issuance, dispatch, cancellation, and diagnostics persistence.
- Android/Jetpack App Functions (API 36/37, `1.0.0-alpha10`): SDK-private cross-package search and execution — exact target recheck is mandatory because discovered metadata can become stale.
- Room 2.8.4: one new private SDK diagnostic database at schema version 1 — replaces old SDK migrations and Explorer's independent history store.
- Kotlin coroutines 1.10.2: suspend workflow and the single `CancellationSignal` bridge — cancellation propagates to the in-flight call; diagnostics remain fail-open.
- Compose/Material/Lifecycle: Explorer-only rendering and navigation — public SDK snapshots/outcomes, never raw Android transport, drive screens.

**Quality gates:** preserve Kotlin ABI validation, use the existing artifact/public-host fixture, cover contract/state transitions with JUnit/coroutines-test, retain Robolectric/AppFunctions testing for adapter behavior, and treat API-36 privileged AOSP instrumentation/human evidence as runtime authority.

### Expected Features

The table stakes are a visible, safe, package-scoped verifier journey: explicit package entry; deterministic function list or typed discovery problem; bounded scalar/enum/simple-object forms; immutable review; one explicit dispatch; exhaustive outcome rendering; and newest-first SDK diagnostic history that survives Explorer restart. A valid empty package result must remain distinct from unavailable, unsupported, visibility, or permission failures.

**Must have (table stakes):**

- Package-scoped discovery from a manually entered package — no global catalog fallback.
- Session-issued function selection and bounded portable argument forms — copied, stale, foreign, or unsupported descriptors cannot become authority.
- Preparation-backed immutable confirmation — edits, package/function changes, refresh, navigation, rotation, or process loss invalidate the prepared call.
- At-most-one invocation and typed recovery — no retry, replay, batch execution, fallback target selection, or reconstructed call.
- SDK-owned privacy-safe diagnostic history — Explorer queries public records only; it does not dual-write, clear, migrate, or expose storage internals.
- Authorized-device readiness and installed AOSP proof — ordinary APK installation and JVM/Robolectric success are not acceptance evidence.

**Should have (differentiators):**

- A visibly SDK-shaped staged UI that demonstrates the external-host contract end to end.
- Persistent visible package filtering and diagnostic correlation IDs to make evidence precise without payload exposure.
- A truthful clean-slate history experience: fresh v2.4 SDK diagnostics are acceptable; old unpublished records are neither imported nor represented as current evidence.

**Explicitly defer / safeguard:**

- No global cross-package catalog, autonomous selection/ranking, natural-language planning, automatic confirmation, retries, replay, or background/batch invocation.
- No recursive-schema renderer beyond common scalar, enum, and simple-object inputs; unsupported schemas remain visible but non-executable.
- No Explorer access to App Functions APIs, SDK internals/friend paths, Room, raw metadata, dispatch callbacks, or an Explorer-owned history database.
- No legacy SDK diagnostic migrations, compatibility aliases, migration-to-empty workaround, history import/dual-write bridge, retention/expiry, or host clear/delete controls.
- No accounts, cloud sync, networking, telemetry, analytics, new DI framework, or opportunistic SDK/AGP/Kotlin/AppFunctions upgrade in this milestone.

### Architecture Approach

The architecture is a monotonic staged workflow with clear authority ownership. `AppFunctionSdkClient.discover(package)` returns an issued session carrying an immutable package snapshot; only that session can choose the exact discovered descriptor; only that choice can prepare portable arguments; and only the resulting transient prepared object can be confirmed and consumed once. Explorer may persist ordinary input/render state, but never a session, choice, prepared call, raw witness, or descriptor copy as execution authority.

**Major components:**

1. `:agent-sdk-api` — client facade, public discovery/selection/preparation/invocation/diagnostics models, immutable snapshots, portable metadata and values; no Android, Room, Explorer, or issuer implementation.
2. Android discovery and issuance — package lookup, normalization, raw-metadata identity registry, and Android-private minting of authentic staged handles.
3. Android invocation coordinator — portable/Android preflight, exact original-target recheck, atomic consumption, one platform dispatch, cancellation bridge, decoding, and typed outcome classification.
4. Android diagnostics controller/store — fixed-redacted terminal diagnostic envelopes, configuration, cursor validation, and a fresh private Room v1 schema; observation failure cannot alter execution outcome.
5. Explorer SDK workflow repository/UI — application-context client lifecycle, package entry, forms mapped from portable SDK models, confirmation rendering, outcome remediation, and SDK history pages; public SDK types only.

### Critical Pitfalls

1. **API-side capability minting survives cleanup** — move issuer/registry implementation entirely into Android-private code; prohibit public constructors, serializable authority tokens, friend-path test factories, raw descriptors as keys, and internal imports. Prove ordinary consumers cannot mint a dispatch-capable handle.
2. **File decomposition changes dispatch semantics** — define the closed transition table first and retain one production `executeAppFunction` call site, one cancellation bridge, atomic pre-dispatch consumption, exact recheck, and one post-dispatch fail-open observer. Assert dispatch count and typed outcome for faults.
3. **Clean-slate diagnostics damages or revives the wrong data** — choose a new SDK DB name/version 1; remove only old SDK/Explorer-history artifacts; never touch the Todo DB, reuse the legacy namespace, or hide collisions with destructive fallback. Test pre-seeded legacy files and persisted Todo data.
4. **Explorer retains a shadow gateway/history** — make SDK ownership one-way and delete direct AppFunctions/Room/gateway/history code after replacement tests. Enforce source/import and Gradle dependency gates plus public AAR consumer tests.
5. **Confirmation drifts from execution** — prepared authority is transient and snapshot-backed; any edit, package switch, refresh, back navigation, rotation/process loss, double tap, or terminal outcome prevents reuse. Uncertain-after-dispatch tells users to inspect state and begin again.
6. **Privileged acceptance is substituted with host tests** — preserve scoped `<queries>`, privileged AOSP placement/allowlist, final package alignment, and clean-image evidence including permission, visibility, metadata indexing, one confirmation/dispatch, Todo correlation, and reopened SDK history.

## Implications for Roadmap

Based on the combined research, use five dependency-ordered phases. Do not begin Explorer production migration until the public workflow, Android issuance boundary, and one-dispatch behavior are stable.

### Phase 1: Public Workflow Contract and Authority Reset

**Rationale:** Every later host, fixture, and UI state depends on final public staged types. The current API-side friend minting seam is the highest-risk boundary defect and cannot be papered over during migration.

**Delivers:** Workflow-oriented `:agent-sdk-api` source layout; a single public client route; opaque non-serializable session/choice/prepared contracts; closed discovery/preparation/invocation/diagnostic outcomes; removal of compatibility aliases and API-side issuance; intentionally reset API/ABI baseline and artifact-consumer proof.

**Addresses:** Public SDK-shaped Explorer journey, issued selection, immutable confirmation foundation.

**Avoids:** Forgeable/replayable authority, Android/Room leakage, friend-path or test-support backdoors, compatibility theater.

### Phase 2: Android Implementation Decomposition and Dispatch Invariants

**Rationale:** The Android implementation must become maintainable while retaining the reliability semantics that Explorer will rely on. Refactor before UI integration so test failures remain attributable to the SDK.

**Delivers:** Focused private discovery, selection-registry, invocation, encoder/decoder, and staged-client components behind the unchanged Android factory; Android-private capability minting; package-scoped lookup, exact recheck, one-dispatch gate, cancellation propagation, and exhaustive typed outcomes.

**Addresses:** One explicit action/at-most-one dispatch and typed uncertainty-safe recovery.

**Avoids:** Duplicate dispatch, stale substitution, lost cancellation, retries, or diagnostics altering returned outcomes.

### Phase 3: Clean-Slate SDK Diagnostics

**Rationale:** SDK-owned history must be correct before Explorer removes its competing store. This isolates the permitted pre-release persistence break and protects the shipped Todo database.

**Delivers:** New named private Room v1 diagnostic schema, fixed-redacted terminal records, bounded newest-first query/cursor behavior, reopen persistence, unavailable-history handling, and deletion of SDK migration graph/schema fixtures only after durable behavior tests replace them.

**Addresses:** Durable privacy-safe SDK history and direct correlation without a second ledger.

**Avoids:** Legacy DB collision, destructive fallback, accidental Todo-data impact, stale Explorer evidence, payload leakage, and hidden migration baggage.

### Phase 4: Public-SDK-Only Explorer Vertical Migration

**Rationale:** With the final host contract and diagnostics store proved, migrate one complete user journey instead of incrementally preserving old ownership paths.

**Delivers:** `:explorer` dependency on `:agent-sdk-android`; explicit package-entry/single-session discovery; form mapping via portable SDK metadata; SDK prepare → immutable review → one-shot invoke; typed outcome UI; SDK diagnostic history pages; removal of global catalog, direct platform gateway/transport, Explorer Room history, and now-unneeded dependencies.

**Addresses:** All verifier table stakes: scoped discovery, bounded forms, confirmation, outcome recovery, durable history, readiness UI, and package/correlation evidence.

**Avoids:** Global discovery, shadow dispatch/history, confirmation drift, state restoration of authority, unsafe retry copy, and forbidden direct imports.

### Phase 5: Release-Consumer and Privileged AOSP Acceptance

**Rationale:** The milestone claim is not complete until both ordinary binary consumption and the only authorized cross-package deployment path have been proved against the migrated Explorer.

**Delivers:** API-JAR/minified-AAR Explorer-style consumer checks; source/dependency/package guards; final AOSP assets/docs/validator updates; and clean-image Android-16/API-36 privileged UAT covering package entry → discovery → review → exactly one invocation → Todo correlation → reopened SDK history and fresh-review refusal.

**Addresses:** Retained readiness plus real privileged-device verification.

**Avoids:** Misrepresenting Robolectric, `adb install`, or structural bundle validation as platform authorization proof; stale AOSP docs/assets; unverified permissions or visibility.

### Phase Ordering Rationale

- Public authority must be final before private Android issuance can be safely moved, and both precede a consuming UI.
- Dispatch invariants and clean diagnostics are separate exit gates: they prevent Explorer UI work from masking correctness or data-ownership regressions.
- Explorer is one vertical public-only migration, which makes removal of direct platform and Room dependencies verifiable rather than partial.
- Artifact consumption and privileged AOSP acceptance are final because they validate the built boundary and deployment configuration, not merely project-source compilation.

### Research Flags

Phases likely needing deeper research during planning:

- **Phase 1:** Kotlin visibility/handle redesign needs an implementation-level decision because sealed API types cannot be directly subclassed from the Android module without changing the public contract.
- **Phase 2:** App Functions recheck, cancellation, and callback behavior is experimental and correctness-critical; reconfirm current API use against official docs and existing regression tests.
- **Phase 3:** Confirm exact current SDK/Explorer DB names, Room schema export locations, and AOSP/test fixtures before deletion; scope errors could touch unrelated persistence.
- **Phase 5:** Research/inspect the selected AOSP branch/product integration at execution time; permission allowlisting, partition placement, service flags, and package visibility are environment-specific.

Phases with standard patterns (skip research-phase unless source inspection exposes drift):

- **Phase 4:** Compose state/UI mapping and Gradle dependency cleanup are well-defined after phases 1–3; focus on repository patterns and boundary tests rather than broad ecosystem research.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Existing pinned toolchain and official Android/Room documentation support retaining the stack; version changes are explicitly out of scope. |
| Features | HIGH | The package-scoped human-verifier journey, active requirements, and explicit anti-features are grounded in `PROJECT.md` and the shipped Explorer/SDK contracts. |
| Architecture | MEDIUM | Current seams and target ownership are well evidenced locally, but final v2.4 public handle names/shape require intentional design. |
| Pitfalls | HIGH | Critical risks are corroborated by current SDK/Explorer implementation, tests, and official Android/AOSP constraints; privileged final behavior remains unexecuted. |

**Overall confidence:** MEDIUM-HIGH — roadmap order and safeguards are clear; the exact public API design and final privileged AOSP evidence remain implementation/acceptance work.

### Gaps to Address

- **Final public capability representation:** Decide the minimal abstract/interface design that lets Android privately issue authentic handles after retiring API friend minting; validate it from a real release AAR consumer.
- **Clean-slate cutover inventory:** Create a deletion manifest distinguishing obsolete migration artifacts from tests that retain behavioral value, and verify old SDK/Explorer stores are untouched while Todo data survives.
- **Privileged AOSP environment:** Capture the final branch/revision, product target, partition/allowlist, permission result, service/flag state, scoped visibility, and installed artifact hashes during Phase 5 rather than assuming prior assets still match.
- **Uncertain outcome UX:** Define exhaustive accessible copy for local rejection, stale-before-dispatch, provider/system failure, cancellation, and uncertain-after-dispatch; only the safe fresh-action path may be offered.

## Sources

### Primary (HIGH confidence)

- `.planning/PROJECT.md` — v2.4 goal, active requirements, constraints, decisions, and scope exclusions.
- `.planning/research/STACK.md` — pinned toolchain, module direction, clean-slate diagnostics decision, and official Android/Room implications.
- `.planning/research/FEATURES.md` — verifier table stakes, differentiators, retained/retired behavior, anti-features, and acceptance expectations.
- `.planning/research/ARCHITECTURE.md` — component boundaries, workflow data flow, required refactor boundaries, build order, and boundary-test matrix.
- `.planning/research/PITFALLS.md` — phase-specific hazards, prevention/detection strategies, and privileged-AOSP acceptance requirements.
- Repository evidence cited by the research: current `AppFunctionSdk.kt`, public capability/API files, Explorer platform/invocation/history code, Gradle configuration, tests, and AOSP integration assets.

### Secondary (MEDIUM confidence)

- [Android App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16 availability, experimental status, integration/authorization context.
- [AppFunctionManager reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) and [AndroidX AppFunctionManager reference](https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionManager) — discovery/execution constraints and metadata staleness.
- [Add App Functions guidance](https://developer.android.com/ai/appfunctions/add-appfunctions) — explicit target verification and device validation context.
- [Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) and [Room database builder reference](https://developer.android.com/reference/androidx/room/RoomDatabase.Builder) — schema/version and destructive-recreation behavior.
- [AOSP privileged permission allowlists](https://source.android.com/docs/core/permissions/perms-allowlist?hl=en) — partition-aligned privileged permission integration/enforcement.

---
*Research completed: 2026-08-04*
*Ready for roadmap: yes*
