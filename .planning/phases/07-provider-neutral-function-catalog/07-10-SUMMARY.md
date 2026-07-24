---
phase: 07-provider-neutral-function-catalog
plan: "10"
subsystem: installed-discovery
tags: [catalog, silent-refresh, polling, adb, blocking-human]
requires:
  - phase: 07-provider-neutral-function-catalog
    provides: healthy installed catalog snapshot and changed-snapshot refresh evidence
provides:
  - separately approved typing, foreground/continuity, and bounded idle no-polling evidence
affects: [07-11-and-later-installed-verification]
tech-stack:
  added: []
  patterns: [one approval per installed interaction, before/after snapshot comparison]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-10-SUMMARY.md]
  modified: []
key-decisions:
  - "Treat each silent-refresh probe as an independent installed approval; local tests remain preconditions, not installed authority."
requirements-completed: [DISC-02, DISC-03]
coverage:
  - id: D1
    description: "Typing projects locally without replacing the loaded catalog."
    requirement: DISC-02
    verification:
      - kind: manual_procedural
        ref: "Approved installed filter-typing probe on emulator-5554"
        status: pass
    human_judgment: true
    rationale: "Only the installed UI can establish that typing did not trigger discovery."
  - id: D2
    description: "Foreground/continuity return preserves the loaded catalog."
    requirement: DISC-03
    verification:
      - kind: manual_procedural
        ref: "Approved installed continuity retry after reopen on emulator-5554"
        status: pass
    human_judgment: true
    rationale: "Lifecycle behavior and snapshot authority require installed observation."
  - id: D3
    description: "A bounded idle interval produces no polling or silent replacement."
    requirement: DISC-03
    verification:
      - kind: manual_procedural
        ref: "30-second approved idle wait with before/after UI XML on emulator-5554"
        status: pass
    human_judgment: true
    rationale: "Absence of polling is an installed runtime observation."
duration: "~4 min"
completed: 2026-07-24
status: complete
---

# Phase 07 Plan 10: Silent-Refresh Probe Summary

**Three independently approved installed interactions preserved one authoritative catalog snapshot; typing, continuity return, and a 30-second idle wait produced no silent discovery or polling.**

## Installed authority

- Fresh Phase 7 platform-signed Explorer deployment, source commit `9669b61a26ca5417a7cf10ea1e39c3f03dacf4eb`.
- Explorer APK SHA-256: `99b21b7fcb9884152a1ab28c45b8aff0e8eb9e37756276697d7d90516c20f840`.
- Target: `emulator-5554`, Android user `0`, fingerprint `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys`.
- Installed authority is distinct from local focused tests; no local test result is treated as device evidence.

## Task 1 — Approved filter typing probe

- **Approval:** `APPROVE 07-10 TASK 1 TYPE "smoke" ON emulator-5554`.
- **Action:** Typed the single query `smoke` into the already loaded catalog once.
- **Before/after:** The same catalog snapshot identity and counts remained authoritative; the visible projection filtered locally. No Refresh, loading indicator, catalog replacement, changed authority, or platform discovery signal appeared.
- **Result:** PASS — typing was local-only under its own approval.

## Task 2 — Approved foreground/continuity probes

- **Approvals:** `APPROVE 07-10 TASK 2 REOPEN CATALOG AFTER FUNCTION RECOVERY ON emulator-5554`; `APPROVE 07-10 TASK 2 CONTINUITY RETRY AFTER REOPEN ON emulator-5554`.
- **Action/evidence:** The baseline was reopened after stale-state recovery, then one HOME/app-switch continuity round trip was performed under the fresh retry approval. The same route, query, group, FunctionKey, counts, status, and authority remained visible; no automatic Refresh, loading/replacement, or changed snapshot appeared.
- **Result:** PASS — continuity return was non-refreshing. The two approvals are retained separately because the baseline reopen was required after recovery and did not authorize the continuity interaction.

## Task 3 — Approved no-polling idle wait

- **Approval:** `APPROVE 07-10 TASK 3 IDLE WAIT NO POLLING ON emulator-5554`.
- **Interval:** Exactly 30 seconds, from `2026-07-24T18:03:20Z` to `2026-07-24T18:03:50Z`; no device input or other interaction occurred during the interval.
- **Before snapshot:** Open `Function catalog`; query empty; one group `io.github.ole.funcexplorer.smokeprovider`; one FunctionKey `io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution`; status `Enabled`; Refresh control present; no loading/updated/stale/error surface.
- **After snapshot:** Same route, empty query, group, FunctionKey, count, `Enabled` status, and Refresh control. UI hierarchy SHA-256 was identical before and after: `46276001f5f6de5e6cfcba0195552e42e82b20e59a99ae8b27f3ba5651440c1f`. No loading, updated, replacement, polling indicator, query, or authority change appeared.
- **Result:** PASS — no silent polling or discovery during the approved idle interval.

## Deviations from Plan

### Read-only recovery adjustments

1. **Original `am start` route reset:** The initial route launch reset to the readiness route; the catalog was reopened through the visible Browse functions path before the approved probe.
2. **Stale-state force-stop/relaunch:** A stale-state relaunch/reopen was required before establishing the Task 2 baseline. It was recovery-only and did not authorize the subsequent continuity interaction.

These adjustments did not add catalog mutations, Refresh taps, typing, detail navigation, rotation, or unapproved polling.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved UI/lifecycle/time → platform discovery boundary.

## Self-Check: PASSED

- Summary file exists and records all three independent approvals, actions, before/after evidence, results, and installed authority.
- Task 3 before/after UI hierarchies are byte-identical and contain the same route, query, group, FunctionKey, count, status, and Refresh control.
- Prior recovery deviations are explicitly bounded and separated from approved interactions.
