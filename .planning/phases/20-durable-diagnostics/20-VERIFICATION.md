---
phase: 20-durable-diagnostics
verified: 2026-08-04T05:21:16Z
status: passed
score: 11/11 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 9/11
  gaps_closed:
    - "A failed diagnostic store/migration leaves diagnostics unavailable without changing invocation behavior or destroying legacy data."
    - "v1 and v2 legacy histories migrate under the original filename, survive close/reopen, and are queryable only from the reserved namespace."
  gaps_remaining: []
  regressions: []
---

# Phase 20: Durable Diagnostics Verification Report

**Phase Goal:** Hosts can manage observational diagnostics over their own lifecycle and inspect bounded, privacy-safe terminal history without storage behavior affecting invocation.
**Verified:** 2026-08-04T05:21:16Z
**Status:** passed
**Re-verification:** Yes — after `9387947` and `085702f`

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host configures and owns Android/Room-free diagnostics for its lifecycle. | ✓ VERIFIED | Public `DiagnosticModels.kt` is Android/Room-free; `AppFunctionSdkClient` delegates to the Android-private controller. |
| 2 | Diagnostics are disabled without an explicit namespace and do not open a store. | ✓ VERIFIED | `history()` returns `Unavailable` before `getStore`; fresh `disabledControllerIsUnavailableAndNeverOpensStore` passes. |
| 3 | A terminal invocation is observed only after Phase 19 selects its terminal result. | ✓ VERIFIED | `AndroidDiscoveryClient.invoke()` snapshots the route then gives only the coordinator terminal callback to `observeTerminal`. |
| 4 | A host retrieves bounded newest-first, fixed-redacted history correlated to terminal calls. | ✓ VERIFIED | `DiagnosticStore.append()` inserts and trims transactionally to 500; DAO ordering is timestamp/sequence descending; focused storage tests pass. |
| 5 | Namespaces are isolated and cursors cannot be reused for a changed selector. | ✓ VERIFIED | Every DAO select/seek/trim is namespace-digest scoped; cursor HMAC binds namespace and normalized query; storage suite passes. |
| 6 | An enabled client with a failing diagnostic store leaves the staged terminal outcome and dispatch count intact, then reports typed unavailability. | ✓ VERIFIED | Fresh `DurableDiagnosticsInvocationTest.failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch` passes: public staged flow, control-equivalent outcome, one dispatch each, drain, then `Unavailable`. |
| 7 | Client close is bounded best effort and cannot alter an in-flight invocation. | ✓ VERIFIED | Fresh `closingEnabledClientDuringStagedInvocationDoesNotChangeItsTerminalOutcomeOrDispatch` passes: close completes within 300 ms after one dispatch; pending terminal completion is control-equivalent with no replay. |
| 8 | v1 and v2 legacy histories migrate under the original filename, survive close/reopen, and are queryable only from the reserved namespace. | ✓ VERIFIED | API-36 emulator executed both migration/reopen tests. They use `DiagnosticStore.DATABASE_NAME`, validate `ALL_MIGRATIONS`, reopen via public client, and assert another namespace is empty. |
| 9 | A failed diagnostic store/migration leaves diagnostics unavailable without changing invocation behavior or destroying legacy data. | ✓ VERIFIED | `9387947` names `storeFactory`, so the injected open failure reaches `DiagnosticController`; API-36 executed `forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable` successfully. |
| 10 | Records expose only the fixed safe envelope, with no host redaction/retention control. | ✓ VERIFIED | `DiagnosticRecord` contains correlation, identity, category, timestamp, code and message only; `DiagnosticStore` owns redaction and cap. |
| 11 | Room has no destructive-migration fallback. | ✓ VERIFIED | `DiagnosticStore.open()` registers `ALL_MIGRATIONS`; no `fallbackToDestructiveMigration` appears in diagnostic production code. |

**Score:** 11/11 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../DiagnosticModels.kt` | Portable configuration/history values | ✓ VERIFIED | Substantive serializable models with no Android/Room imports. |
| `DiagnosticController.kt`, `DiagnosticStore.kt`, `DiagnosticHistoryDatabase.kt` | Private bounded fail-open Room path | ✓ VERIFIED | Capacity-64 writer, 250 ms close deadline, scoped transactional trim, explicit migrations, and no destructive fallback. |
| `DiagnosticCursorCodec.kt` | Authenticated query-bound paging cursor | ✓ VERIFIED | HMAC binds namespace, selector, snapshot, and seek key. |
| `DurableDiagnosticsInvocationTest.kt` | Staged failure and close-race regressions | ✓ VERIFIED | Focused fresh local run passed both public-flow lifecycle regressions. |
| `DiagnosticHistoryMigrationTest.kt` | v1/v2 migration, reopen, forced failure | ✓ VERIFIED | `9387947` wires named `storeFactory`; fresh API-36 connected run passed all three test methods. |
| `agent-sdk-android/schemas/.../1.json`, `2.json`, `3.json`, `4.json` | Room schema evidence packaged for migration test | ✓ VERIFIED | `085702f` adds the schemas directory to Android-test assets; connected `MigrationTestHelper` resolved and used the legacy schema files. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AndroidDiscoveryClient.invoke` | `DiagnosticController.observeTerminal` | coordinator terminal observer | WIRED | Callback builds a terminal diagnostic only after coordinator selection and catches observation errors. |
| Public `AppFunctionSdkClient` | private `DiagnosticController` | `AndroidDiscoveryClient` lifecycle delegation | WIRED | History, reconfiguration and close delegate through the private Android client without Android/Room public types. |
| Test tracer bridge proxy | diagnostic terminal observer | reflected observer at bridge argument 5 | WIRED | `TestInvocationPlatform` forwards the observer and its drain hook; staged failure test exercises it. |
| Forced-open migration test | `DiagnosticController.storeFactory` | named argument | WIRED | Current source explicitly uses `storeFactory = { error(...) }`; connected test passed. |
| Android test assets | `MigrationTestHelper` | packaged Room schemas | WIRED | `085702f` configures Android-test assets and API-36 migration test passed. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `DiagnosticStore` | `DiagnosticEntity` / `DiagnosticRecord` | selected terminal callback → redactor → Room transaction → scoped DAO query | Yes | ✓ FLOWING |
| Migration instrumentation | public history page | v1/v2 fixture → registered Room migration → reopened public client query | Yes | ✓ FLOWING on API-36 emulator |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Staged failed-store and in-flight-close invariants | `./gradlew :agent-sdk-android:compileDebugAndroidTestKotlin :agent-sdk-android:testDebugUnitTest --tests '…DurableDiagnosticsInvocationTest' --tests '…DiagnosticControllerTest' --rerun-tasks` | BUILD SUCCESSFUL; named tests passed. | ✓ PASS |
| v1/v2 migration, reopen, namespace isolation, forced-open preservation | `./gradlew :agent-sdk-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryMigrationTest --rerun-tasks` | BUILD SUCCESSFUL; API-36 report: 3 tests, 0 failures/errors/skips. | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- |
| DIA-01 | 20-01, 20-04 | Client-owned Android-free diagnostics remain fail-open. | ✓ SATISFIED | Portable boundary plus fresh staged failure and close-race evidence. |
| DIA-02 | 20-02, 20-04 | Bounded, private, privacy-safe history remains fail-open. | ✓ SATISFIED | Transactional storage/cursor evidence and the passing failed-store regression. |
| DIA-03 | 20-03, 20-04 | Supported Room history migrations/reopen are proven without storage internals. | ✓ SATISFIED | Fresh API-36 instrumentation validates v1/v2 migration/reopen/isolation and forced-open preservation/unavailability. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| — | — | No phase-local `TBD`, `FIXME`, `XXX`, placeholder, destructive-migration fallback, or hollow diagnostic path found. | ℹ️ Info | No blocker. |

### Disconfirmation Pass

The prior false-positive risk was real: the trailing lambda in the forced-open test bound to the drain callback, not `storeFactory`. Commit `9387947` corrects that wiring and the API-36 run executes the resulting failure path. The prior evidence gap was also real: legacy Room schemas were present on disk but not packaged as Android-test assets; `085702f` wires them and the connected run proves the helper can use them. No uncovered failure path remains among the phase's stated terminal-store, close, migration, reopen, or namespace-isolation invariants.

---

_Verified: 2026-08-04T05:21:16Z_
_Verifier: the agent (gsd-verifier)_
