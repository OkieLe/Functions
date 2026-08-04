---
status: resolved
updated: 2026-07-23
---

# GSD Debug Knowledge Base

Resolved debug sessions. Used by `gsd-debugger` to surface known-pattern hypotheses at the start of new investigations.

---

## durable-diagnostics-failure-injection — durable diagnostics failure tests stalled or bypassed their intended seams
- **Date:** 2026-08-04
- **Error patterns:** DurableDiagnosticsInvocationTest timeout, UncompletedCoroutinesError, diagnostic store failure not injected, MigrationTestHelper missing DiagnosticHistoryDatabase/4.json
- **Root cause(s):** TestInvocationPlatform replaced the supplied terminal observer with its own recorder, severing diagnostics from terminal events and leaving awaitDiagnosticsIdle blocked; DiagnosticControllerTest and DiagnosticHistoryMigrationTest trailing lambdas bound terminalDrainedForTest rather than storeFactory, so their forced-failure coverage was inactive; DurableDiagnosticsInvocationTest asserted the viewport convenience overload rather than the typed history overload; agent-sdk-android did not include its configured Room schema export directory in androidTest assets, so MigrationTestHelper could not load the real v4 validation schema for v1/v2 migration tests.
- **Fix:** Fan out scripted terminal observations to both the existing test recorder and the supplied diagnostics observer; name the DiagnosticController storeFactory argument in both forced-failure tests; call the typed diagnostic history query in the staged test; add the existing Room schema export directory to agent-sdk-android's androidTest assets.
- **Files changed:** agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt, agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt, agent-sdk-android/build.gradle.kts
- **Why not caught:** No single prior regression combined the scripted observer, forced-store, typed-result, and packaged-schema seams.
- **Recurrence guard:** `DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch`, `DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration`, and `DiagnosticHistoryMigrationTest` now cover those seams, including API-36 migration/reopen execution.
---

## completed-header-alignment — Material TextButton inset misaligned the Completed label
- **Date:** 2026-07-21
- **Error patterns:** Completed header, alignment, TextButton padding, 12dp inset
- **Root cause:** Material 3 TextButton applied default 12dp start content padding while ordinary section headers were direct Text children.
- **Fix:** Set zero internal content padding on the existing full-row TextButton and add separate unmerged-label and merged-action geometry assertions.
- **Files changed:** app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt, app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
---
