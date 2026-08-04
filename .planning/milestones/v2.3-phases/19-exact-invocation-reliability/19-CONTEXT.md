# Phase 19: Exact Invocation Reliability - Context

**Gathered:** 2026-08-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Make a confirmed staged SDK invocation reach only its originally selected Android function at most once. It must reject any loss of exact-target proof, propagate host cancellation to Android, and return one deterministic closed result without leaking Android implementation details.

</domain>

<decisions>
## Implementation Decisions

### Cancellation boundary and terminal winner
- **D-01:** Host cancellation must immediately propagate to the Android platform call. — **Reversibility:** costly — it defines the host-visible cancellation guarantee at the privileged Android boundary.
- **D-02:** The first terminal event wins deterministically when platform response and cancellation race; there is exactly one host outcome.
- **D-03:** Distinguish `CancelledBeforeDispatch` from `CancelledAfterDispatch`; the latter warns that the target may have run. — **Reversibility:** costly — closed outcome codes become public host recovery semantics.
- **D-04:** Any `PreparedInvocation.invoke()` attempt consumes its prepared call, including cancellation before dispatch; reuse requires preparation of a new call.
- **D-16:** If the host cancels the coroutine awaiting `invoke()`, `invoke()` propagates normal `CancellationException`; the SDK still cancels Android and internally records the first terminal result for diagnostics. It does not promise a closed outcome from the cancelled suspension.

### Exact-target staleness proof
- **D-05:** Immediately before dispatch, reject on disappearance or any dispatch-relevant metadata/fingerprint change; never substitute a replacement function. — **Reversibility:** costly — weakening the exact-target invariant would change consequential host behavior.
- **D-06:** Return closed `StaleSelection` with rediscovery guidance and no replacement-target details.
- **D-07:** Canonical freshness fingerprint covers package, function ID, schema, enabled state, and platform version/token when available.
- **D-08:** Duplicate or malformed fresh lookup evidence is `StaleSelection`, because exact identity cannot be proven.
- **D-17:** Probe the API-37 platform surface before relying on a state/version token. Include that token in the canonical fingerprint only when reliably available; otherwise use the stable package, function ID, schema, and enabled-state fields.

### Closed outcomes and diagnostics isolation
- **D-09:** Every failure after dispatch begins remains `UncertainAfterDispatch` with a stable safe code and no retry/replay signal.
- **D-10:** Every post-dispatch terminal result, including `CancelledAfterDispatch`, carries a diagnostic correlation ID.
- **D-11:** Pre-dispatch outcomes give explicit stage-specific recovery guidance (rediscover, fix arguments, or prepare again) and never advise reinvoking a consumed call.
- **D-12:** Diagnostics and terminal-observer failures are fail-open and never alter dispatch or the selected public outcome.

### Evidence and test seams
- **D-13:** Cover all Phase 19 branches through deterministic local/Robolectric tests; defer API-36+ live proof. The release reliability matrix must record that proof as unrun rather than runtime-proven.
- **D-14:** Keep fake clocks, executors, discovery gateways, cancellation signals, callbacks, and race controls internal or test-only; add no public debug/configuration hooks.
- **D-15:** If exact-target proof cannot be established, return closed stale/unavailable state; never automatically rediscover, substitute, or fall back.

### the agent's Discretion
- Exact Kotlin names for cancellation codes, private seams, fingerprint representation, and test fixture design may follow established SDK style while preserving these decisions.

### Boundary replan decision
- **D-18:** Keep the Android implementation in Kotlin. The supported, documented SDK host API is the `AppFunctionSdk` facade with exactly two `create` overloads. Kotlin-private or internal Android helper classes can remain JVM-visible and are unsupported implementation details; no plan or test may claim those classes are JVM-invisible or enforce a whole-AAR bytecode-private allowlist. The public-contract boundary is protected by facade/API compatibility and explicit source/reflection checks. — **Reversibility:** costly — changing the supported host entry point later affects released SDK consumers.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` §Phase 19 — fixed goal, requirements RUN-01 through RUN-04, and success criteria.
- `.planning/REQUIREMENTS.md` §Android Runtime Reliability — acceptance scope and out-of-scope retry/replay prohibition.
- `.planning/phases/18-public-contract-reset/18-CONTEXT.md` — prior public staged workflow, one-shot authority, closed-outcome, and diagnostics decisions to preserve.

### Current Android invocation path
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — exact recheck coordinator, issued selection, cancellation propagation, and private Android seams.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` — one-dispatch bridge, terminal gate, cancellation signal, and uncertainty mapping.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt` — private issued-witness lifecycle.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` — existing no-retry/cancellation behavior tests.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` — internal deterministic platform test controls.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `AndroidInvocationCoordinator` and `ExactRecheck`: existing single chokepoint for fresh exact-target proof before dispatch.
- `AndroidInvocationBridge`: existing cancellation-signal, terminal-gate, watchdog, and safe uncertainty machinery.
- `CapabilityRegistry`: private issued authority/witness store that must remain opaque to SDK consumers.

### Established Patterns
- `PreparedInvocation.invoke()` already consumes a call before recheck or dispatch.
- Public API values remain Android-free; platform metadata, permissions, callbacks, and transport types stay in Android internals.
- `UncertainAfterDispatch` is explicit and never a retry signal; diagnostics are observational and fail open.

### Integration Points
- Refine Android exact recheck/fingerprint behavior and bridge cancellation handling through private, deterministic test seams.
- Extend the release evidence matrix to distinguish local/Robolectric results from deferred API-36+ runtime proof.

</code_context>

<specifics>
## Specific Ideas

- Exact identity is more important than availability: ambiguity must fail closed rather than choose a plausible replacement.
- Cancellation remains an attempted one-shot action and must not reopen authority for reinvocation.

</specifics>

<deferred>
## Deferred Ideas

- API-36+ device/emulator proof is intentionally deferred but must remain visible as an unrun reliability-matrix window.

</deferred>

---

*Phase: 19-exact-invocation-reliability*
*Context gathered: 2026-08-03*
