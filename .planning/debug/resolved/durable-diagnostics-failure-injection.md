---
status: resolved
trigger: "DurableDiagnosticsInvocationTest times out and forced diagnostic-store failures are not injected because a trailing lambda binds to terminalDrainedForTest rather than storeFactory."
created: 2026-08-04
updated: 2026-08-04T16:36:00+08:00
---

# Debug Session: Durable Diagnostics Failure Injection

## Symptoms

- Expected: an enabled client with a failing diagnostic store returns the same staged invocation outcome with exactly one dispatch and typed `Unavailable` history.
- Actual: `failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch` times out after one minute.
- Evidence: controller and migration forced-failure tests bind the trailing lambda to `terminalDrainedForTest`, so `storeFactory` is not exercised.
- Reproduction: run the focused durable diagnostics invocation test.

## Current Focus

- hypothesis: The v1/v2 migration cases fail because agent-sdk-android does not package its Room schema export directory as androidTest assets. MigrationTestHelper requests the generated v4 schema at io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/4.json, which exists in the configured export directory but is absent from test assets.
- bug_class: bohrbug
- reasoning_checkpoint:
  hypothesis: "MigrationTestHelper cannot find the v4 validation schema because the Room-generated export is not included in agent-sdk-android's androidTest assets; its requested package-qualified path already exists under the configured room.schemaLocation export directory."
  confirming_evidence:
    - "The connected API 36 test reports a missing DiagnosticHistoryDatabase/4.json asset."
    - "agent-sdk-android/build.gradle.kts exports Room schemas to $projectDir/schemas, and the exact generated file exists at schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/4.json."
    - "Unlike app/build.gradle.kts, the agent-sdk-android android block has no androidTest assets source-set entry for its schemas directory."
  falsification_test: "After adding the schemas directory as androidTest assets and rebuilding the test APK, MigrationTestHelper still reports the exact v4 schema asset missing."
  fix_rationale: "Adding the existing Room export directory to the androidTest asset source set packages the real generated JSON at the path MigrationTestHelper resolves, without altering the schema, migration, or test fixture."
  blind_spots: "The Android Gradle asset merge could place the directory differently than the application module's proven configuration; connected execution must verify both v1 and v2 tests."
  candidate_causes:
    - "config: agent-sdk-android does not declare its Room schema export directory as androidTest assets."
    - "data: the generated v4 export could have a mismatched Room package path or stale content."
    - "environment: the connected emulator could be running a stale test APK."
  and_gate: "no: absent test assets alone causes the reported missing-file failure; the generated path and test APK freshness are independently verifiable conditions, not contributing root causes."
- test: Completed isolated connected migration/reopen suite and compared the packaged v4 JSON against Room's configured schema export.
- expecting: Confirmed: all v1, v2, and forced-open cases pass and the packaged asset hash equals the generated export hash.
- next_action: Resolved and archived after confirmed human end-to-end verification.

## Evidence

- timestamp: 2026-08-04
  checked: human end-to-end verification following the connected API-36 migration suite and focused JVM regression
  found: The human verifier explicitly confirmed the original durable-diagnostics workflow is fixed.
  implication: The acceptance gate is satisfied; the session can be archived as resolved.

- timestamp: 2026-08-04
  checked: current working tree and committed changes d2d1eaf, 9387947, and 085702f
  found: All five recorded implementation paths are clean at HEAD. The committed diff fans terminal observations to both the test recorder and supplied diagnostics observer, names both storeFactory injections, calls the typed diagnostic-history overload, and packages `$projectDir/schemas` as androidTest assets.
  implication: The current tree retains each part of the recorded multi-cause fix; fresh execution can now validate behavior rather than an uncommitted patch.

- timestamp: 2026-08-04
  checked: current targeted JVM regressions and Android-test compilation
  found: `:agent-sdk-android:testDebugUnitTest --tests DiagnosticControllerTest --tests DurableDiagnosticsInvocationTest :agent-sdk-android:compileDebugAndroidTestKotlin` completed successfully.
  implication: The terminal-observer fan-out, named failure injections, and typed history assertion remain green in the current tree; the Android migration/asset path remains the only final behavior gate.

- timestamp: 2026-08-04
  checked: current API-36 migration suite and merged Room asset
  found: `:agent-sdk-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryMigrationTest` passed all 3 tests on emulator-5554 (`sdk=36`). The merged instrumentation asset and configured Room v4 export share SHA-256 `48a240c473e13dcb5cff638ce739ed01aa9dddc00a8d7773e27fac184d93d030`.
  implication: The schema source-set change resolves the migration fixture failure on the required device, and the current committed asset is the actual generated export.

- timestamp: 2026-08-04
  checked: committed implementation diffs for the five changed paths
  found: The code and Gradle diffs are additive/mutating rather than deletion-only (27 additions/6 removals across test adapters/tests and 4 additions/0 removals in build configuration); `git diff --check` is clean when scoped to those paths.
  implication: The no-op/behavior-deletion guardrail signal passes; a reversible counterfactual is the remaining applicable acceptance signal.

- timestamp: 2026-08-04
  checked: isolated counterfactual reversing all five implementation paths
  found: The reverted historical state fails Android unit-test compilation because DurableDiagnosticsInvocationTest no longer imports `DiagnosticHistoryQuery` while its current typed query assertion remains. The temporary worktree was removed after the bounded run; the main worktree was not modified.
  implication: The typed-query correction is causally required by its assertion, but the terminal-observer fan-out must be independently reversed to distinguish its original blocked-idle mechanism from this compile-time dependency.

- timestamp: 2026-08-04
  checked: observer-only isolated counterfactual setup
  found: A fresh temporary worktree successfully reversed only TestInvocationPlatform's observer fan-out and compiled the affected JVM tests, but the execution host interrupted the Gradle test before it produced a result XML. The worktree cleanup trap removed the temporary worktree; `git worktree list` confirms only the main worktree remains.
  implication: The reversal was not a valid completed observation, so it cannot satisfy the revert-and-reconfirm guardrail despite the fresh current-tree regression and connected-suite passes.

- timestamp: 2026-08-04
  checked: observer-only isolated counterfactual execution in a detached temporary worktree at HEAD
  found: Reversing only TestInvocationPlatform's terminal-observer fan-out compiled and ran `DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch`; its JUnit XML records one failure after 62.414 seconds: `UncompletedCoroutinesError: After waiting for 1m, the test body did not run to completion`.
  implication: The observer fan-out is causally necessary for the staged diagnostics drain; this is a completed behavioral reversal, independent of the typed-query correction and unrelated migration changes.

- timestamp: 2026-08-04
  checked: observer-only isolated reapplication in the same detached temporary worktree
  found: Restoring exactly TestInvocationPlatform's terminal-observer fan-out returns the worktree to a clean HEAD state. The same focused regression completes successfully; its JUnit XML reports 1 test, 0 failures, 0 errors, in 2.429 seconds.
  implication: The revert-and-reconfirm signal passes: the bug returns on the isolated reversal and disappears after the exact fan-out is reapplied.

- timestamp: 2026-08-04
  checked: temporary counterfactual cleanup
  found: The clean detached worktree was removed successfully; `git worktree list` now contains only the main worktree.
  implication: The counterfactual left no source or worktree-state changes outside the persistent debug evidence.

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

- timestamp: 2026-08-04
  checked: DiagnosticHistoryMigrationTest forced-open constructor binding
  found: Its zero-argument trailing lambda binds DiagnosticController.terminalDrainedForTest, whose type is (() -> Unit)?, rather than storeFactory, whose type is (Context) -> DiagnosticStore.
  implication: The test's forced-open assertion previously used the default Room store and could not verify its intended failure path.

- timestamp: 2026-08-04
  checked: corrected Android test compilation and focused JVM regressions
  found: :agent-sdk-android:compileDebugAndroidTestKotlin and focused DurableDiagnosticsInvocationTest and DiagnosticControllerTest JVM tests completed successfully.
  implication: The explicit named storeFactory compiles and preserves the previously repaired durable-diagnostics regressions.

- timestamp: 2026-08-04
  checked: :agent-sdk-android:connectedDebugAndroidTest on connected API 36 emulator
  found: forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable passed. The unrelated v1/v2 migration cases failed because Room could not find DiagnosticHistoryDatabase/4.json in test assets; the connected-test XML reports the forced-open case with no failure element.
  implication: The corrected forced-open injection is verified end-to-end on API 36; the existing schema-fixture failures require separate investigation and do not invalidate this targeted regression.

- timestamp: 2026-08-04
  checked: agent-sdk-android Room KSP configuration, generated schema export, Android test source set, and the application module's migration-test configuration
  found: The configured `room.schemaLocation` is `agent-sdk-android/schemas`; the actual generated v4 export is `schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/4.json` (version 4, identity hash `505e2c24dda3695b9f646397b02c4783`). The agent module lacks an androidTest asset entry, whereas the application module packages its `$projectDir/schemas` via `getByName("androidTest").assets.directories.add(...)`.
  implication: The requested asset is already a real Room export at the expected package-qualified path; adding that directory to the agent module's androidTest assets is the minimal, falsifiable correction.

- timestamp: 2026-08-04
  checked: :agent-sdk-android:compileDebugAndroidTestKotlin after the androidTest asset source-set correction
  found: Gradle completed successfully; its task graph included the configured `kspDebugKotlin` Room generation task and instrumentation-test compilation.
  implication: The change is syntactically valid and retains the configured Room export pipeline; connected execution remains the falsification test for asset packaging.

- timestamp: 2026-08-04
  checked: connected Android device before rerunning the migration/reopen suite
  found: adb reports emulator-5554 online with `ro.build.version.sdk=36` and `ro.build.version.release=16`.
  implication: The required Android 16/API 36 connected-test target is available for the final falsification run.

- timestamp: 2026-08-04
  checked: :agent-sdk-android:connectedDebugAndroidTest filtered to DiagnosticHistoryMigrationTest on emulator-5554 (Android 16/API 36), plus the merged instrumentation asset
  found: All three cases passed (`v1MigrationPreservesSafeRecordAfterCloseAndPublicReopen`, `v2MigrationPreservesSafeRecordAfterCloseAndPublicReopen`, and `forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable`). The result XML reports 3 tests, 0 failures, and 0 errors. The merged test APK asset is at `build/intermediates/assets/debugAndroidTest/mergeDebugAndroidTestAssets/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/4.json`; its SHA-256 equals the configured Room export (`48a240c473e13dcb5cff638ce739ed01aa9dddc00a8d7773e27fac184d93d030`).
  implication: The assets source-set correction packages the actual generated v4 schema at the exact path MigrationTestHelper needs and resolves both migration/reopen failures on the required connected emulator.

## Eliminated

## Resolution

root_cause: TestInvocationPlatform replaced the supplied terminal observer with its own recorder, severing diagnostics from terminal events and leaving awaitDiagnosticsIdle blocked; DiagnosticControllerTest and DiagnosticHistoryMigrationTest trailing lambdas bound terminalDrainedForTest rather than storeFactory, so their forced-failure coverage was inactive; DurableDiagnosticsInvocationTest asserted the viewport convenience overload rather than the typed history overload; agent-sdk-android did not include its configured Room schema export directory in androidTest assets, so MigrationTestHelper could not load the real v4 validation schema for v1/v2 migration tests.
fix: Fan out scripted terminal observations to both the existing test recorder and the supplied diagnostics observer; name the DiagnosticController storeFactory argument in both forced-failure tests; call the typed diagnostic history query in the staged test; add the existing Room schema export directory to agent-sdk-android's androidTest assets.
files_changed:
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  - agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt
  - agent-sdk-android/build.gradle.kts
verification:
  target_test: { result: pass, suites_run: ["DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch", "DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration", "DiagnosticHistoryMigrationTest.forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable (API 36 emulator)"] }
  compilation: { result: pass, command: ":agent-sdk-android:compileDebugAndroidTestKotlin" }
  connected_suite: { result: pass, target: "emulator-5554 (Android 16/API 36)", suites_run: ["DiagnosticHistoryMigrationTest.v1MigrationPreservesSafeRecordAfterCloseAndPublicReopen", "DiagnosticHistoryMigrationTest.v2MigrationPreservesSafeRecordAfterCloseAndPublicReopen", "DiagnosticHistoryMigrationTest.forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable"], asset_verification: "Merged androidTest asset has the same SHA-256 as the configured generated Room v4 export" }
  mutation_check: { result: skipped, reason_if_skipped: "No Stryker configuration was found." }
  no_op_deletion: { result: pass, deletion_justified_by_rca: false }
  adjacent_tests: { result: pass, suites_run: ["focused diagnostic controller and staged invocation regressions"] }
  revert_and_reconfirm: { result: pass, bug_returned_on_revert: true, fixed_on_reapply: true, reproduction: "Detached-worktree observer-only reversal: focused staged regression failed with the original one-minute UncompletedCoroutinesError; exact reapplication passed the same test with 0 failures." }
  guardrail_verdict: accepted

## Prevention

- why_not_caught: No single prior regression combined the scripted terminal-observer path, forced diagnostic-store failures, typed history result, and Room migration-schema asset packaging; the focused tests covered these seams independently or not at all.
- recurrence_guard: `DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch`, `DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration`, and `DiagnosticHistoryMigrationTest` now cover the observer fan-out, named storeFactory injection, typed unavailable result, and API-36 schema-asset migration/reopen path.
- blameless_5_whys:
  - code: The test adapter replaced a supplied observer because it only recorded terminal events locally; no contract test required forwarding both consumers.
  - test_binding: Trailing lambdas remained valid when the target constructor added a later callback parameter; no named-argument convention or assertion proved the failing store was constructed.
  - api: A convenience viewport overload was invoked because both overloads were accessible; no typed-result assertion exercised the unavailable state.
  - config: Room generated the schema export but Android instrumentation assets did not include it; no connected migration test verified the packaged asset path before this suite.
