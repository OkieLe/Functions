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
- next_action: Await manager review; do not commit this work in this subtask.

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
  revert_and_reconfirm: { result: skipped, reason_if_skipped: "Temporary reversal began but the bounded reproduction was stopped before its known one-minute timeout at parent request." }
  guardrail_verdict: pending
