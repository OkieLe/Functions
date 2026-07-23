---
gsd_state_version: 1.0
milestone: v2.0
milestone_name: App Functions Explorer
current_phase: 6
current_phase_name: Authorized Explorer Foundation
status: ready_to_plan
stopped_at: Phase 6 context gathered
last_updated: "2026-07-23T10:03:14.016Z"
last_activity: 2026-07-23
last_activity_desc: v2.0 roadmap created with 30/30 committed requirements mapped
progress:
  total_phases: 6
  completed_phases: 0
  total_plans: 0
  completed_plans: 0
  percent: 0
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-07-23)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Phase 6 — Authorized Explorer Foundation

## Current Position

Phase: 6 of 11 (Authorized Explorer Foundation)
Plan: 0 of TBD in current phase
Status: Ready to plan
Last activity: 2026-07-23 — v2.0 roadmap created with 30/30 committed requirements mapped

Progress: ░░░░░░░░░░ 0%

## Performance Metrics

**Velocity:**

- Total plans completed: 28
- Average duration: -
- Total execution time: -

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 0 | Not started |

**Recent Trend:**

- Last 5 plans: -
- Trend: No current-milestone data

## Accumulated Context

### Decisions

Decisions are logged in PROJECT.md Key Decisions table.
Recent decisions affecting current work:

- [v2.0]: Build an independent privileged Explorer with reusable generic AOSP 16 integration.
- [v2.0]: Require explicit confirmation for every immutable invocation request.
- [v2.0]: Support scalar, string-enum, nullable/optional, and one-shallow-object inputs; block deeper schemas truthfully.
- [v2.0]: Persist only sanitized invocation identity and presence/type/shape evidence.
- [Roadmap]: Keep confirmation and execution together as one complete user workflow.

### Pending Todos

None yet.

### Blockers/Concerns

- [Phase 6] Confirm the selected Android 16 branch/product, App Functions feature availability, restricted permission grant, same-partition allowlist, and scoped package visibility on a clean image.
- [Phase 8] Plan against the pinned AppFunctions alpha10 metadata and builder behavior; older examples may not match.
- [Phase 9] Installed verification must cover metadata races and exact typed exception mapping without cancellation or retry claims.

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Execution | In-flight cancellation and rollback-ambiguity UX (EXEC-07) | Future | v2.0 requirements |
| History hardening | Explicit Room upgrade coverage and adversarial secret-leakage proof (HIST-07, HIST-08) | Future | v2.0 requirements |
| Extended verification | Clean-build evidence bundle, artifact/fingerprint hash binding, and extended configuration/accessibility matrix (VERI-04–06) | Future | v2.0 requirements |
| Expanded schemas | Recursive objects, arrays, references, unions, compositions, bytes, Parcelables, and activity scope (FORM-07) | Future | v2.0 requirements |

## Session Continuity

Last session: 2026-07-23T10:03:14.002Z
Stopped at: Phase 6 context gathered
Resume file: .planning/phases/06-authorized-explorer-foundation/06-CONTEXT.md

## Operator Next Steps

- Review and approve the proposed v2.0 roadmap.
- After approval, plan Phase 6 with `$gsd-plan-phase 6`.
