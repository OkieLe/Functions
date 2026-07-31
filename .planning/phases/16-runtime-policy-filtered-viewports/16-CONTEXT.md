# Phase 16: Runtime Policy & Filtered Viewports - Context

**Gathered:** 2026-07-31
**Status:** Ready for planning

<domain>
## Phase Boundary

Add explicit opt-in, bounded payload capture and deterministic filtered, cursor-paginated diagnostic history without changing Phase 15's no-retention/no-delete or exact-dispatch guarantees.

</domain>

<decisions>
## Implementation Decisions

### Runtime Capture Policy

- **D-01:** Diagnostics payload capture is disabled by default. A runtime policy has one `captureEnabled` switch and a caller-configurable bounded shared size limit for both serialized request and result content. Updates affect only invocations begun after the update; in-flight calls retain their start-time snapshot. — **Reversibility:** costly — this is a public SDK policy contract and durable capture behavior.
- **D-02:** If either serialized payload exceeds the shared limit, persist neither payload and mark the record as safely skipped; never truncate a value. — **Reversibility:** one-way — changing stored payload semantics requires a compatible public/schema decision.
- **D-03:** Capture serialized payloads only for successful invocation results. Non-success outcomes always retain no payload and are marked safely skipped. The shared limit defaults to 64 KiB and callers may configure it up to 1 MiB.

### Filtered History and Cursors

- **D-04:** Package, function, outcome, and time filters combine with AND semantics. Time start and end bounds are inclusive.
- **D-05:** The first page fixes an opaque cursor's retained snapshot boundary; later matching records are excluded from that cursor sequence. A malformed cursor or one used with changed normalized filters yields a distinct invalid-cursor result. — **Reversibility:** costly — cursor semantics are observable host pagination behavior.

### Carried Forward

- **D-06:** Preserve Phase 15's durable allowlist for the default envelope, no SDK expiry/clear/delete/health API, silent fail-open storage behavior, and exact one-attempt dispatch semantics.
- **D-07:** The prospective-policy verification deferred from Phase 15 is verified here with an observable enabled/disabled policy update.

### the agent's Discretion

- Choose bounded-limit defaults and maximums, opaque cursor encoding, query model names, and schema migration mechanics consistent with these decisions.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` §Phase 16 — fixed scope and success criteria.
- `.planning/REQUIREMENTS.md` §SDKH-02 and §SDKP-02 — history filtering and runtime-policy requirements.
- `.planning/phases/15-diagnostic-contract-safe-history-foundation/15-CONTEXT.md` — Phase 15 durable privacy and failure-policy decisions.
- `.planning/phases/15-diagnostic-contract-safe-history-foundation/15-VERIFICATION.md` — approved Phase 15 verification dispositions.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `agent-sdk-api` diagnostics models and `AppFunctionClient` diagnostics methods provide the Android-free public seam.
- `agent-sdk-android` private Room history storage and exact-dispatch terminal observer provide the persistence/recording seam.

### Established Patterns
- Public SDK contracts are serializable and Android-free; Android and Room remain internal.
- Invocation is explicit, exactly one attempt, and never retried or replayed by diagnostics.

### Integration Points
- Extend the runtime diagnostics configuration, safe record representation, Room migration/query layer, and Android terminal observer.

</code_context>

<specifics>
## Specific Ideas

- Capture must be opt-in, bounded, and all-or-nothing per record; skipped capture is explicit rather than truncated.
- Cursor pagination must be deterministic over its initial snapshot.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 16 scope.

</deferred>

---

*Phase: 16-Runtime Policy & Filtered Viewports*
*Context gathered: 2026-07-31*
