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

## Cross-Milestone Trends

### Process Evolution

| Milestone | Sessions | Phases | Key Change |
|-----------|----------|--------|------------|
| v1.0 | Not recorded | 6 | Established evidence-bound vertical phases and explicit residual proof boundaries |
| v2.0 | Not recorded | 6 | Delivered an independent authorized Explorer with bounded execution and sanitized evidence |

### Cumulative Quality

| Milestone | Plans Verified | Requirements Complete | Residual Proof Boundaries |
|-----------|----------------|-----------------------|---------------------------|
| v1.0 | 28/28 | 52/52 | 2 |
| v2.0 | 43/43 | 30/30 | 1 minor evidence-capture note |

### Top Lessons (Verified Across Milestones)

1. Keep installed authority and human evidence boundaries explicit.
2. Finish UI polish before the next milestone audit whenever possible.
