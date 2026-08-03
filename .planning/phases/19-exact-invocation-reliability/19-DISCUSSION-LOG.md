# Phase 19: Exact Invocation Reliability - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md.

**Date:** 2026-08-03
**Phase:** 19-exact-invocation-reliability
**Areas discussed:** Cancellation semantics, Staleness identity, Terminal outcomes, Runtime evidence

## Decisions captured

- Cancellation propagates to Android immediately; first terminal event wins; outcomes distinguish before/after dispatch; every attempt consumes the prepared call.
- Exact recheck uses a canonical dispatch-relevant fingerprint and fails closed as stale for disappearance, changes, duplicates, or malformed evidence.
- Post-dispatch failures remain uncertain with correlation IDs; pre-dispatch recovery is explicit; diagnostics fail open.
- Deterministic local/Robolectric proof is required; API-36+ live proof is deferred transparently; seams remain private/test-only.

## Context update — cancellation observation and fingerprint token

- A cancelled `invoke()` suspension propagates `CancellationException`; the SDK still signals Android cancellation and records its internal first terminal result for diagnostics.
- API-37 state/version-token availability is probed first; it augments freshness only when reliably available.
