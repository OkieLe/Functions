---
gsd_state_version: 1.0
milestone: v2.4
milestone_name: SDK Cleanup & Explorer Migration
status: Awaiting next milestone
stopped_at: Completed quick 260807-jkd
last_updated: "2026-08-07T06:17:26.448Z"
last_activity: 2026-08-07
last_activity_desc: "Completed quick 260807-iqb: Remove unused Android SDK factories while preserving private staged-client test coverage"
progress:
  total_phases: 0
  completed_phases: 0
  total_plans: 0
  completed_plans: 0
current_phase: 26
current_phase_name: Release & Privileged Acceptance
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-08-06)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** Planning next milestone

## Current Position

Phase: Milestone v2.4 complete
Plan: —
Status: Awaiting next milestone
Last activity: 2026-08-07 — Completed quick 260807-iqb: Remove unused Android SDK factories while preserving private staged-client test coverage

## Performance Metrics

**Velocity:**

- Total plans completed: 154
- Current-milestone plans completed: 27 (v2.4 shipped)
- Total execution time: —

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 43 | Shipped in v2.0 |
| 12–14 | 21 | Shipped in v2.1 |
| 15–17 | 11 | Shipped in v2.2 |
| 18–21 | 24 | Shipped in v2.3 |
| 22–26 | 27 | Shipped in v2.4 |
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
- [Phase ?]: Quick 260807-fzq: public SDK contracts are purpose-packaged; only AppFunctionSdkClient remains at the root.
- [Phase ?]: Quick 260807-ic8: moved six shared SDK transport/schema/value declarations to api.model with no compatibility aliases.
- [Phase ?]: Quick 260807-iw3: private Android workflow types use backend, selection resolution, engine, and staged-client adapter terminology without changing the released factories.

### Pending Todos

None yet.

### Blockers/Concerns

None. The v2.4 audit’s DIA-02 and EXP-04 coverage follow-ups and the AOSP-02 waiver are recorded as deferred items.

### Quick Tasks Completed

| # | Description | Date | Commit | Directory |
|---|-------------|------|--------|-----------|
| 260806-djh | Stage current unsigned AOSP prebuilts for emulator verification | 2026-08-06 | c2be2cc | [260806-djh-stage-current-unsigned-aosp-prebuilts-fo](./quick/260806-djh-stage-current-unsigned-aosp-prebuilts-fo/) |
| 260806-nkw | Merge agent-sdk-android into agent-sdk-api | 2026-08-06 | a70dffb | [260806-nkw-merge-agent-sdk-android-into-agent-sdk-a](./quick/260806-nkw-merge-agent-sdk-android-into-agent-sdk-a/) |
| 3 | Improve Explorer UI and add dark mode-safe colors | 2026-08-07 | 14f50ba | — |
| 4 | Stop tracking Explorer AOSP prebuilt APK while preserving local bytes | 2026-08-07 | d8220cb | — |
| 5 | Finish the approved agent-sdk-api model package refactor | 2026-08-07 | e028542 | — |
| 260807-iqb | Remove unused Android SDK factories while preserving private staged-client test coverage | 2026-08-07 | b7fab71 | [260807-iqb-remove-unused-androidsdkclientcompositio](./quick/260807-iqb-remove-unused-androidsdkclientcompositio/) |
| 7 | Rename misleading private Android workflow internals while preserving released SDK factories and AAR privacy checks | 2026-08-07 | aa77fe8 | [260807-iw3-rename-legacyandroidclient-and-related-a](./quick/260807-iw3-rename-legacyandroidclient-and-related-a/) |
| 8 | Rename canonical persisted SDK diagnostics Room database file to diagnostic-history.db | 2026-08-07 | 361887b | — |

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Explorer | Global cross-package catalog discovery | Deferred | v2.4 |
| Schema | Arbitrary recursive App Functions schema rendering | Deferred | v2.4 |
| History | Legacy history import, migration, dual-write, retention, or clear API | Deferred | v2.4 |
| Diagnostics | DIA-02 lazy SDK-history/Todo coexistence instrumentation proof | Deferred | v2.4 audit |
| Explorer | EXP-04 real Activity recreation with SDK-owned history proof | Deferred | v2.4 audit |
| AOSP | AOSP-02 target-bound installed-image runtime proof | Waived | v2.4 |

## Session Continuity

Last session: 2026-08-07T06:17:26.444Z
Stopped at: Completed quick 260807-jkd
Resume file: None

## Operator Next Steps

- Start the next milestone with /gsd-new-milestone
