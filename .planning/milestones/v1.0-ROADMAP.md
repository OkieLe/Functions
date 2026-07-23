# Roadmap: Functions Todo

## Overview

Functions Todo will grow through five vertical MVP phases. The first phase proves the experimental Android App Functions seam while delivering a persisted create-and-view Todo slice. Subsequent phases add stable-ID lifecycle operations, deterministic Agent queries, observable discovery and diagnostics, and finally authoritative installed Android 16 provider verification through authorized adb. End-to-end UAT through the intended external Agent remains a later integration obligation.

## Phases

**Phase Numbering:**

- Integer phases (1, 2, 3): Planned milestone work
- Decimal phases (2.1, 2.2): Urgent insertions (marked with INSERTED)

- [x] **Phase 1: Create and See** - Create persisted Todos through UI or App Functions and see one shared state. (completed 2026-07-21)
- [x] **Phase 2: Manage by Stable ID** - Complete, reschedule, and delete Todos deterministically through either entry point. (completed 2026-07-21)
- [x] **Phase 3: Find and List** - Recover stable IDs through exact deadline and partial-description queries. (completed 2026-07-22)
- [x] **Phase 4: Discover and Diagnose** - Expose the complete Agent-readable contract with persistent invocation evidence. (completed 2026-07-22)
- [x] **Phase 5: Verify End to End** - Prove the repository, UI, installed provider, cold starts, typed failures, and authorized adb caller boundary without claiming deferred external-Agent UAT. (completed 2026-07-22)

## Phase Details

### Phase 1: Create and See

**Goal**: A user or Agent can create a valid Todo, receive its stable ID, and see the same persisted item in the Android UI.
**Mode:** mvp
**Depends on**: Nothing (first phase)
**Requirements**: TODO-01, TODO-02, TODO-03, TODO-04, TODO-05, UI-01, UI-02, UI-07, FUNC-01, FUNC-02
**Success Criteria** (what must be TRUE):

  1. A user can create a dated Todo in the UI and see it remain after closing, restarting, or recreating the app process.
  2. An authorized App Function caller can create a Todo while the activity is closed and receive the persisted item with an opaque stable ID.
  3. The UI reactively displays Agent-created Todos in deterministic due-date-then-ID order.
  4. Blank descriptions and invalid ISO calendar dates are rejected without persisting partial data.
  5. Two Todos with the same description receive distinct stable IDs.

**Plans**: 7/7 plans complete

Plans:
**Wave 1**

- [x] 01-01-PLAN.md — Establish the buildable final-identity Android shell

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 01-02-PLAN.md — Establish validated durable Todo identity and ordering

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 01-03-PLAN.md — Complete the direct UI-to-Room walking-skeleton path

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 01-04-PLAN.md — Expose and locally verify secure alpha10 `createTodo`

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 01-05-PLAN.md — Prove installed API 36 execution and lifecycle persistence

**Wave 6** *(blocked on Wave 5 completion)*

- [x] 01-06-PLAN.md — Complete the grouped, accessible Material verification UI

**Wave 7** *(blocked on Wave 6 completion)*

- [x] 01-07-PLAN.md — Add reactive non-replaying Agent insertion feedback

### Phase 2: Manage by Stable ID

**Goal:** As a human or AI agent, I want to complete, reschedule, and delete exactly the intended Todo using its stable ID, so that the correct Todo is changed reliably and the result is visibly verifiable.
**Mode:** mvp
**Depends on**: Phase 1
**Requirements**: UI-03, UI-04, UI-05, UI-06, FUNC-03, FUNC-04, FUNC-05, FUNC-06, FUNC-07
**Success Criteria** (what must be TRUE):

  1. A user can view/copy a Todo ID and complete, reschedule, or delete that exact item from the UI.
  2. An Agent can complete or reschedule a Todo by ID and receive the updated persisted Todo.
  3. An Agent can delete a Todo by ID, receive the deleted item's identity/details, and no longer see it in the UI.
  4. Unknown stable IDs return an element-not-found error without changing another Todo.
  5. Rescheduling rejects invalid calendar dates and preserves the prior due date.

**Plans**: 4/4 plans complete

Plans:
**Wave 1**

- [x] 02-01-PLAN.md — Deliver direct-human completion through an exact stable-ID Room transaction

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 02-02-PLAN.md — Complete direct-human reschedule, delete, and stable-ID copying

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 02-03-PLAN.md — Expose stable-ID App Functions with unmistakable live Agent feedback

**Wave 4** *(gap closure after UAT)*

- [x] 02-04-PLAN.md — Align the Completed label while preserving its accessible full-row target

### Phase 3: Find and List

**Goal**: An Agent can deterministically recover Todo IDs using a deadline query or partial-description search.
**Mode:** mvp
**Depends on**: Phase 2
**Requirements**: QURY-01, QURY-02, QURY-03, QURY-04, QURY-05, QURY-06, QURY-07, QURY-08, QURY-09
**Success Criteria** (what must be TRUE):

  1. An Agent can list only pending Todos strictly before a valid boundary date and receive full Todo details including stable IDs.
  2. An Agent can perform a case-insensitive partial-description search across pending and completed Todos.
  3. Both query functions return deterministic due-date-then-ID ordering and a successful empty list when nothing matches.
  4. Invalid deadline dates and blank search queries return invalid-argument errors.

**Plans**: 2/2 plans complete

Plans:
**Wave 1**

- [x] 03-01-PLAN.md — Deliver the typed deadline query and transient live proof end to end

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 03-02-PLAN.md — Deliver literal Unicode partial search and complete Phase 3 validation

### Phase 4: Discover and Diagnose

**Goal:** As a developer building an AI Agent, I want to view the complete six-function contract and audit every invocation in the Todo app, so that I can develop and verify the results of App Function calls to the Todo app.
**Mode:** mvp
**Depends on**: Phase 3
**Requirements**: DISC-01, DISC-02, DISC-03, DISC-04, DISC-05, DIAG-01, DIAG-02, DIAG-03, DIAG-04, DIAG-05, DIAG-06, DIAG-07
**Success Criteria** (what must be TRUE):

  1. An authorized Agent discovers all six globally available functions with descriptions that accurately explain IDs, dates, filters, search, inputs, and results.
  2. Successful and failed App Function attempts persist their function, inputs, outcome/error, and timestamp across process restarts.
  3. A user can inspect newest-first successes and failures in a dedicated diagnostics UI without direct UI actions being mislabeled as Agent calls.
  4. A user can open an in-app contract reference that matches the advertised metadata.
  5. All functions remain available for execution while no activity is open.

**Plans**: 5/5 plans complete

Plans:

**Wave 1**

- [x] 04-01-PLAN.md — Publish one exhaustive six-function catalog through generated alpha10 metadata

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 04-02-PLAN.md — Persist complete success and typed-failure audits at the provider boundary

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 04-03-PLAN.md — Prove schema upgrade and process-persistent invocation integrity

**Wave 4** *(blocked on Wave 3 completion)*

- [x] 04-04-PLAN.md — Deliver navigable reactive History rows and complete invocation details

**Wave 5** *(blocked on Wave 4 completion)*

- [x] 04-05-PLAN.md — Integrate and verify the shared six-function Contract reference

### Phase 5: Verify End to End

**Goal**: As a developer verifying the Todo provider, I want to run the complete six-function contract through authorized adb on Android 16 and inspect its UI evidence, so that I can trust provider behavior without claiming deferred external-Agent proof.
**Mode:** mvp
**Depends on**: Phase 4
**Requirements**: VERI-01, VERI-02, VERI-03, VERI-04, VERI-05, VERI-06, VERI-07, VERI-08
**Success Criteria** (what must be TRUE):

  1. Automated repository, App Function, and UI suites cover all agreed success, edge, error, persistence, metadata, and reactive-update behavior.
  2. An installed API 36 build exposes exactly the six expected functions through platform metadata inspection.
  3. All functions succeed or return the documented typed errors on an API 36 emulator/device, including after process stop with no open activity.
  4. Authorized `adb shell cmd app_function` discovers and invokes all six functions on API 36 and receives the documented structured results and typed errors; intended external-AI-Agent UAT remains explicitly deferred.
  5. Every mutation made through the authorized App Functions shell caller becomes visible in the Todo UI, and all six lifecycle calls become visible with stable-ID continuity in diagnostics.

**Plans**: 4/4 plans complete

Plans:

**Wave 1**

- [x] 05-01-PLAN.md — Reconcile the approved adb boundary and publish the exact VERI proof matrix

**Wave 2** *(blocked on Wave 1 completion)*

- [x] 05-02-PLAN.md — Execute one clean full installed API 36 verification gate

**Wave 3** *(blocked on Wave 2 completion)*

- [x] 05-03-PLAN.md — Prepare the separate six-call human-visible UAT contract

**Wave 4** *(blocking human checkpoint after Wave 3)*

- [x] 05-04-PLAN.md — Conduct and record the final Todo and Diagnostics visual UAT

## Progress

**Execution Order:**
Phases execute in numeric order: 1 → 2 → 3 → 4 → 5

| Phase | Plans Complete | Status | Completed |
|-------|----------------|--------|-----------|
| 1. Create and See | 7/7 | Complete    | 2026-07-21 |
| 2. Manage by Stable ID | 4/4 | Complete    | 2026-07-21 |
| 3. Find and List | 2/2 | Complete    | 2026-07-22 |
| 4. Discover and Diagnose | 5/5 | Complete    | 2026-07-22 |
| 5. Verify End to End | 4/4 | Complete    | 2026-07-22 |
| 05.1. Address milestone audit tech debt | 6/6 | Complete    | 2026-07-23 |

### Phase 05.1: Address milestone audit tech debt (INSERTED)

**Goal:** The milestone's recorded provider tech debt is closed through atomic audited App Function execution, deterministic privacy-safe UI coverage, and explicit foreground Android 16 evidence, while separate external-Agent and real TalkBack proof remain named residual boundaries.
**Requirements**: HARD-01, HARD-02, HARD-03, HARD-04
**Depends on:** Phase 5
**Success Criteria** (what must be TRUE):

  1. Successful create, complete, reschedule, and delete calls commit Todo state and success audit together, while all six generated functions preserve the locked audit-failure contract and publish replay-zero effects only after commit.
  2. Todo grouping, post-create reveal, light/dark behavior, duplicate-description targeting, and UI semantics are deterministic without exposing raw IDs outside intentional display/copy surfaces.
  3. One fresh API 36 installation completes every blocking foreground authorized-`adb` and human configuration check with explicit recorded observations and no false external-Agent or TalkBack claim.
  4. Phase 1–4 validation metadata is reconciled only to retained evidence, the original Phase 5 `PASS WITH EXECUTION-HISTORY CAVEAT` report remains unchanged, Phase 05.1 verifies, and a fresh milestone audit retains only genuine residual debt.

**Plans:** 6/6 plans complete

**Verification status:** HARD-01 through HARD-04 complete; the fresh milestone audit retains only RESIDUAL-AGENT and RESIDUAL-TALKBACK.

Plans:

**Wave 1**

- [x] 05.1-01-PLAN.md — Make six-function execution atomic, typed, fail-closed, and post-commit observable
- [x] 05.1-02-PLAN.md — Harden calendar, grouped reveal, theme, semantics, and duplicate-targeting UI coverage

**Wave 2** *(blocked on Waves 1 plans)*

- [x] 05.1-03-PLAN.md — Build the foreground API 36 verifier and explicit observation contract

**Wave 3** *(gap closure blocked on Wave 2)*

- [x] 05.1-06-PLAN.md — Publish privacy-safe one-shot invalid App Function feedback before resuming LIVE-08

**Wave 4** *(blocking fresh fixed-build human checkpoint after Wave 3)*

- [x] 05.1-04-PLAN.md — Fresh-install the exact fixed APK and rerun the complete blocking foreground/configuration matrix

**Wave 5** *(blocked on human matrix completion)*

- [x] 05.1-05-PLAN.md — Reconcile validation evidence, verify Phase 05.1, and refresh the milestone audit
