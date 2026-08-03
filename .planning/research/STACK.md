# Technology Stack

**Project:** Functions Todo v2.3 — SDK Quality & Migration Readiness
**Researched:** 2026-08-03
**Confidence:** MEDIUM

## Recommended Stack

Do not add a new runtime framework. The shipped split is correct: `:agent-sdk-api` is a pure Kotlin/JVM public contract, and `:agent-sdk-android` is the sole Android/App Functions/Room implementation. v2.3 should make that split easier to use and harder to misuse, then add release-grade API and Android integration checks around it.

### Core Framework

| Technology | Version | Purpose | Why |
|---|---:|---|---|
| Existing `:agent-sdk-api` Kotlin/JVM library | Kotlin 2.2.10, JDK 17 | Small host-facing contract for discovery, selection, preflight, invocation, and history | Keep all Android types and raw metadata witnesses out of public API. Redesign the existing `AppFunctionClient` around an explicit session/selection flow rather than adding a second facade. |
| Existing `:agent-sdk-android` Android library | AGP 9.3.0, compileSdk 37, minSdk 36 | Android factory and platform transport adapter | Keep `Context`, `AppFunctionManager`, `CancellationSignal`, Room, and app-private diagnostics here. Use application context only. |
| Jetpack AppFunctions | 1.0.0-alpha10 | Discovery and one-shot function dispatch | Retain the current bridge; its platform metadata can be stale between search and execute, so the SDK must keep exact revalidation immediately before a single dispatch. No retry layer. |
| Room | 2.8.4 | Existing durable diagnostics history | Retain the private Room store and exported schemas. Add explicit migration tests for every retained historical database version; do not expose Room entities, DAO, or DB file. |
| Kotlin coroutines | 1.10.2 | `suspend` public operations and cancellation | Preserve cancellation propagation from host coroutine to Android `CancellationSignal`; never convert cancellation into an SDK failure or write a second dispatch attempt. |

### Quality and Release Tooling

| Technology | Version | Purpose | Why / Integration point |
|---|---:|---|---|
| JetBrains Binary Compatibility Validator (`org.jetbrains.kotlinx.binary-compatibility-validator`) | Current release compatible with Kotlin 2.2.10; pin in the version catalog | VCS-tracked ABI snapshots and CI API-diff gate | Apply to `:agent-sdk-api` and `:agent-sdk-android`. Run `apiDump` deliberately after the v2.3 breaking redesign, commit snapshots, then run `apiCheck` through `check` for every later change. Prefer this maintained validator to KGP's still-experimental built-in ABI validation. |
| Kotlin explicit API mode | Kotlin 2.2.10 built-in | Prevent inferred public signatures | Enable strict explicit API mode in `:agent-sdk-api`; specify all public/protected return and property types. It makes an intended boundary reviewable rather than compiler-accidental. |
| Existing `:agent-sdk-host-fixture` | Existing module | Compile-time consumer contract | Expand it into concise public-host journeys that compile only against published public packages: construct SDK, discover one package, choose one descriptor, preflight, invoke, read diagnostics. It must not use Android/internal test overloads. |
| JUnit 4 + coroutines-test | 4.13.2 / 1.10.2 | Fast deterministic contract and concurrency tests | Cover result algebra exhaustively, configuration snapshot semantics, cancellation, bounded witness eviction, and exactly-once terminal observation with injected dispatcher/clock/dependencies. |
| Robolectric | 4.16.1 | Fast Android adapter regression tests | Use only for Android-dependent adapter/Room behavior that cannot be pure Kotlin; retain fakes for platform calls. Do not treat it as proof of privileged App Functions behavior. |
| AndroidJUnitRunner + API 36 emulator/AOSP image | 1.7.0; Android 16 | Runtime authority, persistence, and platform callback evidence | Add a small installed test matrix for `AppFunctionManager` availability/permission mapping, cancellation wiring, process/reopen Room history, and database migration. Privileged cross-package discovery/invocation remains a system-image acceptance test, not a JVM assertion. |
| R8 release-AAR check | AGP 9.3.0 / R8 bundled with AGP | Detect missing consumer rules/reflection breakage | Build and consume the release AAR from the host fixture with minification enabled. Run `analyzeReleaseR8Config` when adding or changing keep rules; do not add broad keep-all rules preemptively. |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| `kotlinx-serialization-core/json` | 1.8.1 | Existing portable request/result and opt-in diagnostic payload encoding | Keep JSON configuration SDK-owned and versioned. Do not persist Android transport classes, Bundles, parcelables, raw exceptions, or stack traces. |
| `androidx.room:room-testing` | 2.8.4 | Database migration/schema tests | Keep as `androidTestImplementation`; test version 1→current and version 2→current paths with real fixture rows and exported schemas. |
| `androidx.test:core-ktx`, runner, ext-junit | 1.7.0 / 1.7.0 / 1.3.0 | Instrumented SDK tests | Use for device-only behavior. These are already pinned; no new test framework is needed. |

## Public API Direction

Make one intentional v2.3 breaking public-contract pass before Explorer migration. The recommended shape is a single immutable `AppFunctionSession`/`AppFunctionClient` flow with values owned by `:agent-sdk-api`:

1. `discover(packageName)` returns a closed `DiscoveryResult`.
2. A success snapshot exposes deterministic descriptors and explicit rejections.
3. `select(...)` returns a closed `SelectionResult` that owns the opaque selection witness; callers cannot forge one from strings.
4. `preflight(selection, arguments)` and `invoke(selection, arguments)` accept only that selected value and return closed result/outcome types.
5. Diagnostics are a separate capability on the same client/session with typed configuration and bounded pages, not overloads that blur discovery or invocation.

Keep one obvious happy path, but do not conceal terminal failures behind nullable values, exceptions, booleans, mutable builders, or implicit "first matching function" selection. Preserve the existing explicit selection and confirmation-friendly caller control. Name values for their lifetime and authority (`DiscoverySnapshot`, `SelectedFunction`, `DiagnosticHistoryPage`) rather than for Android implementation details.

Do not promise binary compatibility across this explicitly breaking milestone. Instead, freeze the redesigned API with ABI snapshots at the end of v2.3 and publish a migration note mapping old types/methods to the final flow. Do not add parameters—defaulted or otherwise—to a released method as a future evolution mechanism; use a new overload or a new request/configuration value type.

## Module Integration

| Module | Add/change | Keep out |
|---|---|---|
| `:agent-sdk-api` | Final ergonomic public result/value types; strict explicit API mode; ABI dump/check; high-value contract tests. | Android, Room, `Context`, AppFunctions classes, coroutine scopes, Explorer/Todo/UI types. |
| `:agent-sdk-android` | Internal lifecycle-safe factory, Android bridge, Room migrations, release-AAR/consumer-rule verification, device-only platform tests. | Public Android metadata/raw witnesses, host DI mandate, auto-retry, Explorer dependency. |
| `:agent-sdk-host-fixture` | Public-only source consumer and release/minified consumption fixture. | Internal packages and test-only constructors. |
| `:explorer` | No migration or production dependency in v2.3. Use only as a future compatibility target when reviewing names and required user flow. | SDK implementation changes, copied public models, dependency inversion from SDK to Explorer. |

## Alternatives Considered

| Category | Recommended | Alternative | Why Not |
|---|---|---|---|
| ABI protection | JetBrains Binary Compatibility Validator | KGP built-in ABI validation | KGP support is documented as experimental; the standalone validator is the conservative release guard for this Android/JVM library. |
| API ergonomics | One explicit client/session result flow | New fluent builder/DSL | Builders create hidden mutable state and make a future confirmation UX harder to audit. Immutable values keep selection and invocation authority clear. |
| Runtime testing | Unit + Robolectric + installed API 36 layers | Robolectric-only validation | Robolectric is fast but does not establish restricted permission, system service, or AOSP behavior. |
| Reliability feature | Exact recheck + cancellation + at-most-once tests | SDK automatic retry | Retrying a mutation can duplicate an externally visible action; callers must decide whether to retry after a terminal outcome. |
| Internal cleanup | Narrow internal adapters and injected seams | DI framework / a new SDK module | The SDK is small; Hilt/Dagger or another module adds host coupling and migration surface without addressing the quality goal. |

## What Not to Add

- No Explorer migration, dependency, adapter implementation, UI, Compose, ViewModel, or navigation work.
- No new backend/network, account, telemetry, crash reporter, analytics SDK, or payload logging.
- No `Flow`-only public diagnostics API: headless hosts need a bounded suspend page, and UI can adapt that page later.
- No generic unbounded discovery, implicit cross-package scanning, natural-language matching, automatic function selection, or automatic invocation retry.
- No leakage of `AppFunctionMetadata`, `AppFunctionData`, `Bundle`, `Context`, Room entities/DAO, `CancellationSignal`, or raw exception types through `:agent-sdk-api`.
- No public diagnostics clear/delete operation, database access, durable configuration preference, or change to v2.2's opt-in payload-capture/privacy contract.
- No broad R8 keep rules or reflection-based public API; add narrowly justified consumer rules only after release-AAR proof.
- No Kotlin Multiplatform, Hilt/Dagger, RxJava, DataStore, SQLCipher, or a separate diagnostics module for this milestone.

## Installation

Keep current runtime versions pinned. Add the ABI plugin centrally and apply it only to the two shipped SDK modules; generate and commit API snapshots only after the intentionally breaking API redesign is complete.

```kotlin
// root build.gradle.kts — pin the selected compatible BCV plugin version in libs.versions.toml
plugins {
    alias(libs.plugins.binary.compatibility.validator) apply false
}

// agent-sdk-api/build.gradle.kts and agent-sdk-android/build.gradle.kts
plugins {
    alias(libs.plugins.binary.compatibility.validator)
}

// agent-sdk-api only
kotlin {
    explicitApi()
}
```

CI/release checks should include:

```bash
./gradlew :agent-sdk-api:apiCheck :agent-sdk-android:apiCheck
./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest
./gradlew :agent-sdk-android:connectedDebugAndroidTest
./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-host-fixture:test
```

## Pitfalls

### Breaking shape while claiming a smooth migration

**Risk:** Public Kotlin data-class constructor changes, return-type refinements, and adding even defaulted parameters can break compiled hosts.
**Prevention:** Treat v2.3 as one declared breaking boundary; write migration notes, commit post-redesign ABI baselines, and block subsequent accidental ABI changes with `apiCheck`.

### Trusting a discovered descriptor at execute time

**Risk:** Platform search metadata can be outdated after package/state changes; dispatching the old raw witness can invoke a disabled or changed function.
**Prevention:** Retain exact identity/fingerprint revalidation immediately before exactly one dispatch, and make the stale-selection outcome explicit and actionable.

### Losing cancellation or creating duplicate mutations

**Risk:** Callback/coroutine bridging can swallow cancellation, record a misleading generic failure, or race into a retry.
**Prevention:** Test cancellation at every bridge boundary, cancel the Android `CancellationSignal`, rethrow `CancellationException`, record at most one terminal diagnostic envelope, and never retry in SDK code.

### Treating JVM tests as privileged-host evidence

**Risk:** Fakes and Robolectric cannot prove restricted permission grants, AOSP service behavior, or system-image visibility.
**Prevention:** Keep fast tests for mapping and lifecycle, but require a focused installed API 36/AOSP verification row before declaring runtime readiness.

### Letting diagnostics dictate the public abstraction

**Risk:** History/Room implementation details spread into discovery/invocation models, locking Explorer migration to an accidental store design.
**Prevention:** Preserve serializable immutable public envelopes/pages and keep Room private; test the public-only host fixture against the release AAR.

## Sources

- [Android AppFunctions overview](https://developer.android.com/ai/appfunctions) — Android 16 floor, authorized-caller model, and current platform status. **MEDIUM** (official, current).
- [AppFunctionManager reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) and [Jetpack AppFunctionManager](https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager) — permissions, enabled-state requirement, cancellation/executor, metadata freshness, and search/execute surface. **MEDIUM** (official, cross-checked).
- [AndroidX AppFunctions release notes](https://developer.android.com/jetpack/androidx/releases/appfunctions) — current alpha10 release. **MEDIUM** (official, current).
- [Kotlin backward-compatibility guidance](https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html) — ABI snapshots/checking, explicit types, data class/default-argument risks, and deprecation/opt-in strategy. **MEDIUM** (official, current).
- [Android testing fundamentals](https://developer.android.com/training/testing/fundamentals), [Robolectric strategy](https://developer.android.com/training/testing/local-tests/robolectric), and [Room migration testing reference](https://developer.android.com/reference/androidx/room3/testing/MigrationTestHelper) — layered local/device testing and exported-schema migration verification. **MEDIUM** (official, current).
- [AGP 9.3 release notes](https://developer.android.com/build/releases/agp-9-3-0-release-notes) — current project toolchain compatibility and R8 configuration analyzer. **MEDIUM** (official, current).

## Research Limits

The research seam selected Context7 for App Functions and Room documentation. Official Android documentation was returned through Context7 and cross-checked with current official pages. Cache persistence was sandbox-denied because the configured cache is outside the workspace. The exact latest standalone Binary Compatibility Validator plugin version was not established from a primary release source in this pass; pin its current Kotlin-2.2-compatible release in the catalog during implementation rather than guessing a version here.
