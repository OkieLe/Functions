# Phase 17: Explorer Adoption Seam & Release Validation - Context

**Gathered:** 2026-07-31
**Status:** Ready for planning

<domain>
## Phase Boundary

Document and prove a future Explorer adoption path while shipping no Explorer migration, dependency, UI, or public adapter type.

</domain>

<decisions>
## Implementation Decisions

### Adoption Seam

- **D-01:** Provide no new public SDK adapter interface. The seam is an integration guide plus compile- and behavior-tested conventions over existing public SDK types. — **Reversibility:** costly — a future public adapter type would be an API addition requiring compatibility design.
- **D-02:** The guide includes a complete Kotlin-style pseudocode flow: discovery, explicit selection, confirmation inputs, invocation, outcomes, diagnostics policy, and history viewports.

### Release Validation

- **D-03:** Add a separate Gradle test-only host-fixture module that exercises the SDK public API end-to-end. It must have no Explorer, Functions Todo, Compose, Todo, or persistence dependency. — **Reversibility:** costly — the module establishes the dependency-isolation validation boundary.
- **D-04:** Release-style tests cover privacy-safe defaults, v1→v2 schema migration, bounded/filtered cursor viewports, and unchanged exact one-attempt invocation behavior.
- **D-05:** Keep API-36 device validation in SDK-owned Android tests; the host fixture needs no connected test.
- **D-06:** Use the existing release-style matrix rather than consuming a literal release AAR as a test dependency. No artifact-rewrite task may be added.

### Carried Forward

- **D-07:** Explorer remains deferred; the SDK remains independent and no production Explorer integration is introduced in v2.2.

### the agent's Discretion

- Choose guide location, fixture module naming, and compile/behavior test mechanics consistent with the boundary.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

- `.planning/ROADMAP.md` §Phase 17 — scope and success criteria.
- `.planning/REQUIREMENTS.md` §SDKE-01 and §SDKE-02 — adoption and seam requirements.
- `.planning/phases/15-diagnostic-contract-safe-history-foundation/15-CONTEXT.md` — default-safe diagnostics contract.
- `.planning/phases/16-runtime-policy-filtered-viewports/16-CONTEXT.md` and `16-VERIFICATION.md` — policy, history, cursor, and migration contract.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- Public `AppFunctionClient`, discovery/selection/invocation models, diagnostics policy and page models form the only adoption surface.
- Existing API/Android ABI boundary tests and history migration tests can be extended for release-style proof.

### Established Patterns
- Public SDK contracts remain Android-free and independent of Explorer/Todo/Compose.
- A caller explicitly selects a function; the SDK performs no automatic selection, retry, or replay.

</code_context>

<specifics>
## Specific Ideas

- The guide should show Explorer-owned presentation/state, not SDK-owned UI.

</specifics>

<deferred>
## Deferred Ideas

- Actual Explorer migration remains outside v2.2.

</deferred>

---

*Phase: 17-Explorer Adoption Seam & Release Validation*
*Context gathered: 2026-07-31*
