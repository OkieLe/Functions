---
status: verifying
trigger: "DurableDiagnosticsInvocationTest times out and forced diagnostic-store failures are not injected because a trailing lambda binds to terminalDrainedForTest rather than storeFactory."
created: 2026-08-04
updated: 2026-08-04
---

# Debug Session: Durable Diagnostics Failure Injection

## Symptoms

- Expected: an enabled client with a failing diagnostic store returns the same staged invocation outcome with exactly one dispatch and typed `Unavailable` history.
- Actual: `failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch` times out after one minute.
- Evidence: controller and migration forced-failure tests bind the trailing lambda to `terminalDrainedForTest`, so `storeFactory` is not exercised.
- Reproduction: run the focused durable diagnostics invocation test.

## Current Focus

- hypothesis: TestInvocationPlatform.dispatch drops AndroidInvocationDependencies.dispatch’s terminalObserver argument and supplies only its local recorder to AndroidInvocationBridge; therefore the enabled diagnostics controller never receives the terminal event, never invokes diagnosticTerminalDrained, and awaitDiagnosticsIdle hangs. Separately, DiagnosticControllerTest’s trailing lambda bypasses its intended failing store factory.
- bug_class: bohrbug
- reasoning_checkpoint:
  hypothesis: "The test dispatch adapter replaces the diagnostic terminal observer and the controller test misbinds its factory; these test seams respectively cause the deterministic drain timeout and leave the direct forced-failure scenario untested. The staged assertion also invokes the viewport overload instead of the typed history overload."
  confirming_evidence:
    - "The focused staged test waits for one minute at awaitDiagnosticsIdle."
    - "TestInvocationPlatform passes a private recorder instead of AndroidInvocationDependencies.dispatch argument 5, while the dependency contract defines that argument as terminalObserver."
    - "DiagnosticController's final constructor parameter is terminalDrainedForTest, so the direct test's trailing lambda cannot be storeFactory."
  falsification_test: "After forwarding argument 5 through a fan-out observer, the staged test still times out; or an explicitly named failing store factory and typed query do not make the direct and staged histories unavailable."
  fix_rationale: "Fan-out preserves the existing test recorder and the production diagnostics observer; a named storeFactory targets the intended constructor parameter; the typed query overload exposes the typed result the test claims to verify."
  blind_spots: "The reflective proxy can have an access issue when invoking the supplied observer, and full-suite behavior has not yet been run."
  candidate_causes:
    - "code: TestInvocationPlatform discards the dispatch terminalObserver instead of forwarding it."
    - "code: DiagnosticControllerTest uses a trailing lambda that binds the wrong constructor parameter, and DurableDiagnosticsInvocationTest selects a flattening overload instead of the typed history API."
    - "config: no diagnostics configuration defect was observed; the enabled namespace and factory slots are correctly supplied by createStaged."
    - "environment: the failure reproduces deterministically in Robolectric, so runtime timing is not a contributing condition."
  and_gate: "no for the staged timeout: observer dropping alone prevents the drain callback; the misbound direct test is an independent coverage defect."
- test: Run the existing direct forced-failure test before the patch, then apply the minimal fan-out and named-argument corrections.
- expecting: The direct test fails before the correction because a default store opens; after the observer, factory, and typed-overload corrections, the staged test drains and both tests pass.
- next_action: Await parent direction for any broader-suite or human verification; the focused tests pass, while the required revert-and-reconfirm run was intentionally stopped before completion to avoid another one-minute timeout.

## Evidence

- timestamp: 2026-08-04
  checked: DiagnosticController, AppFunctionSdk.createStaged, TestInvocationPlatform, DiagnosticControllerTest, and DurableDiagnosticsInvocationTest
  found: DiagnosticController’s final parameter is terminalDrainedForTest, so a direct trailing lambda cannot inject storeFactory. In contrast, TestInvocationPlatform reflects createStaged and supplies storeFactory as argument 5 and the drain callback as argument 6, matching createStaged’s signature.
  implication: The direct controller test lacks its intended forced-store failure, but the reported staged timeout cannot be explained by the staged factory argument order alone.

- timestamp: 2026-08-04
  checked: focused DurableDiagnosticsInvocationTest result XML
  found: The failing method deterministically waits one minute and ends with UncompletedCoroutinesError; the sibling close-race test passes.
  implication: This is a deterministic Bohrbug, and awaitDiagnosticsIdle is the blocked wait.

- timestamp: 2026-08-04
  checked: AndroidInvocationDependencies.dispatch signature and TestInvocationPlatform.dispatch bridge invocation
  found: The dependency dispatch signature supplies terminalObserver at argument 5 and capturePlan at argument 6 (followed by the synthetic Continuation at 7). The test adapter discards argument 5 and passes only a private recorder as AndroidInvocationBridge’s terminalObserver.
  implication: The adapter severs the production diagnostics observer on every scripted staged dispatch, so no diagnostic terminal event can reach the drain callback.

- timestamp: 2026-08-04
  checked: focused DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration before correction
  found: It fails at its first expectation for DiagnosticHistoryResult.Unavailable, confirming the trailing lambda left the default diagnostic store active.
  implication: Naming storeFactory is necessary for the direct test to exercise its intended failure/recovery contract.

- timestamp: 2026-08-04
  checked: focused staged test after terminal-observer fan-out
  found: The one-minute timeout disappeared. Its next assertion received DiagnosticHistoryViewport(records=[], limit=20) rather than DiagnosticHistoryResult.Unavailable because AppFunctionSdkClient.diagnosticHistory() is the convenience viewport overload.
  implication: The observed behavior confirms the failing store reached the unavailable state; the test must invoke diagnosticHistory(DiagnosticHistoryQuery()) to verify that typed state.

- timestamp: 2026-08-04
  checked: focused post-fix Gradle tests
  found: DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch and DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration both pass.
  implication: The primary timeout is resolved and the direct failure/recovery test now exercises its factory injection.

## Eliminated

## Resolution

root_cause: TestInvocationPlatform replaced the supplied terminal observer with its own recorder, severing diagnostics from terminal events and leaving awaitDiagnosticsIdle blocked; DiagnosticControllerTest’s trailing lambda bound terminalDrainedForTest rather than storeFactory, so its forced-failure coverage was inactive; DurableDiagnosticsInvocationTest asserted the viewport convenience overload rather than the typed history overload.
fix: Fan out scripted terminal observations to both the existing test recorder and the supplied diagnostics observer; name the DiagnosticController storeFactory argument in the forced-failure test; call the typed diagnostic history query in the staged test.
files_changed:
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
verification:
  target_test: { result: pass, suites_run: ["DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch", "DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration"] }
  mutation_check: { result: skipped, reason_if_skipped: "No Stryker configuration was found." }
  no_op_deletion: { result: pass, deletion_justified_by_rca: false }
  adjacent_tests: { result: pass, suites_run: ["focused diagnostic controller and staged invocation regressions"] }
  revert_and_reconfirm: { result: skipped, reason_if_skipped: "Temporary reversal began but the bounded reproduction was stopped before its known one-minute timeout at parent request." }
  guardrail_verdict: pending
