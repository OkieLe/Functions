# Phase 22: Public Workflow & Authority Reset - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-04
**Phase:** 22-Public Workflow & Authority Reset
**Areas discussed:** Public handle shape, Public package stability, ABI reset policy

---

## Public Handle Shape

| Option | Description | Selected |
|--------|-------------|----------|
| Opaque interfaces | Host-visible properties and the next workflow method only; Android-private objects hold authentic authority. | ✓ |
| Abstract base classes | Public protected constructors with Android subclasses. | |
| Another approach | A user-defined alternative. | |

**User's choice:** Opaque public interfaces.
**Notes:** The Android registry, rather than Kotlin nominal typing, remains the authority boundary; fake consumer implementations cannot dispatch.

---

## Public Package Stability

| Option | Description | Selected |
|--------|-------------|----------|
| Preserve `io.github.ole.agentsdk.api` | Keep existing public imports for supported types; reorganize source files and internal packages. | ✓ |
| Workflow subpackages | Move public types into discovery/invocation-style subpackages. | |
| Another policy | A user-defined package policy. | |

**User's choice:** Preserve the current public package for surviving types.
**Notes:** The intentional break should remove baggage, not add needless namespace churn.

---

## ABI Reset Policy

| Option | Description | Selected |
|--------|-------------|----------|
| v2.4 baseline | Replace v2.3 with the cleaned v2.4 contract and keep ABI checking forward. | ✓ |
| No ABI check | Defer ABI checking until publication. | |
| Keep v2.3 baseline | Keep the old baseline and express the break only in docs/tests. | |
| Another policy | A user-defined policy. | |

**User's choice:** Replace the baseline with v2.4 and retain ABI checking.
**Notes:** v2.3 migration guidance and compatibility-only assertions are removed because the SDK is unpublished.

---

## the agent's Discretion

- Choose the exact workflow-oriented file split and private package names.

## Deferred Ideas

None.
