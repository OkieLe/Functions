# Technology Stack

**Project:** Functions Todo v2.1 — App Functions Agent SDK
**Researched:** 2026-07-29
**Confidence:** MEDIUM-HIGH

## Recommended Stack

Build a new, publishable Android library module (for example `:appfunctions-agent-sdk`), not a second agent application and not an extraction that depends on `:explorer`. Its public API owns small serializable request, result, metadata, and diagnostic models; its only Android-specific boundary is an internal adapter around Jetpack AppFunctions. Agent applications supply their package allowlist and explicitly select the package/function to invoke.

### Core Framework

| Technology | Version | Purpose | Why |
|---|---:|---|---|
| Android library module (`com.android.library`) | AGP 9.3.0 | Distribute the SDK as an AAR to privileged agent apps | Keeps the agent SDK independent of the Todo provider and the current Explorer UI. Publish only the library’s public Kotlin API; do not ship an Activity, Compose, or provider service. |
| Android SDK | `compileSdk 37`; `minSdk 36` | Compile the current Jetpack wrapper while retaining the Android 16 runtime floor | `androidx.appfunctions:appfunctions:1.0.0-alpha10` requires compile SDK 37, while its caller API supports platform API 36. Compiling against 37 is not an Android 17 runtime requirement. |
| Kotlin | 2.2.10, JVM target 17 | SDK implementation and suspend API | Matches this repository’s validated toolchain and makes the wrapper naturally coroutine-based. |
| Jetpack AppFunctions | `androidx.appfunctions:appfunctions:1.0.0-alpha10` | Cross-package discovery, enabled-state check, typed transport conversion, and execution | This is the official compatibility caller surface. It supplies `AppFunctionManager`, metadata, `AppFunctionData`, and request/response adapters instead of exposing framework `Bundle`/`GenericDocument` details to SDK users. |
| Kotlin coroutines | 1.10.2 | Cancellable discovery/invocation API | The Jetpack manager exposes suspending `searchAppFunctions`, `isAppFunctionEnabled`, and `executeAppFunction`; callers can preserve structured cancellation without callbacks/executors in their API. |

### Serialization and Persistence

| Technology | Version | Purpose | Why |
|---|---:|---|---|
| Kotlinx Serialization JSON | compatible with Kotlin 2.2.10 | SDK-owned serializable request/result/diagnostic envelope | Define a deliberately bounded `@Serializable` value tree (null, boolean, number, string, list, object) and stable DTOs. Convert this tree to/from `AppFunctionData` using the discovered metadata. It is portable, testable, and never makes a provider’s DTO a compile-time dependency. |
| Room | 2.8.4 (`room-runtime`, `room-ktx`; Room KSP only in the SDK module) | Optional durable diagnostic-history store | A small Room database is appropriate for ordered records, queries, retention, and migrations. The SDK implementation compiles its generated DAO/database code; consuming apps should not need the Room KSP processor merely to call the AAR. |
| Android app-private credential-encrypted storage | platform | Storage location for Room | Place diagnostics in normal app-private storage, so they are unavailable before the user unlocks the device. Exclude the database, WAL, and SHM files from Auto Backup/data transfer because this is privileged invocation data. |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | Kotlin-compatible current release | Canonical diagnostic JSON | Always for SDK DTO encoding/decoding; set `ignoreUnknownKeys = false` for stored SDK records and version the envelope. |
| `androidx.room:room-runtime`, `room-ktx` | 2.8.4 | Optional history implementation | Include behind `DiagnosticsConfiguration(enabled = false)`; do not open/create a database when disabled. |
| `androidx.room:room-compiler` via KSP | 2.8.4 | Generate the SDK’s DAO/database implementation | SDK build only. |
| `kotlinx-coroutines-android` | 1.10.2 | Android dispatching for database work | Use internally; SDK public operations remain `suspend`. |
| JUnit + coroutines-test | repository versions | Converter and error-mapping tests | Unit-test every accepted value shape and platform-to-SDK error mapping. |

## Exact Integration Points

### App Functions boundary

Use only the alpha10 caller API internally:

| SDK operation | AndroidX API | Integration rule |
|---|---|---|
| Feature readiness | `AppFunctionManager.getInstance(context)` | Return a typed `Unsupported` outcome if it is null; do not crash or silently fall back. API 36+ is the supported production floor. |
| Package-scoped discovery | `searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(...)))` | Require a non-empty caller-supplied package allowlist. Never implement device-wide discovery as an SDK default. Metadata is a snapshot, not authorization. |
| Preflight | `isAppFunctionEnabled(packageName, functionId)` | Recheck immediately before invocation because discovery state can be stale. |
| Request transport | `AppFunctionData.Builder(metadata.parameters, metadata.components)` and nested `Builder` instances | Convert validated SDK values only after matching the selected function’s metadata. Preserve omitted vs explicit-null semantics where the schema permits it; reject unsupported/ambiguous values as SDK validation failures. |
| Invocation | `ExecuteAppFunctionRequest(targetPackageName, functionIdentifier, functionParameters)` then `executeAppFunction` | The agent, not the SDK, chooses this exact package/function. Do not infer a “best” function or invoke during discovery. |
| Result transport | `ExecuteAppFunctionResponse.Success.returnValue` and metadata-aware `AppFunctionData` getters | Decode to the SDK’s bounded value tree. Convert typed AndroidX exceptions/error responses to stable SDK error codes while retaining a non-sensitive cause category. |

`ExecuteAppFunctionRequest.toPlatformExecuteAppFunctionRequest()` and the corresponding compatibility conversion are alpha10’s explicit platform bridge on API 36. The SDK should normally call the Jetpack `AppFunctionManager` rather than publish platform request types. This avoids locking consumers to a framework representation while still meeting the requirement to convert requests to platform data.

API 37 introduces an attribution-bearing request constructor and related privacy behavior. Keep an attribution extension as a separately gated optional capability; it must not be referenced on the API-36 execution path. Do not raise `minSdk` or require an Android 17 image for v2.1.

### Manifest and product integration

The consuming privileged agent application, not the SDK AAR, must declare and actually receive:

```xml
<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />
```

For Android 16 cross-package operation, authorization also requires package visibility. The consuming application should scope visibility to the intended providers using the standard App Function service action in `<queries>`; the SDK cannot grant either visibility or a privileged permission. Product/AOSP integration must place a privileged agent APK and its `privapp-permissions` allowlist XML on the same partition. Do not put the permission in the library manifest and assume it has been granted.

## Diagnostic-history contract

Diagnostics are an opt-in capability, disabled by default. `DiagnosticsConfiguration.Disabled` must be the default constructor value and must avoid opening Room, allocating a database, or recording any request/result payload. When enabled, store one versioned JSON record per attempted invocation with a transactionally updated terminal status:

- stable record id, SDK schema version, timestamp, target package, function id, duration, and outcome category;
- the complete SDK canonical request and result/error envelopes requested by the host; and
- an explicit retention limit/clear operation supplied by the host application.

“Full” means the SDK’s canonical serializable envelope, not raw Android transport objects. Never persist `AppFunctionData`, `Bundle`, `GenericDocument`, `Parcelable`, binder references, URI permission grants, `PendingIntent`, or exception stack traces. Those formats are not a durable SDK contract and can expose capabilities or fail to deserialize across platform/library versions.

Because privileged agent calls may include user content and secrets, enabling full history is a host-product decision. The SDK must make it visible and reversible (enablement, clear, bounded retention), should not log payloads to Logcat, and should use explicit Room migrations rather than `fallbackToDestructiveMigration`: users who enabled diagnostics should not lose them silently on SDK upgrade. SQLCipher is not a baseline dependency; it increases integration/operational complexity but does not address excessive collection. If the host’s threat model requires encrypted-at-rest diagnostics beyond Android credential-encrypted app storage, provide an injectable store implementation rather than hard-coding a second database stack.

## Alternatives Considered

| Category | Recommended | Alternative | Why Not |
|---|---|---|---|
| App Functions access | AndroidX alpha10 caller wrapper | Direct `android.app.appfunctions` APIs | Direct APIs impose callbacks and platform types on every consumer. The wrapper is the official coroutine-compatible compatibility layer and still offers explicit platform conversion where necessary. |
| Public data model | Bounded SDK `@Serializable` value tree | Provider-specific `@AppFunctionSerializable` DTOs | An agent SDK cannot know each provider’s generated DTO classes; this would create a Todo/Explorer/provider dependency and break generic discovery. |
| History encoding | Versioned canonical JSON in Room | Persist `AppFunctionData`/Parcelable blobs | Platform transports are not stable persistence formats and may contain non-durable privileged objects. |
| History storage | Optional Room-backed default store plus injectable store | DataStore only | DataStore is useful for the enabled flag, but ordered full records, retention, and queryable history are a relational problem. |
| Encryption | Android app-private credential-encrypted storage | SQLCipher by default | SQLCipher is not necessary for the stated local-only baseline and cannot compensate for storing secrets unnecessarily. |
| Dependency injection | Constructor interfaces (`AppFunctionsClient`, `DiagnosticsStore`) | Hilt/Dagger required by SDK | A library must not force an agent app’s DI framework. Interfaces also make platform and persistence adapters testable. |

## What Not to Add

- No Compose, Material, Activity, navigation, or Explorer UI dependency in the SDK. Present confirmations and consent in the host agent application.
- No provider annotations, `appfunctions-compiler`, `appfunctions-testing`, `@AppFunctionServiceEntryPoint`, or generated provider service. Those are for defining functions, not discovering/calling them.
- No Todo domain types or dependency on `:app`, `:explorer`, or `:explorer-smoke-provider`; the migration of Explorer is a later consumer change.
- No `QUERY_ALL_PACKAGES` default, wildcard package discoverer, automatic function selection, or automatic invocation. The host must supply an allowlist and explicitly choose an advertised target.
- No raw transport persistence, Logcat payload logging, cloud telemetry, analytics SDK, account, or network client.
- No API-37-only attribution or discovery permissions in the API-36 baseline. Add them later only through runtime-gated extensions with installed-device tests.

## Installation

The new module’s implementation dependencies should be kept private where possible; expose only SDK DTOs and interfaces in its public API.

```kotlin
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
    alias(libs.plugins.ksp)
}

android {
    compileSdk = 37
    defaultConfig { minSdk = 36 }
}

dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha10")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:<kotlin-compatible>")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
}
```

Pin the serialization version after resolving the Kotlin 2.2.10-compatible release in the version catalog. This research deliberately does not guess a version that was not verified in an official Android source.

## Sources

- [Overview of AppFunctions](https://developer.android.com/ai/appfunctions) — Android 16 availability and caller authorization/discovery model. **MEDIUM** (official source, cross-checked).
- [AndroidX `AppFunctionManager` reference](https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionManager) — alpha10 coroutine API, feature detection, discovery, enabled-state, and execution contract. **MEDIUM** (official source, cross-checked).
- [AndroidX `ExecuteAppFunctionRequest` reference](https://developer.android.com/reference/kotlin/androidx/appfunctions/ExecuteAppFunctionRequest) — package/function/data request contract and API-36 platform conversion; API-37 attribution. **MEDIUM** (official source, cross-checked).
- [AndroidX `AppFunctionData` reference](https://developer.android.com/reference/androidx/appfunctions/AppFunctionData) — metadata-aware data retrieval/serialization boundary. **MEDIUM** (official source, cross-checked).
- [Platform `AppFunctionManager` reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — API-36 platform permission and enabled-state requirements. **MEDIUM** (official source, cross-checked).
- [Android data and file storage overview](https://developer.android.com/guide/topics/data) — Room/private structured-data guidance. **MEDIUM** (official source).
