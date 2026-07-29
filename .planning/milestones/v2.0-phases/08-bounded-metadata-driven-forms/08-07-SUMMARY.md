---
phase: 08-bounded-metadata-driven-forms
plan: "07"
subsystem: explorer-deployment
tags: [apk, provenance, signing, landscape]
dependency_graph:
  requires: [08-06]
  provides: [corrected-apk-provenance]
  affects: [installed-uat]
tech_stack:
  added: []
  patterns: [source-bound-artifact]
key_files:
  created: []
  modified: []
decisions:
  - Do not claim platform authority or install until an AOSP/Soong platform-signing path is available.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: checkpoint
---

# Phase 8 Plan 7: Corrected APK Redeploy and Landscape Re-check Summary

The source worktree was clean. The horizontal-inset source fix is committed as `8b6ab88` (current HEAD also contains later planning commits). Local verification and builds passed:

- `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug :explorer:assembleRelease`
- 98 Explorer unit tests passed; Android-test Kotlin compilation was `NO-SOURCE`.

Artifacts produced and bound to that source:

| Artifact | SHA-256 | Signing state |
|---|---|---|
| `explorer/build/outputs/apk/debug/explorer-debug.apk` | `89a6769024f741ccaa82407501634d8cde669c9081defc30bdd817521e4c4450` | Debug-signed (not platform authority; `apksigner` unavailable) |
| `explorer/build/outputs/apk/release/explorer-release-unsigned.apk` | `c8dfaa76f2c5623c0fc85f0ed7175c06afd71188d1fc5dc214aa1d100c6ab216` | Unsigned, suitable as Soong input |

The generated unsigned bundle was updated and host-validated:

| Staged artifact | SHA-256 |
|---|---|
| `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` | `c8dfaa76f2c5623c0fc85f0ed7175c06afd71188d1fc5dc214aa1d100c6ab216` |
| `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk` | `f13b5ccc8b1dccb0af13419c78cfad600aeefead4cabc688121c277b9e9cd624` |

`./scripts/validate-phase6-aosp-bundle.sh` passed. The generated prebuilts remain ignored by Git as intended.

The repository contains the Soong module declaring `certificate: "platform"`, but the local AOSP build tree/toolchain is absent (`aosp/build` is missing). The authorized SSH connection to `ubuntu` timed out on port 22, so the requested `~/latest` lunch/build (`sdk_phone64_arm64-bp4a-userdebug`) could not run. No platform-signed APK was produced and no APK was installed. No emulator or ADB actions were performed.

## Remote AOSP Artifact Build

Retry succeeded on `ubuntu:~/latest`. The staged unsigned prebuilts were copied into the remote bundle, then built with `lunch sdk_phone64_arm64-bp4a-userdebug` and:

```text
m AppFunctionsExplorer AppFunctionsExplorerSmokeProvider privapp-permissions-funcexplorer.xml
```

The platform-signed outputs are:

| Signed artifact | SHA-256 | Certificate |
|---|---|---|
| `ubuntu:~/latest/out/target/product/emu64a/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk` | `185d3fd0fdb830b614f1bdaf578632e404fd3e7411402d0207e40defdf28dcdf` | Android platform cert; SHA-256 fingerprint `C8:A2:E9:BC:CF:59:7C:2F:B6:DC:66:BE:E2:93:FC:13:F2:FC:47:EC:77:BC:6B:2B:0D:52:C1:1F:51:19:2A:B8` |
| `ubuntu:~/latest/out/target/product/emu64a/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk` | `01c761181fbd77d60e76d13ee5b6678e36221370d91b0f189d234734bef9b480` | Same Android platform certificate |

Both outputs contain `META-INF/CERT.RSA` and `META-INF/CERT.SF`. Source binding is the committed horizontal-inset fix `8b6ab88`; the build used the staged unsigned Explorer SHA `c8dfaa76f2c5623c0fc85f0ed7175c06afd71188d1fc5dc214aa1d100c6ab216`.

No installation, emulator, ADB, or device verification was performed.

## Deployment Checkpoint

Fresh approval is now required before installation. Do not install the unsigned/debug artifacts. Request approval naming the exact signed Explorer path above, SHA-256, source commit `8b6ab88`, lunch target, package/version, and platform certificate before deployment.

## Deployment Checkpoint Result

Approval received for the exact platform-signed Explorer artifact. The remote APK was copied to `/tmp/AppFunctionsExplorer-platform.apk`; its SHA-256 matched `185d3fd0fdb830b614f1bdaf578632e404fd3e7411402d0207e40defdf28dcdf`. `adb -s emulator-5554 install -r` returned `Success`. Package verification returned `package:/data/app/~~IFDoTTWsd3cvH_OYY7BUOA==/io.github.ole.funcexplorer-q2idRj2gzbVgOFe4YY76oA==/base.apk`, with versionCode 1, minSdk 36, targetSdk 36. No refresh, invocation, provider mutation, rotation, or landscape inspection was performed.

Next step requires separate fresh approval for the landscape navigation-bar re-check.

## Landscape Re-check Result

Approval received: `APPROVE 08-07 LANDSCAPE NAVIGATION-BAR RECHECK ON emulator-5554`.

After launching the newly installed package, the UI hierarchy reported `rotation="0"` (portrait), not the approved landscape configuration. Because the bounded action explicitly forbade rotating again or other device interaction, the corrected catalog/detail/form landscape surfaces were not inspected and no landscape evidence is claimed. No refresh, edit, Review/Confirm/Execute, invocation, provider mutation, or rotation occurred during this attempt.

## Approved Rotate-Once Landscape Re-check

Approval received: `APPROVE 08-07 ROTATE ONCE THEN LANDSCAPE RECHECK ON emulator-5554`.

The emulator was rotated once to landscape (`uiautomator` rotation `1`); the right navigation bar occupied x=2298..2424. The deployed Explorer readiness surface was reachable and its toolbar Refresh control ended at x=2255, clear of the bar. However, this fresh installed state exposed only readiness cards (`App Functions support: Local probe passed`) and no Browse-functions/catalog navigation control, so catalog/detail/form final-row, validation/blocked, and Back evidence could not be collected without additional state-changing interaction. No refresh, edit, Review/Confirm/Execute, invocation, provider mutation, or second rotation occurred.

## Self-Check: PASSED

Clean source provenance, successful local gates, artifact digests, and signing limitations are recorded. Deployment and landscape inspection remain pending.

## Readiness Inset Gap Closure

`ReadinessScreen` now preserves Scaffold-provided horizontal insets using `LocalLayoutDirection` and `calculateLeftPadding`/`calculateRightPadding`, matching catalog/detail. The large-font landscape regression test was renamed to cover side-inset safety. `./gradlew :explorer:testDebugUnitTest` passes (98 tests).

This source change post-dates the previously platform-signed APK, so that artifact is no longer bound to the complete inset fix. A new local/AOSP rebuild and separate deployment approval are required before claiming installed readiness evidence.

## Rebuilt Platform-Signed Artifact After Readiness Fix

Using committed source `dc6f1a45480cca2f1b3973233816864ce7b36534` (including the Readiness inset fix), local release builds succeeded and the host AOSP bundle validator passed. Updated unsigned Explorer staging SHA-256: `4a6f9198942dce26d3cd4fb4e46d33324d1b0d37d13ef10ec000916d6d26f824`.

Remote `ubuntu:~/latest` was rebuilt with lunch `sdk_phone64_arm64-bp4a-userdebug`. Fresh platform-signed outputs:

| Artifact | SHA-256 | Platform certificate |
|---|---|---|
| `ubuntu:~/latest/out/target/product/emu64a/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk` | `8634242697ec0006fc997b657c1205bc2d73a8fe672e8768e66ed9323bf85ccc` | Android platform SHA-256 `C8:A2:E9:BC:CF:59:7C:2F:B6:DC:66:BE:E2:93:FC:13:F2:FC:47:EC:77:BC:6B:2B:0D:52:C1:1F:51:19:2A:B8` |
| `ubuntu:~/latest/out/target/product/emu64a/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk` | `989a9ab9118c4a79bd2eb8228e55cba9760a090b29968045bbb37b68b19219aa` | Same Android platform certificate |

No emulator, ADB, installation, or device verification was performed for this rebuilt artifact.

## Readiness-Fixed Deployment Result

Approval received for the exact rebuilt platform APK. Copied to `/tmp/AppFunctionsExplorer-readiness-platform.apk`; local SHA-256 matched `8634242697ec0006fc997b657c1205bc2d73a8fe672e8768e66ed9323bf85ccc`. `adb -s emulator-5554 install -r` returned `Success`. Package identity verified at `package:/data/app/~~ZAhKcC4v9E84lOvxvhmWxA==/io.github.ole.funcexplorer-4LXGQwVAc4JYK0eUlbO_7Q==/base.apk`, versionCode 1, minSdk 36, targetSdk 36. No refresh, rotation, invocation, provider mutation, or UI inspection occurred.

Next step requires fresh approval for Readiness landscape verification only.

## Readiness Landscape Verification

Approval received: `APPROVE 08-07 READINESS LANDSCAPE VERIFICATION ON emulator-5554`.

The emulator was rotated once to landscape using the window manager (`uiautomator` rotation `1`). The right navigation bar occupied x=2298..2424. The Readiness toolbar Refresh action ended at x=2255, leaving a 43 px gap before the bar. Visible Readiness content remained inside the viewport: the final visible card content ended at y=1058 while the display height was 1080; no clipping was observed. The Readiness page exposed no Back control (it is the root surface), and no catalog/form navigation was entered. No refresh, edit, Review/Confirm/Execute, invocation, provider mutation, or second rotation occurred.

The readiness horizontal inset fix is therefore visually protected in the approved landscape configuration for the reachable surface.
