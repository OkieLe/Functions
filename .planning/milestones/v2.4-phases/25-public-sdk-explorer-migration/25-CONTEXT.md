# Phase 25: Public-SDK Explorer Migration - Context

**Gathered:** 2026-08-05
**Status:** Ready for planning

<domain>
## Phase Boundary

Migrate Explorer to a visibly package-scoped discovery-to-history journey using only supported public SDK APIs. The journey covers exact package entry, discovery, supported-form preparation, immutable confirmation, one-shot invocation recovery, and SDK-owned history while retiring Explorer's local history and platform/dispatch paths.

</domain>

<decisions>
## Implementation Decisions

### Package-scoped discovery
- **D-01:** Require a nonblank exact package name and an explicit Discover action; do not discover while typing or retain a prior catalog during entry.
- **D-02:** Render discovered functions, no discoverable functions, and typed discovery failure as separate full-screen states. Failure recovery allows retrying the same exact package or editing the package entry only; no fallback package or global catalog. — **Reversibility:** costly — changing this later would alter the public verification journey and test state model.
- **D-03:** Show a simple package-scoped function list; selecting a function opens its supported-argument form. No metadata category grouping or intervening function-detail screen is required.

### Preparation and immutable review
- **D-04:** Validate supported form fields as they change; enable Prepare only when all required values are valid.
- **D-05:** The review screen shows the immutable SDK snapshot of package, function, and normalized arguments. Back discards the prepared call; any later approval requires a newly prepared call and new review. — **Reversibility:** one-way — retaining authority across edit/review would break the intended one-shot public SDK contract.
- **D-06:** Render only SDK-supported metadata/forms. Unsupported schemas are an explicit unavailable/typed state; no raw JSON fallback or recursive-schema renderer is in scope.

### One-shot approval and terminal recovery
- **D-07:** Disable approval immediately and transition to the terminal SDK outcome; never automatically retry, replay, select a fallback target, or reconstruct authority. — **Reversibility:** one-way — relaxing this would undermine the safety contract for a prepared SDK call.
- **D-08:** Every terminal outcome provides outcome-specific guidance back to package entry or argument editing. Cancellation, unavailable capability, and stale/invalid prepared calls consume or invalidate the snapshot; another attempt starts a fresh flow.
- **D-09:** Success shows a clear summary and may navigate to SDK diagnostic history or package entry, but never provides immediate replay.

### SDK-owned history and boundary proof
- **D-10:** Present read-only SDK history as bounded newest-first pages with distinct empty and unavailable states. Offer Refresh and package-entry navigation only; no Explorer local cache.
- **D-11:** Remove Explorer production Room history, direct platform gateway, and parallel dispatch paths entirely. Explorer uses public SDK APIs for discovery, preparation, invocation, and history. — **Reversibility:** costly — restoring a parallel owner would reintroduce an unsupported authority and persistence boundary.
- **D-12:** Enforce the public boundary with build and source guards that reject SDK internals, App Functions transport, Room, raw metadata, and retired Explorer history/dispatch types. — **Reversibility:** costly — guard removal would make forbidden dependencies regress silently.

### the agent's Discretion
- Exact screen composition, Compose component names, navigation implementation, and outcome-copy wording may follow existing Explorer patterns, provided all distinct states and recovery limits above remain visible and accessible.
- The planner may choose the narrowest public SDK test seams needed to prove the source/build boundary and one-shot behavior.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Scope and public contract
- `.planning/ROADMAP.md` — Phase 25 goal, success criteria, dependency on Phase 24, and Phase 26 boundary.
- `.planning/REQUIREMENTS.md` — EXP-01 through EXP-05 and explicit exclusions for global discovery, recursive schemas, legacy history, and autonomy.
- `.planning/PROJECT.md` — v2.4 public-SDK-only Explorer constraint and privileged-host context.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` — supported public host workflow APIs.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` — public SDK diagnostic history contract.

### Explorer migration seams
- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` — existing Explorer navigation/wiring.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/` — existing catalog screens, reducer, models, and view model to replace with SDK-driven discovery.
- `explorer/src/main/java/io/github/ole/funcexplorer/forms/` — current form validation/serialization seams to migrate to public SDK preparation.
- `explorer/src/main/java/io/github/ole/funcexplorer/invocation/` — confirmation, state-machine, and outcome recovery seams.
- `explorer/src/main/java/io/github/ole/funcexplorer/history/` — retired local history implementation; must not remain a production fallback.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/` — retired direct platform/metadata gateway paths; must not remain in Explorer production code.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- Explorer already has catalog, form, invocation review/outcome, readiness, and history screen/view-model structures that can preserve UI flow while their data sources move to the public SDK.
- The public SDK already owns package-scoped discovery, preparation, immutable staged calls, terminal outcomes, and diagnostic history.

### Established Patterns
- Explorer is a human-operated privileged verifier, while the SDK owns authority and transport.
- Phase 24 established restart-safe SDK-owned diagnostic history; Explorer must display it rather than persist its own copy.

### Integration Points
- MainActivity navigation connects package entry, discovery states, form preparation, immutable review, terminal outcome, and public SDK history.
- Explorer Gradle dependencies and source guards form the enforcement boundary against direct platform, Room, raw metadata, and SDK-private use.

</code_context>

<specifics>
## Specific Ideas

- Keep the verifier journey explicit and linear: package → discovery → supported form → prepare → immutable review → one approval → terminal outcome/history.
- Prefer visibly distinct states over banners or stale prior data, so a human verifier can diagnose what happened immediately.

</specifics>

<deferred>
## Deferred Ideas

- Global cross-package catalog discovery remains out of scope.
- Raw JSON fallback and arbitrary recursive schema rendering remain out of scope.
- Any local Explorer history cache or authority/dispatch fallback remains out of scope.

</deferred>

---

*Phase: 25-public-sdk-explorer-migration*
*Context gathered: 2026-08-05*
