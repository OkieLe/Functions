# Phase 23: Private Android Reliability - Context

**Gathered:** 2026-08-05
**Status:** Ready for planning

<domain>
## Phase Boundary

Decompose the Android adapter into focused Android-private components while preserving the public staged SDK contract and its exact-target, cancellation, at-most-once dispatch, typed-outcome, and fail-open diagnostic guarantees.

</domain>

<decisions>
## Implementation Decisions

### Private Component Boundaries
- **D-23-01:** Split `AppFunctionSdk.kt` by responsibility: discovery/authority issuance, invocation coordination/transport, and diagnostics become focused private Android components. The public facade composes them but does not own their implementation details. — **Reversibility:** costly — moving ownership again would touch the Android adapter, focused tests, and all private wiring seams.
- **D-23-02:** A dedicated private Android authority/registry component owns raw metadata and exact target witnesses. Only it can issue authentic staged authority; the facade and public handles remain unable to mint it.
- **D-23-03:** Keep every decomposition type non-public. Explorer and ordinary consumers must not access raw metadata, target witnesses, transport, Room, diagnostic stores, or test controls.

### Invocation Guarantees
- **D-23-04:** Recheck the exact selected target immediately before the sole allowed platform dispatch, using the private issued selection/witness.
- **D-23-05:** A private invocation coordinator is the sole component allowed to call platform transport and owns the one-shot dispatch guard. Coroutine cancellation propagates to the platform cancellation signal and retains the existing before/after-dispatch typed cancellation outcomes.
- **D-23-06:** Preserve every existing closed typed invocation outcome exactly; do not expose Android/platform exceptions or simplify them into generic failures. — **Reversibility:** costly — changing these outcomes would change the public SDK contract established in Phase 22.

### Diagnostic Failure Isolation
- **D-23-07:** Diagnostics are private and fail-open. Diagnostic storage failure is observational only: it never substitutes, retries, or otherwise changes the authoritative invocation outcome.
- **D-23-08:** A private diagnostics controller/store boundary owns storage errors. A later diagnostic-history read may be unavailable, but invocation calls never surface a new diagnostic failure result.
- **D-23-09:** Retain focused failure-injection tests comparing working and failing stores; they must prove identical invocation outcomes and no additional dispatch.

### Test Seam Discipline
- **D-23-10:** Use the smallest private dependency interfaces/factories needed by each Android component. Android test sources inject fakes through those seams without widening production visibility.
- **D-23-11:** Keep platform fakes, raw metadata builders, Room/store failure controls, and dispatch counters in Android test source sets; assert they remain absent from public API/AAR consumer paths.
- **D-23-12:** Add/retain contract tests for all four invariants: private-only issuance, exact recheck/no substitution, one dispatch with cancellation semantics, and fail-open diagnostics.

### the agent's Discretion
- Exact private package/file names and constructor/factory wiring are implementation choices, provided the responsibility split and visibility constraints above hold.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Phase contract and predecessor boundary
- `.planning/ROADMAP.md` §Phase 23 — fixed goal, requirements SDK-03/SDK-04, and success criteria.
- `.planning/REQUIREMENTS.md` §SDK Cleanup & Explorer Migration — requirement definitions and phase traceability.
- `.planning/phases/22-public-workflow-authority-reset/22-CONTEXT.md` — locked public staged-handle and Android-private authority boundary that Phase 23 must preserve.
- `.planning/phases/22-public-workflow-authority-reset/22-VERIFICATION.md` — verified authority, artifact, and concurrency invariants from the predecessor phase.

### Android implementation and behavioral evidence
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — current oversized private Android adapter and behavior to decompose.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` — exact recheck, one-shot dispatch, cancellation, and closed-outcome evidence.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt` — diagnostic failure isolation evidence.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` — Android-test-only private controls and dependency seam pattern.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `CapabilityRegistry` and `StagedAndroidClient` in `AppFunctionSdk.kt`: existing private authority and staged delegation seam to move behind focused components.
- `AndroidInvocationCoordinator` and `AndroidInvocationBridge`: existing private invocation/transport boundary with terminal outcome handling.
- `DiagnosticController` and `DiagnosticStore` under `agent-sdk-android/.../internal/diagnostics`: existing private diagnostics ownership boundary.
- `TestInvocationPlatform`: Android-test-only fake platform with recheck, dispatch, cancellation, and failing-store controls.

### Established Patterns
- Phase 22 uses opaque public workflow interfaces and authentic private issuance; equality-compatible public values are not sufficient authority witnesses.
- Invocation tests already assert stale selection, one-shot consumption, no retry, cancellation, and terminal diagnostic behavior.
- Java/API boundary tests enforce that non-public Android implementation and diagnostics remain unreachable to consumers.

### Integration Points
- `AppFunctionSdk.create(...)` remains the supported public Android entry point while delegating to private components.
- Android unit tests must move with the private seams without adding public API/AAR visibility.

</code_context>

<specifics>
## Specific Ideas

No UI or new host-facing behavior is requested. Preserve the existing public staged workflow exactly while making Android-private responsibilities maintainable and independently testable.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 23's decomposition and reliability scope.

</deferred>

---

*Phase: 23-private-android-reliability*
*Context gathered: 2026-08-05*
