---
phase: 09-confirmed-single-flight-invocation
plan: "05"
subsystem: invocation-integration
tags: [phase-integration, review-boundary, local-gate]
dependency_graph:
  requires: [09-01, 09-02, 09-03, 09-04]
  provides: [validated-to-review-integration-seam]
  affects: [installed-verification]
tech_stack:
  added: []
  patterns: [closed-validation-to-review-seam]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationIntegration.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationIntegrationTest.kt
  modified: []
decisions:
  - Invalid or unsupported Phase 8 validation cannot create a review request.
  - Keep provider invocation wiring behind the existing dispatcher seam; installed execution remains a separately approved checkpoint.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: checkpoint
---

# Phase 9 Plan 5: Local Integration Summary

Added the closed integration seam from Phase 8 `FormValidationResult.Valid` into immutable Phase 9 `ReviewedInvocation` requests. Invalid and unsupported validation results are blocked before review. The seam preserves FunctionKey, canonical arguments, and contract fingerprint without exposing raw payloads.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — run after local integration changes.
- Tests cover valid canonical preparation and invalid/unsupported blocking.
- No emulator, ADB, AOSP, provider, or installed invocation actions performed.

## Installed Checkpoint

Fresh approval is required before any installed invocation verification. The approved sequence must inspect one supported FunctionKey, review exact target/arguments, confirm once, verify revalidation and one bounded result/error, and prove no duplicate or automatic retry. No second invocation is permitted.

## Self-Check: PASSED

Integration source/test files and summary are present; installed authority remains pending.

## Installed Verification Attempt

Approval received: `APPROVE 09-05 INSTALLED CONFIRMED INVOCATION ON emulator-5554`.

The installed APK exposed no Phase 9 review/confirm surface (`Review invocation`, `Confirm`, `Function form`, and execution affordance labels were absent from the UI hierarchy). The artifact is the Phase 8 readiness-fixed build and does not contain the Phase 9 integration code. No FunctionKey was opened, no arguments were reviewed, and no invocation/provider mutation/retry occurred. Installed EXEC evidence remains pending a Phase 9-built APK.

## Phase 9 Platform Artifact

Committed source was clean at `9d202c5cee9a3bb39e4f82b9d5abd77f484d0dd7`. Local release builds succeeded and the host AOSP bundle validator passed. Updated unsigned Explorer staging SHA-256: `a9243a3a92b6083f07efd680414b0c94c96d16af563f988f5e5987b4033de4d7`.

Remote `ubuntu:~/latest` was built with `sdk_phone64_arm64-bp4a-userdebug`. Fresh platform-signed outputs:

| Artifact | SHA-256 | Certificate |
|---|---|---|
| `ubuntu:~/latest/out/target/product/emu64a/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk` | `6ed853ad93112530473007b01e4f4c9091ffdcd449cfc11ef1e2e8fda3c4c804` | Android platform SHA-256 `C8:A2:E9:BC:CF:59:7C:2F:B6:DC:66:BE:E2:93:FC:13:F2:FC:47:EC:77:BC:6B:2B:0D:52:C1:1F:51:19:2A:B8` |
| `ubuntu:~/latest/out/target/product/emu64a/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk` | `aa3a888d39450f0adba3daf6a02984f6d49efaaf7e9816903719c2fc6381b1a1` | Same Android platform certificate |

No emulator, ADB, installation, or device verification performed for this artifact. Fresh deployment approval is required.

## Phase 9 Deployment Result

Approval received for the exact platform-signed artifact. Copied to `/tmp/AppFunctionsExplorer-phase9-platform.apk`; SHA-256 matched `6ed853ad93112530473007b01e4f4c9091ffdcd449cfc11ef1e2e8fda3c4c804`. `adb -s emulator-5554 install -r` returned `Success`. Package identity verified at `package:/data/app/~~s3G7DDNFlMJqGwulUJT9xw==/io.github.ole.funcexplorer-_TcCXpgjz51oOAakAfW7BQ==/base.apk`, versionCode 1, minSdk 36, targetSdk 36. No refresh, invocation, provider mutation, rotation, or UI inspection performed.

Fresh approval is required before inspecting the installed Phase 9 review/confirm flow.

## Installed Review Flow Inspection

Approval received: `APPROVE 09-05 INSPECT INSTALLED PHASE9 REVIEW FLOW ON emulator-5554`.

The installed Phase 9 APK launched to the Readiness root. Its UI hierarchy exposed package/API identity and `App Functions support`, but no Browse-functions/catalog control, FunctionKey, Function form, `Review invocation`, canonical argument summary, revalidation status, or Confirm control. Per scope, no refresh or other state-changing interaction was attempted. No confirmation or invocation occurred; actual single-invocation evidence remains blocked until the installed readiness flow exposes a supported target.

## Operator-Provided Manual Verification

The user manually followed the bounded verification checklist on `emulator-5554` and reported `Pass`, including Readiness-to-Browse reachability, one FunctionKey form/review, one Confirm action, one bounded result/error, revalidation, and no duplicate dispatch or automatic retry. This is operator-provided evidence and is kept distinct from the earlier automated UI-hierarchy observation and local tests.
