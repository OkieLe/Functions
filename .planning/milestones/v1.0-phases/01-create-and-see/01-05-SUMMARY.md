---
phase: 01-create-and-see
plan: "05"
subsystem: installed-verification
tags: [android-app-functions, adb, api-36, room, persistence]
requires:
  - phase: 01-create-and-see
    plan: "04"
    provides: Generated createTodo service, packaged metadata, and stable structured result
provides:
  - Repeatable fail-fast installed API 36 App Functions verifier
  - Installed metadata and activity-closed createTodo execution evidence
  - Human-confirmed stable Todo correlation across reopen and full emulator reboot
affects: [01-06, 01-07, installed-uat, phase-5-agent-integration]
tech-stack:
  added: []
  patterns: [single-authorized-target preflight, explicit lifecycle evidence gates, stable-ID correlation]
key-files:
  created: [scripts/verify-installed-phase1.sh, .planning/phases/01-create-and-see/01-INSTALLED-UAT.md]
  modified: []
key-decisions:
  - "Treat installed shell discovery/execution as provider proof only; external AI Agent visibility and privilege remain a Phase 5 environment precondition."
patterns-established:
  - "Installed evidence records exact target identity, commands, timestamps, structured result fields, and independent PASS gates without collecting unrelated device data."
requirements-completed: [TODO-03, FUNC-01]
coverage:
  - id: D1
    description: "An installed API 36 target discovers createTodo and executes it while Todo - AI is closed."
    requirement: FUNC-01
    verification:
      - kind: manual_procedural
        ref: ".planning/phases/01-create-and-see/01-INSTALLED-UAT.md#Metadata and discovery / Activity-closed execution"
        status: pass
    human_judgment: false
  - id: D2
    description: "The installed result's stable Todo survives UI reopen and a real target reboot with identical fields."
    requirement: TODO-03
    verification:
      - kind: manual_procedural
        ref: ".planning/phases/01-create-and-see/01-INSTALLED-UAT.md#First reopen correlation / Reboot and reopen persistence"
        status: pass
      - kind: other
        ref: "01-05-PLAN.md Task 2 exact field equality assertion"
        status: pass
    human_judgment: false
duration: 45 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 5: Installed API 36 Proof Summary

**A real API 36 emulator discovered and invoked createTodo while the activity was closed, then retained the same stable Todo through reopen and full device reboot.**

## Performance

- **Duration:** 45 min
- **Started:** 2026-07-21T03:03:57Z
- **Completed:** 2026-07-21T03:48:38Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments

- Added a fail-fast installed verifier that requires one authorized API 36 target, boot completion, App Functions shell capabilities, successful install, exact metadata, and a structured activity-closed result.
- Captured installed metadata for `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo` and correlated returned stable ID `8c1c1ba7-6f40-4516-b32a-027946c01575` to the visible Todo.
- Confirmed the same description, due date, completion state, and stable ID after first reopen and after emulator reboot plus cold launch.

## Task Commits

Each task was committed atomically:

1. **Task 1: Automate the installed API 36 preflight and evidence sequence** - `154c75a` (chore)
2. **Task 2: Prove activity-closed execution and device-restart persistence** - `531a443` (test)

## Files Created/Modified

- `scripts/verify-installed-phase1.sh` - Validates the authorized target and captures deterministic installed discovery and invocation output.
- `.planning/phases/01-create-and-see/01-INSTALLED-UAT.md` - Records target identity, metadata, structured result, reopen correlation, reboot timestamps, and explicit PASS gates.

## Decisions Made

- Kept external AI Agent privilege explicitly out of this proof. The installed shell flow proves the provider and Android platform boundary; trusted cross-application execution remains Phase 5 work.
- Used the structured invocation ID as the opaque correlation key and required all description, due-date, and completion fields to match across both UI checks.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Retried cold launch after package-manager readiness lag**
- **Found during:** Task 2 reboot/reopen proof
- **Issue:** `sys.boot_completed=1` was observed before package-manager activity resolution was ready, so the first cold-launch attempt transiently reported that MainActivity did not exist.
- **Fix:** Confirmed the installed package and registered activity after package-manager readiness, then cold-launched Todo - AI successfully without reinstalling or altering its data.
- **Files modified:** `.planning/phases/01-create-and-see/01-INSTALLED-UAT.md`
- **Verification:** User confirmed the identical Todo row after the successful cold launch; the plan's exact field-equality assertion passed.
- **Committed in:** `531a443`

**Total deviations:** 1 auto-fixed (1 blocking lifecycle-readiness issue).
**Impact on plan:** No scope change and no data reset; the successful proof still occurred after a real reboot on the same API 36 target.

## Issues Encountered

- A transient `window_dump.xml` captured an unrelated foreground application during inspection. It was verified as generated UI hierarchy output and removed without being committed or used as evidence.

## User Setup Required

None - the authorized API 36 emulator and installed build were automated by the execution flow.

## Next Phase Readiness

- Installed provider discovery, activity-closed execution, stable result correlation, and Room persistence through reboot are proven.
- Plan 01-06 can refine the visible Material UI without reopening the provider or persistence boundary.
- External Agent package visibility and execution privilege remain intentionally deferred to Phase 5.

## Self-Check: PASSED

- Both declared evidence files exist and transient inspection output is absent.
- Task commits `154c75a` and `531a443` exist in git history.
- Script syntax, required evidence terms, all four PASS gates, UUID/date formats, and returned/first-reopen/after-reboot field equality passed.
- `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
