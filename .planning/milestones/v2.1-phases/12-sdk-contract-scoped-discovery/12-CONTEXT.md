# Phase 12: SDK Contract & Scoped Discovery - Context

**Gathered:** 2026-07-29
**Status:** Ready for planning

<domain>
## Phase Boundary

Create the independent, UI-neutral SDK contract and Android implementation boundary that lets a privileged Android 16+ host discover App Functions for one explicit package and create immutable portable selections from currently eligible global functions. This phase does not implement portable value conversion, invocation, persistent diagnostics, AOSP host hardening, or Explorer migration.

</domain>

<decisions>
## Implementation Decisions

### Public SDK shape
- **D-01:** Ship two independently publishable modules: pure Kotlin `agent-sdk-api` and Android `agent-sdk-android`.
- **D-02:** Hosts create the Android implementation through `AppFunctionSdk.create(context)`; the returned public client exposes only portable interfaces and models.
- **D-03:** Public contracts use matching SDK binaries for compatibility; do not add embedded DTO schema versions in this release.
- **D-04:** Expose public portable interfaces so host apps can provide custom fakes.
- **D-05:** Publish only completed discovery and selection operations in Phase 12; do not reserve an unfinished invocation API.
- **D-06:** Discovery is a suspending one-shot operation returning immutable data, not a stream.
- **D-07:** Public models use Kotlinx Serialization annotations; hosts own JSON encoding, storage, and transport choices.

### Discovery outcomes
- **D-08:** Expected discovery conditions are sealed, serializable results rather than exceptions.
- **D-09:** A visible package with no advertised App Functions returns `Success(emptyList())`.
- **D-10:** Canonical function identity, not provider display text, determines deterministic ordering.
- **D-11:** When absence and package-visibility filtering cannot be proven apart, report conservative `PackageUnavailable`; never claim a visibility restriction without evidence.
- **D-12:** Failures contain a stable closed code plus a bounded, non-sensitive developer-readable message; provide neither retry hints nor retry behavior.
- **D-13:** A package snapshot may succeed partially: valid descriptors coexist with rejected-function entries.
- **D-14:** Rejected entries carry identity when available, a closed rejection category, and a bounded reason.
- **D-15:** Reject blank or syntactically invalid package names locally. Reject duplicate package/function identities instead of choosing or merging a descriptor.
- **D-16:** Include enabled state as snapshot-scoped advisory data only; dispatch must recheck it in Phase 14.

### Selection validity
- **D-17:** `SelectedFunction` uses an opaque SDK-owned fingerprint over the full normalized callable contract. Only discovery may mint the opaque, serializable SDK-issued witness required to select a descriptor; fabricated descriptors or snapshots cannot authorize a production selection. Hosts retain fakeability by implementing the public `AppFunctionClient` interface.
- **D-18:** Fingerprint mismatch produces a structured stale-selection result; the SDK never refreshes, replaces, or substitutes a target.
- **D-19:** Selections are minimal portable tokens: package name, function ID, scope, and fingerprint only.
- **D-20:** A serialized selection may survive a process restart but must be explicitly matched/revalidated against fresh discovery before later use. Revalidation returns only `Valid` or `Stale`.
- **D-21:** On API 37+, discover the platform-reported global, activity, and unknown scopes; activity and unknown functions are unselectable (`UnsupportedScope` where applicable). On Android 16/API 36, standard service-declared App Functions are treated as global because activity-scoped runtime registration and per-function scope metadata are not platform capabilities there; only enabled global functions can produce a v2.1 selection.

### Descriptor detail
- **D-22:** Expose the full normalized metadata tree through a typed portable node algebra, not raw AndroidX objects or schema blobs.
- **D-23:** Full metadata is loss-aware and bounded: cap every provider collection before materializing or sorting it; one global node budget includes truncation/cycle markers; cycles, oversized trees, and oversized provider text use explicit bounded markers, never silent loss or unbounded traversal. Oversized enum values use an explicit truncated-value representation containing original length and a digest, so distinct values cannot silently collide after prefix truncation.
- **D-24:** Provider text uses explicit `NotAdvertised`, `Value`, and `Truncated` states.
- **D-25:** Canonicalize every metadata collection for stable serialization and fingerprints.
- **D-26:** Preserve named-schema identity, parameter/response trees, scalar constraints, reference/composition identity, and resolved children where available.
- **D-27:** New or unknown AndroidX metadata becomes an explicit unsupported/unknown node containing its path and category.
- **D-28:** Return a package-level snapshot containing package/app metadata, valid functions, and rejection entries.

### the agent's Discretion
- Exact portable type names, node-budget values, canonical encoding mechanics, module coordinates, and internal AndroidX adapter structure remain for research and planning, provided they honor the locked public semantics above.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` — Phase 12 goal, requirements, ordering, and observable success criteria.
- `.planning/REQUIREMENTS.md` — SDKD-01 through SDKD-03 and SDKI-05; deferred scope boundaries.
- `.planning/PROJECT.md` — project constraints, independent-SDK goal, and locked cross-milestone decisions.
- `.planning/STATE.md` — current blockers, particularly alpha10 API inspection and the v2.1 scope boundary.

### Research contract
- `.planning/research/SUMMARY.md` — recommended module seams, App Functions alpha10 bridge, failure semantics, and safety constraints for the SDK.
- `.planning/research/STACK.md` — library/toolchain and privileged-host responsibilities.
- `.planning/research/ARCHITECTURE.md` — public/internal boundary and future Explorer adapter seam.
- `.planning/research/PITFALLS.md` — package visibility, metadata race, and preview-API risks.

### Reusable Explorer patterns (reference only; no reverse dependency)
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` — existing alpha10 boundary, scoped search, enabled check, and exception containment patterns.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/MetadataNormalizer.kt` — existing metadata normalization, reference/cycle handling, and explicit unsupported-schema behavior.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt` — existing portable-like catalog identity and failure modeling patterns.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoder.kt` — existing bounded result-tree decoding pattern.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `AndroidXAppFunctionGateway`: keeps preview App Functions types behind one narrow boundary; use it as a conceptual pattern only, not an SDK dependency.
- `MetadataNormalizer`: demonstrates deterministic schema traversal, reference resolution, and explicit unsupported/cycle behavior.
- `AppFunctionDataResultDecoder`: demonstrates depth/node limits and loss-aware result conversion for the next phase.

### Established Patterns
- Explorer compiles with SDK 37 while retaining min/target SDK 36 and Java 17 production bytecode.
- The existing Explorer confines AndroidX preview and AppSearch implementation details to platform adapters.
- Stable package/function identity is authoritative; provider-facing labels are display data only.

### Integration Points
- Add the API and Android library modules without adding dependencies from either module to `:explorer`, `:app`, or `:explorer-smoke-provider`.
- A future Explorer-local adapter may consume `agent-sdk-api`; Phase 12 must not migrate Explorer.

</code_context>

<specifics>
## Specific Ideas

- The host explicitly selects a discovered function. The SDK never performs natural-language matching, ranking, fallback targeting, retries, replay, or batching.
- Full descriptor visibility means a typed, normalized, loss-aware tree—not raw platform transport objects or unrestricted traversal.

</specifics>

<deferred>
## Deferred Ideas

- Persistent diagnostic history, full request/result capture controls, and viewport querying — later milestone scope.
- Privileged AOSP host-integration proof and release hardening — later milestone scope.
- Explorer migration — later milestone scope.

</deferred>

---

*Phase: 12-SDK Contract & Scoped Discovery*
*Context gathered: 2026-07-29*
