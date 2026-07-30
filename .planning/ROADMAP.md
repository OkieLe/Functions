# Roadmap: Functions Todo

## Overview

Milestone v2.2 adds durable, privacy-controlled diagnostics to the independent App Functions Agent SDK and prepares a future Explorer adoption seam. It preserves explicit selection and exact at-most-once invocation behavior: diagnostics observe terminal outcomes but never alter them, retry a call, or make the SDK depend on Explorer or Functions Todo.

## Milestones

- ✅ **v1.0 MVP** — Phases 1–5 plus inserted Phase 05.1; 28/28 plans shipped on 2026-07-23. [Archived roadmap](./milestones/v1.0-ROADMAP.md)
- ✅ **v2.0 App Functions Explorer** — Phases 6–11; 43/43 plans shipped on 2026-07-28. [Archived roadmap](./milestones/v2.0-ROADMAP.md)
- ✅ **v2.1 App Functions Agent SDK** — Phases 12–14; 21/21 plans shipped on 2026-07-30. [Archived roadmap](./milestones/v2.1-ROADMAP.md)
- 📋 **v2.2 SDK Diagnostics & Explorer Adoption Seams** — Phases 15–17; planned.

## Phases

- [ ] **Phase 15: Diagnostic Contract & Safe History Foundation** — Define Android-free diagnostics APIs and persist default-safe terminal invocation envelopes without changing invocation semantics.
- [ ] **Phase 16: Runtime Policy, Retention & Filtered Viewports** — Add opt-in payload capture, automatic retention, bounded health reporting, and deterministic filtered history pagination.
- [ ] **Phase 17: Explorer Adoption Seam & Release Validation** — Document and prove a stable, one-way future Explorer adapter seam while preserving SDK independence.

## Phase Details

### Phase 15: Diagnostic Contract & Safe History Foundation

**Goal:** A privileged SDK host can receive durable default-safe evidence for each terminal explicit invocation through Android-free contracts, while the original invocation result and no-retry behavior remain unchanged.
**Depends on:** Phase 14
**Requirements:** SDKH-01, SDKH-03, SDKP-01

**Success Criteria** (what must be TRUE):

1. A host can construct the SDK with immutable diagnostics configuration and update that configuration at runtime, with privacy-safe defaults that disable full payload capture.
2. Every terminal explicit invocation attempt writes a restart-safe diagnostic envelope containing only allowlisted selection identity, outcome category/code, timing, capture provenance, and bounded health category.
3. The public diagnostics models and client API remain serializable and free of Android, Room, Explorer, Todo, Compose, transport, exception, and provider-text types.
4. A diagnostic-storage failure does not replace the original invocation outcome, dispatch a retry/replay, or cause a substitute target to run.

### Phase 16: Runtime Policy, Retention & Filtered Viewports

**Goal:** A host can control diagnostic capture and inspect automatically retained history deterministically without exposing sensitive default data or a manual deletion path.
**Depends on:** Phase 15
**Requirements:** SDKH-02, SDKP-02, SDKP-03, SDKP-04

**Success Criteria** (what must be TRUE):

1. Full serialized request/result content is stored only for invocation attempts begun after an explicit runtime policy enables bounded capture, and each record truthfully distinguishes disabled, captured, and safely skipped payloads.
2. Caller-configured maximum count and age limits expire records transactionally on writes, policy tightening, and queries, with no host clear/delete API.
3. A host receives deterministic newest-first bounded viewports filterable by package, function, outcome, and documented time bounds; opaque cursors reject changed filters and avoid duplicates or skips for their retained snapshot domain.
4. A host can inspect a bounded non-payload diagnostics-health signal for local storage or safe-serialization failures without affecting the corresponding invocation result or triggering retry/replay.

### Phase 17: Explorer Adoption Seam & Release Validation

**Goal:** A future Explorer migration has an actionable, stable SDK adoption path while v2.2 ships no Explorer migration or dependency.
**Depends on:** Phase 16
**Requirements:** SDKE-01, SDKE-02

**Success Criteria** (what must be TRUE):

1. An integration guide maps SDK discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation and state.
2. An adapter-facing SDK seam is compile- and behavior-verified without importing Explorer, Functions Todo, Compose, or Todo/Explorer persistence from either SDK module.
3. Release-style tests prove privacy-safe defaults, schema migration/retention behavior, bounded viewport semantics, and unchanged exact one-attempt invocation behavior.

## Progress

**Execution Order:** Phase 15 → Phase 16 → Phase 17

| Phase | Milestone | Requirements | Status |
|-------|-----------|--------------|--------|
| 15. Diagnostic Contract & Safe History Foundation | v2.2 | SDKH-01, SDKH-03, SDKP-01 | Pending |
| 16. Runtime Policy, Retention & Filtered Viewports | v2.2 | SDKH-02, SDKP-02, SDKP-03, SDKP-04 | Pending |
| 17. Explorer Adoption Seam & Release Validation | v2.2 | SDKE-01, SDKE-02 | Pending |
