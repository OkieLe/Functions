---
phase: 07-provider-neutral-function-catalog
plan: "08"
subsystem: installed-discovery
tags: [catalog, baseline, adb, blocking-human, installed-authority]
requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "07"
    provides: induced disabled-provider initial-discovery failure
provides:
  - separately approved restored healthy discovery state
  - authoritative pre-mutation catalog snapshot for Plan 07-09
affects: [07-09-and-later-installed-verification]
tech-stack:
  added: []
  patterns: [fresh approval per installed interaction, pre-mutation snapshot evidence]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-08-SUMMARY.md]
  modified: []
decisions:
  - "Keep restoration and healthy catalog opening as separate approvals; stop with the healthy snapshot open before mutation or refresh."
metrics:
  duration: "~8 min"
  completed: "2026-07-24"
status: complete
---

# Phase 07 Plan 08: Healthy Pre-Mutation Catalog Baseline Summary

The induced disabled-provider failure was restored under its own approval. A second, independent approval then opened the healthy Explorer catalog exactly once and captured the installed authoritative baseline. Execution stopped with that snapshot open before any provider mutation, refresh, typing, lifecycle, timing, detail, or configuration interaction.

## Task 1 — Restore induced initial-discovery failure

- **Approval:** `APPROVE 07-08 TASK 1 RESTORE DISABLED SMOKE PROVIDER ON emulator-5554`
- **Exact action:** `adb -s emulator-5554 shell pm enable --user 0 io.github.ole.funcexplorer.smokeprovider`.
- **Observation/result:** PASS. ADB reported `Package io.github.ole.funcexplorer.smokeprovider new state: enabled`; subsequent package state for user 0 reported `installed=true`, `hidden=false`, `suspended=false`, `enabled=1`. Explorer was not opened during restoration.
- **Installed authority:** Phase 7 platform-signed Explorer deployment from `07-06-SUMMARY.md`, source commit `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb`, APK SHA-256 `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840`, target `emulator-5554`, user `0`, fingerprint `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`.

## Task 2 — One healthy catalog open and baseline capture

- **Approval:** `APPROVE 07-08 TASK 2 HEALTHY CATALOG OPEN AND BASELINE CAPTURE ON emulator-5554`
- **Exact action:** Launched/reopened `io.github.ole.funcexplorer/.MainActivity`, entered the readiness-gated **Browse functions** route once, and captured the visible catalog. No provider mutation, Refresh, typing, lifecycle, timing, detail, or configuration interaction was performed.
- **Snapshot identity:** Installed Phase 7 Explorer package `io.github.ole.funcexplorer`, versionCode `1`, on emulator fingerprint `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`, user `0`; capture timestamp `2026-07-24T09:37:27Z`. Provider `io.github.ole.funcexplorer.smokeprovider` was enabled (`enabled=1`). This immutable installed identity plus the visible FunctionKey inventory is the pre-mutation baseline authority.
- **Observed healthy snapshot:** one application group (count `1`), application label `App Functions Explorer Smoke Provider`, authoritative package key `io.github.ole.funcexplorer.smokeprovider`; one function (count `1`), ordered key `io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution`; description `Returns a constant marker without reading or changing device data.`; enabled state `Enabled`. Group was initially expanded. Visible route title was `Function catalog`; filter field was `Filter functions`; no terminal failure, stale presentation, or successful-empty state appeared.
- **Result:** PASS. Healthy non-stale content appeared and remained open as the authoritative pre-mutation snapshot for Plan 07-09.
- **Installed authority:** Same fresh Phase 7 platform-signed deployment and target binding recorded above. Local source/tests are non-authoritative for installed visibility/indexing.

## Verification

`JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest' --tests '*CatalogScreenTest'` — **BUILD SUCCESSFUL**.

## Deviations from Plan

None — both interactions followed the approved two-checkpoint boundary exactly.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved restoration-to-installed-discovery trust boundary.

## Self-Check: PASSED

- Separate restoration and catalog-open approvals/actions/results/authority are recorded.
- Healthy catalog inventory, counts, ordering, enabled marker, and snapshot identity are recorded.
- Required local focused tests passed.
- Execution stopped before Plan 07-09 mutation or refresh checks.
