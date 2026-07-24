# Phase 6 Android 16 Acceptance Authority

This record is the D-17 pre-implementation authority for one Android 16 product.
It approves the product inputs against which Phase 6 is implemented. It is not
clean-image acceptance: the existing images described below predate Explorer
integration, and Plan 06-07 must re-prove every installed runtime claim on a
newly built clean image.

## Acceptance owner

Product builder: Le
Product-builder role: Android product builder and acceptance owner
Organization/team: Ole
Approval timestamp UTC: 2026-07-24T03:55:20Z
Product-builder approval: APPROVED by Le

The approval above records the user's explicit approval received during Plan
06-08 execution. It binds the source, product, user, feature, service,
integration, and indexing policies in this file. It does not approve a vague
branch family or reuse an earlier unscoped approval.

## Immutable source authority

Android 16 branch: `android-latest-release`, tracking `origin/android-latest-release`
Immutable revision: manifest repository commit `6dc9af1b583e5c6a4ab9c38e3f5646efd8079b7d`, pinned repo-manifest SHA-256 `a0464b8ed048c8dbdeec261362a542e7a8cd9b22628d3c688c7ddb909771a989`
Manifest origin: `https://android.googlesource.com/platform/manifest`
Manifest commit identity: `2025-12-02T04:15:20+00:00` — `Update android-latest-release to android16-qpr2-release`
Pinned manifest command: `./.repo/repo/repo manifest -r | sha256sum`
Relevant frameworks/base revision: `d09044b4c46fa4f16916727419b052a2839a3cb6`
Checkout/build root identity: SSH host alias `ubuntu`, login user `le`, build root `/home/le/latest`

The pinned manifest hash, not the moving `android-latest-release` name by itself,
is the full-checkout identity. Plan 06-07 must record the same immutable values
and fail if the clean-image checkout differs.

## Selected product and build environment

Lunch target: `sdk_phone64_arm64-bp4a-userdebug`
Product name: `sdk_phone64_arm64`
Product makefile: `device/generic/goldfish/64bitonly/product/sdk_phone64_arm64.mk`
Lunch registration: `device/generic/goldfish/AndroidProducts.mk`
Build variant: `userdebug`
Target release: `bp4a`
Target device: `emu64a`
Target architecture: `arm64`
Product model: `Android SDK built for arm64`
Product output: `out/target/product/emu64a`
Build environment: Ubuntu 24.04.4 x86_64 at `/home/le/latest`

The successful lunch banner reported Android 16 (`PLATFORM_VERSION=16`,
codename `REL`), product `sdk_phone64_arm64`, variant `userdebug`, architecture
`arm64`, build ID `BP4A.251205.006`, and `OUT_DIR=out`. Noninteractive
`dumpvars` for this target requires `TARGET_RELEASE=bp4a`; with that export it
reported the target device, product name, model, and product output above.

Exact environment initialization and build commands:

```bash
ssh ubuntu
cd /home/le/latest
source build/envsetup.sh
lunch sdk_phone64_arm64-bp4a-userdebug
export TARGET_RELEASE=bp4a
m AppFunctionsExplorer \
  AppFunctionsExplorerSmokeProvider \
  privapp-permissions-funcexplorer.xml
m
```

The module build is only a parse/build prerequisite. The final `m` full-product
build is the image-integration gate.

Existing `out/target/product/emu64a/system.img` and `product.img` prove that the
selected target has produced images before integration. The existing
`system/build.prop` reports build ID `BP4A.251205.006`, SDK 36, and Android 16.
Those images are explicitly not Explorer-integrated clean-image evidence and
must not be cited as satisfying Plan 06-07.

## Interactive user authority

Interactive user policy: use only the current interactive Android user returned after clean boot; exclude profile-only execution
Approved user derivation: `adb shell am get-current-user`
Profile policy: a managed, private, clone, or other profile cannot substitute for the current interactive user

Plan 06-07 must capture the returned nonnegative numeric user ID and pass that
same value to every per-user check and to `verify-installed-phase6.sh`:

```bash
adb shell am get-current-user
adb shell pm path --user "<approved-current-user-id>" io.github.ole.funcexplorer
adb shell pm path --user "<approved-current-user-id>" io.github.ole.funcexplorer.smokeprovider
```

An empty/non-numeric user, a mismatch during verification, either package
missing for that user, or a profile-only path is terminal.

## App Functions fixed-flag viability

Flag viability evidence: at frameworks/base revision `d09044b4c46fa4f16916727419b052a2839a3cb6`, the fixed read-only flag is declared in `frameworks/base/core/java/android/app/appfunctions/flags/flags.aconfig`; BP4A inherits BP3A, BP3A inherits BP2A, and the BP2A value file enables the flag read-only
Flag name: `android.app.appfunctions.flags.enable_app_function_manager`
Flag declaration: `frameworks/base/core/java/android/app/appfunctions/flags/flags.aconfig`
Enabled value: `build/release/aconfig/bp2a/android.app.appfunctions.flags/enable_app_function_manager_flag_values.textproto` lines 1-5 set `ENABLED` and `READ_ONLY`
Release inheritance: BP4A → BP3A → BP2A

This is revision-specific source/product evidence that the selected release can
enable the fixed flag. Plan 06-07 must fail closed if the rebuilt image does not
exhibit the corresponding service behavior. There is no application fallback,
runtime override, or permission workaround for a disabled product flag.

## App Functions service viability

Service viability evidence: `AppFunctionManagerConfiguration.java` lines 45-46 gates support on `enableAppFunctionManager()`; `SystemServer.java` lines 1818-1821 starts the service when supported; `AppFunctionManagerService.java` lines 60-64 publishes `Context.APP_FUNCTION_SERVICE`
Configuration predicate: `frameworks/base/core/java/android/app/appfunctions/AppFunctionManagerConfiguration.java`
System-server start site: `frameworks/base/services/java/com/android/server/SystemServer.java`
Service publication: `frameworks/base/services/appfunctions/java/com/android/server/appfunctions/AppFunctionManagerService.java`

Required clean-boot checks:

```bash
adb wait-for-device
adb shell getprop sys.boot_completed
adb shell getprop ro.build.version.sdk
adb shell getprop ro.build.version.release
adb shell getprop ro.build.fingerprint
adb shell am get-current-user
adb shell service check app_function
```

Acceptance requires boot-completed `1`, SDK `36`, release `16`, a nonempty
fingerprint, the approved current user, and `service check app_function`
reporting the service as found. Missing service, command failure, wrong API, or
wrong user is terminal and stops before package, permission, visibility,
metadata, or dispatch checks.

## AOSP integration authority

AOSP bundle source: `aosp/packages/apps/funcexplorer`
AOSP destination: `/home/le/latest/packages/apps/funcexplorer`
Product inherit source: `packages/apps/funcexplorer/funcexplorer-product.mk`
Selected product inherit location: `device/generic/goldfish/64bitonly/product/sdk_phone64_arm64.mk`
Required inherit statement: `$(call inherit-product, packages/apps/funcexplorer/funcexplorer-product.mk)`

Approved modules:

- `AppFunctionsExplorer`
- `AppFunctionsExplorerSmokeProvider`
- `privapp-permissions-funcexplorer.xml`

Intended same-partition image paths:

- `/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk`
- `/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk`
- `/product/etc/permissions/privapp-permissions-funcexplorer.xml`

The selected branch remains authoritative for actual emitted paths. Plan 06-07
must inspect the built and booted image and reject any different partition or
missing path; these intended paths are not themselves installed proof.

The allowlist must grant exactly
`android.permission.EXECUTE_APP_FUNCTIONS` to exactly
`io.github.ole.funcexplorer`. The Explorer must retain its scoped
`android.app.appfunctions.AppFunctionService` query and must not gain
`QUERY_ALL_PACKAGES`.

Required post-boot authorization and visibility checks:

```bash
adb shell pm check-permission \
  android.permission.EXECUTE_APP_FUNCTIONS \
  io.github.ole.funcexplorer
adb shell dumpsys package io.github.ole.funcexplorer
```

Wrong placement, a denied permission, absent scoped visibility, broad package
visibility, or inability to observe the fixed provider is terminal.

## Bounded metadata-indexing authority

Metadata poll interval seconds: 5
Metadata maximum attempts: 24
Metadata elapsed-time ceiling seconds: 120
Metadata command: `adb shell cmd app_function list-app-functions`
Expected provider: `io.github.ole.funcexplorer.smokeprovider`
Expected function: `io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution`

The poll stops when either 24 attempts or 120 seconds of wall-clock time is
reached, whichever occurs first. It waits five seconds only between eligible
attempts and never sleeps after success or a terminal result.

The sole retryable outcome is: all prerequisite service, permission, placement,
user, and scoped-visibility checks passed; the metadata command completed
successfully and returned a valid listing; but that listing did not yet contain
both the exact provider and exact function.

Terminal outcomes include:

- missing or unhealthy `app_function` service;
- wrong or unavailable interactive user;
- package absent for that user or wrong partition placement;
- denied `EXECUTE_APP_FUNCTIONS`;
- missing scoped visibility or any broad-visibility fallback;
- metadata command failure, permission error, malformed/unclassifiable output,
  or a different product/function identity;
- reaching either numeric bound without the exact metadata.

Each attempt must preserve its UTC timestamp, monotonic elapsed time, attempt
number, interactive user, exact command, exit status, retry/terminal
classification, exact-provider match, exact-function match, and bounded
stdout/stderr evidence. Plan 06-07 cannot claim indexed readiness unless its
installed report retains or references this per-attempt evidence.

## Plan 06-07 re-proof contract

Before Phase 6 can complete, Plan 06-07 must build and boot a clean image from
the authority above and re-prove:

- the immutable manifest, frameworks/base revision, lunch target, build
  variant, fingerprint, and repository source commit;
- actual `/product` placement for both APKs and the permission XML;
- current-user installation, exact restricted permission grant, scoped
  visibility, and absence of broad visibility;
- bounded indexed metadata and enabled state for the exact fixed function;
- different Explorer/provider package names and UIDs;
- visible readiness evidence;
- one reviewed authorization, exactly one cross-package dispatch, the bounded
  marker `APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1`, duplicate-dispatch refusal, and a
  fresh review requirement;
- SHA-256 values for both APKs, `Android.bp`, the product fragment, and the
  permission XML.

Host builds, existing images, Gradle tests, module builds, and the reusable
bundle validator remain prerequisites only. None is clean-image acceptance.
