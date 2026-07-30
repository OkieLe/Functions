# Technology Stack

**Project:** Functions Todo v2.2 — SDK Diagnostics & Explorer Adoption Seams
**Researched:** 2026-07-30
**Confidence:** MEDIUM

## Recommended Stack

Keep diagnostics as an internal implementation of `:agent-sdk-android`. Add Room to that module only; retain the Android-free `:agent-sdk-api` model contract and do not move Explorer onto the SDK in this milestone. The existing Explorer already demonstrates a Room-backed, newest-first history implementation, but its user-clear behavior and Explorer-specific presentation types must not be reused as the SDK contract.

### Core Framework

| Technology | Version | Purpose | Why |
|---|---:|---|---|
| Existing `:agent-sdk-android` Android library | AGP 9.3.0; `compileSdk 37`, `minSdk 36`; JDK 17 | SDK implementation and host factory | This is the established Android boundary for `AppFunctionSdk.create(context)`. Add diagnostics behind it, retaining its application context and internal AndroidX transport witnesses. |
| Kotlin | 2.2.10 | Public immutable diagnostics/query/configuration models and `suspend` APIs | Matches the current modules and keeps the API small, fakeable, and coroutine-native. |
| Jetpack AppFunctions | 1.0.0-alpha10 | Existing discovery and exact at-most-once invocation transport | No change: diagnostics wrap the existing explicit `invoke` terminal outcome; they must not create retries or alter selection/recheck behavior. |
| Room | 2.8.4 (`room-runtime`, `room-ktx`, KSP compiler) | Durable envelope rows, newest-first filtered viewport queries, and transactional retention | Room is the official Android solution for non-trivial structured local data. DAO SQL gives deterministic `ORDER BY capturedAtMillis DESC, recordId DESC`, bounded `LIMIT`, indexed filters, and atomic insert/prune operations. The repo already uses this exact Room version in `:explorer`. |
| Kotlinx Serialization JSON | 1.8.1 (repository catalog) | Opt-in persistence of SDK `PortableValue` request and `InvocationOutcome` result JSON | The public portable models are already `@Serializable`. Only the Android implementation needs `kotlinx-serialization-json` at runtime to create a fixed, SDK-owned representation. JSON is a durable value format; AndroidX `AppFunctionData`, bundles, parcelables, and exceptions are not. |
| Kotlin coroutines Android | 1.10.2 | Internal non-main database work and cancellation propagation | Existing SDK dependency. Keep capture/retention inside the invocation coroutine and rethrow `CancellationException`; recording must never cause a second dispatch. |

### Module Integration

| Module | Add/change | Keep out |
|---|---|---|
| `:agent-sdk-api` | Add Android-free serializable diagnostic envelope, viewport/filter, outcome category, retention, and configuration value types only if the public contract needs them. | Room, `Context`, AndroidX AppFunctions, Explorer models, UI types. |
| `:agent-sdk-android` | Apply KSP; add `room-runtime`, `room-ktx`, `room-compiler`, and runtime `kotlinx-serialization-json`. Own the internal database/DAO, serializer, retention executor, and a delegating `AppFunctionClient`. | Compose, Material, Room entities/DAOs in public signatures, app-specific DI. |
| `:explorer` | No production dependency or migration in v2.2. Supply a written adoption guide and an adapter-facing, SDK-owned public interface/value contract. | A reverse `:agent-sdk-*` dependency, copied SDK internals, or concurrent history stores. |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| `androidx.room:room-runtime`, `androidx.room:room-ktx` | 2.8.4 | Internal SDK history database and coroutine DAOs | Always when diagnostics are enabled; database opening can remain lazy until first capture/query. |
| `androidx.room:room-compiler` via KSP | 2.8.4 | Generate the internal DAO/database | Add only to `:agent-sdk-android`; SDK consumers should not configure KSP for a prebuilt AAR. |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.8.1 | Canonical payload JSON | Only to serialize opt-in captured portable values/outcomes. Use a fixed `Json` instance and explicit schema version in the row/envelope. |
| `androidx.room:room-testing` | 2.8.4 | DAO/retention/viewport tests | Test SQL ordering, all four filters, exact page boundaries, count pruning, age pruning, and migration behavior. |
| `kotlinx-coroutines-test` | 1.10.2 | Time/control-flow tests | Inject clock and dispatcher so timestamp ordering, expiry, and cancellation have deterministic tests. |

## Storage and Privacy Contract

Use one private Room database owned by the host application's SDK instance. Persist a safe envelope for every terminal explicit invocation by default: record ID, capture timestamp, package name, function ID, outcome category/code, and duration/phase if available. Store nullable request/result JSON columns only when `capturePayloads` was enabled for that invocation.

Represent a query as a value object: optional exact package, function, outcome category, inclusive/exclusive time bounds as explicitly named, opaque newest-first cursor, and caller-supplied bounded limit. Back it with a composite index beginning with timestamp plus indexes matching common filter combinations; confirm the final index design from the actual SQL/query plan. Retention runs automatically after each write and immediately after a configuration update: delete rows older than `now - maxAge`, then delete excess oldest rows over `maxCount`, in one Room transaction. No public `clear()` method exists.

Runtime configuration belongs in the `AppFunctionSdk` client instance: `create(context, diagnosticsConfig)` plus an update operation that atomically replaces the in-memory configuration and applies stricter retention. Do not introduce DataStore for this milestone. Official Android architecture guidance positions Preferences DataStore for small settings and Room for structured/queryable records; v2.2 requires runtime host configuration, not persistence of configuration across application restarts. A later requirement for persisted host preferences can add an optional host-owned DataStore adapter without changing diagnostics rows.

## Exact Integration Points

1. Extend the Android factory to accept an SDK-defined diagnostics configuration, defaulting to metadata-only collection. The current zero-argument `create(context)` remains source-compatible and privacy-safe.
2. Inside `AndroidDiscoveryClient.invoke`, record one envelope for every terminal local rejection, pre-dispatch availability failure, dispatch result, or mapped terminal exception. Capture no payload before the explicit configuration snapshot has been read.
3. Insert the row after the existing invocation reaches a terminal outcome. Diagnostics persistence failure must not replace the invocation outcome or trigger retry; expose it only through a bounded SDK diagnostic state if required.
4. Query history through an SDK-owned repository/client interface that returns serializable viewport values, never Room rows or `Flow` as the sole API. A `suspend` viewport is stable for both headless hosts and a future Explorer adapter.
5. Keep the Explorer seam dependency-directed: an Explorer-side adapter may translate SDK viewport/configuration/outcome values into its UI models later. The SDK must not import `io.github.ole.funcexplorer`, Compose, or Explorer Room types.

## Alternatives Considered

| Category | Recommended | Alternative | Why Not |
|---|---|---|---|
| History store | Internal Room 2.8.4 | Preferences/Proto DataStore | DataStore suits settings, not indexed multi-row filtering, cursor paging, and retention deletion. |
| Payload representation | Versioned JSON of SDK portable models | `AppFunctionData`, `Bundle`, Parcelable, Java serialization | These are transport/runtime objects rather than a durable SDK contract and can retain unsupported capabilities or fail across versions. |
| Configuration lifetime | Per-client in-memory configuration update | SDK-owned persistent DataStore | The requirement says runtime update, not cross-restart preference persistence. Persisting privacy settings silently would add behavior and dependencies without a stated need. |
| Explorer preparation | Stable documented SDK adapter seam | Migrate Explorer now | Explicitly deferred; migration would merge two independently verified histories and enlarge the milestone. |
| Database access | Internal concrete Room store behind a narrow SDK interface | Require Hilt/Dagger or expose DAO | A library must not dictate the host DI system or leak persistence implementation. |

## What Not to Add

- No new `:diagnostics` module, cloud store, telemetry/analytics client, logcat payload logging, account, or network permission.
- No SQLCipher/keystore encryption baseline. Minimize collection first; host app-private storage plus opt-in bounded payload retention meets the stated local diagnostic requirement. Make a future encrypted store injectable only if a host threat model demands it.
- No DataStore, SharedPreferences, or persistent configuration state in v2.2.
- No Explorer, Todo, Compose, Activity, ViewModel, navigation, or AndroidX AppFunctions types in public diagnostic models.
- No `clearHistory`, `deleteHistory`, raw SQL, or database-file API for hosts; expiry is the only mutation after capture.
- No raw request/response transport persistence, exception stack traces, or automatic invocation retries.

## Installation

`agent-sdk-android/build.gradle.kts` should gain the KSP plugin and internal implementation dependencies while preserving `:agent-sdk-api` as the Android-free public contract:

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
}

dependencies {
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.kotlinx.serialization.json)
}
```

No new version-catalog version is required: the project already pins Room 2.8.4, Serialization 1.8.1, coroutines 1.10.2, Kotlin 2.2.10, and KSP 2.3.4. `kotlinx-serialization-json` is already catalogued, though presently used only for API-module tests.

## Sources

- [Save data in a local database using Room](https://developer.android.com/training/data-storage/room) — Room is recommended for non-trivial structured local data, SQL verification, and migrations. **MEDIUM** (official, current documentation).
- [Accessing data using Room DAOs](https://developer.android.com/training/data-storage/room/accessing-data) — DAO/query/transaction boundaries used for deterministic viewport and retention operations. **MEDIUM** (official, current documentation).
- [Android Data Layer guidance](https://developer.android.com/topic/architecture/data-layer) and [DataStore guidance](https://developer.android.com/topic/libraries/architecture/datastore) — DataStore is for settings/key-value or typed configuration, versus Room for local structured records. **MEDIUM** (official, cross-checked).
- [Kotlin JSON configuration](https://kotlinlang.org/docs/serialization-json-configuration.html) — JSON defaults/null configuration affects persisted payload schema; use a fixed SDK-owned configuration. **MEDIUM** (official).
- [Android privacy guidance](https://developer.android.com/privacy) — minimize data collection and permissions; supports metadata-default, explicit payload capture, and bounded automatic retention. **MEDIUM** (official).

## Research Limits

Context7 was selected by the research seam for the library questions but was unavailable in this agent runtime; official Android and Kotlin documentation was used as the fallback. Cache writes for those three Context7-planned questions were sandbox-denied outside the workspace; the web privacy digest cached successfully.
