---
phase: 07-provider-neutral-function-catalog
plan: "09"
subsystem: installed-discovery
tags: [catalog, refresh, changed-snapshot, adb, blocking-human]
requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "08"
    provides: authoritative healthy pre-mutation catalog snapshot
provides:
  - separately approved provider mutation and changed-snapshot Refresh evidence
affects: [07-10-and-later-installed-verification]
tech-stack:
  added: []
  patterns: [fresh approval per installed interaction, atomic changed-snapshot diff evidence]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-09-SUMMARY.md]
  modified: []
decisions:
  - "Keep provider mutation and changed-snapshot Refresh under separate approvals; local tests remain preconditions, not installed authority."
metrics:
  duration: "~6 min"
  completed: "2026-07-24"
status: complete
---

# Phase 07 Plan 09: Installed Changed-Snapshot Refresh Summary

Verified one approved provider-state mutation followed by one independently approved Refresh against the healthy catalog baseline. The installed catalog retained the same FunctionKey and reported the expected Enabled-to-Disabled update with exact diff counts.

## Task 1 — One approved provider-state mutation

- **Approval:** `APPROVE 07-09 TASK 1 DISABLE SMOKE PROVIDER ON emulator-5554`.
- **Exact action:** Disabled only `io.github.ole.funcexplorer.smokeprovider` for user `0` on `emulator-5554`; no Explorer/catalog interaction, typing, polling wait, or Refresh was performed during mutation.
- **Expected delta:** Existing function remains present under the same stable FunctionKey and changes `Enabled` → `Disabled`; expected diff on the subsequent Refresh is `added=0`, `removed=0`, `updated=1`.
- **Result:** PASS. Provider mutation completed and the healthy pre-mutation catalog remained the authority until the separately approved Refresh.
- **Installed authority:** Fresh Phase 7 platform-signed Explorer deployment, source commit `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb`, APK SHA-256 `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840`, target `emulator-5554`, user `0`, fingerprint `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`.

## Task 2 — One approved changed-snapshot Refresh

- **Approval:** `APPROVE 07-09 TASK 2 CHANGED-SNAPSHOT REFRESH ON emulator-5554`.
- **Precondition:** The open `Function catalog` route showed the baseline group and function before the single tap; no new catalog launch, detail route, typing, lifecycle, rotation, or second Refresh was used.
- **Exact action:** Tapped the visible `Refresh` control once at the open catalog on `emulator-5554`.
- **Observed result:** PASS. The same application group and FunctionKey remained visible. The function status changed from `Enabled` to `Disabled`; the catalog displayed `Catalog updated` with `0 added, 0 removed, 1 updated`.
- **Transition evidence:** The result was fast enough that the post-tap UI dump captured the completed replacement rather than an intermediate loading frame; no stale/empty/error surface appeared. The atomic replacement and exact diff were directly observed in the installed UI.
- **Expected vs actual:** `Enabled → Disabled`; `added=0`, `removed=0`, `updated=1` expected and observed exactly.
- **Local vs installed distinction:** `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` — BUILD SUCCESSFUL; this is a local precondition only. The catalog result above is installed authority from the approved emulator and package identity.
- **Installed authority:** Same fresh Phase 7 platform-signed deployment and target binding recorded for Task 1.

## Deviations from Plan

### Read-only probe recorded during Task 1

Before the approved Refresh continuation, one additional read-only unsupported `get-enabled` probe was attempted to inspect provider state. It did not mutate state and did not open or refresh Explorer; it is recorded for audit completeness and does not change the two-interaction approval boundary.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved provider-mutation trust boundary.

## Self-Check: PASSED

- Separate mutation and Refresh approvals, exact actions, observations, and authority are recorded.
- Installed FunctionKey identity and Enabled-to-Disabled changed-snapshot diff (`0/0/1`) are recorded.
- Focused `CatalogViewModelTest` suite passed.
