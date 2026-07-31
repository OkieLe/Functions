# Roadmap: Functions Todo

## Overview

Milestone v2.2 adds durable, privacy-controlled diagnostics to the independent App Functions Agent SDK and prepares a future Explorer adoption seam. It preserves explicit selection and exact at-most-once invocation behavior: diagnostics observe terminal outcomes but never alter them, retry a call, or make the SDK depend on Explorer or Functions Todo. History has no SDK-managed expiry or clear operation and persists until external application-data removal.

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)
- ✅ **v2.1 App Functions Agent SDK** — Phases 12–14; 21/21 plans shipped on 2026-07-30. [Archived roadmap](./milestones/v2.1-ROADMAP.md)
- ✅ **v2.2 SDK Diagnostics & Explorer Adoption Seams** — Phases 15–17; 10/10 plans shipped on 2026-07-31.

## Phases

- [x] **Phase 15: Diagnostic Contract & Safe History Foundation** — Define Android-free diagnostics APIs and persist default-safe terminal invocation envelopes without changing invocation semantics. (completed 2026-07-31)
- [x] **Phase 16: Runtime Policy & Filtered Viewports** — Add opt-in payload capture and deterministic filtered history pagination. (completed 2026-07-31)
- [x] **Phase 17: Explorer Adoption Seam & Release Validation** — Document and prove a stable, one-way future Explorer adapter seam while preserving SDK independence. (completed 2026-07-31)

## Phase Details

### Phase 15: Diagnostic Contract & Safe History Foundation

**Goal:** A privileged SDK host can receive durable default-safe evidence for each explicit invocation that reaches platform dispatch through Android-free contracts, while the original invocation result and no-retry behavior remain unchanged.
**Depends on:** Phase 14
**Requirements:** SDKH-01, SDKH-03, SDKP-01

**Success Criteria** (what must be TRUE):

1. A host can construct the SDK with immutable diagnostics configuration and update that configuration at runtime, with privacy-safe defaults that disable full payload capture.
2. Every explicit invocation that reaches platform dispatch writes exactly one restart-safe diagnostic envelope containing only allowlisted package/function identity, outcome category/code, terminal-completion timing, and capture provenance.
3. The public diagnostics models and client API remain serializable and free of Android, Room, Explorer, Todo, Compose, transport, exception, and provider-text types.
4. A diagnostic-storage failure does not replace the original invocation outcome, dispatch a retry/replay, or cause a substitute target to run.

### Phase 16: Runtime Policy & Filtered Viewports

**Goal:** A host can control diagnostic capture and inspect durable history deterministically without exposing sensitive default data or a manual deletion path.
**Depends on:** Phase 15
**Requirements:** SDKH-02, SDKP-02
**Plans:** 5/5 plans executed

Plans:

- [x] 16-01-PLAN.md — Confirm the one-way payload persistence contract.
- [x] 16-02-PLAN.md — Define portable capture-policy and paged-history contracts.
- [x] 16-03-PLAN.md — Persist bounded, success-only payload capture through Room v2.
- [x] 16-04-PLAN.md — Deliver filtered snapshot cursor viewports.
- [x] 16-05-PLAN.md — Prove the held runtime-policy transition through durable history.

**Success Criteria** (what must be TRUE):

1. Full serialized request/result content is stored only for invocation attempts begun after an explicit runtime policy enables bounded capture, each record truthfully distinguishes disabled, captured, and safely skipped payloads, and an in-flight attempt retains its start-time policy after an update.
2. A host receives deterministic newest-first bounded viewports filterable by package, function, outcome, and documented time bounds; opaque cursors reject changed filters and avoid duplicates or skips for their retained snapshot domain.

### Phase 17: Explorer Adoption Seam & Release Validation

**Goal:** A future Explorer migration has an actionable, stable SDK adoption path while v2.2 ships no Explorer migration or dependency.
**Depends on:** Phase 16
**Requirements:** SDKE-01, SDKE-02

**Plans:** 3/3 plans executed

Plans:

- [x] 17-01-PLAN.md — Test-only public host fixture and future Explorer adoption guide.
- [x] 17-02-PLAN.md — Fixture isolation regressions and qualified release-style validation matrix.
- [x] 17-03-PLAN.md — Close the real public-factory construction gap in the host fixture and guide.

**Success Criteria** (what must be TRUE):

1. An integration guide maps SDK discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation and state.
2. An adapter-facing SDK seam is compile- and behavior-verified without importing Explorer, Functions Todo, Compose, or Todo/Explorer persistence from either SDK module.
3. Release-style tests prove privacy-safe defaults, schema migration behavior, bounded viewport semantics, and unchanged exact one-attempt invocation behavior.

## Progress

**Execution Order:** Phase 15 → Phase 16 → Phase 17

| Phase | Milestone | Requirements | Status |
|-------|-----------|--------------|--------|
| 15. Diagnostic Contract & Safe History Foundation | v2.2 | SDKH-01, SDKH-03, SDKP-01 | Complete |
| 16. Runtime Policy & Filtered Viewports | v2.2 | SDKH-02, SDKP-02 | Complete |
| 17. Explorer Adoption Seam & Release Validation | v2.2 | SDKE-01, SDKE-02 | In Progress|
