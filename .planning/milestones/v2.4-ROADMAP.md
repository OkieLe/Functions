# Roadmap: Functions Todo

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)
- ✅ **v2.1 App Functions Agent SDK** — Phases 12–14; 21/21 plans shipped on 2026-07-30. [Archived roadmap](./milestones/v2.1-ROADMAP.md)
- ✅ **v2.2 SDK Diagnostics & Explorer Adoption Seams** — Phases 15–17; 11/11 plans shipped on 2026-07-31. [Archived roadmap](./milestones/v2.2-ROADMAP.md)
- ✅ **v2.3 SDK Quality & Migration Readiness** — Phases 18–21; 24/24 plans shipped on 2026-08-04. [Archived roadmap](./milestones/v2.3-ROADMAP.md)
- 📋 **v2.4 SDK Cleanup & Explorer Migration** — Phases 22–26; planned.

## Overview

v2.4 intentionally breaks the unpublished SDK into one public, staged host workflow, moves all capability issuance into the Android-private adapter, and removes legacy diagnostic baggage. Explorer then becomes an ordinary public-SDK consumer for an explicit package-scoped verification journey, which is proven through release artifacts and the authorized Android 16+/AOSP deployment path.

## Phases

- [x] **Phase 22: Public Workflow & Authority Reset** - Establish the sole public SDK host workflow and remove pre-release authority/compatibility seams. (completed 2026-08-05)
- [x] **Phase 23: Private Android Reliability** - Decompose the Android adapter while preserving exact, at-most-once staged invocation behavior. (completed 2026-08-05)
- [x] **Phase 24: Clean-Slate SDK Diagnostics** - Replace legacy diagnostic persistence with a new private, safe, restart-stable SDK history. (completed 2026-08-05)
- [x] **Phase 25: Public-SDK Explorer Migration** - Deliver the complete package-scoped Explorer journey using only supported SDK APIs. (completed 2026-08-06)
- [x] **Phase 26: Release & Privileged Acceptance** - Prove the migrated boundary from binary consumption through authorized AOSP verification. (completed 2026-08-06)

## Phase Details

### Phase 22: Public Workflow & Authority Reset

**Goal**: SDK hosts have one public staged workflow whose authority cannot be minted or exercised outside Android-private implementation.
**Depends on**: Nothing (first v2.4 phase)
**Requirements**: SDK-01, SDK-02, SDK-05
**Success Criteria** (what must be TRUE):

  1. A host can complete discovery, selection, preparation, confirmation, invocation, and diagnostics through one documented public SDK workflow.
  2. A host receives public contracts arranged around that workflow without compatibility adapters, direct-operation APIs, or migration-only guidance.
  3. An ordinary API/AAR consumer cannot mint invocation authority, call Android implementation internals, or rely on unsupported implementation visibility.

**Plans**: 5/5 plans executed

Plans:

- [x] 22-05-PLAN.md

- [x] 22-04-PLAN.md

**Wave 1**

- [x] 22-01-PLAN.md — Deliver the public staged-workflow tracer, private issuance relocation, and v2.4 ABI reset.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 22-02-PLAN.md — Remove compatibility/migration material and align release documentation with the final workflow.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 22-03-PLAN.md — Prove the v2.4 artifact-only consumer boundary and aggregate the release gate.

### Phase 23: Private Android Reliability

**Goal**: The Android adapter privately owns authentic staged authority and retains its exact invocation guarantees after decomposition.
**Depends on**: Phase 22
**Requirements**: SDK-03, SDK-04
**Success Criteria** (what must be TRUE):

  1. Only the Android-private SDK implementation can issue usable staged authority; Explorer and ordinary hosts cannot access raw metadata, target witnesses, transport, Room, or test controls.
  2. A selected package function is freshly rechecked before dispatch and never substituted for a different target.
  3. One approved prepared invocation makes at most one platform dispatch, propagates cancellation, and returns the appropriate closed typed outcome.
  4. A diagnostic-store failure remains observational and does not change the invocation result or cause a retry.

**Plans**: 10/10 plans executed

Plans:
**Wave 1**

- [x] 23-01-PLAN.md — Extract private authority and discovery issuance.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 23-02-PLAN.md — Extract coordinator admission and Android transport behavior.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 23-03-PLAN.md — Prove fail-open diagnostics and initial AAR boundary.

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 23-04-PLAN.md — Move the live Android bridge/discovery mechanics behind the thin facade.

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 23-05-PLAN.md — Certify exhaustive AAR denial and unchanged staged behavior.

**Wave 6** *(blocked on Wave 5 completion)*

- [x] 23-06-PLAN.md — Move live Android mechanics into substantive authority/invocation owners and guard the thin composition boundary.

**Wave 7** *(blocked on Wave 6 completion)*

- [x] 23-07-PLAN.md — Close the nested Kotlin functional-interface AAR inventory and consumer-denial gap.

**Wave 8** *(blocked on Wave 7 completion)*

- [x] 23-08-PLAN.md — Make the Kotlin non-public declaration inventory exhaustive and certify every derived AAR consumer denial.

**Wave 9** *(blocked on Wave 8 completion)*

- [x] 23-09-PLAN.md — Close the valid local Kotlin declaration parser bypass while preserving exhaustive AAR privacy evidence.

**Wave 10** *(blocked on Wave 9 completion)*

- [x] 23-10-PLAN.md — Close Unicode and escaped Kotlin identifier inventory bypasses while preserving exhaustive AAR privacy evidence.

### Phase 24: Clean-Slate SDK Diagnostics

**Goal**: Hosts can inspect fresh SDK-owned diagnostic history without legacy migration baggage or impact on Todo persistence.
**Depends on**: Phase 23
**Requirements**: DIA-01, DIA-02
**Success Criteria** (what must be TRUE):

  1. A fresh SDK installation records diagnostics in a new private Room version-1 store without importing or migrating unpublished SDK or Explorer history.
  2. A host can reopen the SDK and query bounded, newest-first, privacy-safe diagnostic records.
  3. Removing obsolete SDK and Explorer diagnostic stores leaves the persisted Todo data unchanged.

**Plans**: 2/2 plans executed

- [x] 24-01-PLAN.md
- [x] 24-02-PLAN.md

### Phase 25: Public-SDK Explorer Migration

**Goal**: A verifier can safely complete a package-scoped discovery-to-history workflow in Explorer using only the public SDK.
**Depends on**: Phase 24
**Requirements**: EXP-01, EXP-02, EXP-03, EXP-04, EXP-05
**Success Criteria** (what must be TRUE):

  1. A verifier enters an exact package name and sees that package's discoverable functions, an empty result, or a typed discovery failure as distinct states.
  2. A verifier can enter supported arguments, prepare them through the SDK, and review an immutable SDK confirmation snapshot before invocation.
  3. One explicit approval consumes exactly one prepared call; every terminal SDK outcome has accessible recovery guidance with no automatic retry, replay, fallback target, or reconstructed authority.
  4. A verifier can inspect SDK-owned diagnostic history after reopening Explorer, with no Explorer-side Room history or parallel dispatch path.
  5. Explorer's build and source boundary uses only supported public SDK APIs and excludes SDK internals, App Functions transport, Room, and raw metadata.

**Plans**: 5/5 plans executed
**UI hint**: yes

Plans:
**Wave 1**

- [x] 25-01-PLAN.md — Prove the public-SDK package-to-terminal tracer.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 25-02-PLAN.md — Expand scoped discovery, safe forms, and terminal recovery.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 25-03-PLAN.md — Add public SDK history and extract ExplorerTheme.

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 25-04-PLAN.md — Retire legacy Explorer owners through an exact deletion manifest.

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 25-05-PLAN.md — Remove legacy dependencies and enforce the public source/build boundary.

### Phase 26: Release & Privileged Acceptance

**Goal**: The migrated Explorer workflow is verifiably consumable as a release artifact and works on its authorized Android 16+/AOSP path.
**Depends on**: Phase 25
**Requirements**: REL-01, AOSP-01, AOSP-02
**Success Criteria** (what must be TRUE):

  1. An artifact-style consumer can build and exercise the final public API/AAR boundary for the migrated Explorer workflow without source or internal SDK dependencies.
  2. AOSP integration assets and validation instructions identify the migrated Explorer package, dependencies, privileged permissions, and package-scoped discovery configuration.
  3. On an authorized Android 16+/AOSP image, a verifier completes package entry, discovery, review, exactly one Todo invocation, visible result correlation, and reopened SDK history.

**Plans**: 5/5 plans executed
**UI hint**: yes

Plans:
**Wave 1**

- [x] 26-01-PLAN.md — Prove the migrated public workflow through staged release artifacts.
- [x] 26-02-PLAN.md — Migrate generic AOSP product policy and executable static validation.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 26-03-PLAN.md — Enforce the reviewed Todo acceptance contract and complete authorized AOSP verification.

**Wave 3** *(gap closure; blocked on provenance hardening)*

- [x] 26-04-PLAN.md — Bind installed acceptance evidence to validated APK and AOSP bundle-policy hashes, then recapture authorized proof.

**Wave 4** *(gap closure; autonomous host-side evidence-bound closeout)*

- [x] 26-05-PLAN.md — Close out existing host-side verifier, validator, and documentation artifacts without manual target, manifest, report, or human-evidence verification.

## Progress

| Phase | Plans Complete | Status | Completed |
|-------|----------------|--------|-----------|
| 22. Public Workflow & Authority Reset | 5/5 | Complete    | 2026-08-05 |
| 23. Private Android Reliability | 10/10 | Complete    | 2026-08-05 |
| 24. Clean-Slate SDK Diagnostics | 2/2 | Complete    | 2026-08-05 |
| 25. Public-SDK Explorer Migration | 5/5 | Complete    | 2026-08-06 |
| 26. Release & Privileged Acceptance | 5/5 | Complete    | 2026-08-06 |
