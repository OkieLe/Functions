# Phase 7: Provider-Neutral Function Catalog - Context

**Gathered:** 2026-07-24
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 7 delivers a provider-neutral catalog of the App Functions currently visible to Explorer. Developers can browse functions grouped by owning application, filter the loaded catalog, manually refresh it, distinguish discovery failure states, and inspect complete advertised metadata and enabled state. Metadata-driven argument entry belongs to Phase 8, general review/execution belongs to Phase 9, durable history belongs to Phase 10, and Todo-specific acceptance belongs to Phase 11.

</domain>

<decisions>
## Implementation Decisions

### Catalog Navigation and Ordering
- **D-01:** The main catalog is one application-grouped list with expandable application sections rather than an application-first drill-down or split-pane layout.
- **D-02:** Application groups are expanded when the catalog first loads; developers may collapse them manually.
- **D-03:** Applications are ordered by application label, with package name as the deterministic tie-breaker.
- **D-04:** Functions within an application are ordered by function identifier.
- **D-05:** Each function row shows the function identifier, a short description, and current enabled-state badge; tapping anywhere on the row opens full details.

### Search and Filtering
- **D-06:** Filtering updates immediately as the developer types and operates only on the currently loaded catalog. Typing never performs a platform re-query.
- **D-07:** Matching is case-insensitive literal substring matching across application label, package name, function identifier, and description. Only leading and trailing query whitespace is ignored.
- **D-08:** While filtering, only matching functions remain, applications with no matches are hidden, and matching application groups are forced expanded.
- **D-09:** Zero matches produce a dedicated `No matching functions` state that shows the active query, total unfiltered catalog count, and a Clear filter action. It must not be conflated with a genuinely empty device catalog.

### Function Detail Presentation
- **D-10:** Full function metadata opens on a dedicated detail screen with owning-application identity and normal back navigation.
- **D-11:** Detail content is ordered summary first, then identity and current status, parameters, response schema, and scope/deprecation information.
- **D-12:** Parameters and response schemas use read-only hierarchical rows that expose metadata paths, types, required/optional state, nullable state, and nested children.
- **D-13:** Expected metadata sections remain visible when values are absent and show `Not advertised`; absent metadata is not silently hidden or rendered as raw nulls.
- **D-14:** Deprecation is prominent when advertised rather than buried in raw metadata.

### Refresh, Changes, and Staleness
- **D-15:** Discovery runs automatically once when the catalog is opened. Later discovery runs only from an explicit Refresh action; there is no polling, foreground refresh, or package-broadcast-driven silent refresh in this phase.
- **D-16:** During manual refresh, the last successful catalog remains visible with a refresh indicator. A successful result replaces the catalog atomically.
- **D-17:** When refresh changes the catalog, show a transient summary with added, removed, and updated counts; the new snapshot immediately becomes authoritative.
- **D-18:** If refresh fails after a successful load, retain the last good catalog and mark it clearly `Stale`, with the bounded failure category, remediation, and Retry action.
- **D-19:** An initial-load failure has no stale snapshot and uses its dedicated permission, visibility, stale-metadata, or platform-error presentation. Loading, empty catalog, no-match filtering, stale snapshot, and terminal errors remain distinct states.

### Acceptance and Verification Boundary
- **D-20:** Continue the Phase 6 fail-closed scoped-visibility policy. The catalog must not introduce `QUERY_ALL_PACKAGES`, provider-specific exceptions, or hidden execution routes.
- **D-21:** For any verification performed against newly integrated AOSP/device behavior, pause and ask the user directly before each verification step. Local host tests and source inspection do not substitute for installed behavior.

### the agent's Discretion
- Exact Compose component decomposition, spacing, typography, icons, animation, and transient change-summary duration within the established Material developer-tool identity.
- Internal immutable catalog snapshot models, metadata normalization seams, and diff algorithm, provided all user-visible ordering, matching, and state distinctions above remain exact.
- Exact expand/collapse controls, schema-tree indentation, and copy affordances.
- Whether manually collapsed group state survives a successful refresh within the current screen session; matching groups must still expand while filtering.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone and Phase Contract
- `.planning/PROJECT.md` — Defines the provider-neutral Explorer, human-operated safety boundary, privileged installation model, and separation between discovery, forms, execution, and history.
- `.planning/REQUIREMENTS.md` — Defines DISC-01 through DISC-05 and the explicit exclusions that prevent Todo coupling, raw editors, provider administration, or execution in this phase.
- `.planning/ROADMAP.md` — Defines the Phase 7 goal, success criteria, dependency on Phase 6, and boundaries with Phases 8–11.

### Prior Foundation and Installed Authority
- `.planning/phases/06-authorized-explorer-foundation/06-CONTEXT.md` — Locks Explorer identity, independent-module boundary, scoped visibility, always-visible diagnostics, and fail-closed platform policy.
- `.planning/phases/06-authorized-explorer-foundation/06-VERIFICATION.md` — Confirms the Phase 6 gateway, readiness, visibility, AOSP bundle, and installed evidence are verified foundations for catalog work.
- `.planning/phases/06-authorized-explorer-foundation/06-INSTALLED-REPORT.md` — Records the authoritative clean-image package, permission, service, metadata, and human-verification boundary.

### App Functions Research
- `.planning/research/SUMMARY.md` — Defines the provider-neutral AndroidX App Functions direction and milestone sequencing.
- `.planning/research/STACK.md` — Records the pinned AndroidX AppFunctions alpha10/toolchain constraints that discovery and metadata inspection must respect.
- `.planning/research/PITFALLS.md` — Defines visibility, metadata freshness, preview-API isolation, and installed-proof failure modes.

No additional external product-specific spec or ADR was introduced during discussion.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt`: Already isolates preview AndroidX App Functions APIs and performs targeted `searchAppFunctions` and enabled-state calls. Catalog discovery should deepen this gateway rather than leak AndroidX metadata into Compose.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessScreen.kt`: Supplies the established Material `Scaffold`, `TopAppBar`, `LazyColumn`, card, refresh, semantic-state, and copyable-evidence patterns.
- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessViewModel.kt`: Provides the repository-to-immutable-state refresh pattern and lifecycle-aware Compose collection seam.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AndroidIdentityGateway.kt`: Already resolves application/package identity and scoped App Function service visibility.
- Existing Explorer unit and Compose tests provide fake-gateway, immutable-state, accessibility, large-text, and route-gating patterns.

### Established Patterns
- Preview App Functions APIs stay behind narrow platform gateways; presentation consumes Explorer-owned immutable models.
- Platform probes fail closed and expose bounded categories/evidence rather than raw exception text.
- The Explorer uses lightweight constructor/factory wiring rather than a DI framework.
- Installed Android 16 behavior remains the authority for visibility, indexing, and current enabled-state claims.

### Integration Points
- `MainActivity.kt` currently opens the readiness dashboard and constructs the Android identity/App Functions gateways; Phase 7 must add catalog navigation without weakening readiness gating.
- `AndroidXAppFunctionGateway` is the platform search and enabled-state integration boundary.
- `ReadinessScreen` supplies the visual language that catalog loading/error/stale states should follow.
- Phase 7 detail routing must leave a clear downstream seam for Phase 8 metadata-derived forms without exposing form or execution actions yet.

</code_context>

<specifics>
## Specific Ideas

- The catalog should feel like a device-wide developer inventory: expanded application groups make all visible functions immediately scannable.
- Search is a deterministic local view over one catalog snapshot, while Refresh is the only action that requests a new platform snapshot.
- A stale catalog is still useful evidence, so it remains browsable with an unmistakable stale warning instead of disappearing.
- Function details should remain honest when providers omit descriptions, scope, deprecation, or schema metadata by showing `Not advertised`.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 7. Metadata-driven form controls remain Phase 8, general review and execution remain Phase 9, durable history remains Phase 10, and Functions Todo end-to-end proof remains Phase 11.

</deferred>

---

*Phase: 07-provider-neutral-function-catalog*
*Context gathered: 2026-07-24*
