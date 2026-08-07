---
phase: quick
plan: 260807-fzq
subsystem: agent-sdk-api
tags: [kotlin, android, sdk, api, abi]
provides:
  - "Purpose-packaged public SDK API with only AppFunctionSdkClient at the root"
  - "Migrated consumers, checked ABI baseline, and release-AAR preservation rule"
key-files:
  modified: ["agent-sdk-api/api/agent-sdk-api.api", "agent-sdk-api/proguard-rules.pro", "docs/sdk-release-evidence.md"]
key-decisions:
  - "Keep the breaking package reorganization without root aliases or compatibility shims."
  - "Mechanically migrate the checked ABI baseline because the planned Gradle ABI tasks are absent."
status: complete
---

# Quick Task 260807-fzq: Reorganize Agent SDK API Summary

**All public SDK contracts now live in purpose packages; only `AppFunctionSdkClient` remains in `io.github.ole.agentsdk.api`.**

## Accomplishments

- Split workflow outcomes and conversion models across discovery, selection, preparation, invocation, diagnostics, schema, value, and contract packages.
- Migrated production code, tests, fixtures, staged artifact consumers, Explorer, and Todo instrumentation imports without adding compatibility aliases.
- Preserved the configured public Android facade overload in the minified release AAR by updating its ProGuard signature.
- Migrated the checked ABI baseline mechanically and added a regression that asserts its root package contains only `AppFunctionSdkClient`.
- Replaced stale nonexistent `checkLegacyAbi` release-evidence wording with actual compiled-artifact verification evidence.

## Verification Evidence

- `./gradlew :agent-sdk-api:compileDebugKotlin :agent-sdk-api:compileDebugUnitTestKotlin` — PASS
- `./gradlew :agent-sdk-api:testDebugUnitTest` — PASS (120 tests)
- `./gradlew releaseReadinessCheck` — all SDK release assembly, staged artifact probes, and connected API-36 instrumentation passed; final aggregate remains blocked by an unrelated historical documentation assertion.
- ABI baseline root-package regression and direct baseline sanity check — PASS
- `git diff --check` — PASS

## Task Commits

- `e9745db` — reorganize public SDK API packages
- `7751436` — migrate SDK API consumers
- `841014b` — retain configured SDK facade
- `1e750b7` — refresh SDK ABI baseline

## Deviations from Plan

### [Rule 3 - Blocking configuration issue] Missing ABI Gradle tasks

The plan named `:agent-sdk-api:updateLegacyAbi` and `:agent-sdk-api:checkLegacyAbi`, but neither task is configured. With explicit user authorization, the checked-in baseline was mechanically relocated using the fixed package map; no new generator/task was introduced. The `ApiCompatibilityTest` regression now enforces the root-package and relocated-package layout.

### Verification plan correction

The plan's negative `rg` expression also matches every intended subpackage, so it cannot exit zero after the reorganization. Source/package and baseline-specific assertions provide the intended check instead.

## Deferred Issue

`releaseReadinessCheck` fails only in `ReleaseReadinessDocumentationTest.privilegedAospEvidenceIsExplicitlyDeferredAndNeverPromotedByLocalEvidence`: it expects privileged-AOSP rows in `docs/sdk-release-evidence.md` to be `unrun`, while the pre-existing document intentionally records historical `passed` acceptance. This SDK package migration did not change those rows.

## Self-Check: PASSED

- Root Kotlin source package contains only `AppFunctionSdkClient.kt`.
- Checked ABI baseline contains only `AppFunctionSdkClient` at the root package.
- All four task commits exist.
