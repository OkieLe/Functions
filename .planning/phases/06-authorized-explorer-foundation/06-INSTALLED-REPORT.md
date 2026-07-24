# Phase 6 Installed Verification Report

## Final status

**PASS** — machine preflight and exact human review evidence passed for the recorded clean image.

This report, not host validation, is the installed-product evidence contract under D-17.

## Acceptance identity

| Evidence | Value |
|---|---|
| Branch revision | `android-latest-release@6dc9af1b583e5c6a4ab9c38e3f5646efd8079b7d; manifest-sha256=a0464b8ed048c8dbdeec261362a542e7a8cd9b22628d3c688c7ddb909771a989` |
| Lunch target | `sdk_phone64_arm64-bp4a-userdebug` |
| Interactive user | `0` |
| Fingerprint | `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys` |
| Source commit | `ffdaec990e80bb8ed28ba307b5f58755a9f1e7d9` |
| App Functions service | `Service app_function: found` |
| Completed | `2026-07-24T06:07:42Z` |

## Installed evidence

| Check | Evidence |
|---|---|
| Explorer placement | `package:/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk` |
| Provider placement | `package:/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk` |
| Permission | `granted` |
| Explorer UID | `10101` |
| Provider UID | `10117` |
| Metadata attempts | `24` maximum, `5s` interval |

## Artifact SHA-256

| Artifact | SHA-256 |
|---|---|
| Explorer APK | `d29d4639b4169d41ac59bb2925fed32922f843c52e4fcfbd7942939be2aa6583` |
| Provider APK | `8d51eb6bc4da26f2bfcd474c8e90c0d1091258d4b8a860f090955559a4e650c6` |
| Android.bp | `027121b9fbd7c89d8f27bdd34a881b9d8efc14707d3953bd32e2083e17941291` |
| Product fragment | `191ee2678afe05c5b3bf05e5003431c1b31108e538e0c064610398d2a42c5e42` |
| Permission allowlist | `f4786b70dae112ad22c75d0b25ede2284705b4fa6d3bc3e8a34a0b999108f69f` |

## Human review and authorization

- Readiness dashboard cards: PASS
- Scoped visibility card: PASS
- Enabled-state card: PASS
- Reviewed package: io.github.ole.funcexplorer.smokeprovider
- Reviewed function: io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution
- Reviewed arguments: zero
- Authorized dispatch count: 1
- Result marker: APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1
- Duplicate dispatch blocked: PASS
- Fresh review required: PASS
