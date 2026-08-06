# Phase 24: Clean-Slate SDK Diagnostics - Context

**Gathered:** 2026-08-05
**Status:** Ready for planning

<domain>
## Phase Boundary

Deliver a clean-slate, SDK-owned diagnostic history surface for hosts. The SDK must record privacy-safe invocation diagnostics in its own private Room v1 store, expose bounded newest-first cursor queries through its public API, and leave Todo persistence independent and unchanged. Legacy SDK and Explorer diagnostic stores are ignored rather than imported or migrated.

</domain>

<decisions>
## Implementation Decisions

### Storage ownership and lifecycle
- **D-01:** The SDK creates and owns a private Room database/store for diagnostic history; hosts interact only through the public SDK history API. — **Reversibility:** costly — moving ownership later would change persistence boundaries and host integration points.
- **D-02:** Fresh installation starts with a new SDK Room v1 store and completely ignores legacy SDK/Explorer history stores. No import, migration, or cleanup of those stores is part of this phase. — **Reversibility:** one-way — importing legacy records later would require a compatibility policy and migration semantics that are intentionally not defined now.

### Query and data contract
- **D-03:** History is queried with bounded cursor pages in newest-first order. Preserve the existing limit normalization rules and return a cursor/viewport that supports deterministic continuation.
- **D-04:** Persist only privacy-safe summaries: stable IDs, package/function identity, timestamps, outcome category, and bounded diagnostics. Raw invocation arguments and raw results are not persisted.

### the agent's Discretion
- Exact Room entity/DAO/table names, schema details, cursor encoding, and internal wiring are open for the implementation plan as long as the decisions above and existing public API constraints are preserved.
- The plan may choose the narrowest host-facing test seam needed to prove SDK-owned storage, newest-first paging, privacy redaction, and Todo-store independence.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product and phase scope
- `.planning/ROADMAP.md` — Phase 24 goal, dependencies, requirements mapping, and success criteria.
- `.planning/REQUIREMENTS.md` — Diagnostic history requirements DIA-01 and DIA-02 and their acceptance boundaries.
- `.planning/PROJECT.md` — Android 16+, local persistence, stable identity, and provider-app constraints.

### Public SDK contract
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` — Diagnostic record, query/result/viewport models, outcome categories, and limit normalization.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` — Public client/history entry points hosts are allowed to call.

### Existing implementation seams
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — SDK construction and lifecycle wiring to preserve while extracting private diagnostics storage.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt` — Invocation diagnostic capture and append/read coordination.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt` — Current persistence abstraction and replacement seam.
- `explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDatabase.kt` — Legacy Explorer history database that must not be migrated or coupled to the SDK store.
- `explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDao.kt` — Legacy Explorer history access that must remain outside the new SDK boundary.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` — Existing public-host integration test patterns for SDK discovery/invocation and diagnostics.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `DiagnosticModels` already centralizes the public diagnostic record, query/result/viewport types, outcome categories, and bounded-limit normalization.
- `DiagnosticController` and `DiagnosticStore` provide the existing capture boundary where persistence can be redirected to an SDK-private Room implementation.
- Host fixture tests exercise only public SDK APIs and can serve as the contract-level verification seam.

### Established Patterns
- The Android SDK keeps implementation details under `agent-sdk-android/internal`; hosts and Explorer should not depend on those interfaces.
- Room-backed persistence is used for local durable state, while Todo data and diagnostics need separate ownership so diagnostic cleanup cannot mutate Todo rows.
- Existing history APIs normalize page sizes; the new implementation should retain those deterministic bounds.

### Integration Points
- SDK initialization must construct the private diagnostic database/store without requiring Explorer components.
- Invocation completion paths must append redacted summaries, and public history queries must read newest-first cursor pages.
- Explorer migration/removal work must not alter the Todo Room database or its repository behavior.

</code_context>

<specifics>
## Specific Ideas

- Keep the database private to the SDK while documenting the host-facing public query API.
- Treat legacy stores as ignored data sources on a fresh install; do not add migration handling for unpublished SDK history.
- Make privacy a storage invariant by excluding raw args/results from the persisted entity rather than redacting only at read time.

</specifics>

<deferred>
## Deferred Ideas

- Legacy history import, migration, or deletion policy is deferred; this phase intentionally ignores those stores.
- Real installed provider discovery -> invocation -> diagnostic append/readback remains a later device/system verification concern (Phase 26), not a prerequisite for this storage refactor.

</deferred>

---

*Phase: 24-clean-slate-sdk-diagnostics*
*Context gathered: 2026-08-05*
