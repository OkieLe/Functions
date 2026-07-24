---
phase: 07-provider-neutral-function-catalog
plan: "07"
subsystem: installed-discovery
tags: [app-functions, catalog, adb, blocking-human, failure-observation]
requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "06"
    provides: Fresh Phase 7 platform-signed Explorer installed authority
provides:
  - Separately approved normal discovery, failure setup, and failure observation records
  - Installed disabled-provider bounded failure evidence
affects: [07-08-and-later-installed-verification]
tech-stack:
  added: []
  patterns: [fresh approval per installed interaction, readiness-gated failure categorization]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-07-SUMMARY.md]
  modified: []
decisions:
  - "Treat disabled-provider readiness gating as explicit initial discovery failure, never as successful empty catalog."
  - "Keep Task 1, Task 2, and Task 3 approvals and installed authority records separate under D-21."
metrics:
  duration: "~20 min"
  completed: "2026-07-24"
status: complete
---

# Phase 07 Plan 07: Approved Installed Catalog Discovery Summary

Three blocking-human interactions were kept separate. Normal discovery was approved and observed under the fresh Phase 7 install; the original permission setup was not used, and the approved reversible alternative disabled the smoke-provider package. The resulting Explorer presentation is an explicit metadata/platform failure, not an empty catalog.

## Task 1 — Normal installed scoped-catalog discovery

- **Approval:** `APPROVE 07-07 TASK 1 RETRY NORMAL INSTALLED CATALOG DISCOVERY ON emulator-5554`
- **Action:** Opened the already deployed `io.github.ole.funcexplorer` Explorer and its catalog once under normal ready conditions.
- **Observation/result:** PASS. Provider grouping, application label plus authoritative package identity, deterministic application/function order, initial expansion, function description, and enabled badge were observed as recorded during the approved interaction.
- **Installed authority:** Phase 7 deployment from `07-06-SUMMARY.md`: source commit `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb`, platform-signed APK SHA-256 `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840`, target `emulator-5554`, user `0`, fingerprint `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`.
- **Authority distinction:** Local unit tests and source inspection are non-authoritative; this interaction is the installed authority for the normal catalog presentation.

## Task 2 — Approved initial-failure setup

- **Approval:** `APPROVE 07-07 TASK 2 ALTERNATIVE DISABLE PROVIDER ON emulator-5554`
- **Original setup outcome:** The initially proposed permission setup failed and was not reused.
- **Exact alternative setup:** Disabled only the smoke-provider package on the approved emulator; no Explorer/catalog interaction occurred during setup. The provider remained disabled for Task 3.
- **Observed setup marker:** `adb -s emulator-5554 shell pm list packages -d` listed `package:io.github.ole.funcexplorer.smokeprovider`; package state for user 0 reported `installed=true ... enabled=3`.
- **Expected bounded category:** Provider visibility/metadata/indexing failure, with explicit remediation; must not be represented as successful empty.
- **Authority:** Same fresh Phase 7 installed authority and target binding from `07-06-SUMMARY.md` above.

## Task 3 — Initial discovery-failure observation

- **Approval:** `APPROVE 07-07 TASK 3 OBSERVE DISABLED PROVIDER ON emulator-5554`
- **Action:** Launched/reopened `io.github.ole.funcexplorer/.MainActivity` once and observed the readiness-gated initial state. No refresh, re-enable, provider mutation, detail inspection, rotation, or silent-refresh action was performed.
- **Exact observed markers:**
  - `Targeted metadata` — `Failed`; evidence: `Fixed smoke function metadata is missing.`; remediation: `Verify fixture metadata indexing for the current user.`
  - `Enabled state` — `Blocked`; evidence: `Blocked by Targeted metadata.`; remediation: `Resolve Targeted metadata before this probe can run.`
  - `Browse functions` was absent while the smoke state was blocked, so the app did not expose a misleading successful-empty catalog or stale snapshot.
- **Result:** PASS for bounded initial-failure presentation. The terminal categorized readiness failure and remediation are explicit; no `catalog_empty`/successful-empty state and no stale snapshot were shown.
- **Installed authority:** Fresh Phase 7 platform-signed deployment on `emulator-5554`, user 0, fingerprint and APK/source hashes recorded in `07-06-SUMMARY.md`.
- **Local-versus-installed distinction:** `:explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` passed locally, but does not establish installed metadata/indexing. The ADB observation above is the installed authority for this failure state.

## Verification

`JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` — **BUILD SUCCESSFUL**.

## Deviations from Plan

### Auto-fixed / bounded execution adjustments

**1. [Rule 3 - Blocking setup] Permission setup was replaced by the approved reversible disabled-provider setup.**
- **Found during:** Task 2
- **Issue:** Original permission setup could not establish the intended bounded failure.
- **Fix:** Used only the fresh approval `APPROVE 07-07 TASK 2 ALTERNATIVE DISABLE PROVIDER ON emulator-5554`.
- **Result:** Task 3 produced explicit metadata failure and blocked remediation without provider mutation beyond the approved disable.

## Known Stubs

None introduced by this plan.

## Threat Flags

None beyond the explicitly approved installed discovery trust boundary.

## Self-Check: PASSED

- `07-06-SUMMARY.md` authority, source commit, APK hash, target, user, and fingerprint are referenced.
- All three exact approvals are recorded separately.
- Disabled package evidence and bounded failure markers are recorded.
- No provider re-enable or later-plan interaction was performed.
