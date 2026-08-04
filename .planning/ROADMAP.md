# Roadmap: Functions Todo

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)
- ✅ **v2.1 App Functions Agent SDK** — Phases 12–14; 21/21 plans shipped on 2026-07-30. [Archived roadmap](./milestones/v2.1-ROADMAP.md)
- ✅ **v2.2 SDK Diagnostics & Explorer Adoption Seams** — Phases 15–17; 11/11 plans shipped on 2026-07-31. [Archived roadmap](./milestones/v2.2-ROADMAP.md)
- 📋 **v2.3 SDK Quality & Migration Readiness** — Phases 18–21; planned.

## Overview

v2.3 makes the independent Android App Functions SDK simpler and safer for privileged host developers before any Explorer production migration. It first resets the Android-free public contract, then proves exact one-dispatch Android reliability and durable diagnostics, and finishes by validating the released artifact and documenting its fit for a future Explorer adopter.

## Phases

- [ ] **Phase 18: Public Contract Reset** - Hosts receive one ergonomic, Android-free capability workflow with an intentional v2.3 API baseline.
- [ ] **Phase 19: Exact Invocation Reliability** - Confirmed host calls retain exact-target, at-most-once Android execution under staleness and cancellation.
- [ ] **Phase 20: Durable Diagnostics** - Hosts own privacy-safe diagnostics and can rely on fail-open persisted history across upgrades and reopen.
- [x] **Phase 21: Consumer Release Readiness** - Maintainers prove released-SDK consumption and clearly separate local from installed privileged-runtime evidence. (completed 2026-08-04)

## Phase Details

### Phase 18: Public Contract Reset

**Goal**: Hosts can complete an explicit, Android-free discovery-to-confirmed-invocation workflow using immutable presentation snapshots, opaque SDK authority, and closed serializable outcomes.
**Depends on**: Nothing (first v2.3 phase)
**Requirements**: API-01, API-02, API-03, API-04
**Success Criteria** (what must be TRUE):

  1. A host can discover one package, explicitly choose an offered function, prepare its arguments, and invoke only after the host confirms that prepared call.
  2. A host can render every discovery, selection, argument, availability, provider, staleness, and post-dispatch uncertainty outcome from serializable SDK values without interpreting exceptions.
  3. A host can keep immutable function snapshots for display, while only opaque handles issued by the SDK can authorize a selection or invocation.
  4. A v2.2 host developer can follow a before-and-after breaking-change guide to the v2.3 workflow without encountering ambiguous compatibility shims.

**Plans**: 6/7 plans executed

Plans:

- [x] 18-00-PLAN.md — Prove and record the Kotlin ABI task and baseline path before the API reset.
- [x] 18-01-PLAN.md — Establish the staged Android-free client, including diagnostics on the same client.
- [x] 18-02-PLAN.md — Complete public model/outcome coverage and public-boundary assertions.
- [x] 18-03-PLAN.md — Adapt the Android implementation to issued staged capabilities.
- [x] 18-04-PLAN.md — Add scripted public support and a replacement-authority fixture proof.
- [x] 18-05-PLAN.md — Configure and verify the intentional ABI baseline and migration guide.
- [ ] 18-06-PLAN.md — Close the non-forgeable staged-authority and copied-descriptor verification gap.

### Phase 19: Exact Invocation Reliability

**Goal**: A confirmed host action reaches only its originally selected Android function at most once, with deterministic terminal behavior under platform change and cancellation.
**Depends on**: Phase 18
**Requirements**: RUN-01, RUN-02, RUN-03, RUN-04
**Success Criteria** (what must be TRUE):

  1. Immediately before dispatch, the SDK revalidates the originally selected function and reports it as stale when it changed or disappeared, without choosing a substitute.
  2. One confirmed host action causes no more than one platform dispatch; any failure after dispatch is reported as explicit uncertainty and is never retried or replayed by the SDK.
  3. When a host cancels its coroutine, the Android invocation boundary receives cancellation, the SDK records one deterministic terminal result, and the cancelled caller observes `CancellationException`.
  4. SDK consumers use only the public host contract; Android permissions, raw metadata witnesses, callbacks, and transport details remain private behind testable implementation seams.

**Plans**: 8/8 plans executed

Plans:
**Wave 1**

- [x] 19-00-PLAN.md — Probe and record API-37 state/version-token availability before exactness work.
- [x] 19-01-PLAN.md — Record deterministic terminal results while propagating cancellation through the sole Android dispatch bridge.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 19-02-PLAN.md — Recheck the exact issued target and fail closed on stale or ambiguous evidence.
- [x] 19-03-PLAN.md — Verify private seams and record local, artifact, and unrun runtime evidence.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 19-04-PLAN.md — Close the release-AAR invocation-seam leak and scan the complete exported ABI surface.

**Wave 4** *(blocked on Wave 3 completion)*

- [ ] 19-05-PLAN.md — Superseded experiment: preserve its dirty worktree changes, but do not execute or credit it.
- [x] 19-06-PLAN.md — Move persistent diagnostics behind a Java package-private SQLite boundary.

**Wave 5** *(blocked on Wave 4 completion)*

- [ ] 19-07-SUPERSEDED.md — Retired by D-18; Kotlin implementation remains the selected boundary.

**Wave 6** *(blocked on Wave 5 completion)*

- [ ] 19-09-SUPERSEDED.md — Retired by D-18; a whole-AAR JVM-visibility assertion is not the RUN-04 contract.

**Wave 7** *(blocked on Wave 4 completion)*

- [x] 19-10-PLAN.md — Stabilize the retained Kotlin implementation and prove exactness, cancellation, no replay, and diagnostics locally.

**Wave 8** *(blocked on Wave 7 completion)*

- [x] 19-11-PLAN.md — Protect the documented two-overload facade and align artifact evidence without claiming JVM-private helpers.

### Phase 20: Durable Diagnostics

**Goal**: Hosts can manage observational diagnostics over their own lifecycle and inspect bounded, privacy-safe terminal history without storage behavior affecting invocation.
**Depends on**: Phase 19
**Requirements**: DIA-01, DIA-02, DIA-03
**Success Criteria** (what must be TRUE):

  1. A host can configure and own SDK diagnostics for its lifecycle without diagnostics changing any invocation outcome or exposing Android or Room types.
  2. After terminal invocations, a host can retrieve bounded privacy-safe diagnostic history, and an unavailable or failed diagnostic store leaves invocation behavior intact.
  3. A host reopening upgraded application data can query preserved diagnostic history after supported Room schema migrations, without accessing storage internals.

**Plans**: 5/5 plans executed

Plans:

- [x] 20-04-PLAN.md

**Wave 1**

- [x] 20-01-PLAN.md — Prove the opt-in, client-owned, fail-open durable diagnostics tracer.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 20-02-PLAN.md — Add bounded namespace history, privacy enforcement, filters, and cursor integrity.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 20-03-PLAN.md — Prove explicit legacy migration, reopen preservation, and failure isolation.

### Phase 21: Consumer Release Readiness

**Goal**: SDK maintainers and future Explorer owners can trust the redesigned release artifact, its compatibility baseline, and the evidence supporting its Android runtime claims without migrating Explorer.
**Depends on**: Phase 20
**Requirements**: REL-01, REL-02, REL-03, REL-04
**Success Criteria** (what must be TRUE):

  1. SDK maintainers can detect an unintended public API or ABI change against the approved v2.3 redesign baseline.
  2. A standalone host fixture can compile and run using only the minified released SDK artifact and its public APIs.
  3. Maintainers can consult one reliability matrix that distinguishes local, Robolectric, API-36 device/emulator, and privileged-AOSP runtime evidence.
  4. Explorer owners can assess how the public SDK supports catalog, confirmation, invocation, diagnostics, and history flows without a production Explorer migration or SDK dependency on Explorer.

**Plans**: 4/4 plans executed

Plans:
**Wave 1**

- [x] 21-00-PLAN.md — Prove the pinned ABI task and artifact-only consumer classpath before implementation.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 21-01-PLAN.md — Prove a controlled public workflow through Wave 0-proven generated release artifacts only.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 21-02-PLAN.md — Lock ABI/facade compatibility and focused release semantics using the proven gate.

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 21-03-PLAN.md — Publish checked release evidence and the future Explorer-fit handoff.

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 21-04-PLAN.md — Close direct API-artifact metadata and truthful Explorer workflow-evidence gaps.

## Progress

| Phase | Plans Complete | Status | Completed |
|-------|----------------|--------|-----------|
| 18. Public Contract Reset | 6/7 | In Progress|  |
| 19. Exact Invocation Reliability | 8/8 | In Progress|  |
| 20. Durable Diagnostics | 4/4 | In Progress|  |
| 21. Consumer Release Readiness | 5/5 | Complete    | 2026-08-04 |
