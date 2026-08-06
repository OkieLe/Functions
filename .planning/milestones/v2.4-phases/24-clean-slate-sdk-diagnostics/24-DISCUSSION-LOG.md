# Phase 24: Clean-Slate SDK Diagnostics - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-05
**Phase:** 24-clean-slate-sdk-diagnostics
**Areas discussed:** storage ownership, fresh-install and legacy-store behavior, history pagination, diagnostic privacy

---

## Storage ownership

| Option | Description | Selected |
|--------|-------------|----------|
| SDK-private Room store | SDK creates and owns its private diagnostic database; hosts use the public history API. | ✓ |
| Host-owned store | Each host supplies or owns persistence and the SDK adapts to it. | |
| Shared/Explorer store | SDK and Explorer continue sharing a diagnostic database. | |

**User's choice:** SDK-private Room store.
**Notes:** This establishes a clear SDK boundary and avoids host coupling to SDK internals.

## Fresh install and legacy stores

| Option | Description | Selected |
|--------|-------------|----------|
| Ignore legacy stores completely | Create a new SDK Room v1 store; do not import, migrate, or delete old SDK/Explorer history. | ✓ |
| Migrate legacy records | Read old stores and import compatible records into the SDK store. | |
| Delete legacy stores | Remove old history stores as part of the clean-up. | |

**User's choice:** Ignore legacy stores completely.
**Notes:** The SDK has not been published, so migration handling is unnecessary. Ignoring is distinct from destructive deletion.

## History pagination

| Option | Description | Selected |
|--------|-------------|----------|
| Bounded cursor pages, newest-first | Keep bounded limits and expose deterministic continuation from the newest records backward. | ✓ |
| Offset pages | Use page number/offset semantics for history traversal. | |
| Unbounded snapshot | Return the complete history in one query. | |

**User's choice:** Bounded cursor pages, newest-first.
**Notes:** Preserve existing limit normalization while making continuation explicit and deterministic.

## Diagnostic privacy

| Option | Description | Selected |
|--------|-------------|----------|
| Persist privacy-safe summaries | Store IDs, package/function identity, timestamps, outcome category, and bounded diagnostics; omit raw args/results. | ✓ |
| Persist raw invocation data | Keep full arguments and results for debugging. | |
| Redact only at query time | Persist raw data internally and strip it from public responses. | |

**User's choice:** Persist only privacy-safe summaries.
**Notes:** Privacy is enforced at the persistence boundary, preventing raw payloads from entering the SDK history database.

## the agent's Discretion

- Internal schema, entity/DAO names, cursor representation, and wiring details.
- The smallest focused host-fixture contract tests needed to prove the decisions.

## Deferred Ideas

- Legacy history migration or deletion policy.
- Installed-system provider discovery/invocation/readback verification, reserved for the later device-focused phase.
