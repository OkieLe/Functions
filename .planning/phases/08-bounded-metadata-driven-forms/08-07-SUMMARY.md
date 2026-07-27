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

The source worktree was clean at committed source `a338c0e69572e8df107351365a0ca1da6c8c2794`. Local verification and builds passed:

- `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug :explorer:assembleRelease`
- 98 Explorer unit tests passed; Android-test Kotlin compilation was `NO-SOURCE`.

Artifacts produced and bound to that source:

| Artifact | SHA-256 | Signing state |
|---|---|---|
| `explorer/build/outputs/apk/debug/explorer-debug.apk` | `89a6769024f741ccaa82407501634d8cde669c9081defc30bdd817521e4c4450` | Debug-signed (not platform authority; `apksigner` unavailable) |
| `explorer/build/outputs/apk/release/explorer-release-unsigned.apk` | `c8dfaa76f2c5623c0fc85f0ed7175c06afd71188d1fc5dc214aa1d100c6ab216` | Unsigned, suitable as Soong input |

The repository contains the Soong module declaring `certificate: "platform"`, but no AOSP build tree/toolchain is present (`aosp/build` is missing). Therefore no platform-signed APK was produced and no APK was installed. No emulator, ADB, SSH, or device actions were performed.

## Deployment Checkpoint

Fresh approval is blocked until a platform-signing path is supplied. Do not approve installation of the debug APK as platform evidence. Once the platform-signed artifact exists, request approval naming its absolute path, SHA-256, source commit, package/version, and certificate authority before installation.

## Self-Check: PASSED

Clean source provenance, successful local gates, artifact digests, and signing limitations are recorded. Deployment and landscape inspection remain pending.
