---
gsd_state_version: 1.0
milestone: v2.0
milestone_name: App Functions Explorer
current_phase: 11
current_phase_name: Independent Todo Verification
status: planning
stopped_at: Completed 07-11-PLAN.md
last_updated: "2026-07-28T01:35:24.798Z"
last_activity: 2026-07-28
last_activity_desc: Phase 10 complete, transitioned to Phase 11
progress:
  total_phases: 6
  completed_phases: 6
  total_plans: 43
  completed_plans: 43
  percent: 100
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-07-23)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Phase 07 — Provider-Neutral Function Catalog

## Current Position

Phase: 11 — Independent Todo Verification
Plan: Not started
Status: Ready to plan
Last activity: 2026-07-28 — Phase 10 complete, transitioned to Phase 11

Progress: ███████░░░ 67%

## Performance Metrics

**Velocity:**

- Total plans completed: 29
- Average duration: -
- Total execution time: -

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 1 | In progress |

**Recent Trend:**

- Last 5 plans: -
- Trend: No current-milestone data

| Phase 06 P01 | 10 min | 2 tasks | 8 files |
| Phase 06 P02 | 11 min | 1 tasks | 5 files |
| Phase 06 P04 | 11 min | 1 tasks | 4 files |
| Phase 06 P03 | 12 min | 2 tasks | 10 files |
| Phase 06 P06 | 7 min | 1 tasks | 7 files |
| Phase 06 P05 | 23 min | 2 tasks | 9 files |
| Phase 06 P09 | 13 min | 2 tasks | 7 files |
| Phase 06 P08 | 34 min | 1 tasks | 1 files |
| Phase 06 P07 | 1h 32m | 1 tasks | 6 files |
| Phase 07 P01 | 9 min | 2 tasks | 3 files |
| Phase 07 P02 | 8 min | 2 tasks | 5 files |
| Phase 07 P03 | 5 min | 2 tasks | 4 files |
| Phase 07 P04 | 9 min | 2 tasks | 4 files |
| Phase 07 P05 | 6 min | 2 tasks | 4 files |
| Phase 07 P07 | 1200 | 3 tasks | 1 files |
| Phase 07 P09 | ~6 min | 2 tasks | 1 files |
| Phase 07 P11 | ~10 min | 2 tasks | 1 files |

## Accumulated Context

### Decisions

Decisions are logged in PROJECT.md Key Decisions table.
Recent decisions affecting current work:

- [v2.0]: Build an independent privileged Explorer with reusable generic AOSP 16 integration.
- [v2.0]: Require explicit confirmation for every immutable invocation request.
- [v2.0]: Support scalar, string-enum, nullable/optional, and one-shallow-object inputs; block deeper schemas truthfully.
- [v2.0]: Persist only sanitized invocation identity and presence/type/shape evidence.
- [Roadmap]: Keep confirmation and execution together as one complete user workflow.
- [Phase 06]: Keep Explorer and its smoke provider as separate Android applications with no Gradle project dependencies. — Preserves the locked provider-independent D-03 boundary.
- [Phase 06]: Run API 36 Robolectric tests with a Java 21 test launcher while preserving Java 17 production bytecode. — Robolectric 4.16 requires Java 21 for SDK 36 sandboxes.
- [Phase 06]: Treat host builds as module-boundary evidence only; product placement, grants, indexing, visibility, and Binder execution remain unproven. — Maintains the locked D-17 acceptance-authority boundary.
- [Phase 06]: Treat AndroidX AppFunctionManager nullability, not API level alone, as the App Functions support authority. — Manager availability is the API 36 runtime support signal.
- [Phase 06]: Report canPackageQuery failure as not found or filtered. — Android cannot distinguish an absent target from one hidden by package visibility at this probe.
- [Phase 06]: Keep host readiness evidence non-authoritative for product placement, grants, installed visibility, indexing, and Binder execution. — Preserves the locked D-17 clean-image acceptance boundary.
- [Phase 06]: Keep the verification provider to one global zero-argument function returning a bounded immutable marker. — Preserves D-15 harmlessness and independent cross-package fixture identity.
- [Phase 06]: Present passing readiness evidence as local probes and repeat the clean-image acceptance limitation rather than claiming installed product proof. — Maintains the D-17 acceptance-authority boundary.
- [Phase 06]: Derive the only downstream action from aggregate readiness and bind it to the fixed smoke package and function. — Prevents blocked or arbitrary targets from reaching review or execution.
- [Phase 06]: Keep eight dashboard cards visible across loading, error, blocked, refresh, and ready states. — Preserves deterministic, copyable diagnostics in every launch state.
- [Phase 06]: Make validator refusal exit, stage, and stable message independently binding contract fields. — Prevents arbitrary failures from masquerading as expected evidence.
- [Phase 06]: Require exact human-produced review evidence instead of automating around the Explorer authorization UI. — Preserves the fixed human authorization boundary.
- [Phase 06]: Keep AOSP-02 and AOSP-04 open until approved clean-image acceptance under D-17. — Host validator contracts do not prove an installed product.
- [Phase 06]: Keep readiness probing and fixed smoke dispatch as separate narrow interfaces while the AndroidX gateway implements both. — Preserves focused readiness fakes and isolates one fixed execution surface.
- [Phase 06]: Store only bounded local smoke states and categories; compare and discard raw provider marker/error content at the execution boundary. — Prevents untrusted cross-package payloads from entering presentation state.
- [Phase 06]: Keep AOSP-04 open until approved clean-image installed Binder acceptance under D-17. — Host tests and release assembly prove state-machine and build behavior only.
- [Phase 06]: Keep AOSP-02 open until the approved clean-image product gate verifies placement, grants, scoped visibility, metadata, and human-authorized execution under D-17. — Plan 06-09 validates a reusable host-side bundle only and cannot establish product-specific runtime facts.
- [Phase 06]: Bind the selected Android 16 product to manifest commit 6dc9af1 and pinned manifest SHA-256 a0464b8e, not the moving branch name alone. — Preserves immutable D-17 source authority.
- [Phase 06]: Use only the current interactive Android user and exclude profile-only execution. — Keeps installed package, visibility, and Binder evidence bound to one explicit user.
- [Phase 06]: Poll metadata every 5 seconds for at most 24 attempts and 120 seconds, retrying only successful empty-index results. — Makes indexing latency bounded without retrying terminal platform failures.
- [Phase 06]: Existing BP4A images remain target-build evidence only; Plan 06-07 must rebuild and re-prove all installed claims. — Prevents pre-integration artifacts from satisfying clean-image acceptance.
- [Phase 06]: Preserve pre-existing AOSP product edits and add only the explicitly approved Explorer inherit line. — The selected product makefile contained unrelated builder work that must not be overwritten or reformatted.
- [Phase 06]: Mirror each APK manifest's exact optional uses-libraries in the Soong imports. — Keeping normal AOSP class-loader-context enforcement is safer and more truthful than using product-wide relaxation flags.
- [Phase 06]: Use dumpsys permission evidence only after the exact BP4A unsupported pm check-permission result. — The narrow fallback supports the approved platform while rejecting absent, denied, or ambiguous authorization evidence.
- [Phase 06]: Bind installed APK evidence to artifact source commit ffdaec990e80bb8ed28ba307b5f58755a9f1e7d9. — That commit produced the restaged APK and corrected bundle inputs; the later commit changed verifier compatibility only.
- [Phase 07]: Treat alpha10 empty description defaults as absent metadata and normalize them to Not advertised.
- [Phase 07]: Preserve reference and composition identity as explicit stable-path rows with bounded traversal.
- [Phase 07]: Return Explorer-owned normalized functions from the gateway so AndroidX preview metadata cannot leak into repository state. — Preserves the provider-neutral repository and presentation boundary.
- [Phase 07]: Interpret AppSearch result codes inside the preview gateway without adding AppSearch as a direct Explorer dependency. — Keeps alpha10 implementation details behind the gateway and honors the no-new-dependency constraint.
- [Phase 07]: Keep package name authoritative and use application label only for display and primary ordering. — Prevents label collisions or failures from spoofing stable application identity.
- [Phase 07]: Retain exact query text in UI state while trimming only the local literal matching needle. — Preserves developer-visible input while keeping D-07 matching deterministic.
- [Phase 07]: Represent successful empty and no-match as derived Ready projections rather than failures. — Keeps D-19 successful states disjoint from permission, visibility, metadata, and platform failures.
- [Phase 07]: Combine cancellation with monotonic load generations so superseded discovery cannot publish. — Prevents even a cancellation-suppressing loader from replacing newer authority.
- [Phase 07]: Resolve detail by FunctionKey against the current snapshot so removed metadata is never retained. — Keeps detail presentation bound to the atomically current catalog.
- [Phase 07]: Keep package and function keys in semantics and callbacks while rendering provider labels and metadata only as inert selectable text. — Preserves authoritative identity and prevents provider text from becoming an action surface.
- [Phase 07]: Encode detail section order in lazy-list placement and stable semantic descriptions. — Makes the summary-first contract directly testable on the host.
- [Phase 07]: Represent a removed selected function as a bounded back-only detail state. — Prevents stale metadata from surviving current snapshot replacement.
- [Phase 07]: Create the catalog ViewModel only on the first readiness-authorized catalog entry. — Preserves one automatic discovery and retains the current snapshot and query across detail navigation.
- [Phase 07]: Carry only FunctionKey in detail route state. — Current metadata is always resolved against the authoritative CatalogViewModel snapshot.
- [Phase 07]: Keep fixed smoke execution independent from generic catalog browsing. — Preserves the Phase 6 authorization boundary while catalog and detail remain inspection-only.
- [Phase 07]: Treat disabled-provider readiness gating as explicit initial discovery failure, never as successful empty catalog.
- [Phase 07]: Keep Task 1, Task 2, and Task 3 approvals and installed authority records separate under D-21.
- [Phase 07]: Keep provider mutation and changed-snapshot Refresh under separate approvals; local tests remain preconditions, not installed authority.
- [Phase 07]: Do not claim an installed stale failure category when setup was rejected as non-changeable on this image.
- [Phase 07]: Treat the user-provided pass as checklist evidence and distinguish it from local automated tests and any unobserved exact error category.

### Pending Todos

None yet.

### Blockers/Concerns

- [Phase 8] Plan against the pinned AppFunctions alpha10 metadata and builder behavior; older examples may not match.
- [Phase 9] Installed verification must cover metadata races and exact typed exception mapping without cancellation or retry claims.

## Quick Tasks Completed

| Task | Date | Summary |
|------|------|---------|
| `260728-elh-change-explorer-text-actions-to-accessib` | 2026-07-28 | Replaced requested Explorer text actions with accessible icon buttons; focused and full Explorer tests pass. |
| `260728-exc-refine-explorer-layouts-with-bottom-navi` | 2026-07-28 | Added top-level bottom navigation, removed duplicate readiness navigation buttons, and refined history/form controls; full Explorer tests pass. |
| `260728-f8t-refine-explorer-tab-headers-and-remove-r` | 2026-07-28 | Renamed tab headers and removed redundant bottom safe-area padding; focused and full Explorer tests pass. |
| `260728-fe1-simplify-function-details-and-move-histo` | 2026-07-28 | Moved history clear to the header and simplified Function details schema presentation; full Explorer tests pass. |

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Execution | In-flight cancellation and rollback-ambiguity UX (EXEC-07) | Future | v2.0 requirements |
| History hardening | Explicit Room upgrade coverage and adversarial secret-leakage proof (HIST-07, HIST-08) | Future | v2.0 requirements |
| Extended verification | Clean-build evidence bundle, artifact/fingerprint hash binding, and extended configuration/accessibility matrix (VERI-04–06) | Future | v2.0 requirements |
| Expanded schemas | Recursive objects, arrays, references, unions, compositions, bytes, Parcelables, and activity scope (FORM-07) | Future | v2.0 requirements |

## Session Continuity

Last session: 2026-07-27T01:18:31.491Z
Stopped at: Completed 07-11-PLAN.md
Resume file: None

## Operator Next Steps

- Plan 07-07 requires a separate fresh approval before opening Explorer or the catalog.
