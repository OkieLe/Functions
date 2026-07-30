# Phase 14: Exact Explicit Invocation - Context

**Gathered:** 2026-07-30
**Status:** Ready for planning

<domain>
## Phase Boundary

Add the host-facing operation that invokes one still-valid, explicitly selected App Function at most once and returns a closed portable terminal outcome. It completes the private Phase 13 request/result conversion path without autonomous selection, retries, replay, batching, fallback targets, persistent diagnostics, or Explorer integration.

</domain>

<decisions>
## Implementation Decisions

### Dispatch and cancellation
- **D-01:** Dispatch is non-cancelable once an invocation begins; the SDK drives that one platform dispatch to a terminal outcome rather than exposing a cancellation outcome. — **Reversibility:** costly — published coroutine and outcome semantics would change for hosts.
- **D-02:** If the waiting host coroutine is cancelled, it does not receive the terminal result. The SDK completes dispatch and writes a terminal-outcome event to the platform debug log only; it adds no persistence or host history/query API.
- **D-03:** Cancelled-wait debug logs include only outcome category, stable code, selection identity, and timing. They never include request values or result payload content.
- **D-04:** A later invocation is a new explicit host call. The same still-valid selection may be reused, but each call is independently revalidated and dispatched at most once.

### Exact target safety
- **D-05:** Immediately before dispatch, the SDK may re-check only the originally selected package/function for fresh fingerprint and enabled status. It rejects a changed target and never refreshes, replaces, or substitutes one.
- **D-06:** Stale, foreign, malformed, or invalid selections/arguments produce `LocalRejection`. Unsupported platform, missing privilege, package unavailability, and disabled target produce `AvailabilityOrPolicy`.
- **D-07:** An error before crossing the one-time dispatch boundary is `SystemFailure`; any exception or lost completion after that boundary is `UncertainAfterDispatch`.

### Closed host outcome
- **D-08:** Expose one sealed, serializable `InvocationOutcome` with cases for success, local rejection, availability/policy, provider failure, system failure, and uncertain-after-dispatch. — **Reversibility:** costly — outcome variants are a public host contract.
- **D-09:** Provider and system failures expose only a stable closed code and bounded non-sensitive message, never raw exception text or provider payload.
- **D-10:** A successful provider dispatch with result-conversion loss remains `Success(ResultEnvelope)`; the envelope’s explicit loss nodes retain that conversion evidence.

### ABI scope
- **D-11:** The Android SDK does not require a strictly closed, factory-only, or package-spoof-resistant implementation ABI. `AppFunctionSdk.create(Context)` and the portable client types remain the supported host contract, but Kotlin/Android transport internals need not be hidden from the released AAR. This change does not relax D-01 through D-10 or permit retries, replay, batching, target substitution, payload leakage, or AAR rewriting.

### the agent's Discretion
- Exact public type names, stable-code vocabulary, pre-dispatch recheck mechanics, Android API exception mapping, debug-log tag/format, and the one-time dispatch boundary implementation are for fresh research and planning, provided they honor every locked semantic above.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` — Phase 14 goal, requirements, dependency, and success criteria.
- `.planning/REQUIREMENTS.md` — SDKI-01 through SDKI-04, plus prohibited autonomous/retry behavior.
- `.planning/PROJECT.md` — independent SDK constraint and caller-control principles.
- `.planning/STATE.md` — cross-phase decisions and the Phase 12/13 authority boundary.

### Required prior contracts
- `.planning/phases/12-sdk-contract-scoped-discovery/12-CONTEXT.md` — immutable selection, bounded issuing-client witness authority, freshness, and no substitution.
- `.planning/phases/13-portable-value-conversion/13-CONTEXT.md` — canonical values, validation, result envelope, loss, and redaction semantics.
- `.planning/phases/13-portable-value-conversion/13-VERIFICATION.md` — verified Phase 13 implementation and the explicit deferred dispatch-to-decoder wiring now owned by this phase.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — current portable client seam and argument preflight API.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — explicit selection token contract.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ValueConversionModels.kt` — `ResultEnvelope`, diagnostics, and loss model.
- `agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java` — factory-owned witness/metadata authority to preserve during dispatch.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidArgumentEncoder.kt` — private request transport conversion.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidResultDecoder.kt` — private result conversion to wire only after one exact dispatch.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `AppFunctionClient.validateArguments` and `AndroidArgumentEncoder` provide the pre-dispatch portable-to-platform gate; invoke must reuse rather than duplicate them.
- `AndroidResultDecoder` already produces the bounded `ResultEnvelope` required for a successful terminal outcome.
- Phase 12’s issuer-owned identity witness and selection freshness logic provide the exact-target authorization boundary.

### Established Patterns
- Public API models are sealed, serializable, and Android-free; AndroidX alpha transport stays inside `agent-sdk-android` internals.
- Expected caller-visible conditions are structured outcomes, not leaked platform exceptions.
- Release AAR verification remains read-only and no artifact rewriting is permitted. The portable public host API is supported; implementation-level Kotlin/Android transport symbols need not form a closed ABI.

### Integration Points
- Extend the public client with an explicit invocation method and outcome algebra.
- Wire the Android implementation from the selected witness through exact recheck, one platform dispatch, and the existing result decoder.
- Add cancellation-safe coroutine handling and platform debug logging without adding diagnostics persistence.

</code_context>

<specifics>
## Specific Ideas

- The user explicitly rejected cancellable dispatch; host-wait cancellation changes only delivery/logging, never whether the already-started platform call completes.

</specifics>

<deferred>
## Deferred Ideas

- Persistent invocation history, full request/result capture, and history viewports remain later diagnostics scope.
- Explorer migration and privileged-host/AOSP hardening remain later scope.

</deferred>

---

*Phase: 14-Exact Explicit Invocation*
*Context gathered: 2026-07-30*
