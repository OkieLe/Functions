# Roadmap: Functions Todo

## Overview

Milestone v2.1 delivers a UI-neutral Kotlin/Android SDK for privileged Android 16+ hosts. A host can discover functions for an explicit package, freeze one discovered target, provide portable bounded arguments, and receive one serializable invocation outcome. The SDK keeps AndroidX App Functions transport details, Functions Todo, and Explorer outside its public contract; diagnostics, payload capture, AOSP-host hardening, and Explorer migration remain future work.

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)
- 📋 **v2.1 App Functions Agent SDK** — Phases 12–14; planned.

## Phases

- [x] **Phase 12: SDK Contract & Scoped Discovery** - A privileged host can determine scoped discovery availability and create an immutable selection from a deterministic portable descriptor. (completed 2026-07-29)
- [x] **Phase 13: Portable Value Conversion** - A host can supply bounded portable arguments and receive bounded, loss-aware portable results without Android transport types. (completed 2026-07-30)
- [x] **Phase 14: Exact Explicit Invocation** - A host can dispatch one explicitly selected function and receive a closed serializable outcome without autonomous behavior. (completed 2026-07-30)

## Phase Details

### Phase 12: SDK Contract & Scoped Discovery

**Goal**: Privileged hosts can discover visible App Functions for one named package and freeze an explicit, portable target without coupling to Explorer, Functions Todo, or AndroidX transport APIs.
**Depends on**: Phase 11
**Requirements**: SDKD-01, SDKD-02, SDKD-03, SDKI-05
**Success Criteria** (what must be TRUE):

  1. A privileged host can request one explicit package and receive deterministically ordered, serializable descriptors for its visible App Functions.
  2. A host receives distinct serializable discovery outcomes for unsupported platform, missing privilege, package-visibility restriction, package or function absence, and a successful empty result.
  3. A host can create an immutable selection only from a returned descriptor, retaining the exact package, function identity, scope, and metadata fingerprint.
  4. A host can use the SDK public API without importing Functions Todo, Explorer, Room, Bundle, Parcelable, or AndroidX App Functions types.

**Plans**: 9/9 plans complete

- [x] 12-09-PLAN.md

- [x] 12-08-PLAN.md

- [x] 12-07-PLAN.md

- [x] 12-06-PLAN.md

- [x] 12-05-PLAN.md

- [x] 12-04-PLAN.md

- [x] 12-03-PLAN.md

- [x] 12-01-PLAN.md
- [x] 12-02-PLAN.md

### Phase 13: Portable Value Conversion

**Goal**: Hosts can exchange bounded serializable values with a selected function while preserving value meaning and seeing exactly where unsupported conversion occurs.
**Depends on**: Phase 12
**Requirements**: SDKC-01, SDKC-02, SDKC-03
**Success Criteria** (what must be TRUE):

  1. A host can submit canonical bounded serializable argument values for an immutable selected function without public AndroidX, Bundle, Parcelable, Room, Explorer, or Todo types.
  2. The SDK preserves omitted object fields separately from explicit null values when converting supported arguments to platform data.
  3. Unsupported, malformed, or over-budget request values are rejected before dispatch with a serializable diagnostic that identifies the relevant field path.
  4. A host receives a bounded serializable result tree whose nodes explicitly identify conversion loss or unsupported platform values.

**Plans**: 4/4 plans complete
**Wave 1**

- [x] 13-01-PLAN.md — Define the portable canonical value, diagnostic, limit, and loss contract.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 13-02-PLAN.md — Validate all arguments against normalized selected-function schema before conversion.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 13-03-PLAN.md — Encode issuer-witnessed valid arguments through private typed Android transport.

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 13-04-PLAN.md — Decode platform results into bounded, sibling-preserving loss-aware portable values.

### Phase 14: Exact Explicit Invocation

**Goal**: Hosts can invoke only a still-valid explicit selection once and reliably distinguish every terminal outcome without SDK-directed retries, replay, batching, or target substitution.
**Depends on**: Phase 13
**Requirements**: SDKI-01, SDKI-02, SDKI-03, SDKI-04
**Success Criteria** (what must be TRUE):

  1. A host can invoke an immutable discovered selection with canonical portable arguments, and the SDK dispatches that exact package and function at most once.
  2. A stale, disabled, unsupported, malformed, or foreign selection is rejected locally before execution and does not cause a substitute target to run.
  3. The SDK never autonomously selects a target, retries, replays, or batches a request; a later attempt requires a new explicit host invocation.
  4. A host receives a closed serializable outcome that distinguishes local validation, availability or policy, provider or system, cancellation, and uncertain-after-dispatch results.

**Plans**: 3/5 executable plans complete (14-03 through 14-05 are superseded; 14-07 and 14-08 close behavior-verification gaps without changing D-11 scope)

**Wave 1**

- [x] 14-01-PLAN.md — Establish the portable outcome contract and one direct successful callback invocation.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 14-02-PLAN.md — Add exact recheck, outcome mapping, cancellation, timeout, and race guarantees.

**Wave 3** *(blocked on Wave 2 completion)*

- [~] 14-03-PLAN.md — Superseded as an acceptance gate by D-11: retain portable public API checks, but do not require closed release-AAR invocation transport boundaries.

**Wave 4** *(blocked on Wave 3 completion)*

- [~] 14-04-PLAN.md — Superseded by D-11; strict Kotlin-owner removal is no longer required.

**Wave 4** *(blocked on Wave 3 completion; 14-04 is superseded)*

- [~] 14-05-PLAN.md — Superseded by D-11; retain its behavior-first evidence but do not perform the strict-ABI migration or factory-only release proof.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 14-06-PLAN.md — Replace the Java factory with Kotlin and retain behavior-first portable/read-only-AAR evidence under D-11.

**Wave 4** *(blocked on Wave 3 completion)*

- [ ] 14-07-PLAN.md — Add a controllable internal execution seam and prove exact dispatch plus zero-dispatch rejection behavior.

**Wave 5** *(blocked on Wave 4 completion)*

- [ ] 14-08-PLAN.md — Prove cancellation/race/watchdog no-retry behavior and reconcile Phase 14 verification records.

## Progress

**Execution Order:** Phase 12 → Phase 13 → Phase 14

| Phase | Milestone | Plans Complete | Status | Completed |
|-------|-----------|----------------|--------|-----------|
| 12. SDK Contract & Scoped Discovery | v2.1 | 9/9 | Complete   | 2026-07-29 |
| 13. Portable Value Conversion | v2.1 | 4/4 | Complete    | 2026-07-30 |
| 14. Exact Explicit Invocation | v2.1 | 3/5 executable plans | Needs behavior-gap closure | — |
