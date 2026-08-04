---
gsd_state_version: 1.0
milestone: v2.4
milestone_name: SDK Cleanup & Explorer Migration
status: planning
last_updated: "2026-08-04T09:17:54.137Z"
last_activity: 2026-08-04
progress:
  total_phases: 5
  completed_phases: 0
  total_plans: 0
  completed_plans: 0
  percent: 0
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-08-04)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Phase 22 — Public Workflow & Authority Reset

## Current Position

Phase: 22 of 26 (Public Workflow & Authority Reset)
Plan: —
Status: Ready to plan
Last activity: 2026-08-04 — Created the v2.4 roadmap with five dependency-ordered phases and complete requirement traceability.

Progress: [░░░░░░░░░░] 0%

## Performance Metrics

**Velocity:**

- Total plans completed: 127 (previous milestones)
- Current-milestone plans completed: 0
- Total execution time: —

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 43 | Shipped in v2.0 |
| 12–14 | 21 | Shipped in v2.1 |
| 15–17 | 11 | Shipped in v2.2 |
| 18–21 | 24 | Shipped in v2.3 |
| 22–26 | 0 | Planned in v2.4 |

## Accumulated Context

### Decisions

- [v2.4]: Make one intentional public SDK break; remove pre-release compatibility and migration-only paths.
- [v2.4]: Keep host contracts organized as discovery → selection → preparation → invocation → diagnostics, while Android privately mints authority.
- [v2.4]: Preserve exact target recheck, cancellation, one dispatch, typed outcomes, and fail-open diagnostics through Android decomposition.
- [v2.4]: Explorer is package-scoped and public-SDK-only; it owns presentation, never transport authority or a second diagnostic store.
- [v2.4]: Final privileged Android 16+/AOSP proof is a required acceptance artifact, not replaced by local or artifact tests.

### Pending Todos

None yet.

### Blockers/Concerns

- Phase 26 requires an authorized Android 16+/AOSP environment; capture exact image, permission, visibility, and artifact evidence during acceptance.

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Explorer | Global cross-package catalog discovery | Deferred | v2.4 |
| Schema | Arbitrary recursive App Functions schema rendering | Deferred | v2.4 |
| History | Legacy history import, migration, dual-write, retention, or clear API | Deferred | v2.4 |

## Session Continuity

Last session: 2026-08-04
Stopped at: Created v2.4 roadmap; Phase 22 is ready for planning.
Resume file: None

## Operator Next Steps

- Start Phase 22 with `/gsd-plan-phase 22`.
