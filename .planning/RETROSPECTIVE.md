# Project Retrospective

*A living document updated after each milestone. Lessons feed forward into future planning.*

## Milestone: v1.0 — MVP

**Shipped:** 2026-07-23  
**Phases:** 6 | **Plans:** 28 | **Tasks:** 66

### What Was Built

- A native Android 16+ Todo application with shared Room persistence, stable IDs, deterministic calendar-date behavior, and a complete Material UI.
- Six globally service-backed App Functions with structured results, typed errors, metadata parity, and closed-activity execution.
- Persistent invocation diagnostics and an in-app six-function Contract reference.
- An installed API 36 verification harness covering discovery, cold starts, lifecycle continuity, edge cases, and visible foreground evidence.

### What Worked

- Vertical phases kept every capability connected from generated App Function metadata through Room and the human-visible UI.
- Stable-ID-first contracts eliminated ambiguity across duplicate descriptions, mutations, diagnostics, and chained installed verification.
- Replay-zero UI effects separated transient Agent feedback from durable state and prevented stale presentation after recreation.
- Exact APK hashes and immutable evidence reports made corrected verification runs auditable without rewriting failed history.

### What Was Inefficient

- Experimental App Functions APIs and toolchain alignment required repeated compile/install discovery before the alpha10 contract stabilized.
- Device verification scripts needed several iterations to handle uninstall state, shell failure transport, Gradle/JDK selection, and emulator behavior reliably.
- Human UAT initially exposed missing invalid-call feedback, requiring a focused gap plan and a fresh fixed-build run.
- Late UI polish occurred after the milestone audit, making the audit technically stale even though each quick task carried its own verification evidence.

### Patterns Established

- Treat one shared Room transaction as the commit authority for a caller-visible mutation and its success audit.
- Keep Agent-visible transport DTOs, domain models, and persistence entities separated by explicit boundaries.
- Derive generated metadata and the human Contract UI from one immutable function catalog.
- Bind installed evidence to exact package state, stable IDs, deterministic fixtures, and APK hashes.
- Keep decorative UI children semantics-free when the containing control owns interaction and state.

### Key Lessons

1. Verify the installed provider boundary early; local generated-service tests cannot substitute for real platform discovery and execution.
2. Preserve failed verification attempts as history and add corrected evidence rather than replacing earlier reports.
3. Test visible failure feedback as deliberately as success feedback; typed caller errors alone do not give a human verifier enough proof.
4. Run the final milestone audit only after expected UI and branding polish is complete.

### Cost Observations

- Model mix: not recorded.
- Sessions: not reliably recorded.
- Notable: Most rework clustered around experimental platform/tooling behavior and human evidence boundaries, not the stable-ID Todo domain.

---

## Milestone: v2.0 — App Functions Explorer

**Shipped:** 2026-07-28
**Phases:** 6 | **Plans:** 43 | **Tasks:** 41

### What Was Built

- An independent privileged Android 16 Explorer with readiness diagnostics, provider-neutral catalog and details, bounded metadata-driven forms, confirmed single-flight invocation, and sanitized durable history.
- Generic AOSP integration assets and a clean-image installed verification path, including cross-package smoke execution and end-to-end correlation against Functions Todo as a black-box provider.
- Final UI refinements for accessible icon actions, top-level Readiness/Functions/History navigation, safe landscape insets, compact Function details, and History header actions.

### What Worked

- Keeping the Explorer provider-neutral and enforcing bounded contracts made the cross-package boundary clear and testable.
- Staging unsigned APKs into AOSP and rebuilding the signed product artifact gave installed verification a consistent authority chain.
- Explicit confirmation, single-flight dispatch, sanitized persistence, and replay-safe state reduced the risk of unintended provider mutations.

### What Was Inefficient

- Repeated manual AOSP build/deploy cycles were necessary for UI verification and made small layout changes relatively expensive.
- Some evidence, including invocation history IDs, required read-only database inspection because the UI does not render those IDs.
- Several late UI refinements followed the main phase audit, so quick-task records were needed to keep the final shipped state and evidence aligned.

### Patterns Established

- Treat provider-neutral gateway contracts and bounded UI state as the authority boundary for arbitrary installed functions.
- Use safe-drawing insets deliberately at the outer navigation level and exclude duplicate bottom padding in tab pages.
- Make icon-only actions accessible with semantic labels and keep review/confirmation immutable at the execution boundary.

### Follow-Up Candidates

- Render stable history IDs when they improve auditability without exposing cross-app payloads.
- Add explicit migration/adversarial privacy coverage, richer schema support, external-Agent proof, and real TalkBack/accessibility evidence in a future milestone.

---

## Milestone: v2.2 — SDK Diagnostics & Explorer Adoption Seams

**Shipped:** 2026-07-31  
**Phases:** 3 | **Plans:** 11 | **Tasks:** 20

### What Was Built

- Privacy-safe, Android-free diagnostic envelopes and restart-safe local history for explicit calls that reach platform dispatch.
- Prospective, bounded, all-or-nothing payload capture with Room migration and deterministic filtered cursor viewports.
- A public-only host fixture, integration guide, and release matrix for eventual Explorer adoption without adding an Explorer dependency.

### What Worked

- Locking the terminal-dispatch boundary before storage design kept diagnostics observational and preserved exact one-attempt behavior.
- Portable contracts and focused API-36 tests made privacy, migration, cursor, and adoption-seam requirements independently verifiable.
- Closing the final factory-construction gap with a real public entry point aligned the guide and fixture with the supported SDK surface.

### What Was Inefficient

- The milestone required several audit and gap-closure cycles to turn planned seam evidence into direct public-factory proof.
- Privileged installed-host validation remains unavailable while this repository has no integrated Android 16+ SDK host application.

### Patterns Established

- Model diagnostic storage as fail-open evidence owned strictly after platform dispatch.
- Bind opaque continuation cursors to normalized filters and a retained snapshot domain.
- Keep future product adoption as a documented public seam until an intentional integration phase owns the migration.

### Key Lessons

1. Privacy controls need testable provenance states, not merely configuration flags.
2. A test fixture proves an adoption seam only when it uses the exact supported production construction route.
3. Device acceptance claims must remain distinct from release-style local matrix evidence.

### Cost Observations

- Model mix and sessions: not reliably recorded.
- Notable: Most rework was contract-evidence refinement, rather than implementation churn.

---

## Milestone: v2.3 — SDK Quality & Migration Readiness

**Shipped:** 2026-08-04
**Phases:** 4 | **Plans:** 24 | **Tasks:** 19

### What Was Built

- An intentional Android-free staged SDK contract for discovery, explicit selection, immutable confirmation, and one-shot prepared invocation.
- Exact-target Android invocation with cancellation propagation, at-most-once dispatch, private evidence, and no replay.
- Client-owned, fail-open Room diagnostics with privacy-safe envelopes, authenticated cursors, and direct v1/v2 migration coverage.
- An independent artifact-only consumer fixture, ABI/facade checks, a four-environment evidence matrix, and a public Explorer-fit handoff.

### What Worked

- Separating portable contracts, Android adapter behavior, diagnostics, and consumer release evidence let each claim be verified at its proper boundary.
- Direct staged-artifact testing caught metadata and consumer-classpath assumptions that source-based tests could not prove.
- The counterfactual durable-diagnostics investigation demonstrated both the timeout failure mode and the focused regression after restoration.

### What Was Inefficient

- Phase 21 required a gap-closure plan after initial readiness language exceeded its direct artifact evidence.
- The privileged AOSP runtime and a public provider descriptor source were unavailable in this repository, requiring explicit deferrals rather than complete end-to-end proof.

### Key Lessons

1. Release documentation must map each claim to an executed environment or name its deferment and disposition.
2. Publishable artifacts need direct consumer tests for both metadata and runtime classpaths.
3. Diagnostic observability must remain terminal and fail-open: persistence failures cannot alter the host-visible invocation outcome.

### Deferred Items

- Privileged Android 16+/AOSP host integration proof remains unrun and unassigned.
- Explorer confirmation and invocation evidence awaits an authorized public descriptor source; Explorer production migration remains a future milestone choice.
- The staged POM version guard remains a nonblocking hardening candidate.

---

## Milestone: v2.4 — SDK Cleanup & Explorer Migration

**Shipped:** 2026-08-06
**Phases:** 5 | **Plans:** 27 | **Tasks:** 31

### What Was Built

- A single public staged SDK workflow with Android-private authority issuance and an independently consumable API/AAR boundary.
- Focused Android invocation components that retain exact target rechecks, cancellation, one-shot dispatch, typed outcomes, and fail-open diagnostics.
- Fresh private SDK diagnostic history and a public-SDK-only package-scoped Explorer workflow.
- Static release/AOSP bundle validation for the migrated Explorer boundary.

### What Worked

- Artifact-only consumer probes and negative compilation checks made the public/private boundary concrete.
- Keeping diagnostics SDK-owned avoided duplicate Explorer persistence and replay authority.
- The final audit separated connected contracts from the few behavior proofs that remain useful follow-up work.

### What Was Inefficient

- Phase 26 went through several evidence-scope revisions before the user narrowed closeout to host-only validation and waived AOSP-02 target-runtime proof.

### Patterns Established

- Treat release artifact validation and privileged runtime acceptance as separate claims.
- Keep a staged public host flow small, with capability issuance and platform transport entirely private.

### Key Lessons

1. A static bundle validator cannot substitute for an installed-image runtime claim.
2. Lazy storage needs a test that actually opens the lazy path.
3. Real Activity recreation should be tested with the production persistence implementation, not only a fake client.

### Deferred Items

- DIA-02 lazy SDK-history/Todo coexistence instrumentation proof.
- EXP-04 real Explorer Activity recreation with SDK-owned history proof.
- AOSP-02 target-bound runtime proof, explicitly waived for v2.4.

### Cost Observations

- Model mix and sessions: not reliably recorded.
- Notable: most late churn was acceptance-evidence scope clarification, not product-code rework.

## Cross-Milestone Trends

### Process Evolution

| Milestone | Sessions | Phases | Key Change |
|-----------|----------|--------|------------|
| v1.0 | Not recorded | 6 | Established evidence-bound vertical phases and explicit residual proof boundaries |
| v2.0 | Not recorded | 6 | Delivered an independent authorized Explorer with bounded execution and sanitized evidence |
| v2.2 | Not recorded | 3 | Added privacy-controlled SDK diagnostics and a public-only Explorer adoption seam |
| v2.3 | Not recorded | 4 | Locked staged SDK authority, exact invocation, durable diagnostics, and artifact-only readiness evidence |

### Cumulative Quality

| Milestone | Plans Verified | Requirements Complete | Residual Proof Boundaries |
|-----------|----------------|-----------------------|---------------------------|
| v1.0 | 28/28 | 52/52 | 2 |
| v2.0 | 43/43 | 30/30 | 1 minor evidence-capture note |
| v2.2 | 11/11 | 7/7 | Privileged installed-host validation deferred |
| v2.3 | 24/24 | 15/15 | Privileged AOSP proof and public-descriptor-dependent Explorer flows deferred |

### Top Lessons (Verified Across Milestones)

1. Keep installed authority and human evidence boundaries explicit.
2. Finish UI polish before the next milestone audit whenever possible.
