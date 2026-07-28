# Roadmap: Functions Todo

## Overview

Milestone v2.0 adds an independent, privileged App Functions Explorer to the shipped Todo provider workspace. The work first establishes a reusable Android 16 authorization boundary, then delivers provider-neutral discovery, bounded metadata-driven input, explicitly confirmed single-flight execution, privacy-safe durable history, and installed proof against Functions Todo as a black-box fixture.

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)

## Phases

- [x] **Phase 6: Authorized Explorer Foundation** - An independent Explorer can be included and authorized on a generic Android 16 image, diagnose platform gates, and prove a cross-package smoke call. (completed 2026-07-24)
- [x] **Phase 7: Provider-Neutral Function Catalog** - Developers can browse, filter, refresh, and inspect installed App Functions and their current states without provider-specific knowledge. (completed 2026-07-27)
- [x] **Phase 8: Bounded Metadata-Driven Forms** - Developers can construct validated common-type arguments while unsupported schemas are blocked with exact explanations. (completed 2026-07-27)
- [x] **Phase 9: Confirmed Single-Flight Invocation** - Every invocation is bound to an immutable reviewed request and produces a structured success or typed failure without duplicate dispatch or automatic retry. (completed 2026-07-27)
- [x] **Phase 10: Sanitized Durable History** - Developers can inspect bounded restart-safe invocation evidence without the Explorer persisting or logging raw cross-app payloads. (completed 2026-07-27)
- [x] **Phase 11: Independent Todo Verification** - The finished Explorer proves provider-independent discovery, execution, failure handling, and human-visible correlation against Functions Todo. (completed 2026-07-28)

## Phase Details

### Phase 6: Authorized Explorer Foundation

**Goal**: Platform developers can build, integrate, authorize, and diagnose an independent Explorer on a generic Android 16 image.
**Depends on**: Phase 05.1
**Requirements**: AOSP-01, AOSP-02, AOSP-03, AOSP-04
**Success Criteria** (what must be TRUE):

  1. A platform developer can build the Explorer without importing Functions Todo code, DTOs, or application internals.
  2. A platform developer can include the Explorer in a generic AOSP 16 product using the supplied prebuilt-app, same-partition permission allowlist, and product-package assets.
  3. A platform developer can open Explorer diagnostics and distinguish App Functions availability, execution-permission, and package-visibility failures.
  4. On a clean Android 16 image, an authorized Explorer smoke path can discover and execute a function owned by another package.

**Plans**: 9/9 plans complete
**Wave 1**

- [x] 06-01-PLAN.md

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 06-02-PLAN.md
- [x] 06-04-PLAN.md

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 06-03-PLAN.md
- [x] 06-06-PLAN.md

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 06-05-PLAN.md
- [x] 06-09-PLAN.md

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 06-08-PLAN.md

**Wave 6** *(blocked on Wave 5 completion)*

- [x] 06-07-PLAN.md

**UI hint**: yes

### Phase 7: Provider-Neutral Function Catalog

**Goal**: Developers can find and understand the currently visible App Functions installed on the device.
**Depends on**: Phase 6
**Requirements**: DISC-01, DISC-02, DISC-03, DISC-04, DISC-05
**Success Criteria** (what must be TRUE):

  1. A developer can browse deterministically ordered functions grouped by owning application and filter them by application label, package, function identifier, or description.
  2. A developer can manually refresh the catalog and see installed-function changes appear without restarting the Explorer.
  3. A developer can inspect a function's identity, descriptions, parameters, response schema, scope, deprecation information, and current enabled state.
  4. The catalog presents distinct loading, empty, permission, visibility, stale-metadata, and platform-error states instead of treating them all as an empty result.

**Plans**: 12/12 plans complete

Plans:
**Wave 1**

- [x] 07-01-PLAN.md — Normalize complete alpha10 metadata into immutable Explorer-owned contracts.

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 07-02-PLAN.md — Discover and assemble one fail-closed deterministic visible-function snapshot.

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 07-03-PLAN.md — Implement local filtering, stable-key diffing, and snapshot-preserving refresh state.

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 07-04-PLAN.md — Render the grouped catalog and summary-first function details.

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 07-05-PLAN.md — Wire readiness-gated routes and enforce provider-neutral scoped visibility.

**Wave 6** *(blocked on Wave 5 completion)*

- [x] 07-06-PLAN.md — Deploy or integrate the Phase 7 artifact under one exact fresh approval, record new installed authority, and stop.

**Wave 7** *(blocked on Wave 6 completion)*

- [x] 07-07-PLAN.md — Verify normal installed discovery and induced initial failure under separate approvals.

**Wave 8** *(blocked on Wave 7 completion)*

- [x] 07-08-PLAN.md — Restore healthy discovery and capture the open pre-mutation snapshot under separate approvals.

**Wave 9** *(blocked on Wave 8 completion)*

- [x] 07-09-PLAN.md — Verify provider mutation and changed-snapshot Refresh under separate approvals.

**Wave 10** *(blocked on Wave 9 completion)*

- [x] 07-10-PLAN.md — Verify typing, foregrounding, and waiting never silently refresh.

**Wave 11** *(blocked on Wave 10 completion)*

- [x] 07-11-PLAN.md — Verify refresh-failure setup and stale-snapshot presentation under separate approvals.

**Wave 12** *(blocked on Wave 11 completion)*

- [x] 07-12-PLAN.md — Verify detail, large-font, and rotation behavior under separate approvals.

**UI hint**: yes

### Phase 8: Bounded Metadata-Driven Forms

**Goal**: Developers can safely construct canonical arguments for the supported v2.0 schema boundary and understand exactly why other functions cannot execute.
**Depends on**: Phase 7
**Requirements**: FORM-01, FORM-02, FORM-03, FORM-04, FORM-05, FORM-06
**Success Criteria** (what must be TRUE):

  1. A developer can enter string, boolean, `Int`, `Long`, `Float`, and `Double` arguments through controls derived from function metadata.
  2. A developer can select only advertised string-enum values and can deliberately distinguish omitted, explicit-null, and entered optional or nullable values.
  3. A developer can complete one shallow object whose fields use supported scalar or enum types.
  4. Invalid required values, numeric syntax or ranges, non-finite numbers, enum values, and serialization bounds are rejected locally before review.
  5. A function outside the supported schema boundary shows the exact unsupported path and reason and offers no route to execution.

**Plans**: 7/7 plans complete
**UI hint**: yes

### Phase 9: Confirmed Single-Flight Invocation

**Goal**: Developers can invoke a supported function exactly once from an immutable, freshly reviewed request and understand its bounded outcome.
**Depends on**: Phase 8
**Requirements**: EXEC-01, EXEC-02, EXEC-03, EXEC-04, EXEC-05, EXEC-06
**Success Criteria** (what must be TRUE):

  1. Before every call, a developer must review the exact target package, function, and canonical arguments that will be dispatched.
  2. If targeted metadata or enabled-state revalidation detects a changed contract, execution is blocked until the developer reviews the request again.
  3. Confirmation dispatches only the frozen reviewed target and arguments; repeated taps or restored UI state cannot start duplicate or concurrent calls.
  4. A successful call displays a structured result whose unsupported or bounded-away nodes are explicitly marked as unsupported or truncated.
  5. A failed or uncertain call displays a typed category and is never retried automatically.

**Plans**: 5/5 plans complete
**UI hint**: yes

### Phase 10: Sanitized Durable History

**Goal**: Developers can retain and inspect useful invocation evidence across restarts without retaining raw cross-app content.
**Depends on**: Phase 9
**Requirements**: HIST-01, HIST-02, HIST-03, HIST-04, HIST-05, HIST-06
**Success Criteria** (what must be TRUE):

  1. After restarting the Explorer, a developer can inspect invocation identities, target packages, function identifiers, timestamps, and outcome categories.
  2. Persisted argument evidence exposes only presence, type, and shape summaries, while raw argument values, results, provider messages, exception extras, and stack traces are absent from Explorer storage.
  3. An attempt interrupted before a terminal local record is recovered as `unknown`, remains visible as evidence, and never causes automatic replay.
  4. A developer can browse newest-first history, filter and inspect it, clear it, and observe a bounded retention policy.
  5. Explorer history is excluded from Android backup, and production logs do not contain cross-app request or response payloads.

**Plans**: 10-01 through 10-06 complete; installed end-to-end and light-mode UAT passed.
**UI hint**: yes

### Phase 11: Independent Todo Verification

**Goal**: Developers can verify the complete independent Explorer workflow against Functions Todo without production coupling to the provider.
**Depends on**: Phase 10
**Requirements**: VERI-01, VERI-02, VERI-03
**Success Criteria** (what must be TRUE):

  1. A developer can discover and inspect all six Functions Todo functions while the Explorer contains no Todo-specific package, function, or DTO knowledge.
  2. A developer can complete the form-to-confirmation flow for a successful Todo mutation, a Todo query, and a provider-generated typed failure.
  3. A developer can correlate each Explorer outcome and sanitized history record with visible Functions Todo state and the provider's invocation history.

**Plans**: 4 plans
**UI hint**: yes

## Progress

Milestone v2.0 is complete and archived. Phase directories remain in `.planning/phases/` as implementation history.

**Execution Order:** Phase 6 → Phase 7 → Phase 8 → Phase 9 → Phase 10 → Phase 11

| Phase | Milestone | Plans Complete | Status | Completed |
|-------|-----------|----------------|--------|-----------|
| 6. Authorized Explorer Foundation | v2.0 | 9/9 | Complete   | 2026-07-24 |
| 7. Provider-Neutral Function Catalog | v2.0 | 12/12 | Complete    | 2026-07-27 |
| 8. Bounded Metadata-Driven Forms | v2.0 | 7/7 | Complete    | 2026-07-27 |
| 9. Confirmed Single-Flight Invocation | v2.0 | 5/5 | Complete    | 2026-07-27 |
| 10. Sanitized Durable History | v2.0 | 6/6 | Complete    | 2026-07-27 |
| 11. Independent Todo Verification | v2.0 | 4/4 | Complete    | 2026-07-28 |
