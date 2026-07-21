<!-- GSD:project-start source:PROJECT.md -->

## Project

**Functions Todo**

Functions Todo is a native Android 16+ Todo application designed to verify end-to-end integration with Android's standard App Functions API. A separate AI Agent application discovers and invokes the app's functions, while a fully interactive Todo UI makes each mutation and its persisted result immediately visible to a human verifier.

The app exposes structured Todo operations, stable item identifiers, deterministic queries, structured results and errors, and a persistent invocation history for diagnosing Agent-driven calls.

**Core Value:** An external AI Agent can reliably discover and invoke every advertised Todo function, and a human can clearly verify the resulting behavior in the app.

### Constraints

- **Platform**: Android 16+ — required for the standard App Functions API being verified.
- **Storage**: Todo state and invocation history must persist locally — verification must survive closing and reopening the app.
- **Identity**: Existing Todo mutations accept only opaque stable IDs — avoids ambiguity and decouples callers from storage internals.
- **Date semantics**: Due dates are calendar dates only — keeps the verification contract deterministic and avoids time-zone edge cases.
- **Integration boundary**: This repository implements the provider Todo app, not the external Agent — keeps v1 focused on the App Functions surface.

<!-- GSD:project-end -->

<!-- GSD:stack-start source:research/STACK.md -->

## Technology Stack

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

- Use `@AppFunctionSerializable` public data classes containing supported primitives, strings, lists, and nested serializable types.
- Represent due dates as validated ISO strings and IDs as opaque strings.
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

<!-- GSD:stack-end -->

<!-- GSD:conventions-start source:CONVENTIONS.md -->

## Conventions

Conventions not yet established. Will populate as patterns emerge during development.
<!-- GSD:conventions-end -->

<!-- GSD:architecture-start source:ARCHITECTURE.md -->

## Architecture

Architecture not yet mapped. Follow existing patterns found in the codebase.
<!-- GSD:architecture-end -->

<!-- GSD:skills-start source:skills/ -->

## Project Skills

No project skills found. Add skills to any of: `.claude/skills/`, `.agents/skills/`, `.cursor/skills/`, `.github/skills/`, or `.codex/skills/` with a `SKILL.md` index file.
<!-- GSD:skills-end -->

<!-- GSD:workflow-start source:GSD defaults -->

## GSD Workflow Enforcement

Before using Edit, Write, or other file-changing tools, start work through a GSD command so planning artifacts and execution context stay in sync.

Use these entry points:

- `/gsd-quick` for small fixes, doc updates, and ad-hoc tasks
- `/gsd-debug` for investigation and bug fixing
- `/gsd-execute-phase` for planned phase work

Do not make direct repo edits outside a GSD workflow unless the user explicitly asks to bypass it.
<!-- GSD:workflow-end -->

<!-- GSD:profile-start -->

## Developer Profile

> Profile not yet configured. Run `/gsd-profile-user` to generate your developer profile.
> This section is managed by `generate-claude-profile` -- do not edit manually.
<!-- GSD:profile-end -->
