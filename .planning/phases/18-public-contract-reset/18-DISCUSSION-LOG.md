# Phase 18: Public Contract Reset - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-03
**Phase:** 18-Public Contract Reset
**Areas discussed:** Host workflow shape, public outcome vocabulary, handle lifetime and recovery, public fakes and migration support

---

## Host workflow shape

**User's choices:** Explicit `DiscoverySession` → `ChosenFunction` → `PreparedInvocation` stages; preparation before confirmation; immutable package-scoped sessions; prepared calls consumed on every invoke attempt; in-memory handles; serializable confirmation snapshots; one configured SDK factory.

**Notes:** The host owns confirmation. Editing arguments means preparing and confirming a new call. A consumed prepared call returns a typed local rejection rather than throwing.

---

## Public outcome vocabulary

**User's choices:** Closed serializable outcomes with stable codes and bounded English summaries; recovery-oriented categories; raw provider/platform details remain private; explicit `UncertainAfterDispatch` with diagnostic correlation; ordinary invalid state returns results rather than throws.

**Notes:** Hosts own localization. Successful results retain the portable loss-aware model. No per-value schema version is required.

---

## Handle lifetime and recovery

**User's choices:** Refresh creates a separate immutable session; a chosen function can prepare multiple independent one-shot calls; process recreation requires rediscovery; only invocation performs authoritative platform revalidation.

---

## Public fakes and migration support

**User's choices:** A pure-Kotlin scripted public test-support artifact; full before/after migration mapping and checklist; a public-only executable host fixture; observable calls without Android transport simulation.

## the agent's Discretion

- Exact Kotlin naming, package layout, and internal implementation remain open within the locked public-contract decisions.

## Deferred Ideas

- Explorer production migration and UI adapters remain outside Phase 18.
