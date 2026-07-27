---
phase: 07-provider-neutral-function-catalog
plan: "12"
subsystem: installed-discovery
tags: [catalog, detail, large-font, rotation, adb, blocking-human]
requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "11"
    provides: installed verification state and separate approval boundaries
provides:
  - separately approved installed detail, large-font, and rotation evidence
affects: [phase-07-closeout, installed-verification]
tech-stack:
  added: []
  patterns: [fresh approval per installed interaction, installed-versus-local authority distinction]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-12-SUMMARY.md]
  modified: []
key-decisions:
  - "Keep detail, large-font, and rotation as three independent installed approvals."
  - "Treat local Gradle tests as unavailable preconditions when the required Gradle 9.5 distribution is absent; installed observations remain authoritative."
requirements-completed: [DISC-01, DISC-04, DISC-05]
coverage:
  - id: D1
    description: "Installed detail preserves metadata hierarchy, absence/deprecation markers, and normal Back without execution."
    requirement: DISC-01
    verification:
      - kind: manual_procedural
        ref: "Approved detail-and-back inspection on emulator-5554"
        status: pass
    human_judgment: true
    rationale: "Installed UI navigation and metadata rendering require direct operator observation."
  - id: D2
    description: "Installed catalog and detail remain reachable at font scale 1.3."
    requirement: DISC-04
    verification:
      - kind: manual_procedural
        ref: "Approved large-font inspection on emulator-5554, font_scale=1.3"
        status: pass
    human_judgment: true
    rationale: "Configuration-dependent clipping and reachability require direct installed observation."
  - id: D3
    description: "Installed rotation preserves catalog/detail reachability and snapshot identity."
    requirement: DISC-05
    verification:
      - kind: manual_procedural
        ref: "Approved rotation inspection on emulator-5554, wm user-rotation lock 1"
        status: pass
    human_judgment: true
    rationale: "Rotation recreation and snapshot authority require direct installed observation."
metrics:
  duration: "~35 min"
  completed: "2026-07-27"
status: complete
---

# Phase 07 Plan 12: Installed Detail and Configuration Evidence Summary

**Three separately approved installed interactions verified detail metadata, 1.3 large-font reachability, and landscape rotation without function execution or Refresh.**

## Task 1 — Detail and Back

- **Approval:** `APPROVE 07-12 TASK 1 DETAIL AND BACK INSPECTION ON emulator-5554`.
- **FunctionKey:** `io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution`.
- **Observed:** Summary-first order; application/package/function identity; Enabled state; Parameters `Not advertised`; Response schema `Not advertised`; response path/type/presence/nullability/depth/children metadata; Scope and deprecation both `Not advertised`.
- **Navigation:** No form, review, or execute affordance. One Back returned to the same catalog provider row, FunctionKey, Enabled state, and Refresh surface.
- **Authority:** Installed Explorer on `emulator-5554`; local tests were not used as installed authority.

## Task 2 — Large Font

- **Approval:** `APPROVE 07-12 TASK 2 LARGE-FONT INSPECTION ON emulator-5554`.
- **Configuration:** Android `font_scale=1.3`.
- **Observed:** Readiness controls, search (`Filter functions`), Refresh, application group/package, last function row, detail sections, schema rows, Scope/deprecation, and Back remained reachable without clipped actions. The catalog returned unchanged after Back.
- **Authority:** Installed Explorer on `emulator-5554`; no rotation, Refresh, execution, or provider mutation occurred under this approval.

## Task 3 — Rotation

- **Approval:** `APPROVE 07-12 TASK 3 ROTATION INSPECTION ON emulator-5554`.
- **Configuration:** One supported `wm user-rotation lock 1` transition; hierarchy reported `rotation="1"` and landscape bounds `[0,0][2424,1080]`.
- **Observed:** After rotation, readiness was recreated and passed without a provider mutation or Refresh. Re-entered catalog showed search, Refresh, the same provider group and FunctionKey. Scrolling brought the last row fully into view. Detail scrolling reached Summary, Identity, Parameters, Response schema, response schema rows, Scope and deprecation; Back returned to the same catalog snapshot.
- **Snapshot authority:** No Refresh or execution was invoked; same provider/function identity and Enabled state remained visible. Rotation did not replace the catalog snapshot.

## Deviations from Plan

### Auto-fixed / blocking issues

1. **Rule 3 — Gradle precondition unavailable:** The planned `FunctionDetailScreenTest` command could not run because the Gradle 9.5 distribution was absent; the available Gradle 8.13 binary is rejected by AGP 9.3.0. No source changes were made and installed evidence was recorded directly.
2. **Supported rotation syntax:** `wm set-user-rotation` was unsupported; the approved rotation was completed with the platform-supported `wm user-rotation lock 1` command.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved installed UI/configuration boundary.

## Self-Check: PASSED

- Three independent approval/result/authority records are present.
- Detail metadata and Back behavior are recorded without execution.
- Large-font and rotation reachability observations are distinguished from local test authority.
- No function execution or Refresh occurred during the three approved interactions.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-27*
