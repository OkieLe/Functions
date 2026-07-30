# Phase 14: Exact Explicit Invocation - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the choices made.

**Date:** 2026-07-30
**Phase:** 14-Exact Explicit Invocation
**Areas discussed:** dispatch cancellation, exact-target validation, closed terminal outcomes

---

## Dispatch and cancellation

**User's choice:** Dispatch is non-cancelable. A cancelled host wait does not receive the terminal outcome; the SDK debug-logs only category, stable code, selection identity, and timing.

**Notes:** Logs exclude request values and result payload content. No persistence or history API is added.

---

## Exact-target validation

**User's choice:** Recheck only the explicit selection immediately before dispatch; reject changes and never substitute. A later explicit host call may reuse a still-valid selection.

**Notes:** Local rejection covers invalid/stale/foreign/malformed input. Platform availability and policy conditions have their own outcome class.

---

## Closed outcomes

**User's choice:** One serializable outcome algebra distinguishes success, local rejection, availability/policy, provider failure, system failure, and uncertain-after-dispatch.

**Notes:** Pre-boundary errors are system failures; post-boundary uncertainty is explicit. Provider success with conversion loss remains a success with loss nodes.

---

## the agent's Discretion

- Code names, Android exception mapping, logging format, and exact mechanics of the one-time dispatch boundary.

## Deferred Ideas

- Persistent diagnostics and Explorer integration remain out of scope.
