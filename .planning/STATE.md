---
gsd_state_version: 1.0
milestone: v2.4
milestone_name: SDK Cleanup & Explorer Migration
current_phase: 26
current_phase_name: Release & Privileged Acceptance
status: executing
stopped_at: Completed 26-05-PLAN.md
last_updated: "2026-08-06T08:33:12.372Z"
last_activity: 2026-08-06
last_activity_desc: Removed manual target/manifest/evidence verification from 26-05 by explicit user override
progress:
  total_phases: 5
  completed_phases: 5
  total_plans: 27
  completed_plans: 27
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-08-04)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Phase 26 — Release & Privileged Acceptance

## Current Position

Phase: 26 (Release & Privileged Acceptance) — EXECUTING
Plan: 5 of 5
Status: Revised 26-05 for autonomous host-side closeout
Last activity: 2026-08-06 — Removed manual target/manifest/evidence verification from 26-05 by explicit user override

Progress: [██████████] 100%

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
**Per-Plan Metrics:**

| Plan | Duration | Tasks | Files |
|------|----------|-------|-------|
| Phase 22-public-workflow-authority-reset P01 | 6m | 2 tasks | 12 files |
| Phase 22-public-workflow-authority-reset P02 | 4min | 2 tasks | 7 files |
| Phase 22-public-workflow-authority-reset P03 | 18min | 2 tasks | 8 files |
| Phase 22 P04 | 7min | 3 tasks | 10 files |
| Phase 22 P05 | 10min | 2 tasks | 2 files |
| Phase 23 P04 | 24min | 2 tasks | 7 files |
| Phase 23 P05 | 16min | 2 tasks | 10 files |
| Phase 23-private-android-reliability P06 | 14m | 3 tasks | 9 files |
| Phase 23 P07 | 8m | 1 tasks | 1 files |
| Phase 23-private-android-reliability P08 | 9min | 1 tasks | 1 files |
| Phase 23 P09 | 5min | 1 tasks | 2 files |
| Phase 23 P10 | 10min | 1 tasks | 2 files |
| Phase 24 P02 | 26min | 2 tasks | 6 files |
| Phase 25 P01 | 18min | 2 tasks | 7 files |
| Phase 25 P02 | 22m | 2 tasks | 7 files |
| Phase 25 P03 | 14m | 2 tasks | 13 files |
| Phase 25 P04 | 10m | 2 tasks | 72 files |
| Phase 25 P05 | 12m | 2 tasks | 3 files |
| Phase 26 P01 | 8m | 3 tasks | 4 files |
| Phase 26-release-privileged-acceptance P02 | 6m | 2 tasks | 6 files |
| Phase 26-release-privileged-acceptance P03 | 2h 24m | 3 tasks | 10 files |
| Phase 26-release-privileged-acceptance P04 | 2m | 3 tasks | 7 files |
| Phase 26-release-privileged-acceptance P05 | 34min | 3 tasks | 7 files |

## Accumulated Context

### Decisions

- [v2.4]: Make one intentional public SDK break; remove pre-release compatibility and migration-only paths.
- [v2.4]: Keep host contracts organized as discovery → selection → preparation → invocation → diagnostics, while Android privately mints authority.
- [v2.4]: Preserve exact target recheck, cancellation, one dispatch, typed outcomes, and fail-open diagnostics through Android decomposition.
- [v2.4]: Explorer is package-scoped and public-SDK-only; it owns presentation, never transport authority or a second diagnostic store.
- [v2.4]: Final privileged Android 16+/AOSP proof is a required acceptance artifact, not replaced by local or artifact tests.
- [Phase ?]: [Phase 22]: Public staged handles are root-package interfaces; authentic authority is issued only by private Android/test-support implementations.
- [Phase ?]: [Phase 22]: The checked v2.4 ABI intentionally records abstract staged interfaces without constructors.
- [Phase ?]: D-22-03: v2.3 compatibility markers and migration guidance are deleted rather than adapted.
- [Phase ?]: D-22-03: sdkArtifactVersion=2.4.0 is the sole coordinate for staged API/AAR artifacts and nested consumer resolution.
- [Phase ?]: D-22-01: legal public staged fakes do not obtain Android dispatch authority; packaged issuer and minting access must fail compilation.
- [Phase ?]: D-22-01: exact discovery snapshot descriptor instances are the sole Android selection authority witnesses.
- [Phase ?]: D-22-01: scripted prepared calls use atomic one-shot consumption with synchronized accounting.
- [Phase ?]: D-22-03: packaged negative probes require intended-symbol compiler diagnostics for each private authority seam.
- [Phase ?]: D-22-03: API boundary checks derive staged artifact expectations from sdkArtifactVersion rather than retired literals.
- [Phase ?]: D-23-04: AppFunctionSdk is limited to two supported create overloads and delegates private composition.
- [Phase ?]: D-23-04: Android discovery routes through authority-owned support while preserving exact recheck behavior.
- [Phase ?]: D-23-05: Keep validated packaged-AAR privacy and public Room runtime scope in Phase 23; defer only real Android provider discovery→choose→prepare→invoke diagnostic-append proof to Phase 26 authorized Android 16+/AOSP acceptance.
- [Phase ?]: D-23-05: Do not add private provider/test infrastructure to the isolated Robolectric consumer to simulate the deferred Phase 26 proof.
- [Phase ?]: D-23-06: Keep composition as thin staged wiring while authority and invocation own live Android mechanisms.
- [Phase ?]: D-23-06: Diagnostic failures are owned by configuration generation so stale queue work cannot defeat explicit recovery.
- [Phase ?]: Treat internal and private Kotlin fun interfaces as private source declarations, without widening production visibility.
- [Phase ?]: Retain DiagnosticHistoryDatabase as the sole approved JVM-public Room exception.
- [Phase ?]: D-23-11: Derive Android-private FQCNs only from package/type lexical scopes and require exact current-release R8 evidence for absent source names.
- [Phase ?]: D-23-12: Reject named local Kotlin class-like declarations before visibility and binary-name derivation.
- [Phase ?]: D-23-10: Kotlin private inventory lexes Unicode and supported escaped identifiers before scope rejection or FQCN derivation.
- [Phase ?]: Public staged-AAR diagnostics prove clean history and close/recreate with only public types.
- [Phase ?]: Todo diagnostics isolation remains test-only; obsolete SDK and Explorer files are ignored inputs.
- [Phase ?]: Explorer composes only the public SDK client under a stable diagnostics namespace and keeps staged handles ephemeral.
- [Phase ?]: Explorer projects only finite public metadata shapes into canonical PortableValue arguments and makes all terminal recovery fresh-flow-only.
- [Phase ?]: Explorer reads bounded newest-first public SDK diagnostic pages without local caching, filters, or destructive controls.
- [Phase ?]: ExplorerTheme is independently owned by the ui package ahead of readiness retirement.
- [Phase ?]: MainActivity remains only a public workflow/history navigation root under ExplorerTheme.
- [Phase ?]: Explorer-side catalog, direct transport, Room diagnostics, readiness, and smoke authority are deleted; explorer-smoke-provider remains Phase 26-only.
- [Phase ?]: Explorer now depends only on the public agent-sdk-android facade.
- [Phase ?]: Explorer source/build boundary scans exclude the retained Phase 26 smoke provider.
- [Phase ?]: REL-01 uses a deterministic test-local fake that directly implements staged public workflow interfaces; it cannot claim Android runtime authority.
- [Phase ?]: AOSP-02 remains unrun until an authorized Android 16+/AOSP machine report and separate human review are available.
- [Phase ?]: D-26-02: Generic AOSP product contents are Explorer, smoke preflight, and Explorer-only allowlist; Todo is manually installed after boot.
- [Phase ?]: D-26-02: Host SHA-256 and optional release-output checks are evidence inputs, not installed AOSP acceptance.
- [Phase ?]: D-26-03: Approved exactly one manually reviewed searchTodos dispatch; no retry or replay after review begins.
- [Phase ?]: D-26-03: AOSP-02 passed only with a path/hash-only machine report and separate human review evidence on an authorized image.
- [Phase ?]: Acceptance reports bind supplied APK and generic AOSP policy inputs to SHA-256 before PASS or BLOCKED publication.
- [Phase ?]: 26-04 report links completed one-dispatch human evidence only by path and SHA-256.
- [Phase ?]: 26-05 is a host-only AOSP-01 closeout: static bundle validation establishes neither target acceptance nor runtime dispatch.
- [Phase ?]: 26-05 does not consume, create, or revalidate 26-04/26-05 acceptance material under the explicit user override.

### Pending Todos

None yet.

### Blockers/Concerns

- Phase 26 Plan 26-05 has an explicit user override: do not request or require target hashes, trusted manifests, reports, fresh human evidence, or a device run. Target-installed identity binding and immutable anchoring of reused 26-04 source evidence are intentionally not acceptance requirements; 26-04 evidence remains historical/context-only.

### Quick Tasks Completed

| # | Description | Date | Commit | Directory |
|---|-------------|------|--------|-----------|
| 260806-djh | Stage current unsigned AOSP prebuilts for emulator verification | 2026-08-06 | c2be2cc | [260806-djh-stage-current-unsigned-aosp-prebuilts-fo](./quick/260806-djh-stage-current-unsigned-aosp-prebuilts-fo/) |

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Explorer | Global cross-package catalog discovery | Deferred | v2.4 |
| Schema | Arbitrary recursive App Functions schema rendering | Deferred | v2.4 |
| History | Legacy history import, migration, dual-write, retention, or clear API | Deferred | v2.4 |

## Session Continuity

Last session: 2026-08-06T08:33:12.366Z
Stopped at: Completed 26-05-PLAN.md
Resume file: None

## Operator Next Steps

- Start Phase 22 with `/gsd-plan-phase 22`.
