# Phase 20: Durable Diagnostics - Context

**Gathered:** 2026-08-04
**Status:** Ready for planning

<domain>
## Phase Boundary

Hosts own opt-in diagnostics over their SDK-client lifecycle and can inspect bounded, privacy-safe, migration-safe terminal history. Diagnostics are observational: storage or migration failure must never alter invocation behavior.

</domain>

<decisions>
## Implementation Decisions

### Host lifecycle
- **D-01:** Diagnostics are disabled by default and enabled only through explicit host configuration.
- **D-02:** Diagnostics are client-scoped: each `AppFunctionSdkClient` owns its configuration and lifecycle.
- **D-03:** Initialization or storage failure leaves invocation normal and diagnostics unavailable until reconfiguration.
- **D-04:** History survives client recreation when the same host-supplied stable diagnostics namespace/key is used. — **Reversibility:** costly — changing the namespace contract would strand or require migration of persisted history.
- **D-05:** Concurrent clients with the same namespace share one bounded history safely.
- **D-06:** Closing a client performs a bounded best-effort flush; it never delays or changes an invocation result.
- **D-07:** Reconfiguring a client switches future records to the new namespace; old history stays under its original namespace.

### History behavior
- **D-08:** History is newest-first with a stable tie-breaker.
- **D-09:** The host requests page size, capped by an SDK maximum.
- **D-10:** Optional, combinable filters are time range, terminal outcome family, and function identity.
- **D-11:** A malformed, expired, or query-mismatched cursor returns a typed invalid-cursor result and never silently restarts or broadens the query.

### Privacy and retention
- **D-12:** Each terminal record retains only a minimal structured summary: timestamp, function identity, outcome family, correlation ID, and redacted diagnostic code/message.
- **D-13:** Correlation IDs are directly queryable diagnostic linkage fields; raw Android transport data is never exposed.
- **D-14:** Redaction is fixed and SDK-enforced, with no host customization.
- **D-15:** Retention uses a fixed SDK record-count cap, evicting oldest records.

### Migration and recovery
- **D-16:** Every supported Room schema upgrade has an explicit forward migration that preserves valid history. — **Reversibility:** one-way — changing this policy can require data migration or permanently discard persisted diagnostics.
- **D-17:** A corrupted or unreadable store disables diagnostics for that client; invocation remains unaffected.
- **D-18:** A failed migration leaves the old database untouched, marks diagnostics unavailable, and leaves invocation unaffected.
- **D-19:** Automated migration tests seed every supported old schema, upgrade, reopen, and query valid preserved history.

### the agent's Discretion
- Exact namespace/key shape, the fixed maximum page size and record cap, cursor encoding, schema versioning, and the supported migration-version range, provided all locked semantics hold.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Phase contract
- `.planning/ROADMAP.md` — Phase 20 goal and DIA-01 through DIA-03 success criteria.
- `.planning/REQUIREMENTS.md` — diagnostic requirement definitions and milestone constraints.
- `.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md` — inherited exactness, cancellation, diagnostics fail-open, and evidence decisions.
- `.planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md` — Phase 19 reliability evidence and unrun API-36+ boundary.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `agent-sdk-api` diagnostics configuration and portable invocation outcome models — public host contract to extend without Android/Room leakage.
- `agent-sdk-android` diagnostics/history implementation and tests — persistence, cursor, redaction, and terminal-observation patterns to preserve and evolve.

### Established Patterns
- Diagnostics are observational and fail open; the terminal invocation winner cannot be changed by diagnostic observer failure.
- Public API remains Android-free; Android/Room details stay behind the Android implementation boundary.

### Integration Points
- `AppFunctionSdkClient` configuration/lifecycle, terminal outcome observation, and history query API connect the host contract to durable Android diagnostics.

</code_context>

<specifics>
## Specific Ideas

No specific visual requirements — diagnostics are a programmatic host-facing capability.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope.

</deferred>

---

*Phase: 20-durable-diagnostics*
*Context gathered: 2026-08-04*
