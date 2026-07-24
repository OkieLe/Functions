---
phase: 07-provider-neutral-function-catalog
plan: "06"
subsystem: deployment
tags: [aosp, platform-signing, adb, installed-authority]
requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "05"
    provides: Phase 7 Explorer release artifact and readiness-gated catalog route
provides:
  - Fresh Phase 7 platform-signed Explorer APK installed on emulator-5554
affects: [07-07-installed-catalog-verification]
tech-stack:
  added: []
  patterns: [AOSP prebuilt replacement, product-specific platform signing]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-06-SUMMARY.md]
  modified: []
decisions:
  - "Use only the freshly approved platform-signed APK replacement mechanism; stop before catalog interaction."
metrics:
  duration: "~8 min"
  completed: "2026-07-24"
status: complete
---

# Phase 07 Plan 06: Platform-Signed Explorer Deployment Summary

Fresh D-21 approval deployed the Phase 7 Explorer artifact to the authorized AOSP product and installed it on the approved emulator, establishing new Phase 7 installed authority without opening Explorer or the catalog.

## Approval

- Approval text: `APPROVE 07-06 PLATFORM-SIGNED APK REPLACEMENT ON emulator-5554`
- Approval received: continuation turn, 2026-07-24 (Asia/Shanghai); exact mechanism was the sole approved action.
- Scope boundary: rebuild/stage/sign/install only; no launch, foregrounding, catalog opening, discovery, provider mutation, or post-install verification.

## Source and Artifacts

| Artifact | Path | SHA-256 |
|---|---|---|
| Phase 7 source commit | local git `HEAD` | `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb` |
| Unsigned input APK | `explorer/build/outputs/apk/release/explorer-release-unsigned.apk` | `10e27fe83ac8e22d77f6c89b882682efc3c98930c3c20eeeb64d2d163b11ba3f` |
| Staged unsigned APK | `ubuntu:/home/le/latest/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` | same input hash (`10e27fe83ac8e22d77f6c89b882682efc3c98930c3c20eeeb64d2d163b11ba3f`) |
| Platform-signed APK | `ubuntu:/home/le/latest/out/target/product/emu64a/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk` | `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840` |
| Installed APK input | `/tmp/AppFunctionsExplorer-phase7-platform-signed.apk` | `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840` |

## Exact Executed Actions

1. `./gradlew :explorer:assembleRelease` (completed successfully with JDK 17 wrapper access).
2. `scp explorer/build/outputs/apk/release/explorer-release-unsigned.apk ubuntu:/home/le/latest/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk`.
3. `ssh ubuntu 'cd /home/le/latest && source build/envsetup.sh && lunch sdk_phone64_arm64-bp4a-userdebug && m AppFunctionsExplorer'` (AOSP build completed successfully).
4. Verified target using `adb -s emulator-5554 get-state`, `adb -s emulator-5554 shell getprop ro.build.fingerprint`, and `adb -s emulator-5554 shell cmd activity get-current-user`.
5. Copied the produced signed APK locally and ran exactly `adb -s emulator-5554 install -r /tmp/AppFunctionsExplorer-phase7-platform-signed.apk`.

## Target and Bounded Observation

- AOSP target: `sdk_phone64_arm64-bp4a-userdebug`; product output: `emu64a`.
- Emulator: `emulator-5554`, state `device`.
- Fingerprint: `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`.
- Interactive user: `0`.
- Build result: `#### build completed successfully (5 seconds) ####`.
- Install result: `Performing Streamed Install` / `Success`.

## Result and Installed Authority

**PASS.** The platform-signed Phase 7 Explorer APK matching source commit `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb` is installed on `emulator-5554` for user `0` under the verified fingerprint above. This is fresh Phase 7 authority. The Phase 6 source commit and APK hash from `06-INSTALLED-REPORT.md` are explicitly not reused as Phase 7 authority.

Execution stopped immediately after installation. Plan 07-07 requires a separate fresh approval before launching Explorer, opening the catalog, or performing discovery/verification.

## Deviations from Plan

None - the approved mechanism executed exactly as specified.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved deployment trust boundary.

## Self-Check: PASSED

- Source, unsigned, staged, signed, and installed APK identities and hashes are recorded.
- Target fingerprint/user, exact commands, bounded observations, and install result are recorded.
- No Explorer/catalog interaction or provider mutation occurred.
