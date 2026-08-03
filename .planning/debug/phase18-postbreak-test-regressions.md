---
status: resolved
trigger: "Fix post-break test regressions: Android discovery and ABI tests expect retired API; diagnostics history test fails because UncertainAfterDispatch correlation ID differs."
created: 2026-08-03
updated: 2026-08-03
---

# Debug Session: Phase 18 Post-break Test Regressions

## Symptoms

- Expected behavior: the deliberate Phase 18 public API break is reflected in all tests, and the full API and Android unit-test suites pass.
- Actual behavior: focused staged-workflow tests pass, but the full Android unit-test suite has five failures.
- Error messages: AndroidDiscoveryClientTest and AndroidSdkAbiTest retain references to retired AppFunctionClient contracts; DiagnosticHistoryStorageTest compares an outcome whose UncertainAfterDispatch correlation ID is generated per instance.
- Timeline: started immediately after the Phase 18 staged public-contract reset.
- Reproduction: run the full agent-sdk-api and agent-sdk-android unit-test tasks after commits fe89990 and f2d6252.

## Current Focus

- hypothesis: The four current Android test failures are stale contract assertions: Phase 18 intentionally changed both public AppFunctionSdk.create overloads from AppFunctionClient to AppFunctionSdkClient, but the discovery and ABI tests still require AppFunctionClient.
- test: compare the source return types and the release AAR's javap output with every failing assertion.
- expecting: Both source and AAR declare AppFunctionSdkClient, so replacing only the retired expected type in these four assertions will make the failure disappear; any contrary AAR output would falsify this.
- next_action: complete; scoped repair committed as 8cb49a4 and the concurrent ApiBoundaryTest.kt edit remains uncommitted.
- reasoning_checkpoint:
  hypothesis: "Four tests fail because their AppFunctionClient expectations were not migrated when the public factory switched to AppFunctionSdkClient."
  confirming_evidence:
    - "The full test task reports exactly the three factory assertions in AndroidDiscoveryClientTest and the AAR assertion in AndroidSdkAbiTest as failures."
    - "AppFunctionSdk.create(Context) and create(Context, DiagnosticsConfiguration) are both declared as AppFunctionSdkClient in production source."
    - "The test source still imports and expects AppFunctionClient at each failing assertion."
  falsification_test: "If javap on the assembled release AAR shows either public factory returning AppFunctionClient, the tests are correct and the production ABI, not the tests, is wrong."
  fix_rationale: "Changing only the retired expected type preserves ABI coverage while aligning it with the deliberate released staged facade; it does not change production behavior."
  blind_spots: "The AAR's current javap signature has not yet been captured independently of the assertion failure, though the release assembly was an up-to-date dependency of the failing task."
  candidate_causes:
    - "code: obsolete test expectations retained from the retired public method-bag facade"
    - "build output/config: a stale release AAR could still expose the old return signature despite source declaring the new facade"
  and_gate: "no — either the test expectations are stale or the assembled ABI is stale; both are alternative explanations, not jointly necessary conditions."
- tdd_checkpoint:

## Evidence

- timestamp: 2026-08-03
  checked: Current Phase 18 API and Android test sources plus the public invocation outcome model
  found: AndroidDiscoveryClientTest and AndroidSdkAbiTest assert the retired AppFunctionClient factory return type, while AppFunctionSdk.create now returns AppFunctionSdkClient. UncertainAfterDispatch includes a UUID diagnosticCorrelationId with a fresh default for each instance.
  implication: The reported failures plausibly stem from stale public-contract assertions and full data-class equality against intentionally generated metadata; full-task output will distinguish exact remaining sites.

- timestamp: 2026-08-03
  checked: Full :agent-sdk-api:test :agent-sdk-android:test run and the assembled release AAR using javap
  found: API tests pass. Android has exactly four failures: all three AppFunctionSdk factory assertions in AndroidDiscoveryClientTest and the public-factory assertion in AndroidSdkAbiTest. javap shows both public create overloads return io.github.ole.agentsdk.api.AppFunctionSdkClient.
  implication: The stale-test hypothesis is confirmed and the stale-AAR alternative is falsified. The reported DiagnosticHistoryStorage equality failure is already absent from the current suite.

- timestamp: 2026-08-03
  checked: Revert-and-reconfirm of the two test-file change set
  found: Temporarily restoring the retired AppFunctionClient expectations recreates exactly the original four Android failures. Reapplying AppFunctionSdkClient expectations restores a successful :agent-sdk-android:test run.
  implication: The minimal test updates are causally responsible for resolving the reported remaining failures.

- timestamp: 2026-08-03
  checked: Fix acceptance guardrail
  found: The combined :agent-sdk-api:test :agent-sdk-android:test run passed; the final Android rerun passed; git diff --check passed; the scoped diff is assertion/type migration only with no production behavior removal. No Stryker, PIT, or other mutation-test configuration exists in the repository.
  implication: All applicable guardrail signals pass; mutation checking is explicitly skipped because the project has no configured mutation runner.

## Eliminated

## Resolution

- root_cause: Phase 18 replaced the public AppFunctionSdk factory facade with AppFunctionSdkClient, but AndroidDiscoveryClientTest and AndroidSdkAbiTest still asserted the retired AppFunctionClient return type.
- fix: Update Android discovery and ABI tests to require the released AppFunctionSdkClient facade instead of the retired AppFunctionClient facade.
- oracle_type: specified (the public Phase 18 factory signature is the explicit ABI contract).
- verification:
  target_test: { result: pass, suite: ":agent-sdk-android:test" }
  mutation_check: { result: skipped, reason_if_skipped: "No Stryker, PIT, or other mutation-test runner is configured in the repository." }
  no_op_deletion: { result: pass, deletion_justified_by_rca: false, evidence: "Scoped diff replaces retired expected types and renames one test; no behavior or assertion was removed." }
  adjacent_tests: { result: pass, suites_run: [":agent-sdk-api:test", ":agent-sdk-android:test"] }
  revert_and_reconfirm: { result: pass, bug_returned_on_revert: true, fixed_on_reapply: true }
  guardrail_verdict: accepted
- commit: 8cb49a4 (test: align Android factory contract assertions)
- files_changed:
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
