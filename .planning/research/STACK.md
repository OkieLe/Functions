# Technology Stack

**Project:** Functions Todo v2.4 — SDK Cleanup & Explorer Migration
**Researched:** 2026-08-04
**Confidence:** MEDIUM — current platform/toolchain facts were checked against Android’s official documentation; the proposed SDK decomposition is an evidence-based project design decision.

## Recommended Stack

Keep the present Android toolchain and libraries. v2.4 is a **source-ownership and dependency-direction cleanup**, not a platform upgrade: retain the proven `:agent-sdk-api` / `:agent-sdk-android` split, remove unpublished compatibility code, and make `:explorer` consume the released public SDK surface as an ordinary Android host. No new framework, DI container, database, or UI technology is warranted.

### Core Framework

| Technology | Version | Purpose | Why |
|---|---:|---|---|
| Existing `:agent-sdk-api` Kotlin/JVM module | Kotlin 2.2.10; JDK 17 | Android-free public staged workflow and outcome/value algebra | Preserve it as the sole public host contract: `discover(package)` → select → prepare → confirmation snapshot → one invocation → typed diagnostic history. It must contain neither Android nor Explorer types. |
| Existing `:agent-sdk-android` Android library | AGP 9.3.0; compileSdk 37; minSdk 36 | Android factory, issued-capability minting, platform bridge, and SDK-owned durable diagnostics | Move all raw metadata, `Context`, `CancellationSignal`, Room, and minting authority here. The current 1,422-line `AppFunctionSdk.kt` is the concrete decomposition target. |
| Existing `:explorer` Android application | AGP 9.3.0; compileSdk 37; target/minSdk 36 | Privileged package-scoped verifier UI | Add a normal `implementation(project(":agent-sdk-android"))` dependency and replace the Explorer’s parallel AppFunctions gateway/catalog/invocation/history stack with public SDK outcomes. Keep Compose only for rendering and host navigation. |
| Android platform App Functions + Jetpack AppFunctions | Platform API 36/37; Jetpack 1.0.0-alpha10 | Cross-package metadata discovery and dispatch | Retain the existing adapter only behind the SDK. Android’s docs state metadata can change between search and execution, so exact recheck, explicit stale outcome, cancellation propagation, and never-retry dispatch remain required. |
| Room | 2.8.4 | Private, durable SDK diagnostic history | Start a new SDK-owned schema/database at version 1. v2.4 may discard the unpublished pre-release records rather than retain `MIGRATION_1_4`, `MIGRATION_2_4`, `MIGRATION_3_4`, old schema JSON, or legacy SQL fixtures. |
| Kotlin coroutines | 1.10.2 | `suspend` host workflow and platform cancellation bridge | Keep a single coroutine-to-`CancellationSignal` dispatch bridge. Cancellation must still reach the one in-flight request and be rethrown to the host; diagnostics remain observational/fail-open. |

### Quality and Integration Tooling

| Technology | Version | Purpose | Why / integration point |
|---|---:|---|---|
| Existing Kotlin ABI validation | Kotlin 2.2.10 built-in validation | Protect the newly cleaned public API | Keep `:agent-sdk-api` ABI validation. Since v2.4 is intentionally breaking and unpublished, reset its approved baseline only after all public-only Explorer use compiles; do not preserve legacy symbols merely to satisfy old snapshots. |
| Existing `:agent-sdk-host-fixture` | Existing module | Artifact/public API consumer proof | Reuse it to prove the Android AAR’s public host route. Add Explorer-facing workflow cases here before moving UI code, but do not make this fixture a friend/internal consumer. |
| JUnit 4 + `coroutines-test` | 4.13.2 / 1.10.2 | Pure contract and state-machine tests | Use for public workflow outcomes, one-use prepared calls, authority unforgeability, package-scoped discovery results, and history paging. |
| Robolectric + `appfunctions-testing` | 4.16.1 / AppFunctions 1.0.0-alpha10 | Fast Android adapter regression tests | Retain for normalization, exact recheck, dispatch, and clean-slate database reopen tests. It is not evidence of privileged permissions. |
| Android instrumentation + existing AOSP assets | Android 16/API 36 privileged system image | Acceptance proof | The v2.4 proof is the Explorer installed as the authorized AOSP/system-image app, performing package-scoped discovery, explicit confirmation, one invocation, persisted SDK history, and visible Todo correlation. |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10 | SDK-private platform adaptation | Keep in `:agent-sdk-android`; remove it from `:explorer` after its direct gateway/catalog code is deleted. Explorer must not import raw metadata or request/response types. |
| `androidx.room:room-runtime`, `room-ktx`, compiler | 2.8.4 | SDK diagnostics storage | Keep only in `:agent-sdk-android` for v2.4 history. Remove Explorer’s separate Room history dependency, DAO/entities, database, migration, and backup exclusions when its history screen renders SDK records. |
| `kotlinx-serialization-core/json` | 1.8.1 | Portable values and diagnostic serialization | Retain SDK-owned encoding only. Do not serialize `AppFunctionMetadata`, `AppFunctionData`, raw exceptions, `Bundle`, or platform callbacks. |
| Compose / Material 3 / Lifecycle | Existing catalog versions | Explorer presentation and lifecycle state | Retain in Explorer. They render public SDK snapshots/outcomes; they do not become part of the SDK public contract. |

## Required Module Direction

```text
:agent-sdk-api              public Kotlin models + staged workflow abstractions
          ↑
:agent-sdk-android          public Context factory; Android-private minting, bridge, Room history
          ↑
:explorer                   package entry + forms + confirmation + outcome/history UI

Android AppFunctionManager  reachable only through :agent-sdk-android
```

`agent-sdk-api` must not manufacture authorities. Its internal `IssuedCapabilities` helper exists because a friend path currently lets Android code mint the public staged values; v2.4 should move that minting implementation fully into `:agent-sdk-android` (or redesign it so API exports only abstract capability bases/factories invisible to hosts). Explorer receives the issued values only from `AppFunctionSdk.create(applicationContext)` and invokes their public members. It must not use `io.github.ole.agentsdk.api.internal`, Android-private overloads, raw descriptor witnesses, Room, or a copied local interpretation of the SDK state machine.

### `AppFunctionSdk.kt` Decomposition

Split by responsibility without changing the public factory’s simple host entry point:

| New Android-private area | Owns | Must not expose |
|---|---|---|
| `android/client` | `AppFunctionSdk.create`, staged client, lifecycle/diagnostics configuration | raw Android manager or issued selection details |
| `android/discovery` | package validation, `AppFunctionManager` search, metadata normalization, raw witness registry, exact recheck | `AppFunctionMetadata`, `GenericDocument`, AppSearch types |
| `android/invocation` | portable-to-`AppFunctionData` encoding, request construction, callback/cancellation bridge, result decoding | requests/responses, `CancellationSignal`, callback exceptions |
| `android/capability` | Android-private issued-selection registry and creation of public staged outcomes | mutable/forgeable authority or selected raw metadata |
| `android/diagnostics` | clean-slate Room database, DAO, cursor codec, controller, fail-open terminal observer | database/DAO/entity/schema details |

Prefer Kotlin `internal`/file-private seams plus public-boundary tests over new Gradle modules. There are only two implementation consumers and a new module would add publishing, test, and visibility complexity while the problem is an oversized file, not a reusable runtime subsystem.

## Clean-Slate Diagnostics Decision

Room supports precise destructive migration fallbacks, but they are unnecessary here: v2.4 explicitly removes pre-release compatibility/history baggage. Use a distinct SDK database name and a freshly exported Room schema at version 1, then delete the historical migration graph and migration fixtures. This is clearer and safer than a “migration to empty” that still keeps obsolete source, schema files, and test obligations.

Required checks after the reset:

1. Opening a fresh installation creates the new schema and can append/read bounded history.
2. Closing and reopening the host preserves v2.4-created records.
3. A pre-v2.4 diagnostic database is ignored by the new name; it is not read, migrated, or exposed.
4. Store failures remain an `Unavailable`/best-effort diagnostic outcome and never alter discovery or invocation.

The Explorer’s own `explorer-history.db` is also pre-migration implementation baggage once SDK history is adopted. Remove it rather than migrate it into SDK storage; the two histories have incompatible owners and sanitization contracts.

## Official Android / App Functions Implications

- App Functions is still described by Android as experimental. Keep the existing pinned `1.0.0-alpha10` artifact for this milestone; avoid opportunistic alpha upgrades while deleting coupling, because an API move would make migration failures ambiguous.
- Android documents App Functions on Android 16+ and presently advises `compileSdk 37` and `targetSdk 36+`. Current modules already satisfy that. Preserve `compileSdk 37`, `targetSdk/minSdk 36`, AGP 9.3.0, Gradle 9.5.0, and JDK 17; no toolchain upgrade is justified by v2.4.
- Cross-package discovery/execution is permission- and package-visibility-gated. The Explorer’s manifest/AOSP privileged permission grant and `<queries>` visibility remain product integration responsibilities, but should be treated as app configuration, not public SDK API.
- Platform metadata is explicitly non-authoritative between search and execute. The SDK owns revalidation immediately before its sole dispatch; Explorer must render its closed stale/uncertain outcomes instead of adding a second check/retry branch.
- A privileged AOSP/system-image installation is the only acceptance path for the cross-package contract. JVM/Robolectric tests establish local behavior but cannot prove restricted permission grants or system-service behavior.

## Alternatives Considered

| Category | Recommended | Alternative | Why Not |
|---|---|---|---|
| Compatibility | New v2.4 diagnostics DB/schema at v1 | Maintain migrations from every pre-release schema | No released schema or external consumer requires preservation; keeping them perpetuates the exact baggage the milestone removes. |
| Explorer history | SDK-owned public history | Retain Explorer Room history and synchronize it | Duplicates records, privacy policy, failure paths, and persistence ownership. |
| SDK decomposition | Private packages/files in `:agent-sdk-android` | Add multiple Android implementation modules | Extra publication and visibility seams provide no benefit for an unpublished, small SDK. |
| Explorer integration | Direct use of public `AppFunctionSdkClient` outcomes | Adapter over internal Android SDK / copied platform gateway | The latter violates the explicit public-only migration goal and reintroduces parallel state machines. |
| Platform change | Keep current known-good alpha/toolchain pins | Upgrade AppFunctions/AGP/Room during migration | Expands the fault surface; assess version upgrades later as a separate compatibility phase. |

## What Not to Add

- No Hilt/Dagger, service locator, RxJava, Flow-only public history API, networking, account system, telemetry/crash SDK, analytics, or cloud database.
- No new public transport types for `AppFunctionMetadata`, `AppFunctionData`, `GenericDocument`, `Context`, `PackageManager`, `CancellationSignal`, Room, SQLite, callbacks, or platform exceptions.
- No API-to-Explorer dependency, Explorer `friendPaths`, SDK test-only factory access, or SDK-private imports in production Explorer source.
- No package-wide/global catalog SDK API, automatic target selection, natural-language routing, automatic confirmation, retry, replay, or background invocation.
- No historical SDK database migrations, legacy schema exports, old SQL fixtures, or a migration-to-empty workaround; start the new diagnostics store cleanly.
- No arbitrary SDK/AGP/Kotlin/AppFunctions upgrade while doing this refactor. Pin and test the existing working set, then schedule any version change independently.

## Installation

No new artifacts are needed. The only intended dependency edit is the existing local SDK from Explorer:

```kotlin
// explorer/build.gradle.kts
dependencies {
    implementation(project(":agent-sdk-android"))

    // Remove once all direct platform/history code is gone:
    // implementation(libs.appfunctions)
    // implementation(libs.room.runtime)
    // implementation(libs.room.ktx)
    // ksp(libs.room.compiler)
}
```

Do not remove test dependencies until their corresponding direct Explorer tests are replaced by public-SDK integration tests. `:agent-sdk-android` retains AppFunctions, Room, KSP, and Room schema export configuration.

## Sources

- [Android AppFunctions overview](https://developer.android.com/ai/appfunctions) — experimental status, Android 16 availability, platform flow, caller authorization, and current integration constraints. **HIGH (official, current)**
- [AppFunctionManager API reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — cross-package permissions, package visibility, metadata staleness, one request/cancellation/callback execution boundary. **HIGH (official, current)**
- [Android AppFunctions developer skill prerequisites](https://developer.android.com/agents/skills/device-ai/appfunctions/skill) — current `compileSdk 37` / `targetSdk 36+` prerequisite. **HIGH (official, current)**
- [Room destructive-migration API](https://developer.android.com/reference/androidx/room/RoomDatabase.Builder) and [Room migration testing](https://developer.android.com/training/data-storage/room/migrating-db-versions) — destructive fallback behavior, exported schemas, and migration-test expectations. **HIGH (official)**
- Repository evidence: `gradle/libs.versions.toml`, `agent-sdk-android/build.gradle.kts`, `explorer/build.gradle.kts`, `agent-sdk-android/.../AppFunctionSdk.kt`, and current Room schemas/history fixtures. **HIGH (local code)**
