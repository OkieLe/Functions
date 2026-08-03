# Phase 18: Public Contract Reset - Context

**Gathered:** 2026-08-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Replace the fragmented public SDK client surface with one Android-free, explicit host workflow: package discovery, function choice, argument preparation, host confirmation, and a one-shot invocation. Establish the intentional v2.3 public baseline and migration support; do not migrate Explorer or expose Android, Room, transport, or raw metadata types.

</domain>

<decisions>
## Implementation Decisions

### Explicit staged host workflow
- **D-01:** Expose typed staged objects: `DiscoverySession` → `ChosenFunction` → `PreparedInvocation`; only `PreparedInvocation.invoke()` may dispatch. — **Reversibility:** one-way — this is the deliberately breaking v2.3 public contract and all host call sites/migration documentation depend on it.
- **D-02:** `ChosenFunction.prepare(arguments)` returns either a typed preparation problem or a prepared call. The host presents confirmation only after preparation succeeds. — **Reversibility:** costly — it determines host control flow and the public result algebra.
- **D-03:** A discovery session is package-scoped and immutable. Refresh creates a new session rather than mutating descriptors in place.
- **D-04:** Every call to `PreparedInvocation.invoke()` consumes that prepared call, including pre-dispatch rejection; another attempt requires new preparation. — **Reversibility:** costly — protects the one-explicit-action/one-attempt contract across host integrations.
- **D-05:** Sessions, choices, and prepared calls are in-memory authority objects and never serializable or persistable. Process recreation or client replacement requires rediscovery.
- **D-06:** A `ChosenFunction` may prepare multiple independent one-shot calls. Each prepared call retains its own confirmation snapshot.
- **D-07:** Preparation validates only against the issued immutable snapshot. The authoritative platform recheck happens once, immediately before invocation.
- **D-08:** Keep one supported Android entry point: `AppFunctionSdk.create(applicationContext, configuration)`. The returned client owns the complete staged workflow.

### Confirmation semantics
- **D-09:** The SDK returns an immutable serializable confirmation snapshot containing the exact target and canonical portable arguments. The host owns rendering and explicit human approval; edits require a new prepared call.
- **D-10:** Re-invoking a consumed prepared call returns a closed local rejection such as `PreparedCallUnavailable`; normal lifecycle misuse does not throw.

### Closed public outcomes
- **D-11:** Use closed serializable outcome families with stable machine-readable codes and bounded English diagnostic summaries. Hosts own localization and user-facing wording. — **Reversibility:** costly — public codes and serializable types become the v2.3 compatibility baseline.
- **D-12:** Outcomes distinguish recovery actions: rediscover/reselect, fix arguments, retry preparation, target unavailable, provider failure, and uncertain-after-dispatch.
- **D-13:** Keep raw provider messages, exceptions, and transport data private. Success continues to use the existing Android-free, loss-aware result envelope/value model.
- **D-14:** Post-dispatch ambiguity is `UncertainAfterDispatch` with a safe reason and diagnostic correlation ID, explicitly not a retry signal.
- **D-15:** Ordinary invalid input or unavailable state returns a stage-appropriate closed result; throws are reserved for programmer-contract violations or unrecoverable defects.
- **D-16:** Do not put individual schema-version fields on public values; maintain compatibility through stable public types/codes and the SDK release version.

### Test support and migration proof
- **D-17:** Ship a small pure-Kotlin public test-support artifact with scripted discovery, selection, preparation, invocation, and diagnostic-history results plus observable calls. It exposes no Android transport or authority internals.
- **D-18:** The v2.2-to-v2.3 guide maps every retired operation to a before/after workflow, includes a host-flow checklist, and names behavioral changes. — **Reversibility:** costly — the intentional break must remain mechanically migratable for future Explorer work.
- **D-19:** Maintain a public-only host fixture that compiles and exercises the documented workflow against the released API.

### Public diagnostics placement
- **D-20:** Diagnostics configuration and bounded-history queries remain methods on `AppFunctionSdkClient`, alongside `discover(...)`; the single configured client owns both the staged workflow and diagnostics. — **Reversibility:** costly — moving diagnostics after the v2.3 ABI baseline would require another public API migration.

### the agent's Discretion
- Exact Kotlin naming, package layout, internal registry strategy, and migration-guide format may follow the established SDK style as long as they preserve all decisions above.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` §Phase 18 — fixed phase goal, requirements, dependencies, and success criteria.
- `.planning/REQUIREMENTS.md` §Public Contract — API-01 through API-04 acceptance scope and out-of-scope boundaries.
- `.planning/research/SUMMARY.md` §Phase 18: Public Contract Reset — research-backed capability-pipeline, safety, and migration guidance.

### Current public surface and consumer proof
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — fragmented v2.2 client surface being replaced.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt` — portable discovery snapshots and descriptors to preserve for presentation.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — current serializable selection model and private provenance boundary.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — supported Android factory and private authority/storage ownership.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` — current public-only consumer workflow proof to migrate.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `PackageSnapshot`, `FunctionDescriptor`, and `CallableMetadata`: immutable portable discovery/presentation values that can underpin session snapshots.
- `PortableValue`, argument-preflight models, and `InvocationOutcome`: existing Android-free validation and loss-aware result values to retain behind the redesigned workflow.
- `AppFunctionSdk.create(Context, DiagnosticsConfiguration)`: supported public Android construction seam to preserve as the sole entry point.
- `PublicHostFlowTest`: isolated host journey and fake pattern that can become the v2.3 fixture baseline.

### Established Patterns
- Production authority is identity-bound and private in `AndroidDiscoveryClient`; public structural values cannot mint Android dispatch authority.
- SDK contracts are Kotlin-serializable and Android-free in `:agent-sdk-api`; Android and Room stay in `:agent-sdk-android`.
- Exact one-dispatch and no automatic retry are established safety invariants.

### Integration Points
- Replace `AppFunctionClient` and its direct `discover`/`select`/`validateArguments`/`invoke` choreography with the staged public facade.
- Adapt `AndroidDiscoveryClient` to issue new opaque capability handles while retaining raw metadata and witness registries privately.
- Update the host fixture and its fake to use the staged public workflow exclusively.

</code_context>

<specifics>
## Specific Ideas

- Confirmation is host-owned: prepare first, render the exact immutable snapshot, obtain explicit human approval, then invoke once.
- The v2.3 break should be clean rather than softened with deprecated overloads or default-argument shims.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 18. Explorer production migration, UI adapters, automatic selection, retries, and broad schema rendering remain future work.

</deferred>

---

*Phase: 18-public-contract-reset*
*Context gathered: 2026-08-03*
