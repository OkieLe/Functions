# Phase 22: Public Workflow & Authority Reset - Context

**Gathered:** 2026-08-04
**Status:** Ready for planning

<domain>
## Phase Boundary

Establish the sole public staged SDK host workflow, remove all pre-release compatibility and API-side authority issuance, and reset the checked ABI contract. This phase does not move Android implementation internals (Phase 23), reset diagnostic persistence (Phase 24), or migrate Explorer (Phase 25).

</domain>

<decisions>
## Implementation Decisions

### Public handle shape

- **D-22-01:** Replace the API-side issuer seam with opaque public interfaces for `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation`. Each interface exposes only host-visible state and the next workflow operation; Android-private implementations and registry own authentic authority. — **Reversibility:** costly — changing the shape later alters the host contract and the Android-issued workflow implementation together.

### Public package stability

- **D-22-02:** Keep every surviving supported public type in `io.github.ole.agentsdk.api`. Reorganize files and non-public packages around discovery → selection → preparation → invocation → diagnostics without namespace churn for host imports. — **Reversibility:** costly — moving public packages later forces consumer import and ABI changes.

### ABI reset policy

- **D-22-03:** Replace the v2.3 ABI baseline with the completed v2.4 public contract and retain ABI checking from that point forward. Remove v2.3 migration guidance and every compatibility-only assertion; no compatibility promise is carried from the unpublished v2.3 contract. — **Reversibility:** costly — later reversal changes the new checked public surface and artifact-consumer expectation.

### the agent's Discretion

- Choose the exact file split and internal package names, provided they clearly follow the host workflow and preserve the required public root package.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone and phase contract

- `.planning/ROADMAP.md` — Phase 22 goal, dependencies, requirements, and success criteria.
- `.planning/REQUIREMENTS.md` — SDK-01, SDK-02, and SDK-05 acceptance requirements and exclusions.
- `.planning/PROJECT.md` — v2.4 boundary decisions: intentional unpublished break, Android-private issuance, and package-scoped public host model.
- `.planning/research/SUMMARY.md` — architecture constraints, authority-forgery risk, and the recommended phase sequence.

### Current SDK boundary

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` — supported Android-free host client surface.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt` — current sealed staged-handle contract to replace.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt` — API-side friend minting seam that must be removed.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — current staged adapter and Android implementation integration point.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — existing module, artifact, and ABI boundary guards to revise rather than discard.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `AppFunctionSdkClient`: already defines the public discovery, diagnostics configuration, history, and close lifecycle.
- `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation`: existing staged host concepts whose minimal host-visible properties/methods should survive as interfaces.
- `ApiBoundaryTest`: source- and artifact-boundary checks already protect Android-free API and consumer isolation.

### Established Patterns

- The public client has no direct `invoke`; only a prepared call dispatches.
- `AppFunctionSdk.kt` adapts a private identity-witnessed Android client to the public staged workflow.
- Kotlin-private implementation visibility is explicitly unsupported consumer ABI; only documented facade APIs are stable.

### Integration Points

- `IssuedCapabilities` is imported by `AppFunctionSdk.kt`; Phase 22 must remove that dependency while leaving Android issuance ready for Phase 23 decomposition.
- The v2.3 ABI baseline and migration-guide assertions are maintained in `ApiBoundaryTest` and adjacent artifact-fixture build/test configuration.

</code_context>

<specifics>
## Specific Ideas

- The cleanup should remove pre-release baggage without gratuitous public import churn.
- A fake host-created interface implementation may exist for consumer testing, but it must have no path to Android-private authority or dispatch.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope.

</deferred>

---

*Phase: 22-Public Workflow & Authority Reset*
*Context gathered: 2026-08-04*
