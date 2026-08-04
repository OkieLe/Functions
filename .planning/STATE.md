---
gsd_state_version: 1.0
milestone: v2.3
milestone_name: SDK Quality & Migration Readiness
current_phase: 21
current_phase_name: Consumer Release Readiness
status: verifying
stopped_at: Completed 21-03-PLAN.md
last_updated: "2026-08-04T07:21:49.497Z"
last_activity: 2026-08-04
last_activity_desc: Phase 21 execution started
progress:
  total_phases: 4
  completed_phases: 4
  total_plans: 23
  completed_plans: 23
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-08-03)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Phase 21 — Consumer Release Readiness

## Current Position

Phase: 21 (Consumer Release Readiness) — EXECUTING
Plan: 4 of 4
Status: Phase complete — ready for verification
Last activity: 2026-08-04 — Phase 21 execution started

Progress: ░░░░░░░░░░ [██████████] 100%

## Performance Metrics

**Velocity:**

- Total plans completed: 103 (previous milestones)
- Current-milestone plans completed: 0
- Total execution time: —

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 43 | Shipped in v2.0 |
| 12–14 | 21 | Shipped in v2.1 |
| 15–17 | 11 | Shipped in v2.2 |
| 18–21 | 0 | Planned in v2.3 |
**Per-Plan Metrics:**

| Plan | Duration | Tasks | Files |
|------|----------|-------|-------|
| Phase 18-public-contract-reset P00 | 18min | 1 tasks | 1 files |
| Phase 18-public-contract-reset P01 | 18min | 2 tasks | 14 files |
| Phase 18-public-contract-reset P02 | 27min | 2 tasks | 16 files |
| Phase 18-public-contract-reset P04 | 5m | 2 tasks | 8 files |
| Phase 18-public-contract-reset P05 | 10m | 2 tasks | 4 files |
| Phase 19-exact-invocation-reliability P01 | 24min | 2 tasks | 9 files |
| Phase 19-exact-invocation-reliability P02 | 16m | 2 tasks | 6 files |
| Phase 19-exact-invocation-reliability P04 | 25min | 2 tasks | 4 files |
| Phase 19 P06 | 18m | 2 tasks | 4 files |
| Phase 19 P10 | 15m | 2 tasks | 15 files |
| Phase 19-exact-invocation-reliability P11 | 18m | 2 tasks | 5 files |
| Phase 20-durable-diagnostics P01 | 24min | 2 tasks | 15 files |
| Phase 20-durable-diagnostics P02 | 18min | 2 tasks | 6 files |
| Phase 20 P03 | 6min | 2 tasks | 4 files |
| Phase 20 P04 | 18min | 2 tasks | 4 files |
| Phase 21 P00 | 2min | 2 tasks | 6 files |
| Phase 21 P01 | 6min | 2 tasks | 5 files |
| Phase 21 P02 | 7min | 2 tasks | 5 files |
| Phase 21 P03 | 12min | 2 tasks | 5 files |

## Accumulated Context

### Decisions

- [v2.3]: Make one intentional Android-free public API break; do not carry ambiguous compatibility shims.
- [v2.3]: Preserve explicit host discovery, selection, confirmation, one dispatch, and typed outcomes; never retry, replay, batch, or substitute a target.
- [v2.3]: Keep Android platform details and Room diagnostics private; diagnostics are observational and fail open.
- [v2.3]: Explorer production migration remains deferred; this milestone ends with public-flow fit assessment only.
- [Phase ?]: Use Kotlin 2.2.10 built-in legacy ABI tasks with agent-sdk-api/api/agent-sdk-api.api as the v2.3 baseline.
- [Phase ?]: Approved v2.3 staged SDK facade: only PreparedInvocation.invoke() dispatches, and diagnostics stay on AppFunctionSdkClient.
- [Phase ?]: Retired public structural selection authority is represented only by Android-internal issued witnesses for legacy transport tests.
- [Phase ?]: Future host tests script only public staged values and observe calls rather than receiving Android transport authority.
- [Phase ?]: The host fixture renders immutable confirmation before its explicit approval invokes a one-shot prepared call.
- [Phase ?]: Use Kotlin 2.2.10 built-in legacy ABI validation to lock the approved v2.3 staged public contract.
- [Phase ?]: Keep v2.3 migration guidance fixture-backed and public-only, with no Android transport authority or compatibility shim.
- [Phase ?]: Cancelled callers observe CancellationException while the bridge records a private terminal cancellation outcome.
- [Phase ?]: Every post-dispatch terminal outcome owns the correlation ID used by its diagnostic record.
- [Phase ?]: Map exact-proof failures to STALE_SELECTION while retaining closed availability mappings.
- [Phase ?]: Use API-37 enabled state as private evidence without fabricating a version token.
- [Phase ?]: Use release R8 shrinking with explicit AppFunctionSdk factory keep rules so implementation seams are not stable consumer ABI.
- [Phase ?]: Use a Java package-private SQLite store so diagnostics controls cannot become host API.
- [Phase ?]: D-18 facade-only public contract is checked at source/API level; Kotlin-private helper JVM visibility is unsupported.
- [Phase ?]: Retained Kotlin bridge preserves exact issued-target recheck, cancellation signal delivery, one terminal diagnostic, and no replay.
- [Phase ?]: RUN-04 protects only the two documented AppFunctionSdk.create facade overloads; JVM-visible Kotlin helpers are unsupported internals.
- [Phase ?]: Diagnostics are disabled without a client namespace and store only its SHA-256 digest.
- [Phase ?]: Terminal observation admits a fixed-redacted envelope without awaiting persistence.
- [Phase ?]: Cursor HMAC binds namespace digest, normalized selectors, page size, snapshot, and stable seek key.
- [Phase ?]: Reconfiguration is the sole diagnostics recovery boundary; invocation never retries or changes outcome.
- [Phase ?]: Preserve v1 and v2 diagnostic history with direct explicit migrations into the current safe envelope.
- [Phase ?]: Keep failing-store injection and terminal drain hooks private to the reflection-only Android tracer path.
- [Phase ?]: Use :agent-sdk-api:checkLegacyAbi for normal release verification; reserve updateLegacyAbi for reviewed baseline updates with migration guidance.
- [Phase ?]: Prove artifact-only SDK consumption with a fixture-owned Maven staging repository and independent API-36 Robolectric consumer.
- [Phase ?]: Host fixture tests resolve staged release artifacts through settings-owned dependency resolution.
- [Phase ?]: Artifact-only API-36 smoke checks documented public outcomes and does not claim privileged dispatch proof.
- [Phase ?]: Normal release verification uses checkLegacyAbi; updateLegacyAbi follows a reviewed generated diff and migration-guide review.
- [Phase ?]: Only the two AppFunctionSdk.create factories returning the portable client are supported Android facade ABI.
- [Phase ?]: Privileged AOSP remains an explicit non-blocking unrun record with no current owner or inferred proof.
- [Phase ?]: Future Explorer fit is limited to five checked public fixture flows and does not create a production migration commitment.

### Pending Todos

None yet.

### Blockers/Concerns

- Phase 20 planning accepted by developer override on 2026-08-04 with unresolved plan-checker findings: migration proof ordering, an optional D-16 checkpoint branch, a missing forced-failure injection seam, normal client-recreation coverage for D-04, and decision-coverage gap D-17. Re-surface before/during execution and verification.
- Confirm App Functions alpha10 API 36/37 runtime behavior and select a Kotlin-2.2-compatible Binary Compatibility Validator version during Phase 19 planning.

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Explorer | Production migration to the revised SDK | Future | v2.3 |
| Runtime | Privileged Android 16+/AOSP host integration proof beyond the v2.3 release matrix | Future | v2.3 |

## Session Continuity

Last session: 2026-08-04T07:21:49.491Z
Stopped at: Completed 21-03-PLAN.md
Resume file: None
