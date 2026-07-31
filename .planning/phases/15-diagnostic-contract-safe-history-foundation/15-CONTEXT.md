# Phase 15: Diagnostic Contract & Safe History Foundation - Context

**Gathered:** 2026-07-31
**Status:** Ready for planning

<domain>
## Phase Boundary

Define the Android-free diagnostics contract and persist one default-safe record for each terminal App Function invocation that has crossed the Android platform dispatch boundary. Diagnostics observe the established invocation bridge without changing its result, retrying/replaying a call, or adding an Explorer/Todo dependency.

</domain>

<decisions>
## Implementation Decisions

### Dispatched Outcome Recording

- **D-01:** Persist a diagnostic record only after an explicit `invoke()` call reaches the Android platform dispatch boundary; discovery, selection, local argument rejection, and other pre-dispatch outcomes create no record. — **Reversibility:** costly — changing this later alters the established history meaning and public expectations.
- **D-02:** Each dispatch creates exactly one record, including repeated identical dispatches. Record the eventual platform terminal outcome after a cancelled host wait; ignored duplicate or late callbacks create no additional record.
- **D-03:** Retain only an opaque SDK-generated record ID, package name, function ID, selected function scope, terminal outcome category/stable code, terminal-completion timestamp, capture provenance, and a boolean indicating whether provider/exception detail was available. Do not retain fingerprint, dispatch-start time, request/result values, or provider/exception text itself. — **Reversibility:** one-way — adding retained fields later changes the durable record schema and privacy contract.

### Diagnostics Access Surface

- **D-04:** Add diagnostics operations directly to `AppFunctionClient`, including a one-shot `suspend` history query; do not expose a live database-observation stream. — **Reversibility:** costly — this is a public SDK interface consumed by host fakes and callers.
- **D-05:** Preserve `AppFunctionSdk.create(context)` with privacy-safe defaults and add a configuration overload. Runtime configuration updates return no value and apply only to invocations started after the update; in-flight calls keep their initial configuration snapshot.
- **D-06:** The one-shot history query defaults to 20 records and accepts at most 100 records. This is a viewport bound only; it does not impose retention or expiry.
- **D-07:** A diagnostic record uses the existing closed `InvocationOutcome` family as its coarse category (`Success`, `LocalRejection`, `AvailabilityOrPolicy`, `ProviderFailure`, `SystemFailure`, or `UncertainAfterDispatch`) and retains the exact stable `InvocationCode` alongside it. — **Reversibility:** costly — this is a public serialized diagnostic vocabulary.

### Privacy and Failure Policy

- **D-08:** Full serialized payload capture remains disabled by default. Phase 15 records default-safe envelopes only; payload capture mechanics are Phase 16.
- **D-09:** Remove SDK-managed count/age expiry and all retention-limit configuration from v2.2. Diagnostic history has no SDK clear/delete API and persists until external application-data removal. — **Reversibility:** costly — reintroducing bounded retention changes durable-history semantics and configuration.
- **D-10:** Diagnostic storage and safe-serialization failures are silent and fail open: they never change the invocation outcome, trigger retry/replay, or surface a host health signal. — **Reversibility:** costly — v2.2 deliberately removes the diagnostics-health requirement from its public contract.

### the agent's Discretion

- Choose the internal Room schema, repository/decorator placement, migration strategy, and opaque-ID representation as long as the decisions above and the Android-free public boundary hold.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone Contract

- `.planning/ROADMAP.md` §Phase 15 — phase goal, success criteria, and phase boundary.
- `.planning/REQUIREMENTS.md` §v2.2 Requirements — SDKH-01, SDKH-03, and SDKP-01 acceptance scope; updated v2.2 exclusions.
- `.planning/PROJECT.md` §Current Milestone — SDK independence, privacy, and no-migration boundaries.

### Research

- `.planning/research/SUMMARY.md` — Room/decorator recommendation and documented privacy, migration, cursor, and no-retry risks; superseded by D-07/D-08 where retention/health guidance conflicts.

### Existing SDK Seams

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — existing portable fakeable client contract and default methods.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — supported factory and Android invocation path that diagnostics must decorate without changing dispatch behavior.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` — public dependency-isolation and no-artifact-rewrite acceptance checks.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `AppFunctionClient`: portable, fakeable host-facing interface with source-compatible default methods.
- `AppFunctionSdk.create(Context)`: the supported Android construction path that can gain a safe-default configuration overload.
- `AndroidDiscoveryClient.invoke`: established validation-to-coordinator path whose post-dispatch terminal result is the diagnostics observation point.

### Established Patterns

- Public `agent-sdk-api` contracts are Android-free and serializable; Android App Functions transport types stay in `agent-sdk-android` internals.
- Invocation accepts explicitly selected targets only and returns a closed `InvocationOutcome`; no fallback, retry, replay, or batching behavior is allowed.
- Existing API fakes depend on default interface methods for source compatibility.

### Integration Points

- Add public diagnostic configuration/history types and diagnostics operations in `agent-sdk-api`.
- Wrap or decorate the Android client after terminal platform dispatch in `agent-sdk-android`, keeping persistence private and fail-open.
- Extend Android/API boundary and invocation no-retry tests rather than modifying Explorer or Todo modules.

</code_context>

<specifics>
## Specific Ideas

- History is intended for post-dispatch diagnosis, not an audit of local validation or discovery attempts.
- History viewports will be a one-shot suspend query rather than a live stream.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope. Explorer adoption remains Phase 17, and payload capture/filtering remain Phase 16.

</deferred>

---

*Phase: 15-Diagnostic Contract & Safe History Foundation*
*Context gathered: 2026-07-31*
