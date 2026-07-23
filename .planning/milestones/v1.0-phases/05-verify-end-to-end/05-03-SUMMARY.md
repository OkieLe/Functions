---
phase: 05-verify-end-to-end
plan: "03"
subsystem: testing
tags: [android-app-functions, adb, human-uat, diagnostics, stable-id]

requires:
  - phase: 05-verify-end-to-end
    plan: "02"
    provides: Passing normalized installed provider evidence with the execution-history caveat
provides:
  - Canonical pending five-observation visual UAT contract for the six-function lifecycle
  - Exact executor-owned fresh-install, force-stop, stable-ID, Todo, and Diagnostics procedure
  - Traceability links that preserve pending human judgment and deferred external-Agent proof
affects: [05-04-human-uat, milestone-verification, VERI-08]

tech-stack:
  added: []
  patterns:
    - Executor-owned adb actions with human-only visible-state judgment
    - Separate pending human evidence from passing installed machine evidence

key-files:
  created:
    - .planning/phases/05-verify-end-to-end/05-UAT.md
  modified:
    - .planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md
    - .planning/phases/05-verify-end-to-end/05-VALIDATION.md

key-decisions:
  - "Reuse the fixed Plan 05-02 lifecycle fixture and D-06 order while requiring a separate fresh installation for the visual UAT."
  - "Keep all five human observations pending until Plan 05-04 and preserve intended external-Agent proof as deferred."
  - "Do not mark VERI-08 complete when preparing its checklist; only explicit Plan 05-04 human passes may close it."

patterns-established:
  - "Visible-proof handoff: the executor owns every adb/open/close action, while the human supplies only one observation result at each locked checkpoint."
  - "Stable-ID continuity: capture identity only from create and reuse that exact value across all later calls and visible checks."

requirements-completed: []

coverage:
  - id: D1
    description: The canonical pending UAT defines one fresh-install six-call lifecycle, four mutation observations, and one final Diagnostics observation without interactive verifier prompts.
    verification:
      - kind: other
        ref: '05-03 artifact structure and exact-order assertions against .planning/phases/05-verify-end-to-end/05-UAT.md'
        status: pass
    human_judgment: false
  - id: D2
    description: The installed Todo and Diagnostics UIs visibly match all five prepared observations for the same returned stable ID.
    requirement: VERI-08
    verification: []
    human_judgment: true
    rationale: "The checklist is intentionally pending; visible installed-state judgment occurs only in Plan 05-04."

duration: 4min
completed: 2026-07-22
status: complete
---

# Phase 5 Plan 3: Guided Six-Call Visual UAT Contract Summary

**A canonical pending UAT now fixes the fresh-install six-call stable-ID journey and five Todo/Diagnostics observations without conflating human judgment, installed machine evidence, or deferred external-Agent proof.**

## Performance

- **Duration:** 4 min
- **Started:** 2026-07-22T08:02:46Z
- **Completed:** 2026-07-22T08:07:00Z
- **Tasks:** 1
- **Files modified:** 3

## Accomplishments

- Defined the exact D-06 lifecycle—create, reschedule, list, complete, search, delete—with force-stop/no-open-activity preconditions and one create-returned stable ID reused throughout.
- Prepared four separately pending Todo-state observations and one pending six-record Diagnostics observation for Plan 05-04.
- Linked VERI-07/VERI-08 matrix and validation evidence to the canonical checklist while retaining the installed report's caveat and explicit external-Agent deferment.

## Task Commits

Each task was committed atomically:

1. **Task 1: Define the guided six-call visual UAT contract** - `191d956` (docs)

## Files Created/Modified

- `.planning/phases/05-verify-end-to-end/05-UAT.md` - Pending executor-driven/human-judged five-observation contract.
- `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` - Links VERI-07/08 to the prepared but unexecuted UAT.
- `.planning/phases/05-verify-end-to-end/05-VALIDATION.md` - Marks UAT preparation green while leaving Plan 05-04 human proof pending.

## Decisions Made

- Reused the fixed `P5 lifecycle stable ID` fixture and dates from the installed machine lifecycle so the two evidence halves tell the same auditable story.
- Required a separate fresh installation and exactly six calls so the final Diagnostics list cannot be polluted by machine error/edge assertions.
- Kept `requirements-completed` empty because this plan prepares VERI-08 evidence but does not satisfy the pending human requirement; VERI-07 was already completed by installed proof.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 05-04 can execute the checklist one visible checkpoint at a time without improvising caller identity, fixtures, function order, stable-ID handling, or pass criteria.
- All five observations remain explicitly pending; no human proof has been claimed early.
- End-to-end discovery and invocation through the intended external AI Agent application remains deferred beyond v1.

## Self-Check: PASSED

- `05-UAT.md` exists and contains all six unique function names in the locked D-06 order.
- Exactly five human observations are present, and every `result` remains `pending`.
- Each call explicitly requires force-stop with no open activity; Calls 2 through 6 reuse the create-returned stable ID.
- Task commit `191d956` exists; `git diff --check` passed; the installed verifier and device state were not touched.

---
*Phase: 05-verify-end-to-end*
*Completed: 2026-07-22*
