# Project Research Summary

**Project:** Functions Todo v2.3 — SDK Quality & Migration Readiness
**Domain:** Kotlin/Android privileged App Functions client SDK
**Researched:** 2026-08-03
**Confidence:** MEDIUM

## Executive Summary

v2.3 is a quality-and-migration-readiness release for the existing Agent SDK, not an Explorer migration. The product to optimize is an Android 16+ privileged-host library: a host must be able to discover an explicit package, let a person choose one offered function, preflight concrete arguments, confirm once, and receive a typed terminal result. Expert implementation keeps this host contract Android-free, while all `AppFunctionManager`, metadata witness, permission, cancellation, and Room details remain in `:agent-sdk-android`.

The recommended move is one intentional public API break before Explorer adopts the SDK. Replace the fragmented, fakeable `AppFunctionClient` surface with a linear capability pipeline of immutable renderable snapshots plus opaque issued handles: discovery session, chosen function, and single-use prepared invocation. Freeze that redesigned surface with explicit API mode, an ABI baseline, a public-only host fixture, and a concise v2.2-to-v2.3 migration guide. Do not add an Explorer adapter, UI framework, retry mechanism, or compatibility shims that preserve ambiguous behavior.

The main reliability risk is treating an App Functions call as reliably repeatable. Discovery data can be stale and a callback/cancellation/decode failure can occur after a consequential provider mutation. Revalidate the exact originally selected target immediately before one and only one dispatch; return explicit stale or uncertain terminal outcomes, propagate cancellation to `CancellationSignal`, and never rediscover a replacement or retry automatically. Validate this with layered Kotlin, Robolectric, release-AAR, Room migration, and installed API 36/AOSP evidence rather than relying on JVM tests alone.

## Key Findings

### Recommended Stack

Keep the existing two-module architecture rather than introducing a new framework: `:agent-sdk-api` stays pure Kotlin/JVM and `:agent-sdk-android` owns the Android implementation. The platform and persistence stack are already appropriate; v2.3 investment belongs in contract discipline, explicit seams, regression coverage, migration proof, and a release gate.

**Core technologies:**

- `:agent-sdk-api` on Kotlin 2.2.10/JDK 17: owns the portable host workflow, immutable values, and closed outcomes — prevents Android and storage implementation leakage.
- `:agent-sdk-android` on AGP 9.3.0, compileSdk 37, minSdk 36: owns factory/lifecycle, `AppFunctionManager`, `CancellationSignal`, and Room — confines evolving platform API use to one module.
- Jetpack AppFunctions 1.0.0-alpha10: retains discovery and one-shot dispatch — requires exact revalidation because metadata can change between search and execution.
- Room 2.8.4: retains private durable diagnostics — requires exported schemas and migration/reopen tests; no public database, DAO, or entity surface.
- Kotlin coroutines 1.10.2: preserves suspend ergonomics and host cancellation — cancellation must reach the Android bridge without becoming a generic SDK error.

**Quality gates:** enable Kotlin explicit API mode in the API module; apply JetBrains Binary Compatibility Validator to both published SDK modules after the intentional break; expand `:agent-sdk-host-fixture` into a public-only, minified release-AAR consumer; use pure unit tests first, Robolectric selectively, and installed API 36 tests as runtime authority. Pin the exact BCV version during implementation from its compatible official release rather than guessing it in planning.

### Expected Features

**Must have (table stakes):**

- One obvious host journey: discover → explicit choose → prepare/preflight → host-confirmed single invocation → typed outcome.
- Closed, serializable outcome/problem vocabulary for discovery, selection, availability, argument rejection, provider failure, stale target, and uncertain-after-dispatch states.
- SDK-issued selection authority and exact stale-target revalidation; no caller-forged string selection as execution authority.
- At-most-once dispatch, correct cancellation propagation, lifecycle-safe bridge behavior, and diagnostics that cannot change an invocation outcome.
- Consumer-grade release evidence: ABI baseline, public fixture, release-AAR/R8 check, migration guide, and API 36 privileged-runtime evidence.

**Should have (differentiators):**

- Opaque capability handles paired with immutable snapshots, which simplify host code without hiding selection or confirmation.
- A migration kit: before/after examples, checklist, API-diff baseline, and reliability evidence matrix distinguishing local, device, and AOSP-only proof.
- A constrained public fake/test-support story that lets host UI state be tested without exposing Android transport or raw witnesses.

**Defer (post-v2.3):**

- Explorer production migration, Explorer-shaped public adapters, Compose/UI/form rendering, automatic ranking or selection, retries/replay/batching, broad discovery, and diagnostics retention management.

### Architecture Approach

Use a capability pipeline instead of a bag-of-methods client. `AppFunctionSdkClient` discovers a package and returns a `DiscoverySession`; an issued descriptor is chosen into a `ChosenFunction`; portable arguments are prepared into a single-use `PreparedInvocation`; only the host’s explicit confirmation calls `invoke()`. Snapshots and outcome values are serializable and Android-free for rendering, while opaque handles are client-issued and non-serializable so raw metadata provenance cannot be forged or persisted as execution authority.

**Major components:**

1. `:agent-sdk-api` facade, session/choice/prepared-call handles, and diagnostics values — coherent public contract and host-facing state.
2. `AndroidDiscoveryAdapter` plus bounded `SelectionRegistry` — package-scoped discovery, API 36/37 capability checks, and private raw-metadata witness ownership.
3. `InvocationCoordinator` plus one `AndroidInvocationBridge` — preflight, exact original-target recheck, terminal gate, cancellation, decoding, and the sole production dispatch call.
4. Private `DiagnosticsSink/Reader` — fail-open serialized Room writes, typed bounded cursor pages, migrations, and explicit client lifecycle ownership.
5. Future Explorer-owned adapter — consumes public snapshots only; it must not shape the SDK or become a v2.3 production dependency.

### Critical Pitfalls

1. **Compatibility theater during an intended breaking release** — make the API break once, document it, then generate and commit ABI baselines; avoid deprecated overloads and default-argument shims.
2. **Dispatching a stale or replacement target** — retain private issued provenance, recheck the exact original identity/fingerprint before dispatch, and report stale selection rather than rediscovering a substitute.
3. **Duplicate or misleading terminal behavior** — atomically consume prepared invocations, propagate coroutine cancellation to `CancellationSignal`, record at most one terminal envelope, and never retry in SDK code.
4. **Treating local tests as platform proof** — use fakes and Robolectric for deterministic adapters, but require installed API 36/AOSP checks for privilege, visibility, manager behavior, persistence, and cross-package acceptance.
5. **Letting diagnostics leak into the public abstraction** — retain bounded, opt-in, privacy-safe envelopes and public cursor pages; keep Room, payload transports, raw exceptions, and history storage private and fail-open.

## Implications for Roadmap

Based on the research, suggested phase structure:

### Phase 1: Public Contract Reset and API Baseline

**Rationale:** Every reliability seam, fixture, and future Explorer adapter depends on the final host contract; decide that contract before refactoring internals.

**Delivers:** A single `AppFunctionSdkClient` workflow; closed serializable outcomes; opaque discovery/selection/prepared-invocation capability handles; explicit API mode; API-dump/check baselines; and a documented v2.2-to-v2.3 migration map.

**Addresses:** Obvious public workflow, closed failures, explicit authority, host-oriented ergonomics, and consumer-grade migration proof.

**Avoids:** Compatibility shims/default methods, forgeable selections, hidden automatic selection, and public Android/Room/Explorer types.

### Phase 2: Invocation Reliability and Android Boundary Hardening

**Rationale:** The new contract must be backed by one auditable execution path before it can be trusted by an external host.

**Delivers:** Narrow discovery/version/permission adapters, bounded witness registry, exact revalidation of the original target, a single dispatch chokepoint, cancellation and terminal-gate semantics, and deterministic tests with injected internal seams.

**Uses:** AppFunctions alpha10, Kotlin coroutines, JUnit/coroutines-test, and targeted Robolectric.

**Implements:** `AndroidDiscoveryAdapter`, `SelectionRegistry`, `InvocationCoordinator`, and `AndroidInvocationBridge`.

**Avoids:** Retry/replay, replacement-target rediscovery, swallowed cancellation, duplicated dispatch, and scattered preview-API checks.

### Phase 3: Diagnostics Lifecycle and Persistence Proof

**Rationale:** Diagnostics are required migration evidence, but must remain observational and portable rather than defining execution behavior.

**Delivers:** Application-lifetime close/ownership semantics, serialized fail-open diagnostic recording, defined query-after-terminal behavior, typed bounded history pages, exported-schema migration coverage, and API 36 reopen/query validation.

**Addresses:** Privacy-safe diagnostics, lifecycle reliability, internal boundary quality, and durable migration evidence.

**Avoids:** Diagnostics-induced invocation failures/retries, public Room details, unowned background scopes, and unproven database upgrades.

### Phase 4: Release Consumer Proof and Migration Readiness

**Rationale:** Quality is incomplete until a host consumes the released SDK using only public APIs and the platform-specific claims are clearly evidenced.

**Delivers:** Expanded public-only host fixture, release-AAR/minification/R8 consumption test, API 36 installed reliability matrix, a privileged AOSP acceptance row, migration guide/checklist, and an Explorer-flow compatibility review without production Explorer changes.

**Addresses:** Consumer-grade public API, migration kit, runtime evidence matrix, and host test support.

**Avoids:** Treating Robolectric as privileged-host proof, broad keep rules, premature Explorer dependency, and release claims unsupported by installed tests.

### Phase Ordering Rationale

- The contract comes first because selection authority, result algebra, and lifecycle ownership define every later internal seam and consumer test.
- Reliability work follows because opaque handles need a private witness registry and one dispatch chokepoint to enforce their semantics.
- Diagnostics can then be made lifecycle-correct without contaminating invocation outcomes or API design.
- Release/AOSP evidence and an Explorer compatibility review are final gates; Explorer production migration remains a separate subsequent milestone once the SDK’s stable baseline is proven.

### Research Flags

Phases likely needing deeper research during planning:

- **Phase 2:** Confirm exact API 36/37 `AppFunctionManager` and AndroidX alpha10 behavior, especially observer/visibility/permission signatures and stale metadata behavior; keep those details behind the adapter.
- **Phase 3:** Determine and test prepared-invocation invalidation rules across configuration/client recreation, plus Room migration/reopen behavior on the target API 36 environment.
- **Phase 4:** Establish the authoritative privileged AOSP/system-image acceptance setup and validate the release-AAR/R8 consumer path against the actual publication configuration.

Phases with standard patterns (skip research-phase):

- **Phase 1:** Kotlin explicit API, closed result modelling, ABI baseline setup, and migration documentation have mature, well-documented patterns.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | MEDIUM | Official Android/Kotlin guidance supports the retained stack and layered tooling; the exact current BCV plugin version still needs an implementation-time pin. |
| Features | MEDIUM | Strong local evidence and official API guidance converge on workflow, safety, and migration needs; external privileged-host behavior remains platform-dependent. |
| Architecture | MEDIUM | The recommended boundaries directly reflect current modules and proven safety invariants, but API 37 evolution and lifecycle choices need implementation verification. |
| Pitfalls | MEDIUM | Risks are supported by existing SDK behavior and official platform/Kotlin guidance; system-image behavior cannot be proven by repository research alone. |

**Overall confidence:** MEDIUM

### Gaps to Address

- **Binary Compatibility Validator pin:** Select and record the Kotlin-2.2-compatible plugin version from a primary release source before build changes.
- **API 36/37 runtime details:** Verify permission, visibility, observer, cancellation, and stale-metadata behavior on the target SDK/device environment before encoding assumptions in public outcomes.
- **Prepared-handle lifetime:** Decide whether configuration changes preserve an issued prepared invocation; process recreation must require rediscovery, and all choices must preserve no-replacement/no-retry behavior.
- **Room evidence:** Add connected migration/reopen tests for every retained historical schema and fixture row; current research does not replace device proof.
- **Explorer fit:** Review one thin, non-production mapping of current Explorer catalog/form/confirmation/history state to public values before committing Explorer migration, without importing Explorer types into the SDK.

## Sources

### Primary (official documentation)

- [Android App Functions overview](https://developer.android.com/ai/appfunctions) — Android 16 availability, caller model, and integration boundary.
- [Android App Functions integration guidance](https://developer.android.com/ai/appfunctions/add-appfunctions) — provider/client verification context.
- [AppFunctionManager reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — discovery, execution, cancellation, permissions, and platform evolution.
- [AndroidX AppFunctions release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — alpha10 provider/client surface.
- [Kotlin library backward-compatibility guidance](https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html) — ABI, source, and behavioral compatibility risks.
- [Room migration guidance](https://developer.android.com/training/data-storage/room/migrating-db-versions) and [Room testing guidance](https://developer.android.com/training/data-storage/room/testing-db) — schema export and migration verification.

### Project research inputs

- [STACK.md](STACK.md) — retained platform/tooling stack, ABI/release gates, and critical pitfalls.
- [FEATURES.md](FEATURES.md) — table stakes, differentiators, anti-features, and dependency order.
- [ARCHITECTURE.md](ARCHITECTURE.md) — public capability pipeline, Android seams, diagnostics boundary, and build order.

---
*Research completed: 2026-08-03*
*Ready for roadmap: yes*
