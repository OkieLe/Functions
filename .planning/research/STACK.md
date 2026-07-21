# Stack Research

**Domain:** Android 16+ App Functions provider and local Todo application
**Researched:** 2026-07-20
**Confidence:** HIGH

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Android SDK | compile 37, target/min 36 | Android 16 runtime floor with the current App Functions build surface | App Functions alpha10 and Lifecycle 2.11 require compile SDK 37; target/min remain 36 so the product contract stays Android 16+ |
| Kotlin | AGP 9.3 built-in Kotlin | Application language | App Functions' type-safe provider API, coroutines, KSP generation, Compose, and Room are Kotlin-first |
| Android Gradle Plugin | 9.3.0 | Android build system | Current stable release; supports API 37, Gradle 9.5, and JDK 17 while retaining API 36 support |
| Gradle | 9.5.0 | Build runtime | Required/default Gradle version for AGP 9.3 |
| JDK | 17 | Build JVM | Supported JDK baseline for AGP 9.3 |
| Jetpack AppFunctions | 1.0.0-alpha10 | Typed App Function declaration, metadata generation, service bridge, and testing | Current official release; includes `@AppFunctionServiceEntryPoint`, KDoc/instruction metadata, search APIs, typed exceptions, and KSP generation |
| Jetpack Compose + Material 3 | Compose 1.11.4 / Material 3 1.4.0 | Interactive Todo and diagnostics UI | Current stable Android UI toolkit and Material component layer |
| Room | 2.8.4 | Persist Todos and invocation history | Mature stable local persistence with coroutine/Flow support; sufficient for this Android-only app |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10 | Provider annotations, service APIs, and runtime bridge | Alpha10 publishes the provider APIs in the main artifact; there is no separate `appfunctions-service` artifact |
| `androidx.appfunctions:appfunctions-compiler` | 1.0.0-alpha10 | KSP metadata/service generation | Required in `ksp` and `kspTest` configurations |
| `androidx.appfunctions:appfunctions-testing` | 1.0.0-alpha10 | Local/Robolectric discovery and execution tests | Validate metadata and typed invocation without a device |
| AndroidX Lifecycle/ViewModel | current stable compatible with AGP 9.3 | UI state and lifecycle | Expose repository `Flow`s to Compose |
| Kotlin coroutines | version selected by current Android toolchain | Async database work and cancellation | App Functions should be `suspend` and move storage work off the main thread |
| KSP | version compatible with the selected Kotlin/AGP toolchain | Symbol processing | App Functions and Room code generation |

### Development Tools

| Tool | Purpose | Notes |
|------|---------|-------|
| Android Studio compatible with AGP 9.3 | IDE, emulator, profiler, device tests | Use an Android 16/API 36 system image for acceptance testing |
| `adb shell cmd app_function` | Inspect installed App Function metadata and exercise platform tooling | Include `list-app-functions` verification in UAT |
| Robolectric + JUnit | Fast local integration tests | Use `AppFunctionTestRule`; real system tests remain the final authority |
| Android instrumented tests | Verify installed metadata, persistence, and UI behavior | Run on API 36 emulator/device |

## Installation

Use a Gradle version catalog. The App Functions core dependencies are:

```kotlin
dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha10")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha10")

    testImplementation("androidx.appfunctions:appfunctions-testing:1.0.0-alpha10")
    kspTest("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha10")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
}

ksp {
    arg("appfunctions:aggregateAppFunctions", "true")
}
```

Resolve the Compose BOM, Lifecycle, Activity, KSP, and test versions together when scaffolding so the generated project uses a verified compatible set.

## Alternatives Considered

| Recommended | Alternative | When to Use Alternative |
|-------------|-------------|-------------------------|
| Room 2.8.4 | Room 3.0.0 | Prefer Room 3 only if Kotlin Multiplatform is a real requirement; it adds no value to this Android-only verifier |
| Generated service with `@AppFunctionServiceEntryPoint` | Raw platform `AppFunctionService` | Use raw APIs only when testing platform internals or behavior not exposed by Jetpack |
| Service-backed global functions | Runtime-registered functions | Use runtime registration only for lifecycle-bound/activity-specific behavior; Todo operations must remain callable while the UI is closed |
| Simple constructor/factory wiring | Hilt | Add Hilt if dependency construction becomes complex; a small app can avoid its setup overhead |

## What NOT to Use

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| AppFunctions `alpha09` examples copied verbatim | The current `alpha10` release changed the provider entry-point API and package locations | Follow `alpha10` API reference and release notes |
| In-memory Todo storage | Agent calls may wake the process while the UI is closed, and verification must survive restarts | Room-backed repository |
| Activity-scoped runtime functions | They disappear with activity lifecycle and require an activity ID | Service-backed globally scoped App Functions |
| Java date/time objects in App Function DTOs | AppFunctionSerializable supports a constrained type set and custom Parcelable compatibility is risky | ISO `YYYY-MM-DD` strings at the boundary, parsed to `LocalDate` internally |
| Storage work on the main thread | App Functions execute on the main thread by default | `suspend` functions plus `Dispatchers.IO`/Room suspend APIs |

## Stack Patterns by Variant

**For App Function boundary DTOs:**
- Use `@AppFunctionSerializable` public data classes containing supported primitives, strings, lists, and nested serializable types.
- Represent due dates as validated ISO strings and IDs as opaque strings.

**For domain and persistence code:**
- Use `LocalDate`, stable generated IDs, Room entities/DAOs, and repository methods.
- Map between transport DTOs, domain models, and Room entities at explicit boundaries.

## Version Compatibility

| Package A | Compatible With | Notes |
|-----------|-----------------|-------|
| AppFunctions 1.0.0-alpha10 | compileSdk 37 and KSP | Published AAR metadata requires compile SDK 37; experimental preview APIs can change before stable |
| AGP 9.3.0 | Gradle 9.5.0, JDK 17 | Official AGP 9.3 compatibility matrix |
| Compose 1.11.4 / Material 3 1.4.0 | Current stable Android toolchain | Prefer the stable Compose BOM selected at scaffolding time |
| Room 2.8.4 | KSP | Stable Android-only persistence choice |

## Sources

- Context7 `/websites/developer_android` — App Functions platform discovery/execution and provider setup
- https://developer.android.com/jetpack/androidx/releases/appfunctions — current App Functions versions and breaking alpha10 changes
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint — generated service and manifest contract
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable — supported transport types and optional-field caveats
- https://developer.android.com/ai/appfunctions/add-appfunctions — integration, security, and adb verification guidance
- https://developer.android.com/build/releases/agp-9-3-0-release-notes — build tool compatibility
- https://developer.android.com/jetpack/androidx/releases/compose — current Compose versions
- https://developer.android.com/jetpack/androidx/releases/room — Room 2.8.4 status

---
*Stack research for: Android 16+ App Functions Todo provider*
*Researched: 2026-07-20*
