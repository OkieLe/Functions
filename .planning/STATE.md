---
gsd_state_version: 1.0
milestone: v2.2
milestone_name: SDK Diagnostics & Explorer Adoption Seams
current_phase: 17
current_phase_name: Explorer Adoption Seam & Release Validation
status: completed
stopped_at: Re-verified Phase 17 after 17-03 audit-gap closure
last_updated: "2026-07-31T09:28:01Z"
last_activity: 2026-07-31
last_activity_desc: Phase 17 audit gap closed and re-verification passed
progress:
  total_phases: 3
  completed_phases: 3
  total_plans: 11
  completed_plans: 11
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-07-30)

**Core value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.
**Current focus:** v2.2 complete — ready to archive

## Current Position

Phase: 17 — Explorer Adoption Seam & Release Validation
Plan: 3 of 3
Status: All v2.2 phases complete
Last activity: 2026-07-31 — Phase 17 audit gap closed and re-verification passed

## Performance Metrics

**Velocity:**

- Total plans completed: 71 (previous milestones)
- Average duration: -
- Total execution time: -

**By Phase:**

| Phase | Plans | Status |
|-------|-------|--------|
| 01–05.1 | 28 | Shipped in v1.0 |
| 06–11 | 43 | Shipped in v2.0 |
| 12 | 9 | Shipped in v2.1 |
| 13 | 4 | Shipped in v2.1 |
| 14 | 8 | Shipped in v2.1 |

**Recent Trend:**

- Last 5 plans: -
- Trend: No current-milestone data

| Phase 12 P01 | 29min | 3 tasks | 13 files |
| Phase 12 P02 | 14min | 3 tasks | 10 files |
| Phase 12 P03 | 28min | 3 tasks | 9 files |
| Phase 12 P04 | 32min | 2 tasks | 11 files |
| Phase 12 P05 | 7min | 2 tasks | 7 files |
| Phase 12 P06 | 11min | 2 tasks | 10 files |
| Phase 12 P07 | 9min | 2 tasks | 10 files |
| Phase 12 P08 | 29min | 1 tasks | 1 files |
| Phase 12 P09 | 47min | 2 tasks | 4 files |
| Phase 13 P01 | 15min | 2 tasks | 8 files |
| Phase 13 P02 | 15min | 2 tasks | 4 files |
| Phase 13 P03 | 24min | 2 tasks | 4 files |
| Phase 13 P04 | 5min | 2 tasks | 4 files |
**Per-Plan Metrics:**

| Plan | Duration | Tasks | Files |
|------|----------|-------|-------|
| Phase 14-exact-explicit-invocation P01 | 30min | 2 tasks | 7 files |
| Phase 14-exact-explicit-invocation P02 | 18min | 2 tasks | 6 files |
| Phase 14 P06 | 31min | 3 tasks | 9 files |
| Phase 14-exact-explicit-invocation P07 | 18min | 2 tasks | 4 files |
| Phase 14 P08 | 15min | 2 tasks | 5 files |
| Phase 15-diagnostic-contract-safe-history-foundation P01 | 9min | 2 tasks | 4 files |
| Phase 15 P02 | 9min | 2 tasks | 6 files |
| Phase 15 P03 | 9min | 2 tasks | 5 files |
| Phase 16 P01 | 4min | 1 tasks | 1 files |
| Phase 16 P02 | 8min | 2 tasks | 4 files |
| Phase 16 P03 | 19min | 2 tasks | 10 files |
| Phase 16 P04 | 14min | 2 tasks | 8 files |
| Phase 16 P05 | 6min | 1 tasks | 2 files |
| Phase 17 P01 | 10min | 2 tasks | 4 files |
| Phase 17-explorer-adoption-seam-release-validation P02 | 8min | 2 tasks | 2 files |
| Phase 17-explorer-adoption-seam-release-validation P03 | 11min | 2 tasks | 2 files |

## Accumulated Context

### Decisions

Decisions are logged in PROJECT.md Key Decisions table. Recent decisions affecting current work:

- [v2.1]: Keep the SDK an independent UI-neutral Kotlin/Android library for privileged Android 16+ hosts.
- [v2.1]: A caller must explicitly select a discovered function; the SDK never performs autonomous selection, retries, replay, batching, or fallback targeting.
- [v2.1]: Keep all public contracts serializable and free of AndroidX App Functions, Room, Explorer, Todo, Bundle, and Parcelable types.
- [v2.1]: Defer diagnostic history, full payload capture, AOSP host hardening, and Explorer migration until after the core SDK contract is established.
- [Phase 12]: API 36 standard service App Functions are Global; API 37 scope authority. — Preserves D-21 while keeping API 36 service-declared functions selectable only as enabled globals.
- [Phase 12]: API 36 standard service App Functions are Global; API 37 platform scope metadata is authoritative.
- [Phase 12]: Selection issuance resolves only exact members of a successful PackageSnapshot.
- [Phase 12]: Metadata collection loss is explicit, fingerprinted, and deterministically bounded.
- [Phase 12]: Production selection is authorized by the issuing AppFunctionClient's bounded witness registry, not public structural equality.
- [Phase 12]: Oversized enum values carry canonical retained-prefix, original-length, and SHA-256 evidence.
- [Phase 12]: Production selection authority is an Android-client identity registry, not a serializable public witness value.
- [Phase 12]: Metadata conversion reserves its final capacity slot for one terminal node-budget marker.
- [Phase 12]: D-23 terminal exhaustion omits every later metadata sibling after one marker.
- [Phase 12]: Release Android implementation classes are Java package-private behind AppFunctionSdk.create(Context).
- [Phase 12]: Exhausted provider text retains bounded original-length and SHA-256 evidence instead of becoming NotAdvertised. — Preserves explicit deterministic loss evidence after the call-scoped normalization budget is exhausted.
- [Phase 12]: AppFunctionSdk privately owns production Android client/gateway construction; test gateway fixtures do not ship in the AAR. — Removes Java/JVM-reachable gateway injection and alternate minting paths while retaining portable fakeability.
- [Phase 12]: Release AAR construction authority is guarded by complete javap bytecode root-to-capability analysis. — Retains release-artifact evidence rather than Kotlin source visibility assumptions.
- [Phase 12]: Use Java private nestmates for source-level JVM factory authority. — Kotlin enclosing objects cannot call nested private constructors.
- [Phase 13]: Use map membership plus a concrete Null node to distinguish omitted and explicit-null values. — Preserves the locked D-01 presence contract without nullable-map ambiguity.
- [Phase 13]: Keep root conversion loss separate from an always-object result payload. — Preserves the locked D-06 structured response shape.
- [Phase 13]: Expose fixed V1 UTF-8-aware limits and only redacted structural diagnostic details. — Satisfies D-09, D-11, and D-12 while preventing host-visible value disclosure.
- [Phase 13]: Expose standalone schema validation while production clients retain selection-to-metadata authority privately. — Production Android metadata remains private to the client witness.
- [Phase 13]: Keep existing custom client fakes source-compatible through a closed Unavailable default preflight outcome. — Fakes need no Android transport or descriptor authority.
- [Phase 13]: Preflight resolves only the issuing client's identity-bound selection witness and evicts selections with the 64-snapshot witness lifecycle. — Keeps exact raw metadata authority bounded and non-serializable.
- [Phase 13]: Android conversion checks all explicit null nodes before constructing a builder, preserving omission while rejecting null transport values. — The alpha10 builder has no semantics-preserving nullable setter.
- [Phase 13]: Decode AppSearch physical long/double storage only through the normalized response descriptor to preserve logical numeric kinds.
- [Phase 13]: Keep conversion failures as one redacted ResultValue.Loss at the affected pointer; use rootLoss only for non-object roots.
- [Phase ?]: Factory invocation requires an identity-map selection witness and retained raw metadata before one direct callback dispatch.
- [Phase ?]: The SDK-owned platform CancellationSignal remains independent of host-wait cancellation after dispatch.
- [Phase ?]: Fresh invocation rechecks only the immutable original package/function and never substitutes a target.
- [Phase ?]: One atomic bridge terminal gate owns static provider mapping, timeout, and redacted cancelled-wait logging.
- [Phase ?]: Kotlin AppFunctionSdk owns the bounded identity-map selection and raw-metadata witness registry behind the supported @JvmStatic factory.
- [Phase ?]: D-11 retains portable contract and normal read-only AAR evidence while superseding closed-ABI and package-spoof acceptance gates.
- [Phase ?]: Keep production recheck and dispatch behind one internal dependency while public create(Context) always uses the real Android support and manager adapter.
- [Phase ?]: Use factory-issued synthetic discovery witnesses only in the internal Android test factory, preserving identity-bound selection and raw metadata authority.
- [Phase ?]: Use a test-only virtual elapsed clock and scheduler to prove the exact 30-second watchdog boundary without real-time waits.
- [Phase ?]: Keep the bridge-owned CancellationSignal independent of cancelled host waiters and log only redacted terminal metadata.
- [Phase ?]: DiagnosticsConfiguration exposes only disabled capture provenance, with no payload, retention, or health controls.
- [Phase ?]: Diagnostic history uses an empty bounded one-shot default so existing Android-free fakes remain source-compatible.
- [Phase ?]: DiagnosticRecord retains scope and availability Boolean only; it never serializes provider or exception content or a surrogate.
- [Phase ?]: Persist only the D-03 envelope as scalar Room columns; scope and outcome enums use stable names.
- [Phase ?]: Diagnostic Room storage fails open to empty history and exposes no retention, deletion, health, or destructive-migration control.
- [Phase ?]: The bridge's existing AtomicBoolean winner is the sole terminal observation point.
- [Phase ?]: Diagnostics queue work is fail-open and receives only an allowlisted terminal envelope.
- [Phase ?]: The public create(Context) ABI delegates to a configured factory while retaining its original signature.
- [Phase ?]: Phase 16 D-02 approved: opt-in request and successful-result JSON persist together only when both fit one shared bound; otherwise retain neither with safe-skip provenance.
- [Phase ?]: Use a 64 KiB default and 1 MiB maximum shared capture bound, with capture disabled by default.
- [Phase ?]: Use a typed Page or InvalidCursor result so malformed or mismatched cursors never restart history.
- [Phase ?]: Keep legacy AppFunctionClient fakes compatible with no-op policy updates and empty normalized history.
- [Phase ?]: Capture policy and request JSON are snapshotted at invocation start; later updates cannot alter an in-flight attempt.
- [Phase ?]: Only a successful result paired with an in-bound request persists; every unsafe case stores neither payload.
- [Phase ?]: Continuation cursors bind normalized filters, snapshot sequence, and seek tuple with a private persisted HMAC key.
- [Phase ?]: History pages use a fixed maximum insertion sequence so records written after page one never enter that cursor sequence.
- [Phase ?]: Internal diagnostics test factory accepts test scheduling only; public factories keep IO-backed terminal persistence.
- [Phase ?]: Keep the adoption seam as a public-only fixture and guide, without a new adapter or Explorer dependency.
- [Phase ?]: Require the host to own explicit descriptor choice, confirmation, one invocation, diagnostics policy, and cursor state.
- [Phase ?]: Fixture isolation remains a portable API regression owned by ApiBoundaryTest, not a product or device test.
- [Phase ?]: The release matrix assembles and inspects the normal AAR read-only while keeping migration proof in the SDK Android API-36 suite.
- [Phase ?]: Document and prove only the supported configured public factory; subsequent discovery, selection, invocation, diagnostics policy, and history remain host-owned.
- [Phase ?]: Keep factory proof test-only and API-36 Robolectric-based; do not introduce an Explorer migration or a new product adapter.

### Pending Todos

None yet.

### Blockers/Concerns

- [Phase 12] Pin and inspect the actual App Functions alpha10 caller API before freezing the internal bridge; preview API samples may be stale.
- [Phase 14] Treat cancellation after platform dispatch as potentially executed and surface an uncertain outcome rather than retrying.

## Deferred Items

| Category | Item | Status | Deferred At |
|----------|------|--------|-------------|
| Diagnostics | Persistent invocation history, bounded viewports, and full request/result capture controls (SDKH-01–03) | Future | v2.1 requirements |
| Host hardening | Privileged AOSP integration proof and alpha release hardening (SDKX-01–02) | Future | v2.1 requirements |
| Explorer | Explorer migration to the SDK | Future | v2.1 requirements |

## Session Continuity

Last session: 2026-07-31T09:22:33.973Z
Stopped at: Completed 17-03-PLAN.md
Resume file: None

## Operator Next Steps

- Start the next milestone with /gsd-new-milestone
