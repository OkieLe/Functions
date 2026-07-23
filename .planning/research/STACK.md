# Stack Research

**Domain:** Independent privileged Android 16 App Functions Explorer and generic AOSP product integration
**Researched:** 2026-07-23
**Confidence:** HIGH

## Scope and Recommendation

This document covers only the v2 Explorer and its AOSP integration. The shipped Todo provider remains unchanged.

Build the Explorer as a second Gradle Android application, using Jetpack AppFunctions `1.0.0-alpha10` as the API-36-compatible caller abstraction, Compose for metadata-driven forms, and Room for sanitized history. Produce a release APK, then integrate that APK into AOSP with `android_app_import` plus a same-partition `prebuilt_etc` privileged-permission allowlist. This keeps Maven/KSP code generation in the repository's existing Gradle toolchain instead of attempting to reproduce a large, version-sensitive AndroidX dependency graph inside arbitrary AOSP trees.

The required API-level split is:

| Concern | Android 16 / API 36 runtime | Compile surface |
|---------|--------------------------|-----------------|
| Execute a function | Platform `android.app.appfunctions.AppFunctionManager.executeAppFunction(...)`, wrapped by Jetpack | API 36 |
| Check another app's enabled state | Platform `isAppFunctionEnabled(functionId, packageName, ...)`, wrapped by Jetpack | API 36 |
| Discover schema-rich metadata | API 36 stores App Function metadata in AppSearch; use Jetpack `AppFunctionManager.searchAppFunctions(...)` and its metadata model | Jetpack `1.0.0-alpha10` AAR declares `minCompileSdk=37` |
| New platform-native search/state/observer model | Not part of the Android 16 API-36 contract | API 37 only; do not call it in the v2 API-36 acceptance path |

Therefore use `compileSdk = 37`, `targetSdk = 36`, and `minSdk = 36`. Compiling against 37 does not raise the runtime floor. It is required by the selected Jetpack AppFunctions AAR and must not be misrepresented as an Android 17 runtime requirement.

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Android SDK | compile 37; target/min 36 | Android 16 Explorer runtime with the current Jetpack caller surface | `appfunctions:1.0.0-alpha10` publishes `minCompileSdk=37`; all v2 acceptance behavior still runs on Android 16/API 36 |
| Kotlin | 2.2.10 | Explorer application language | Matches the validated repository toolchain and works with Compose compiler, coroutines, Room KSP, and the Kotlin-first Jetpack caller API |
| Android Gradle Plugin | 9.3.0 | Gradle Android build | Current stable repository choice; officially supports API 37, Gradle 9.5, and JDK 17 |
| Gradle | 9.5.0 | Build runtime | Required/default version for AGP 9.3 |
| JDK | 17 | Build JVM | Required JDK baseline for AGP 9.3 |
| Jetpack AppFunctions | `androidx.appfunctions:appfunctions:1.0.0-alpha10` | Cross-package discovery, metadata/schema model, argument/result transport, enabled-state check, and invocation | Alpha10 adds `searchAppFunctions`, `functionNames` filtering, and a coroutine-friendly compatibility manager while retaining Android 16 execution support |
| Jetpack Compose UI/Foundation | 1.11.4 | Browser, metadata viewer, forms, confirmation, result, and history UI | Stable, already validated in this repository, and well suited to rendering forms from a sealed schema-to-field model |
| Material 3 | 1.4.0 | Accessible Android controls and confirmation surfaces | Stable Material layer; use dialogs/screens and standard controls rather than custom invocation widgets |
| Room | 2.8.4 | Persist sanitized invocation history | Stable local persistence, Flow integration, migrations, and test support; history must survive process death |

### Exact App Functions Caller APIs

Use these Jetpack APIs in Explorer production code:

| API | Use |
|-----|-----|
| `androidx.appfunctions.AppFunctionManager.getInstance(context)` | Obtain the compatibility manager; treat `null` as "App Functions unsupported or disabled on this build" |
| `AppFunctionManager.searchAppFunctions(AppFunctionSearchSpec(...))` | One-shot device/provider discovery on API 36; return `List<AppFunctionMetadata>` |
| `AppFunctionManager.observeAppFunctions(searchSpec)` | Optional UI refresh stream after initial correctness is established; do not make v2 dependent on observation timing |
| `AppFunctionMetadata` | Read `id`, `packageName`, `isEnabled`, `description`, parameters, response, components, schema, and deprecation metadata |
| `AppFunctionParameterMetadata` | Read parameter name, requiredness, description, and `dataType` |
| `AppFunctionStringTypeMetadata` | Render free text or enum choices from `enumValues` |
| `AppFunctionBooleanTypeMetadata` | Render a switch/checkbox |
| `AppFunctionIntTypeMetadata`, `Long`, `Float`, `Double` | Render validated numeric fields with range/format checks before confirmation |
| `AppFunctionObjectTypeMetadata` | Recursively render one bounded "simple object" level; reject unsupported recursion/unions/arrays truthfully |
| `AppFunctionData.Builder(metadata.parameters, metadata.components)` | Construct top-level arguments using metadata-aware setters |
| `AppFunctionData.Builder(objectType, metadata.components)` | Construct supported nested simple-object values |
| `ExecuteAppFunctionRequest(packageName, functionId, arguments)` | Address a function independently by owning package and function identifier |
| `AppFunctionManager.executeAppFunction(request)` | Execute only after an explicit confirmation action |
| `ExecuteAppFunctionResponse.Success.returnValue` | Render and sanitize structured success data |
| Jetpack typed `AppFunctionException` subclasses / response error mapping | Show typed failures without flattening them into an unstructured message |
| `AppFunctionManager.isAppFunctionEnabled(packageName, functionId)` | Re-check immediately before confirmation/execution because discovery metadata may be stale |

Do not use the provider-only APIs in Explorer production code:

- No `@AppFunction`, `@AppFunctionSerializable`, or `@AppFunctionServiceEntryPoint`.
- No App Functions KSP compiler in the Explorer module.
- No generated `AppFunctionService`.
- No direct provider DTO dependencies from Functions Todo.

The only KSP processor needed by the Explorer is Room's compiler.

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `androidx.activity:activity-compose` | 1.13.0 | Compose host activity and system integration | Explorer launcher activity |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | Lifecycle-aware coroutine collection | Collect discovery/history state safely |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.0 | `collectAsStateWithLifecycle` | Convert repository/manager flows into Compose state |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.0 | Retained screen state | Keep pending form/confirmation state out of composables |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.10.2 | Async discovery, execution, and Room work | Wrap one-shot operations in ViewModel scope; preserve cancellation |
| `androidx.room:room-runtime` | 2.8.4 | History database | Always |
| `androidx.room:room-ktx` | 2.8.4 | Suspend/Flow Room APIs | Always |
| `androidx.room:room-compiler` via KSP | 2.8.4 | DAO/database generation | Build time only |

Do not add Navigation Compose for v2 unless the UI grows beyond the small browser → detail/form → confirmation/result → history flow. A sealed screen state or a small local navigation abstraction is sufficient and avoids another dependency. Do not add Hilt; explicit construction remains adequate for a two-repository application.

### Storage Contract

Room stores only sanitized audit data:

- Target package and function identifier.
- Timestamp, terminal outcome category, typed error code/category, and duration if useful.
- A schema-aware redacted summary of arguments and result.
- Never persist raw `Bundle`, `GenericDocument`, `Parcelable`, URI grants, `PendingIntent`, arbitrary byte arrays, or full user-entered values by default.

Use app-private credential-encrypted storage. Do not add SQLCipher: this verifier has no cloud/account threat model, and encryption would not solve over-collection. The correct control is to sanitize before insertion and keep the Room entity incapable of representing raw transport objects.

## Manifest and Authorization

### Android 16 Permission

The Android 16 `android-security-16.0.0_r7` framework manifest defines:

```xml
<permission
    android:name="android.permission.EXECUTE_APP_FUNCTIONS"
    android:featureFlag="android.app.appfunctions.flags.enable_app_function_manager"
    android:protectionLevel="internal|privileged" />
```

The Explorer manifest must request it:

```xml
<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />
```

On the Android 16 baseline, the App Functions system service authorizes either the function-owning package or a caller holding this permission. The Explorer is independent, so it needs the permission, privileged placement, and a same-partition privapp allowlist entry.

`android.permission.EXECUTE_APP_FUNCTIONS_TRUSTED`, `EXECUTE_APP_FUNCTIONS_SYSTEM`, and `DISCOVER_APP_FUNCTIONS` are not Android 16 baseline integration requirements. The latest API reference also describes API-37 behavior, and main-branch AOSP has evolved to a different permission model. Do not copy those later permissions into a generic Android 16 product configuration: an unknown permission will not authorize the API-36 service and creates a false assurance.

### Package Visibility

Discovery is still filtered by package visibility. Prefer a capability-scoped manifest query:

```xml
<queries>
    <intent>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent>
</queries>
```

Every service-backed Android 16 provider advertises this action, so this query makes provider packages visible without granting visibility to unrelated installed apps. Before accepting "device-wide discovery," instrumented tests must prove:

```kotlin
packageManager.canPackageQuery(explorerPackageName, todoProviderPackageName)
```

Do not add `QUERY_ALL_PACKAGES` by default. Add it only if a specific product must include functions whose owning packages cannot be made visible by the standard provider-service intent, and record that product-specific exception. `QUERY_ALL_PACKAGES` is not a substitute for `EXECUTE_APP_FUNCTIONS`; visibility and execution authorization are independent gates.

## Gradle Dependencies

Add an independent `:explorer` application module and reuse the repository version catalog:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.ole.appfunctionexplorer"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.ole.appfunctionexplorer"
        minSdk = 36
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha10")

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.foundation:foundation:1.11.4")
    implementation("androidx.compose.ui:ui:1.11.4")
    implementation("androidx.compose.ui:ui-tooling-preview:1.11.4")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.11.4")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.room:room-testing:2.8.4")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.11.4")

    debugImplementation("androidx.compose.ui:ui-tooling:1.11.4")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.11.4")
}
```

Do not add `androidx.appfunctions:appfunctions-compiler` or `appfunctions-testing` to the Explorer. The former generates provider code; the latter is useful for local provider execution tests, while the Explorer's critical property is independent installed execution through the actual Android 16 system service.

## Generic AOSP Integration

### Integration Shape

Use the product partition consistently:

- APK: `/product/priv-app/FunctionsExplorer/FunctionsExplorer.apk`
- Permission XML: `/product/etc/permissions/privapp-permissions-functions-explorer.xml`

A privileged permission allowlist can grant permissions only to a privileged app on the same partition. Do not place the app under `/product/priv-app` and the XML under `/system/etc/permissions`, or vice versa.

### `Android.bp`

Ship an integration directory containing the Gradle-produced APK, `Android.bp`, and permission XML:

```bp
android_app_import {
    name: "FunctionsExplorer",
    apk: "prebuilt/FunctionsExplorer-release.apk",
    privileged: true,
    product_specific: true,
    certificate: "platform",
    required: ["privapp-permissions-functions-explorer.xml"],
}

prebuilt_etc {
    name: "privapp-permissions-functions-explorer.xml",
    src: "permissions/privapp-permissions-functions-explorer.xml",
    sub_dir: "permissions",
    product_specific: true,
    filename_from_src: true,
}
```

`certificate: "platform"` is the concrete generic-AOSP default because Soong can sign the imported APK with the selected product's platform certificate. The permission itself does not require platform signing; a production product may replace this with a dedicated product-owned `android_app_certificate`. Never commit private signing keys to this repository, and do not use `presigned: true` for a debug-key APK in a production image.

The prebuilt import is preferred over source-building the Explorer with `android_app` because generic AOSP trees do not promise to contain the exact Maven AndroidX/Compose/Room/AppFunctions artifacts or KSP processors. Building the APK with Gradle keeps one dependency graph authoritative and makes the AOSP layer an image-integration concern.

### Privileged Permission XML

```xml
<?xml version="1.0" encoding="utf-8"?>
<permissions>
    <privapp-permissions package="io.github.ole.appfunctionexplorer">
        <permission name="android.permission.EXECUTE_APP_FUNCTIONS" />
    </privapp-permissions>
</permissions>
```

Do not include `QUERY_ALL_PACKAGES` in this XML: it is not the API-36 privileged App Functions grant and should not be added when the scoped `<queries>` intent is sufficient.

### Product Makefile

The device/product must include the Soong app module:

```make
PRODUCT_PACKAGES += \
    FunctionsExplorer
```

Because the app module has `required: ["privapp-permissions-functions-explorer.xml"]`, the XML is pulled into the same product build. Listing both modules in `PRODUCT_PACKAGES` is harmless but redundant.

For repository reuse, provide a small `functions_explorer.mk` containing the stanza above and have each product opt in with:

```make
$(call inherit-product, path/to/functions-explorer/functions_explorer.mk)
```

Do not modify `frameworks/base/data/etc/privapp-permissions-platform.xml`; a dedicated product-owned file avoids global platform churn and is the AOSP-recommended organization for non-core apps.

### Feature Availability Preflight

Android 16 App Functions is behind the fixed read-only aconfig flag:

`android.app.appfunctions.flags.enable_app_function_manager`

The service starts only when that flag is enabled in the chosen Android 16 release configuration. Integration acceptance must verify the built product, not assume the API's presence merely because `compileSdk` contains the classes:

```bash
adb shell service check app_function
adb shell pm list packages | grep io.github.ole.appfunctionexplorer
adb shell dumpsys package io.github.ole.appfunctionexplorer
adb shell pm check-permission \
  android.permission.EXECUTE_APP_FUNCTIONS \
  io.github.ole.appfunctionexplorer
```

If `service check app_function` reports the service missing, that is a product/release-configuration blocker requiring phase-specific AOSP flag research. Do not attempt to repair a fixed read-only release flag from application code or runtime `device_config`.

## Test Stack

### JVM Tests

| Tool | Version | Coverage |
|------|---------|----------|
| JUnit 4 | 4.13.2 | Schema classification, scalar parsing, enum handling, unsupported-schema detection, confirmation snapshots, result formatting, sanitizer |
| Robolectric | 4.16.1 | ViewModel/repository behavior requiring Android types without claiming system-service E2E |
| Coroutines Test | 1.10.2 | Cancellation, stale discovery, and exactly-once confirmation/execution state transitions |
| Room Testing | 2.8.4 | In-memory DAO behavior and migrations for sanitized history |
| Compose UI Test | 1.11.4 | Generated field semantics, required/error state, confirmation gating, keyboard/focus, unsupported-schema warnings |

### API-36 Instrumented Tests

Run against an Android 16/API 36 emulator or device with both independent APKs installed:

1. Verify the Explorer holds `EXECUTE_APP_FUNCTIONS`.
2. Verify package visibility with `PackageManager.canPackageQuery`.
3. Discover Functions Todo through `searchAppFunctions`.
4. Assert its six functions appear with expected metadata without linking Todo DTO classes.
5. Re-check enabled state.
6. Build parameters through generic `AppFunctionData`.
7. Execute a harmless fixture call and a controlled typed-failure call.
8. Verify the Todo UI/database-visible result through the provider's public verification surface.
9. Reopen Explorer and verify sanitized history persisted while raw argument/result content did not.

Keep a final human confirmation test separate from automated execution: production code must not expose an instrumentation-only bypass that could accidentally ship.

### AOSP Build and Image Tests

| Tool/Command | Purpose |
|--------------|---------|
| `m FunctionsExplorer` | Resolve the Soong import, sign it, and install its required XML |
| Full product image build | Catch partition/permission allowlist failures that a module-only build cannot |
| `adb shell service check app_function` | Verify the API-36 system service exists |
| `adb shell dumpsys package <package>` | Verify privileged installation path and granted permissions |
| `adb shell pm check-permission ...` | Make authorization explicit in test output |
| `adb shell cmd app_function list-app-functions` | Independent platform diagnostic for indexed providers; not a substitute for Explorer discovery |
| Installed UI/UAT | Verify confirmation, structured result/error display, and durable sanitized history |

## Alternatives Considered

| Recommended | Alternative | Why Not for v2 / When Alternative Fits |
|-------------|-------------|-----------------------------------------|
| Jetpack AppFunctions `alpha10` caller APIs | Direct API-36 platform manager + hand-written AppSearch queries | Platform API 36 has execution/state methods but expects discovery from AppSearch; recreating Jetpack's metadata joins and schema conversion is fragile and couples Explorer to internal document schemas |
| Gradle-built APK + `android_app_import` | AOSP source `android_app` | Use source `android_app` only in a controlled tree that already imports the exact AndroidX, Compose, Room, Kotlin, KSP, and AppFunctions versions |
| Product partition for both app and XML | System/system_ext partition | Any partition works if both artifacts match; product is the reusable OEM/product customization boundary |
| Scoped `<queries>` service intent | `QUERY_ALL_PACKAGES` | Broad visibility is unnecessary for standard service-backed providers; use only for an explicitly justified product exception |
| Room 2.8.4 | Flat JSON/file history | Room gives atomic writes, migrations, query order, bounded cleanup, and testable schema |
| Explicit factories | Hilt | Add Hilt only if dependency construction becomes meaningfully complex |

## What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| API-37-only platform `searchAppFunctions`, `getAppFunctionStates`, or observers in the API-36 path | They are not part of the Android 16 runtime contract | Jetpack alpha10 search plus API-36-compatible execute/state wrappers |
| `EXECUTE_APP_FUNCTIONS_TRUSTED`, `EXECUTE_APP_FUNCTIONS_SYSTEM`, or `DISCOVER_APP_FUNCTIONS` in Android 16 integration XML | These reflect later/evolving permission models, not the tagged Android 16 baseline | `EXECUTE_APP_FUNCTIONS` with privileged placement and same-partition allowlist |
| Provider compiler/service artifacts in Explorer | Explorer is a caller and must remain independent | Only `androidx.appfunctions:appfunctions` |
| Todo provider implementation/DTO dependency | Would fake genericity and hide metadata-rendering defects | `AppFunctionMetadata`, `AppFunctionData`, and installed E2E fixture |
| Material Icons Extended | Material 3 no longer recommends it and it increases build cost | Small checked-in Vector Drawable Material Symbols |
| Raw history payload persistence | Arbitrary provider data may contain secrets, URIs, or executable parcelables | Schema-aware summaries sanitized before Room insertion |
| Runtime permission request UI | `EXECUTE_APP_FUNCTIONS` is not a user-grantable dangerous permission | Fail closed with an integration diagnostic if the privileged grant is missing |
| Platform `sharedUserId` | Unnecessary and expands privilege coupling | Normal unique app UID |
| Direct edits to platform-wide privapp allowlists | Makes reuse and ownership unclear | Dedicated product permission XML |

## Version Compatibility

| Component | Compatible With | Constraint |
|-----------|-----------------|------------|
| AppFunctions `1.0.0-alpha10` | Android 16/API 36 runtime; compile SDK 37 | AAR metadata declares `minCompileSdk=37`; API is experimental and must be pinned |
| AGP 9.3.0 | Gradle 9.5.0; JDK 17; maximum supported API 37 | Keep wrapper and CI JDK aligned |
| Explorer target/min 36 | Android 16 | Do not raise target/min merely because compile SDK is 37 |
| Room 2.8.4 | Kotlin 2.x + KSP | Export schemas and test migrations |
| Product privileged app | Same-partition privapp XML | `/product/priv-app` requires `/product/etc/permissions` allowlist |
| Android 16 permission model | `EXECUTE_APP_FUNCTIONS` internal/privileged | Re-verify when moving to Android 17/API 37; do not carry the grant set forward blindly |
| Prebuilt APK import | AOSP Soong `android_app_import` | Prefer product signing during Soong build; APK contents remain Gradle-produced |

## Confidence Assessment

| Area | Confidence | Basis |
|------|------------|-------|
| API 36 vs 37 split | HIGH | Tagged Android 16 framework source, current official API reference, Jetpack alpha10 reference/release notes, and inspected alpha10 AAR metadata agree |
| Android 16 permission | HIGH | `android-security-16.0.0_r7` framework manifest and system-service caller validator directly inspected |
| Package visibility | HIGH | Tagged API-36 manager documentation plus Jetpack search contract; scoped query recommendation follows Android manifest visibility mechanics |
| AOSP module/partition integration | HIGH | Official Soong tests/examples and AOSP privileged-permission documentation show the exact module properties and same-partition rule |
| Library versions | HIGH | Official AndroidX/AGP release pages and the repository's already validated version catalog agree |
| Feature-flag enablement across arbitrary products | MEDIUM | Tagged source proves the fixed flag and conditional service startup; each product release configuration must be verified separately |

## Sources

- Context7 `/websites/developer_android` — App Functions manager/search/execute contracts and current AndroidX releases.
- Android 16 r7 `AppFunctionManager.java` — API-36 discovery is AppSearch-backed; execute and enabled-state methods: https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/java/android/app/appfunctions/AppFunctionManager.java
- Android 16 r7 platform manifest — exact `EXECUTE_APP_FUNCTIONS` protection level: https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/res/AndroidManifest.xml
- Android 16 r7 App Functions service — caller validation and service behavior: https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/services/appfunctions/
- Android 16 r7 App Functions flag — fixed read-only feature gate: https://android.googlesource.com/platform/frameworks/base/+/android-security-16.0.0_r7/core/java/android/app/appfunctions/flags/flags.aconfig
- Jetpack AppFunctions release notes — alpha10 date and search API: https://developer.android.com/jetpack/androidx/releases/appfunctions
- Jetpack `AppFunctionManager` reference — coroutine caller surface and API support: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager
- Platform `AppFunctionManager` reference — current API-level annotations, including API-37 additions: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager
- App Functions overview — caller/provider model: https://developer.android.com/ai/appfunctions
- AGP 9.3 compatibility — Gradle 9.5, JDK 17, API 37: https://developer.android.com/build/releases/agp-9-3-0-release-notes
- Room 2.8.4: https://developer.android.com/jetpack/androidx/releases/room
- Lifecycle 2.11.0: https://developer.android.com/jetpack/androidx/releases/lifecycle
- Activity 1.13.0: https://developer.android.com/jetpack/androidx/releases/activity
- Compose Foundation 1.11.4: https://developer.android.com/jetpack/androidx/releases/compose-foundation
- Material 3 1.4.0 and icon guidance: https://developer.android.com/jetpack/androidx/releases/compose-material3
- AOSP privileged permission allowlists — same-partition rule and enforcement: https://source.android.com/docs/core/permissions/perms-allowlist
- AOSP product partition — `product_specific: true`: https://source.android.com/docs/core/architecture/partitions/product-partitions
- Soong `android_app_import` tests — `certificate`, `privileged`, and install behavior: https://android.googlesource.com/platform/build/soong/+/master/java/app_import_test.go
- AOSP same-partition `android_app` + `prebuilt_etc` examples: https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-12.1.0_r2/tests/privapp-permissions/Android.bp

---
*Stack research for: v2 App Functions Explorer and generic AOSP 16 integration*
*Researched: 2026-07-23*
