# Phase 6: Authorized Explorer Foundation - Research

**Researched:** 2026-07-23
**Domain:** Android 16 App Functions caller, privileged AOSP product integration, readiness diagnostics, and cross-package smoke verification
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### App Identity and Module Boundary
- **D-01:** The launcher and app-bar name is **App Functions Explorer**.
- **D-02:** The application ID and package namespace is **`io.github.ole.funcexplorer`**.
- **D-03:** The independent Gradle application module is named **`:explorer`** and must not depend on the existing `:app` provider module.
- **D-04:** The Explorer has a distinct developer-tool identity with its own icon and color accent while following the repository's established Material conventions.

### AOSP Bundle Format
- **D-05:** Platform developers consume one drop-in bundle and inherit one supplied product make fragment; a branch-sensitive Git patch series is not the primary delivery path.
- **D-06:** The bundle lives at **`aosp/packages/apps/funcexplorer/`**.
- **D-07:** A dedicated Gradle task builds an unsigned release APK and stages it into the bundle's expected `prebuilt/` path. The staged APK is generated and remains untracked.
- **D-08:** Both the privileged APK and its permission allowlist target **`/product`** and use the same-partition integration contract.

### Visibility and Authorization Policy
- **D-09:** The default manifest uses a scoped package-visibility query for packages exposing `android.app.appfunctions.AppFunctionService`; it does not request `QUERY_ALL_PACKAGES`.
- **D-10:** If scoped visibility is insufficient on a product, the Explorer fails closed with actionable diagnostics. Broader visibility requires an explicit product-owner policy decision and is never enabled automatically.
- **D-11:** For generic AOSP developer images, the staged release APK is unsigned and `android_app_import` uses the AOSP platform certificate. Production product owners must substitute their approved signing policy.
- **D-12:** Missing App Functions support, execution permission, or package visibility produces a launchable blocked diagnostics state. No discovery or execution route is exposed until prerequisites pass.

### Diagnostics and Smoke Path
- **D-13:** The Phase 6 landing screen is an always-visible readiness dashboard rather than a hidden or failure-only diagnostic surface.
- **D-14:** Diagnostic cards expose exact, copyable evidence: package identity, App Functions support, permission name and grant state, package-query result, API/build identity, and actionable remediation.
- **D-15:** Cross-package smoke proof uses a dedicated verification-only provider with a harmless zero-argument App Function and deterministic result. It must not depend on Functions Todo.
- **D-16:** Running the smoke function requires a fixed review of target, function, and expected harmless behavior followed by one explicit authorization for one call. The dashboard reports stage-by-stage discovery, readiness, dispatch, and result pass/fail.

### the agent's Discretion
- Exact Explorer icon artwork, accent color, typography details, and diagnostic-card composition within the distinct developer-tool identity.
- Internal class/package structure and gateway seams, provided preview App Functions APIs remain isolated from presentation code.
- Exact Soong module names, product fragment filename, staged APK filename, and verification-only provider identifiers, provided the locked paths and package identity remain stable.
- The precise copy format and copy affordance used for diagnostic evidence.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within the Phase 6 scope. Catalog browsing belongs to Phase 7, schema-driven inputs to Phase 8, general confirmation/execution to Phase 9, durable history to Phase 10, and Functions Todo interoperability proof to Phase 11.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| AOSP-01 | A platform developer can build the Explorer as an independent app that has no code dependency on Functions Todo. | Use a standalone `:explorer` Android application, verify its Gradle dependency graph, and isolate all preview caller APIs behind an Explorer-owned gateway. [VERIFIED: `.planning/REQUIREMENTS.md`; `settings.gradle.kts`; `gradle/libs.versions.toml`] |
| AOSP-02 | A platform developer can add the Explorer to a generic AOSP 16 product using the supplied prebuilt-app, permission-allowlist, and product-package integration files. | Use an unsigned Gradle release APK, `android_app_import`, a `/product/etc/permissions` `prebuilt_etc`, and one inherited product fragment. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist] |
| AOSP-03 | A platform developer can inspect in-app diagnostics for App Functions availability, execution permission, and package-visibility failures. | Model availability, privilege grant, service-query visibility, and targeted App Functions discovery as separate fail-closed probes with copyable evidence. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| AOSP-04 | A platform developer can prove cross-package discovery and execution through an Explorer smoke test on a clean Android 16 image. | Include an independent verification provider, targeted metadata search, enabled-state check, one-shot authorization, deterministic execution result, and an installed-image evidence script. [CITED: https://developer.android.com/ai/appfunctions/add-appfunctions] |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Target Android 16 and newer; keep the product runtime floor at API 36. [VERIFIED: `AGENTS.md`]
- Do not implement the external AI Agent. The Explorer is a human-operated developer caller and remains within the repository's local verification boundary. [VERIFIED: `AGENTS.md`; `.planning/PROJECT.md`]
- Continue using the repository's centralized version catalog, root plugin aliases, Material conventions, and existing JDK/Gradle/SDK baseline. [VERIFIED: `AGENTS.md`; `gradle/libs.versions.toml`; `build.gradle.kts`]
- Preserve the provider app and its local persistence, stable-ID, and calendar-date contracts; Phase 6 must not couple to or alter them. [VERIFIED: `AGENTS.md`; `06-CONTEXT.md`]
- Follow GSD workflow enforcement for repo edits. This research was started by the Phase 6 planning workflow and only writes its canonical research artifact. [VERIFIED: `AGENTS.md`]
- No project-defined skills were found under `.codex/skills/`, `.agents/skills/`, or `.claude/skills/`. [VERIFIED: filesystem inspection]

## Summary

Phase 6 should be planned as four independently verifiable slices: the `:explorer` application shell, a readiness gateway/dashboard, a verification-only cross-package provider and one-shot smoke state machine, and the AOSP `/product` integration bundle. The Explorer should call `androidx.appfunctions.AppFunctionManager` from AppFunctions `1.0.0-alpha10`; its suspend `searchAppFunctions`, cross-package `isAppFunctionEnabled`, and `executeAppFunction` APIs provide the Android 16-compatible caller surface while keeping API-37-only platform discovery APIs out of production code. `AppFunctionManager.getInstance(context)` may return `null`, so API level alone is not a valid readiness signal. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [VERIFIED: local alpha10 AAR inspection]

Authorization and visibility are separate gates. `EXECUTE_APP_FUNCTIONS` is an `internal|privileged|knownSigner` permission; for the locked generic AOSP path the Explorer must be a `/product/priv-app`, request the permission in its manifest, and have that exact permission granted by an allowlist installed on `/product`. Package visibility still limits cross-package discovery, so the manifest also needs a scoped `<queries><intent>` matching the App Function service action. Neither platform signing nor privileged placement alone proves the grant, and neither the grant nor an empty search result proves package visibility. [CITED: https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS] [CITED: https://source.android.com/docs/core/permissions/perms-allowlist] [CITED: https://developer.android.com/training/package-visibility/declaring]

The acceptance authority is a clean Android 16 system image, not Gradle tests. The installed gate must prove final image paths, permission state, service availability, scoped visibility, indexed metadata, enabled state, closed-provider cross-package dispatch, and the exact deterministic result. The current workspace has the Android Gradle toolchain and SDK platforms but no AOSP checkout/build commands and no usable ADB daemon inside the sandbox, so the planner must include portable validation scripts plus a human/product-builder checkpoint for the selected AOSP product. [VERIFIED: environment audit]

**Primary recommendation:** Build a narrow fail-closed vertical slice that can only execute one fixed harmless fixture function after all independent readiness probes pass and one authorization token is consumed; do not begin the general catalog or invocation architecture in this phase.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Explorer launcher and readiness dashboard | Browser / Client (Android app UI) | — | Compose owns presentation and copy affordances; it consumes immutable readiness state and does not call preview APIs directly. [VERIFIED: locked D-13/D-14] |
| App Functions availability/search/enabled/execution adapter | API / Backend (Android platform gateway) | Browser / Client | The Android system service and Jetpack wrapper own discovery and dispatch; UI receives normalized domain results. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Permission-grant diagnostics | API / Backend (PackageManager/platform) | CDN / Static (AOSP XML) | Runtime code observes the grant; the system image allowlist creates it. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist] |
| Package visibility | API / Backend (PackageManager) | CDN / Static (manifest) | `PackageManager` enforces visibility based on the installed manifest `<queries>` declaration. [CITED: https://developer.android.com/training/package-visibility/declaring] |
| Privileged APK and allowlist placement | CDN / Static (AOSP product image) | API / Backend (PackageManager at boot) | Soong/product configuration installs both assets on `/product`; PackageManager enforces the permission at boot. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist] |
| Verification-only smoke function | API / Backend (independent provider APK) | CDN / Static (product inclusion) | A separate package owns and serves the function; the developer image includes it as a fixture. [VERIFIED: locked D-15] |
| One-call review and authorization | Browser / Client (state machine) | API / Backend (gateway dispatch) | UI owns explicit human authorization; the gateway accepts only the frozen fixed smoke request and dispatches once. [VERIFIED: locked D-16] |

## Standard Stack

### Core

| Library / Tool | Version | Purpose | Why Standard |
|----------------|---------|---------|--------------|
| Android SDK | compile 37; target/min 36 | Android 16 runtime with alpha10 compile surface | The alpha10 AAR declares `minCompileSdk=37`, while its manager supports SDK 36; this preserves the Android 16 product contract. [VERIFIED: local alpha10 AAR metadata] [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Android Gradle Plugin | 9.3.0 | Build `:explorer` and the smoke provider | Already pinned and validated by the project; no new build system is needed. [VERIFIED: `gradle/libs.versions.toml`] |
| Gradle | 9.5.0 | Repository build and staging task | Already pinned by the wrapper. [VERIFIED: `gradle/wrapper/gradle-wrapper.properties`] |
| JDK | 17 | Build JVM | Matches the existing project baseline and is available locally. [VERIFIED: `AGENTS.md`; environment audit] |
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10, published 2026-07-01 | Client manager plus verification provider annotations/service API | Alpha10 added the current `AppFunctionServiceEntryPoint` shape and `searchAppFunctions`; local AAR inspection confirms the caller signatures used here. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] [VERIFIED: local alpha10 AAR inspection] |
| `androidx.appfunctions:appfunctions-compiler` | 1.0.0-alpha10, published 2026-07-01 | KSP generation for the smoke provider only | Required for the generated provider inventory/service metadata; the Explorer caller module does not need KSP for client calls. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Jetpack Compose / Material 3 | Compose 1.11.4 / Material 3 1.4.0 | Always-visible readiness and smoke dashboard | Reuses the repository's established UI stack and conventions. [VERIFIED: `gradle/libs.versions.toml`; locked D-04] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| AndroidX Lifecycle/ViewModel | 2.11.0 | Lifecycle-safe readiness refresh and screen state | Use for immutable dashboard state and configuration survival; never retain an armed authorization as automatically executable state. [VERIFIED: `gradle/libs.versions.toml`] |
| Kotlin coroutines | 1.10.2 | Suspend platform calls and one-shot dispatch state | Use inside the gateway/repository and ViewModel scopes; alpha10 manager calls are suspend functions. [VERIFIED: `gradle/libs.versions.toml`; local alpha10 AAR inspection] |
| JUnit 4 | 4.13.2 | Fast gateway/state/bundle contract tests | Reuse existing test infrastructure. [VERIFIED: `gradle/libs.versions.toml`] |
| Robolectric | 4.16.1 | PackageManager/manifest/dashboard integration tests | Use for deterministic host tests, never as installed-system authorization proof. [VERIFIED: `gradle/libs.versions.toml`] |
| AndroidX instrumented/Compose test | existing catalog versions | Dashboard semantics and on-device app-local checks | Use for UI/accessibility and process/configuration behavior; reserve platform grant/discovery claims for the installed script. [VERIFIED: `app/build.gradle.kts`] |
| Soong `android_app_import` + `prebuilt_etc` | selected Android 16 AOSP branch | Image integration | Import Gradle-built unsigned APKs and install the permission XML without rebuilding Maven/KSP dependencies in AOSP. [CITED: https://android.googlesource.com/platform/build/soong/+/refs/heads/main/java/app_import.go] [CITED: https://android.googlesource.com/platform/build/soong/+/refs/heads/main/etc/prebuilt_etc.go] |

### Alternatives Considered

Locked decisions remove most alternatives. The planner should not reopen them.

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Scoped App Function service `<queries>` | `QUERY_ALL_PACKAGES` | Broader visibility violates D-09/D-10 and is not an automatic fallback. [VERIFIED: locked D-09/D-10] |
| Gradle-built prebuilt imported by Soong | Recreate the AndroidX/KSP build inside AOSP | This would duplicate the dependency graph and make the bundle branch-sensitive, contrary to D-05/D-07. [VERIFIED: locked D-05/D-07] |
| Privileged `/product` allowlist path | Known-signer product overlay | The permission supports known signers, but the locked generic developer-image path is privileged same-partition integration. Do not plan the alternative. [CITED: https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS] [VERIFIED: locked D-08/D-11] |
| Dedicated fixture provider | Functions Todo or a same-package function | Either would fail the independence or cross-package proof required by D-15/AOSP-04. [VERIFIED: locked D-15; `.planning/REQUIREMENTS.md`] |

**Gradle dependencies:**

```kotlin
// explorer/build.gradle.kts
implementation(libs.appfunctions)

// explorer-smoke-provider/build.gradle.kts
implementation(libs.appfunctions)
ksp(libs.appfunctions.compiler)
```

The phase introduces no new third-party packages; all dependencies are already pinned in `gradle/libs.versions.toml`. A package-legitimacy audit is therefore not triggered. [VERIFIED: codebase inspection]

## Package Legitimacy Audit

The GSD legitimacy seam supports npm, PyPI, and crates.io, not Google Maven. No new package name is proposed in this phase: the two AndroidX artifacts below are already resolved by the repository and are documented by the official AndroidX release page. [VERIFIED: `gradle/libs.versions.toml`; local Gradle cache] [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]

| Package | Registry | Official Source | Local Artifact | Verdict | Disposition |
|---------|----------|-----------------|----------------|---------|-------------|
| `androidx.appfunctions:appfunctions` | Google Maven | AndroidX release notes | alpha10 AAR present and inspected | Authoritative existing dependency | Approved |
| `androidx.appfunctions:appfunctions-compiler` | Google Maven | AndroidX release notes | alpha10 compiler JAR present | Authoritative existing dependency | Approved for the fixture KSP configuration |

**Packages removed due to a SLOP verdict:** none.
**Packages flagged as suspicious:** none.
**New registry installations requiring a planner checkpoint:** none.

## Architecture Patterns

### System Architecture Diagram

```text
Launcher
  |
  v
ReadinessDashboard (always visible)
  |
  v
ReadinessViewModel
  |
  v
ReadinessRepository ------------------------------+
  |                                               |
  +--> AppFunctionGateway                         +--> AndroidIdentityGateway
  |      |                                             |
  |      +--> AppFunctionManager.getInstance           +--> SDK/build/package identity
  |      +--> targeted search / enabled state           +--> permission grant check
  |      +--> one fixed execute call                    +--> service query / canPackageQuery
  |
  v
ReadinessSnapshot
  |
  +-- unavailable / permission denied / visibility blocked --> blocked diagnostics only
  |
  +-- ready --> fixed SmokeReview
                  |
                  v
             one explicit authorization token
                  |
                  v
             dispatch exactly once
                  |
                  v
    independent smoke-provider APK
                  |
                  v
          constant deterministic result

Build boundary:

Gradle :explorer + :explorer-smoke-provider
  |
  v
stageAospPrebuilts (unsigned, generated, untracked)
  |
  v
aosp/packages/apps/funcexplorer/prebuilt/
  |
  v
Android.bp + permission XML + one product .mk
  |
  v
/product/priv-app Explorer
/product/app smoke provider
/product/etc/permissions Explorer allowlist
```

The critical boundary is that UI code depends on Explorer-owned models/interfaces, while only `AppFunctionGateway` imports preview App Functions client classes. [VERIFIED: locked agent discretion; alpha10 API is experimental per official overview] [CITED: https://developer.android.com/ai/appfunctions]

### Recommended Project Structure

```text
explorer/
├── build.gradle.kts
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/io/github/ole/funcexplorer/
    │   │   ├── MainActivity.kt
    │   │   ├── platform/
    │   │   │   ├── AppFunctionGateway.kt
    │   │   │   ├── AndroidIdentityGateway.kt
    │   │   │   └── ReadinessRepository.kt
    │   │   ├── readiness/
    │   │   │   ├── ReadinessModels.kt
    │   │   │   ├── ReadinessViewModel.kt
    │   │   │   └── ReadinessScreen.kt
    │   │   └── smoke/
    │   │       ├── SmokeContract.kt
    │   │       └── SmokeStateMachine.kt
    │   └── res/
    ├── test/
    └── androidTest/
explorer-smoke-provider/
├── build.gradle.kts
└── src/
    ├── main/java/.../SmokeAppFunctionService.kt
    └── test/java/.../SmokeProviderContractTest.kt
aosp/packages/apps/funcexplorer/
├── Android.bp
├── funcexplorer-product.mk
├── README.md
├── permissions/privapp-permissions-funcexplorer.xml
└── prebuilt/                 # generated APKs ignored; optional tracked README only
scripts/
├── validate-phase6-aosp-bundle.sh
└── verify-installed-phase6.sh
```

The fixture module name and identifiers are recommendations within the agent's discretion; the fixed Explorer module/package and bundle path are locked. [VERIFIED: locked D-02/D-03/D-06 and agent discretion]

### Component Responsibilities

| Component | Owns | Must Not Own |
|-----------|------|--------------|
| `AppFunctionGateway` | Alpha10 manager creation, targeted search, enabled check, fixed smoke execution, typed gateway errors | Compose state, remediation copy, Todo knowledge |
| `AndroidIdentityGateway` | SDK/build/package evidence, installed permission state, service intent query, known-fixture visibility probe | App Function metadata parsing or dispatch |
| `ReadinessRepository` | Ordered probe orchestration and immutable `ReadinessSnapshot` | Navigation or direct rendering |
| `ReadinessViewModel` | Refresh lifecycle, screen state, smoke state-machine coordination | Platform/PackageManager calls |
| `ReadinessScreen` | Always-visible cards, copy affordances, blocked/ready actions, stage evidence | Preview API imports or arbitrary targets |
| `SmokeStateMachine` | Frozen review, ephemeral authorization token, exactly-once dispatch transition | General invocation/history behavior |
| `explorer-smoke-provider` | One zero-argument deterministic global function | Todo imports, persistence, network, user data, Explorer dependency |
| `stageAospPrebuilts` | Reproducible unsigned release assembly and stable staging names | Signing or manual product edits |
| AOSP bundle | Soong imports, permission XML, product inclusion, integration documentation | Maven/KSP compilation or product-specific patches |
| Installed verifier | Image paths, grant, visibility, index, dispatch/result evidence | Replacing the human review/authorization contract |

### Pattern 1: Explicit Readiness Pipeline

**What:** Run probes in dependency order, retain each result, and never collapse failures into an empty catalog:

1. Capture package/API/build identity.
2. Resolve `AppFunctionManager.getInstance`; `null` means unsupported.
3. Check `EXECUTE_APP_FUNCTIONS` grant.
4. Query services matching `android.app.appfunctions.AppFunctionService`.
5. Check visibility of the known installed smoke provider.
6. Perform a targeted metadata search for only the smoke function.
7. Check the target function's enabled state.
8. Expose the review action only when all gates pass.

`AppFunctionManager.getInstance` can return `null`, and cross-package search is conditioned on both permission and `PackageManager.canPackageQuery`. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]

**Why order matters:** Calling search before support and permission checks makes `unsupported`, `denied`, `filtered`, and `empty` failures observationally ambiguous. [VERIFIED: official API preconditions cross-checked with locked D-12/D-14]

### Pattern 2: Known-Fixture Visibility Probe

The scoped query should match the exact service action used by providers:

```xml
<!-- Source: Android package-visibility docs + repository provider manifest -->
<uses-permission android:name="android.permission.EXECUTE_APP_FUNCTIONS" />

<queries>
    <intent>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent>
</queries>
```

An intent query may declare exactly one action, and apps exposing a matching service become queryable. [CITED: https://developer.android.com/training/package-visibility/declaring] The existing provider manifest confirms this is the generated provider service action and that providers protect the service with `android.permission.BIND_APP_FUNCTION_SERVICE`. [VERIFIED: `app/src/main/AndroidManifest.xml`]

For diagnostics, use both `queryIntentServices(Intent(APP_FUNCTION_ACTION), MATCH_ALL)` and a target check for the known fixture. `PackageManager.canPackageQuery(source, target)` throws `NameNotFoundException` when either package is absent or not visible, so represent that result as `not found or filtered`, display the matching-service count/package names, and provide exact shell commands to disambiguate installation from filtering. Do not falsely label the exception as proof that the target is uninstalled. [CITED: https://developer.android.com/reference/android/content/pm/PackageManager#canPackageQuery(java.lang.String,java.lang.String)]

### Pattern 3: Alpha10 Gateway, Not API-37 Platform Search

```kotlin
// Source: official alpha10 API reference; signatures cross-checked with local AAR.
class AppFunctionGateway(context: Context) {
    private val manager = AppFunctionManager.getInstance(context)

    fun isSupported(): Boolean = manager != null

    suspend fun findSmokeFunction(): AppFunctionMetadata? {
        val appFunctionManager = checkNotNull(manager)
        val spec = AppFunctionSearchSpec(
            packageNames = setOf(SmokeContract.PACKAGE_NAME),
            functionNames = setOf(
                AppFunctionName(
                    SmokeContract.PACKAGE_NAME,
                    SmokeContract.FUNCTION_ID,
                ),
            ),
        )
        return appFunctionManager.searchAppFunctions(spec).singleOrNull()
    }

    suspend fun isSmokeEnabled(): Boolean =
        checkNotNull(manager).isAppFunctionEnabled(
            SmokeContract.PACKAGE_NAME,
            SmokeContract.FUNCTION_ID,
        )

    suspend fun executeSmoke(): ExecuteAppFunctionResponse =
        checkNotNull(manager).executeAppFunction(
            ExecuteAppFunctionRequest(
                targetPackageName = SmokeContract.PACKAGE_NAME,
                functionIdentifier = SmokeContract.FUNCTION_ID,
                functionParameters = AppFunctionData.EMPTY,
            ),
        )
}
```

Alpha10 exposes suspend `searchAppFunctions`, `isAppFunctionEnabled(packageName, functionId)`, and `executeAppFunction`; `AppFunctionData.EMPTY` is the correct zero-argument payload. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] [VERIFIED: local alpha10 AAR inspection]

The API-36 acceptance path must not call platform `android.app.appfunctions.AppFunctionManager.searchAppFunctions`, which is added at API 37 even though the platform class itself exists at API 36. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager#searchAppFunctions(android.app.appfunctions.AppFunctionSearchSpec,java.util.concurrent.Executor,android.os.OutcomeReceiver)]

### Pattern 4: Verification-Only Provider Contract

```kotlin
// Source: official alpha10 provider entry-point pattern; mirrors the repository's validated provider.
@AppFunctionServiceEntryPoint(
    serviceName = "ExplorerSmokeAppFunctionService",
    appFunctionXmlFileName = "explorer_smoke_app_functions",
)
abstract class BaseExplorerSmokeAppFunctionService : AppFunctionService() {
    @AppFunction
    @AppFunctionInstruction("Returns a constant marker without reading or changing device data.")
    fun proveCrossPackageExecution(): String = SmokeContract.EXPECTED_RESULT
}
```

Alpha10 requires annotated functions to live inside an `AppFunctionService` annotated with `AppFunctionServiceEntryPoint`; KSP generates the inventory and service bridge. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] The existing Todo provider proves this pattern compiles in the repository, but the smoke fixture must be a new independent package with no `:app` dependency. [VERIFIED: `BaseTodoAppFunctionService.kt`; locked D-15]

The contract should freeze three constants shared only by the Explorer and fixture test sources: fixture package, fully generated function identifier, and exact result marker. This deliberate fixture knowledge is permitted only for the Phase 6 smoke card and must not become the Phase 7 catalog implementation. [VERIFIED: locked D-15/D-16 and deferred scope]

### Pattern 5: One Authorization Token, One Dispatch

Model the smoke flow as:

```text
Blocked -> Ready -> Reviewing(frozen request)
        -> Authorized(token consumed before call)
        -> Dispatching -> Passed | Failed(stage, category)
```

The authorization event must atomically transition from `Reviewing` to `Dispatching` before invoking the gateway. Recomposition, repeated taps, activity recreation, or a second callback must not dispatch again. A restored screen may show the last non-sensitive result, but it must return to `Ready` before another explicit review/authorization cycle. [VERIFIED: locked D-16; `.planning/PROJECT.md` invocation-safety constraint]

### Pattern 6: Same-Partition AOSP Import

```bp
// Source: AOSP Soong android_app_import and prebuilt_etc implementations.
android_app_import {
    name: "AppFunctionsExplorer",
    apk: "prebuilt/AppFunctionsExplorer-unsigned.apk",
    certificate: "platform",
    privileged: true,
    product_specific: true,
}

android_app_import {
    name: "AppFunctionsExplorerSmokeProvider",
    apk: "prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk",
    certificate: "platform",
    product_specific: true,
}

prebuilt_etc {
    name: "privapp-permissions-funcexplorer.xml",
    src: "permissions/privapp-permissions-funcexplorer.xml",
    filename_from_src: true,
    relative_install_path: "permissions",
    product_specific: true,
}
```

`android_app_import` signs an unsigned APK when `certificate` is set; `presigned` must not be set at the same time. `privileged: true` selects `priv-app`, and `product_specific: true` selects `/product`. [CITED: https://android.googlesource.com/platform/build/soong/+/refs/heads/main/java/app_import.go] `prebuilt_etc` installs under the selected partition's `etc` directory, so the relative path produces `/product/etc/permissions`. [CITED: https://android.googlesource.com/platform/build/soong/+/refs/heads/main/etc/prebuilt_etc.go]

```xml
<?xml version="1.0" encoding="utf-8"?>
<permissions>
    <privapp-permissions package="io.github.ole.funcexplorer">
        <permission name="android.permission.EXECUTE_APP_FUNCTIONS" />
    </privapp-permissions>
</permissions>
```

The allowlist can grant a privileged permission only to an app on the same partition. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist]

```make
# One developer-image opt-in fragment.
PRODUCT_PACKAGES += \
    AppFunctionsExplorer \
    AppFunctionsExplorerSmokeProvider \
    privapp-permissions-funcexplorer.xml
```

`PRODUCT_PACKAGES` is the product mechanism that installs optional modules. [CITED: https://source.android.com/docs/setup/create/new-device] Keep the verification provider in this developer-image fragment and label it verification-only in the README; production product owners must review both fixture inclusion and signing policy. [VERIFIED: locked D-11/D-15]

### Pattern 7: Generated Prebuilt Staging

Register `stageAospPrebuilts` from `explorer/build.gradle.kts`. It should depend on both release assembly tasks, copy only the two `*-release-unsigned.apk` outputs to stable filenames under the locked prebuilt directory, and fail if either source is missing or signed. The `prebuilt/*.apk` pattern must be ignored by Git. [VERIFIED: locked D-07; AGP release output behavior can be asserted by the task rather than assumed]

Plan an automated bundle validator that checks:

- staged filenames exactly match `Android.bp`;
- the Explorer APK package is `io.github.ole.funcexplorer`;
- the release APKs contain no signing certificate before Soong;
- the permission XML package and permission strings match the manifest;
- all three Soong modules are `product_specific`;
- only the Explorer import is privileged;
- no `QUERY_ALL_PACKAGES` string appears in the Explorer manifest or bundle;
- generated APKs are Git-ignored and not tracked.

These checks establish bundle consistency but do not prove final-image installation or grants. [VERIFIED: AOSP build boundary]

### Anti-Patterns to Avoid

- **UI imports preview API types:** It makes alpha churn and platform failures leak into Compose. Map all results to Explorer-owned readiness/smoke models. [VERIFIED: locked gateway discretion]
- **One `Ready/Not ready` boolean:** It cannot satisfy AOSP-03 or D-14. Keep support, grant, visibility, targeted discovery, and enabled state separately inspectable. [VERIFIED: locked D-14]
- **Search first, interpret empty as unsupported:** Empty may mean no provider, filtering, indexing delay, or a real empty set. Probe prerequisites independently. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]
- **Sideloaded acceptance:** Sideloading cannot prove `/product/priv-app` placement or same-partition allowlisting. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist]
- **Todo-based smoke proof:** It violates the locked fixture independence and defers Todo interoperability until Phase 11. [VERIFIED: locked D-15 and Deferred Ideas]
- **General catalog or arbitrary execution hidden in the smoke screen:** Phase 6 may target only the fixed harmless fixture. [VERIFIED: phase boundary]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Android 16/API 36 compatibility | Reflection over platform App Function classes | AndroidX `AppFunctionManager` alpha10 | The wrapper selects the supported platform/extension implementation and exposes suspend APIs. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| App Function metadata registry | Package scanning plus custom XML parsing | `searchAppFunctions` with a targeted `AppFunctionSearchSpec` | The platform/Jetpack registry owns indexed metadata and visibility enforcement. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Cross-package service invocation | Direct `bindService` to provider services | `executeAppFunction` | Provider services are system-bound and protected by `BIND_APP_FUNCTION_SERVICE`. [VERIFIED: `app/src/main/AndroidManifest.xml`] |
| Privileged grant | Runtime `pm grant`, app-side request dialog, or platform-file edits | `/product/etc/permissions` privapp allowlist | The permission is privileged/internal, not a dangerous runtime permission. [CITED: https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS] |
| APK signing | Custom signing scripts in Gradle | Soong `certificate: "platform"` for the locked generic image | D-11 assigns signing to the AOSP integration layer. [VERIFIED: locked D-11] |
| Package visibility fallback | Automatic `QUERY_ALL_PACKAGES` | Scoped service `<queries>` and fail-closed diagnostics | This is the locked least-visibility policy. [VERIFIED: locked D-09/D-10] |
| AOSP dependency build | Vendor-copy AndroidX/Compose/KSP into Soong | Gradle unsigned APK + `android_app_import` | Keeps one dependency graph authoritative and the AOSP bundle branch-light. [VERIFIED: locked D-05/D-07] |
| Smoke result protocol | Logs, broadcasts, mutable database state, or Todo mutation | Zero-argument constant return value | A direct deterministic result isolates discovery/dispatch from unrelated state. [VERIFIED: locked D-15] |

**Key insight:** The difficult part of this phase is not the function body; it is proving four Android-owned boundaries—feature availability, permission grant, visibility, and cross-package Binder execution—without conflating their failure modes.

## Common Pitfalls

### Pitfall 1: Treating Android 16 as Sufficient Availability

**What goes wrong:** `SDK_INT >= 36` passes but the manager/service is unavailable on the selected product or user.
**Why it happens:** The API surface and product feature configuration are separate; `getInstance` is nullable and profiles are excluded. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]
**How to avoid:** Gate on `AppFunctionManager.getInstance`, report user/API/build identity, and pair in-app status with `adb shell service check app_function`.
**Warning signs:** Crash from `checkNotNull` at app launch; dashboard says supported solely from SDK level.

### Pitfall 2: Permission Requested but Not Granted

**What goes wrong:** The manifest contains `EXECUTE_APP_FUNCTIONS`, yet search/execution is denied.
**Why it happens:** This is `internal|privileged|knownSigner`; it is not a runtime dangerous permission. [CITED: https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS]
**How to avoid:** Check the installed grant, `/product/priv-app` path, allowlist file path, exact package string, and boot-time PackageManager logs.
**Warning signs:** Sideload works only with shell assistance; `pm check-permission` reports denied.

### Pitfall 3: APK and Allowlist on Different Partitions

**What goes wrong:** The permission is not granted or strict privapp enforcement blocks boot.
**Why it happens:** Privapp allowlists only affect privileged apps on the same partition. [CITED: https://source.android.com/docs/core/permissions/perms-allowlist]
**How to avoid:** Set `product_specific: true` on both Soong modules and verify final paths, not just source properties.
**Warning signs:** Explorer under `/product/priv-app` but XML under `/system/etc/permissions`, or vice versa.

### Pitfall 4: Signing Configuration Is Internally Contradictory

**What goes wrong:** Soong rejects the import or preserves an unintended certificate.
**Why it happens:** `certificate` and `presigned` are mutually exclusive; D-11 requires an unsigned staged APK signed by Soong. [CITED: https://android.googlesource.com/platform/build/soong/+/refs/heads/main/java/app_import.go]
**How to avoid:** Assert unsigned staging output, set only `certificate: "platform"`, and document production signing substitution.
**Warning signs:** `presigned: true`, a Gradle signingConfig on release, or certificate fingerprints already present before staging.

### Pitfall 5: Conflating Visibility with Absence

**What goes wrong:** The dashboard reports “no providers installed” when PackageManager filtered the provider.
**Why it happens:** Package visibility filters query results, and `canPackageQuery` may throw when a target is absent or invisible. [CITED: https://developer.android.com/training/package-visibility/testing] [CITED: https://developer.android.com/reference/android/content/pm/PackageManager#canPackageQuery(java.lang.String,java.lang.String)]
**How to avoid:** Use the known fixture, show matching-service evidence, report `not found or filtered` honestly, and provide `pm list packages` plus visibility-log commands.
**Warning signs:** Empty search is the only visibility probe; the UI claims uninstall without shell evidence.

### Pitfall 6: API-37 Leakage Into an API-36 Product

**What goes wrong:** Code compiles with SDK 37 but crashes or cannot link on Android 16.
**Why it happens:** Platform-native `searchAppFunctions` is API 37, while the AndroidX wrapper supplies the API-36-compatible path. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager#searchAppFunctions(android.app.appfunctions.AppFunctionSearchSpec,java.util.concurrent.Executor,android.os.OutcomeReceiver)]
**How to avoid:** Ban direct platform imports outside tests/audits and use AndroidX `AppFunctionManager` in one gateway.
**Warning signs:** Imports under `android.app.appfunctions.AppFunctionSearchSpec` or `AppFunctionMetadata` in Explorer production code.

### Pitfall 7: Copying Pre-alpha10 Provider Examples

**What goes wrong:** KSP does not generate the expected service/inventory or the manifest references obsolete classes.
**Why it happens:** Alpha10 requires `AppFunctionServiceEntryPoint` and changed service APIs. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
**How to avoid:** Mirror the repository's validated `BaseTodoAppFunctionService` entry-point shape in the independent fixture.
**Warning signs:** `AppFunctionConfiguration`-only setup, manual service bridge, or alpha09 package names.

### Pitfall 8: Smoke “Proof” Is Same-Package or Provider-Specific

**What goes wrong:** The call succeeds but does not prove cross-package authorization or independence.
**Why it happens:** Reusing Explorer-owned functions or Functions Todo bypasses one of the required boundaries.
**How to avoid:** Build/install a distinct fixture package and assert different UIDs/package names in the installed script. [VERIFIED: locked D-15; AOSP-04]
**Warning signs:** `project(":app")`, Todo imports/identifiers in Explorer, or target package equals Explorer package.

### Pitfall 9: Duplicate Dispatch Through UI State

**What goes wrong:** Double taps or recreation invoke the fixture more than once.
**Why it happens:** Authorization is modeled as a reusable boolean or an event is replayed.
**How to avoid:** Consume a unique authorization token before calling the gateway and disable the action during dispatch. [VERIFIED: locked D-16]
**Warning signs:** `authorized=true` survives saved state; two coroutines can enter execution.

### Pitfall 10: Stale or Accidentally Tracked Prebuilts

**What goes wrong:** AOSP builds an old APK, or generated binaries enter Git.
**Why it happens:** Source/output filenames drift or manual copying bypasses the task.
**How to avoid:** One staging task, stable filenames, bundle validator, SHA evidence, and Git-ignore checks. [VERIFIED: locked D-07]
**Warning signs:** README instructs manual copy; staged APK timestamp/hash does not match current Gradle output.

### Pitfall 11: Host Tests Presented as System-Image Proof

**What goes wrong:** Tests pass while the final image lacks the service, grant, visibility, index, or installed fixture.
**Why it happens:** Robolectric cannot reproduce Soong image placement, boot permission enforcement, or Binder execution.
**How to avoid:** Make clean-image installed verification a blocking phase gate and bind evidence to build fingerprint plus APK/XML hashes. [VERIFIED: phase success criterion; repository installed-test precedent]
**Warning signs:** Acceptance evidence contains only `./gradlew test`.

## Code Examples

### Readiness Permission and Service Query

```kotlin
// Source: Android PackageManager and package-visibility official docs.
val permissionGranted =
    context.checkSelfPermission(Manifest.permission.EXECUTE_APP_FUNCTIONS) ==
        PackageManager.PERMISSION_GRANTED

val serviceIntent = Intent("android.app.appfunctions.AppFunctionService")
val visibleProviders = context.packageManager.queryIntentServices(
    serviceIntent,
    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
)
```

`checkSelfPermission` reports the caller's installed grant, while the service query is filtered by package visibility. Keep them as separate evidence. [CITED: https://developer.android.com/reference/android/content/pm/PackageManager] [CITED: https://developer.android.com/training/package-visibility]

### Typed Smoke Result

```kotlin
// Source: alpha10 local AAR public API.
val outcome = when (val response = gateway.executeSmoke()) {
    is ExecuteAppFunctionResponse.Success -> {
        val marker = response.returnValue.getString(
            ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE,
        )
        if (marker == SmokeContract.EXPECTED_RESULT) {
            SmokeOutcome.Passed(marker)
        } else {
            SmokeOutcome.Failed(stage = RESULT, evidence = "Unexpected marker")
        }
    }
    is ExecuteAppFunctionResponse.Error ->
        SmokeOutcome.Failed(
            stage = RESULT,
            evidence = response.error::class.java.simpleName,
        )
}
```

Alpha10 returns a sealed success/error response; success carries an `AppFunctionData` return value and error carries a typed `AppFunctionException`. [VERIFIED: local alpha10 AAR inspection]

### Installed Verification Sequence

```bash
adb shell getprop ro.build.fingerprint
adb shell service check app_function
adb shell pm path io.github.ole.funcexplorer
adb shell pm path io.github.ole.funcexplorer.smokeprovider
adb shell pm check-permission \
  android.permission.EXECUTE_APP_FUNCTIONS \
  io.github.ole.funcexplorer
adb shell dumpsys package io.github.ole.funcexplorer
adb shell cmd app_function list-app-functions
```

The official provider verification command is `adb shell cmd app_function list-app-functions`; the other package/service/permission commands isolate image integration failures before the in-app smoke path runs. [CITED: https://developer.android.com/ai/appfunctions/add-appfunctions]

The script should then launch the Explorer, require the human to review/authorize the harmless call, and capture stage-by-stage dashboard evidence. If a test-only automation hook is added, it must not bypass the production review UI or expose a general invocation route. [VERIFIED: locked D-16]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `AppFunctionManagerCompat` | `androidx.appfunctions.AppFunctionManager` | alpha08, 2026-03-11 | Use the renamed class in all new Explorer code. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Provider annotations outside a service entry point | `@AppFunction` methods inside an `@AppFunctionServiceEntryPoint` `AppFunctionService` | alpha10, 2026-07-01 | The smoke fixture must use the new generated service contract. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| AndroidX observation without direct snapshot search | `searchAppFunctions` and `functionNames` filter | alpha10, 2026-07-01 | Phase 6 can perform a narrow one-shot targeted smoke lookup without starting Phase 7's live catalog. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| API-36 AppSearch-backed compatibility path | API-37 platform-native search/state/observer additions | API 37 | Keep Phase 6 runtime behavior behind AndroidX so API 36 remains valid. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

**Deprecated/outdated:**

- `AppFunctionManagerCompat` class name: renamed in alpha08; do not copy older examples. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
- `AppFunctionConfiguration` as the primary provider entry point: alpha10 release notes state it will be replaced/removed in favor of `AppFunctionServiceEntryPoint`. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]
- Assuming a separate `appfunctions-service` dependency is required for this repository: the locally resolved alpha10 main AAR contains `AppFunctionService` and the existing provider compiles with only `libs.appfunctions`; follow the artifact actually resolved by this build. [VERIFIED: local alpha10 AAR inspection; `app/build.gradle.kts`]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|

All implementation claims in this research were verified against project files, the locally resolved alpha10 artifact, or cited official Android/AOSP sources. Product-specific unknowns are listed as open questions rather than assumed.

## Product-Specific Questions — Deferred to the Installed-Acceptance Sequence

These questions cannot be answered credibly from the application repository alone. Per locked decision D-17, host-side implementation may proceed without inventing answers. Before the clean-image installed gate, a non-autonomous product-builder plan must create the approved acceptance-authority record at `.planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md`; the final installed plan then re-proves the recorded assumptions against that exact product. Host tests and bundle validators never satisfy this product-specific evidence contract.

1. **Android 16 branch, lunch target, and build environment**
   - Resolution path: Before installed acceptance, the product builder records a fetchable Android 16 branch, immutable revision, successfully selected lunch target, build-root/environment identity, and exact initialization/build commands in `06-ACCEPTANCE-AUTHORITY.md`.
   - Blocking rule: A branch family without a revision, a hypothetical target, or an unavailable build environment blocks the installed-acceptance sequence.
   - Final proof: Plan `06-07` binds the clean installed report to the same branch, target, fingerprint, source commit, and artifact hashes.

2. **Fixed App Functions flag and service viability**
   - Resolution path: The acceptance-authority record contains revision-specific evidence for `android.app.appfunctions.flags.enable_app_function_manager`, how the selected product enables it, and why `service check app_function` is expected to succeed. [CITED: https://android.googlesource.com/platform/frameworks/base/+/a326f0be8a9984c799636aeb31e6473b40c531d2%5E%21/]
   - Blocking rule: If the selected product cannot enable the fixed flag or register the service, the installed-acceptance sequence stops; there is no application fallback.
   - Final proof: The installed verifier rejects an absent service with an exact stage/error contract before package, permission, metadata, or dispatch checks.

3. **Intended interactive Android user**
   - Resolution path: The acceptance-authority record contains the product's user model, intended interactive user policy, and exact `am get-current-user` plus per-user package/service checks. `AppFunctionManager.getInstance` excludes profiles and installation/visibility are user-sensitive. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager]
   - Blocking rule: An unspecified user or a profile-only execution path blocks installed acceptance.
   - Final proof: Plan `06-07` records the actual interactive user and verifies both APKs, metadata, and the smoke call for that user.

4. **Metadata indexing and retry behavior**
   - Resolution path: The acceptance-authority record contains numeric poll interval and maximum-attempt or elapsed-time bounds, the single retryable empty-index condition, terminal service/permission/visibility failures, and evidence captured for each attempt.
   - Blocking rule: Unbounded waits, blind sleeps, and treating the first empty metadata result as a visibility failure are prohibited.
   - Final proof: `verify-installed-phase6.sh` implements the recorded bounded policy and reports the terminal stage distinctly.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK 17 | AGP/Gradle build | ✓ | 17.0.20 | Set explicit `JAVA_HOME` because shell default is JDK 21. [VERIFIED: environment audit] |
| Gradle wrapper | All Gradle modules | ✓ | 9.5.0 configured | The wrapper could not acquire its home-cache lock inside the restricted sandbox; run with approved Gradle permissions during execution. [VERIFIED: environment audit] |
| Android SDK 36/37 compile surfaces | Explorer/provider build | ✓ | 36, 36.1, 37.0 installed | — [VERIFIED: filesystem inspection] |
| ADB client | Installed verification | ✓ binary / unavailable daemon in sandbox | 37.0.0-14910828 | Run installed gate outside the restricted sandbox or with approved ADB access. [VERIFIED: environment audit] |
| API 36 device/emulator | Instrumented and installed proof | Not established | — | Product builder supplies clean image/device. [VERIFIED: ADB daemon unavailable] |
| AOSP `repo`, `m`, `soong_ui.bash` | Parse/build/flash product bundle | ✗ in this workspace | — | Required external product-builder environment; no code-only substitute proves AOSP-02/AOSP-04. [VERIFIED: environment audit] |

**Missing dependencies with no fallback:**

- A selected, buildable Android 16 AOSP product and clean booted image are required for final AOSP-02/AOSP-04 acceptance.

**Missing dependencies with fallback:**

- ADB operations can be moved to the authorized product-builder/device environment.
- AOSP syntax/consistency can be checked by repository scripts before the bundle is copied into an AOSP tree, but Soong parse/image proof still requires the real tree.

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + Robolectric 4.16.1 + AndroidX instrumented/Compose tests + shell bundle/installed validators [VERIFIED: version catalog] |
| Config file | Per-module `build.gradle.kts`; no separate test config is required |
| Quick run command | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest :explorer-smoke-provider:testDebugUnitTest` |
| Full local suite command | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:assembleDebug :explorer:assembleRelease :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer-smoke-provider:assembleRelease :explorer-smoke-provider:testDebugUnitTest && ./scripts/validate-phase6-aosp-bundle.sh` |
| Installed phase gate | `./scripts/verify-installed-phase6.sh` on the selected clean Android 16 product, followed by the dashboard review/authorization evidence step |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| AOSP-01 | `:explorer` builds independently and has no Todo/project dependency | unit + build contract | `./gradlew :explorer:assembleDebug :explorer:dependencies` plus source/dependency assertions in bundle validator | ❌ Wave 0 |
| AOSP-02 | Bundle has matching unsigned prebuilts, Soong imports, `/product` allowlist, and product fragment | shell contract + AOSP integration | `./gradlew :explorer:stageAospPrebuilts && ./scripts/validate-phase6-aosp-bundle.sh`; then product `m`/image build | ❌ Wave 0; external AOSP gate |
| AOSP-03 | Dashboard distinguishes support, denied permission, filtered/not-found provider, targeted discovery, and ready states | unit + Robolectric + Compose instrumented | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin` | ❌ Wave 0 |
| AOSP-04 | Independent fixture is discovered, enabled, explicitly authorized once, executed cross-package, and returns exact marker | unit state-machine + provider metadata + clean-image installed | `./gradlew :explorer-smoke-provider:testDebugUnitTest :explorer:testDebugUnitTest` then `./scripts/verify-installed-phase6.sh` | ❌ Wave 0; external installed gate |

### Required Test Cases

**Gateway/readiness unit tests**

- Manager unavailable short-circuits later probes and exposes exact remediation.
- Permission denied does not call search or execute.
- Service query empty, `canPackageQuery=false`, and `NameNotFoundException` map to honest visibility evidence.
- Targeted search empty is distinct from manager/permission/visibility failures.
- Function disabled blocks review.
- All gates passing exposes only the fixed smoke review.
- Gateway exceptions are normalized without exposing arbitrary provider payloads.

**Smoke state-machine tests**

- Review snapshot contains exact package, function ID, zero arguments, and harmless expected behavior.
- Authorization dispatches once.
- Double tap, repeated authorization callback, recomposition, and recreation do not dispatch twice.
- Success with wrong marker is a result-stage failure.
- Typed error is a result-stage failure and is never retried.
- A new call requires a new review and authorization cycle.

**Fixture tests**

- Generated inventory contains exactly one global function.
- Function has zero parameters, is enabled by default, and returns the constant marker.
- Generated service is exported, protected by `BIND_APP_FUNCTION_SERVICE`, and advertises the App Function service action.
- Fixture Gradle module has no dependency on `:app` or `:explorer`.

**Bundle tests**

- Stable staged output names match `Android.bp`.
- Both staged APKs are unsigned before Soong.
- Explorer import is privileged/product-specific/platform-signed.
- Smoke provider is product-specific and separate.
- Permission XML is product-specific, contains only `EXECUTE_APP_FUNCTIONS`, and names the exact Explorer package.
- Product fragment includes all required modules.
- No `QUERY_ALL_PACKAGES`, device codename, absolute checkout path, or Todo identifier appears in bundle/Explorer production source.

**Installed tests**

- Both packages reside on `/product`, with Explorer under `priv-app`.
- Permission XML resides under `/product/etc/permissions`.
- App Functions system service is present.
- Explorer holds `EXECUTE_APP_FUNCTIONS`.
- Explorer can query the fixture package under the scoped service declaration.
- `cmd app_function list-app-functions` exposes the fixture function.
- Dashboard shows each gate separately.
- Fixed review and one authorization produce the exact constant result.
- Explorer and fixture package/UID differ.
- Evidence records fingerprint and hashes of Explorer APK, fixture APK, permission XML, product fragment, and source commit.

### Sampling Rate

- **Per task commit:** Run the smallest relevant module unit-test class or `validate-phase6-aosp-bundle.sh`.
- **Per wave merge:** Run the full local suite command.
- **Phase gate:** Full local suite green plus clean-image installed verification and human dashboard evidence before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] `explorer/src/test/.../ReadinessRepositoryTest.kt` — readiness failure classification for AOSP-03.
- [ ] `explorer/src/test/.../SmokeStateMachineTest.kt` — review/one-authorization/one-dispatch contract for AOSP-04.
- [ ] `explorer/src/test/.../ExplorerIndependenceTest.kt` or equivalent validator rule — absence of Todo coupling for AOSP-01.
- [ ] `explorer/src/androidTest/.../ReadinessScreenTest.kt` — always-visible evidence cards, blocked routes, copy affordance, large text/semantics.
- [ ] `explorer-smoke-provider/src/test/.../SmokeProviderContractTest.kt` — generated one-function metadata/service contract.
- [ ] `scripts/validate-phase6-aosp-bundle.sh` — deterministic host-side bundle audit for AOSP-02.
- [ ] `scripts/verify-installed-phase6.sh` — clean-image preflight/evidence checks for AOSP-02/AOSP-04.
- [ ] New module test/build configuration for `:explorer` and `:explorer-smoke-provider`.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No account or user authentication is introduced; authorization is the platform privileged permission plus explicit per-call human approval. [VERIFIED: phase boundary] |
| V3 Session Management | no | No login/session token exists. The one-call authorization token is ephemeral UI state and must be consumed before dispatch. [VERIFIED: locked D-16] |
| V4 Access Control | yes | Require installed `EXECUTE_APP_FUNCTIONS`, scoped package visibility, fixed Phase 6 target, enabled-state check, and fail-closed routes. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| V5 Input Validation | yes | Treat package labels, metadata, exception messages, and result data as cross-package/untrusted input; Phase 6 accepts no user function arguments and compares only a bounded constant marker. [VERIFIED: locked D-15] |
| V6 Cryptography | yes (platform signing only) | Delegate APK signing to Soong/product policy; never implement cryptography or key handling in the Explorer. [VERIFIED: locked D-11] |

### Known Threat Patterns for Android App Functions

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Unauthorized cross-package execution | Elevation of Privilege | Privileged permission grant, scoped visibility, readiness gating, and explicit one-call authorization. [CITED: https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS] |
| Package-label impersonation | Spoofing | Display and freeze the package name and function identifier as primary identity; labels/icons are secondary. |
| Stale metadata between review and call | Tampering | Phase 6 uses a fixed contract and performs targeted search/enabled checks immediately before review; later generic revalidation remains Phase 9. [CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager] |
| Duplicate consequential dispatch | Repudiation / Tampering | Consume authorization token before the suspend call and never auto-retry. [VERIFIED: locked D-16] |
| Excess package enumeration | Information Disclosure | Scoped service query only; no `QUERY_ALL_PACKAGES`; show evidence only for the fixed fixture/readiness path. [CITED: https://developer.android.com/training/package-visibility/declaring] |
| Provider-controlled message injection into UI/logs | Information Disclosure / Spoofing | Do not render or log arbitrary raw provider text in Phase 6; show typed local categories and the bounded expected marker. |
| Malicious replacement of staged APK | Tampering | Staging task builds current sources, bundle validator asserts unsigned artifacts/package IDs, and installed evidence records hashes before/after image integration. |

### Security Verification

- Assert no arbitrary target/function/argument reaches the Phase 6 gateway.
- Assert blocked states expose no discovery or execution navigation.
- Assert production logs contain no provider response/exception payload.
- Assert the smoke provider performs no I/O, data access, mutation, network call, or permission request.
- Assert exported provider service is protected by `BIND_APP_FUNCTION_SERVICE`.
- Assert the Explorer requests only `EXECUTE_APP_FUNCTIONS` for this phase and never `QUERY_ALL_PACKAGES`.

## Sources

### Primary (MEDIUM confidence from official sources, cross-checked where possible)

- https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager — alpha10 support detection, suspend client APIs, permission and visibility conditions.
- https://developer.android.com/jetpack/androidx/releases/appfunctions — alpha10 version/date, entry-point changes, targeted search additions, historical renames.
- https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS — API level and `internal|privileged|knownSigner` protection.
- https://developer.android.com/training/package-visibility/declaring — scoped `<queries>` intent syntax and least-visibility guidance.
- https://developer.android.com/reference/android/content/pm/PackageManager#canPackageQuery(java.lang.String,java.lang.String) — target visibility semantics and `NameNotFoundException`.
- https://source.android.com/docs/core/permissions/perms-allowlist — privileged allowlist enforcement and same-partition rule.
- https://android.googlesource.com/platform/build/soong/+/refs/heads/main/java/app_import.go — `android_app_import` signing and privileged properties.
- https://android.googlesource.com/platform/build/soong/+/refs/heads/main/etc/prebuilt_etc.go — `prebuilt_etc` install path behavior.
- https://source.android.com/docs/setup/create/new-device — `PRODUCT_PACKAGES` product integration.
- https://developer.android.com/ai/appfunctions/add-appfunctions — provider verification using `adb shell cmd app_function`.
- Local `appfunctions-1.0.0-alpha10.aar` — public method/class signatures and AAR compile metadata.

### Secondary (MEDIUM confidence)

- https://android.googlesource.com/platform/frameworks/base/+/a326f0be8a9984c799636aeb31e6473b40c531d2%5E%21/ — fixed read-only App Functions aconfig flag declaration.
- Project research in `.planning/research/STACK.md`, `SUMMARY.md`, and `PITFALLS.md` — milestone-wide reconciliation, cross-checked against the official sources above.

### Tertiary (LOW confidence)

- None used for implementation claims.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — versions are locked in the repository and alpha10 was verified against official release notes plus the locally resolved AAR.
- Architecture: MEDIUM — API and system-image boundaries are official, but the recommended internal class split and fixture module layout have not yet been implemented.
- AOSP integration: MEDIUM — Soong and allowlist mechanics are official; the selected Android 16 product/branch has not been supplied or built.
- Pitfalls: MEDIUM — grounded in official preconditions and project history; product-specific flag/index/user behavior remains an installed-image question.
- Validation: MEDIUM — local infrastructure is established, but all Phase 6 files and the external AOSP environment are Wave 0 gaps.

**Research date:** 2026-07-23
**Valid until:** 2026-08-22 for the locked stack; re-check AppFunctions release notes and the selected AOSP branch before implementation because the library is experimental.
