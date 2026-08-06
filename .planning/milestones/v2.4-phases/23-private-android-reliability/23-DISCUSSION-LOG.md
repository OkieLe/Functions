# Phase 23: Private Android Reliability - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-05
**Phase:** 23-private-android-reliability
**Areas discussed:** Private component boundaries, Invocation guarantees, Diagnostic failure isolation, Test seam discipline

---

## Private Component Boundaries

| Option | Description | Selected |
|--------|-------------|----------|
| Responsibility split | Focused private discovery/authority, invocation/transport, and diagnostics components | ✓ |
| Invocation-only split | Keep discovery and diagnostics in the facade | |
| Fine-grained split | Extract every meaningful helper into a separate file | |

**User's choice:** Responsibility split; private authority registry; private dependency interfaces/factories for tests; no consumer-visible helpers.

---

## Invocation Guarantees

| Option | Description | Selected |
|--------|-------------|----------|
| Immediate recheck | Recheck the private issued target immediately before dispatch | ✓ |
| Preparation-only recheck | Recheck only when preparing an invocation | |
| Double recheck | Recheck during preparation and again at dispatch | |

**User's choice:** Immediate exact recheck, platform-propagated cancellation, a private one-shot invocation coordinator, and unchanged closed typed outcomes.

---

## Diagnostic Failure Isolation

| Option | Description | Selected |
|--------|-------------|----------|
| Fail-open diagnostics | Keep invocation result authoritative; storage failure only affects diagnostics | ✓ |
| Substitute outcome | Return diagnostic unavailability instead of the invocation result | |
| Retry invocation | Retry after diagnostic storage recovers | |

**User's choice:** Private diagnostics controller/store handles failures; failure injection proves identical outcomes and no additional dispatch; hosts never receive a new diagnostic failure result during invocation.

---

## Test Seam Discipline

| Option | Description | Selected |
|--------|-------------|----------|
| Private test seams | Small private dependency interfaces with Android test-source fakes | ✓ |
| Broad runtime interface | One comprehensive platform abstraction | |
| Reflection-first tests | Avoid interfaces using reflection | |

**User's choice:** Test all four invariants with Android-test-only controls and smallest private interfaces; keep controls absent from consumer artifacts.

---

## the agent's Discretion

- Exact private package/file organization and constructor/factory wiring.

## Deferred Ideas

None.
