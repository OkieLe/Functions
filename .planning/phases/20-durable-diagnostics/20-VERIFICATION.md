---
phase: 20-durable-diagnostics
verified: 2026-08-04T03:23:48Z
status: gaps_found
score: 8/11 must-haves verified
behavior_unverified: 1
overrides_applied: 0
re_verification:
  previous_status: human_needed
  previous_score: 5/11
  gaps_closed:
    - "Closing an enabled client while a staged invocation is in flight is exercised by a passing local regression."
    - "The obsolete commented SQLite diagnostics implementation retaining legacy payload/provenance storage has been removed."
  gaps_remaining:
    - "The staged failing-diagnostics regression times out and does not prove fail-open invocation behavior."
    - "The controller and instrumentation forced-store-failure tests wire their lambdas to the drain callback, not the storeFactory parameter."
  regressions:
    - "Focused Phase 20 test gate fails."
gaps:
  - truth: "An explicitly enabled client whose diagnostic store fails during a staged terminal invocation returns the same selected terminal outcome as the disabled control, dispatches exactly once, and returns typed DiagnosticHistoryResult.Unavailable."
    status: failed
    reason: "The only Wave 4 staged failing-store test times out after one minute at awaitDiagnosticsIdle(), so the asserted outcome, dispatch count, and typed Unavailable result are not established."
    artifacts:
      - path: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt"
        issue: "failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch fails with UncompletedCoroutinesError."
    missing:
      - "Make the diagnostics idle barrier complete deterministically under the failing store and rerun the named staged regression."
  - truth: "A failed diagnostic store/migration leaves diagnostics unavailable without changing invocation behavior or destroying legacy data."
    status: failed
    reason: "The alleged forced-store factories in the controller and migration tests are trailing lambdas. Kotlin binds them to DiagnosticController's final terminalDrainedForTest parameter, leaving storeFactory at its normal Room default. The tests therefore do not inject failure; the controller test already fails because it receives Page instead of Unavailable."
    artifacts:
      - path: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt"
        issue: "storageFailureIsUnavailableUntilExplicitReconfiguration fails at line 77."
      - path: "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt"
        issue: "forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable has the same unwired trailing-lambda factory."
    missing:
      - "Pass failing factories with storeFactory = { ... }, then execute the controller and API-36+ forced-open/migration tests."
behavior_unverified_items:
  - truth: "v1 and v2 legacy histories migrate under the original filename, survive close/reopen, and are queryable only from the reserved namespace."
    test: "Attach an API-36+ emulator/device and run DiagnosticHistoryMigrationTest plus DiagnosticHistoryPersistenceTest."
    expected: "Both legacy inputs migrate to the current Room schema, reopen through the reserved namespace, remain isolated from another namespace, and expose only the safe envelope."
    why_human: "The instrumentation sources compile, but no connected API-36+ target was available; compilation cannot prove Room migration/reopen runtime behavior."
---

# Phase 20: Durable Diagnostics Verification Report

**Phase Goal:** Hosts can manage observational diagnostics over their own lifecycle and inspect bounded, privacy-safe terminal history without storage behavior affecting invocation.

**Verified:** 2026-08-04T03:23:48Z  
**Status:** gaps_found  
**Re-verification:** Yes — after Wave 4 gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|---|---|---|
| 1 | A host configures and owns Android/Room-free diagnostics for its lifecycle. | ✓ VERIFIED | `DiagnosticsConfiguration`, records, query, and typed results reside in `agent-sdk-api`; `AppFunctionSdkClient` exposes update/history/close; Android implementation is private to `agent-sdk-android`. |
| 2 | Diagnostics are disabled without an explicit namespace and do not open a store. | ✓ VERIFIED | `DiagnosticController.history()` returns `Unavailable` before `getStore`; `disabledControllerIsUnavailableAndNeverOpensStore` passes. |
| 3 | A terminal invocation is observed only after Phase 19 selects its terminal result. | ✓ VERIFIED | `AndroidDiscoveryClient.invoke()` takes a route snapshot then supplies `terminalObserver(diagnosticRoute)` to `AndroidInvocationCoordinator`; the observer only calls `observeTerminal` with the coordinator terminal value. The passing in-flight-close staged test exercises the ordering path. |
| 4 | A host retrieves bounded newest-first, fixed-redacted history correlated to terminal calls. | ✓ VERIFIED | `DiagnosticStore.append()` performs transactional insert/trim at 500; DAO orders by timestamp and sequence; all five storage tests pass. |
| 5 | Namespaces are isolated and cursors cannot be reused for a changed selector. | ✓ VERIFIED | Every DAO history/trim predicate includes `namespaceDigest`; HMAC cursor encodes digest and normalized selector fingerprint. Storage cursor/isolation tests pass. |
| 6 | Diagnostic open/write failure is strictly observational for a staged invocation. | ✗ FAILED | Wave 4's asserted regression `failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch` fails with `UncompletedCoroutinesError` after one minute, so it does not prove the behavior. |
| 7 | Client close is bounded best effort and cannot alter an in-flight invocation. | ✓ VERIFIED | `closingEnabledClientDuringStagedInvocationDoesNotChangeItsTerminalOutcomeOrDispatch` passes; it closes under 300 ms after one dispatch, then completes the same terminal result without a second call. |
| 8 | v1/v2 history migrates under the original filename, reopens, and is accessible only in the reserved namespace. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Direct v1/v2 migrations, legacy filename, fixtures, and public reopen instrumentation exist and Android test sources compile, but no API-36+ connected execution occurred. |
| 9 | A migration/open failure preserves old data, makes diagnostics unavailable, and leaves invocation normal. | ✗ FAILED | The instrumentation failure factory is unwired by Kotlin trailing-lambda binding; it would use normal `DiagnosticStore.open`, not force an open failure. It also contains no staged invocation. |
| 10 | Records expose only the fixed safe envelope, with no host redaction/retention control. | ✓ VERIFIED | `DiagnosticRecord` contains only correlation, identity, outcome, timestamp, code, and message; `DiagnosticStore` owns fixed message/redaction and cap. |
| 11 | Room has no destructive-migration fallback. | ✓ VERIFIED | `DiagnosticStore.open()` registers `ALL_MIGRATIONS`; source scan found no `fallbackToDestructiveMigration`. |

**Score:** 8/11 truths verified (1 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `agent-sdk-api/.../DiagnosticModels.kt` | Portable configuration/history values | ✓ VERIFIED | Substantive serializable Android/Room-free public values. |
| `DiagnosticController.kt` / `DiagnosticStore.kt` / `DiagnosticHistoryDatabase.kt` | Private bounded fail-open Room path | ✓ VERIFIED | Capacity-64 queue, 250 ms close, transactional namespace trim, explicit migrations, no destructive fallback. |
| `DiagnosticCursorCodec.kt` | Authenticated query-bound paging cursor | ✓ VERIFIED | HMAC binds namespace, normalized query, snapshot, and seek key. |
| `DurableDiagnosticsInvocationTest.kt` | Staged failure and close race regressions | ✗ STUB / FAILED | Close-race case passes, but the required failing-store case hangs and produces no assertion result. |
| `DiagnosticHistoryMigrationTest.kt` | v1/v2 migration, reopen, forced failure | ⚠️ PARTIAL | Migration/reopen paths are executable instrumentation; forced-open failure wiring is incorrect and all connected runtime execution remains unrun. |

### Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| `AndroidDiscoveryClient.invoke` | `DiagnosticController.observeTerminal` | `terminalObserver(diagnosticRoute)` passed to coordinator | WIRED | Observer receives an already-selected terminal record; diagnostic exceptions are swallowed. |
| Public facade | private controller | `StagedAndroidClient` delegates lifecycle/history to `AndroidDiscoveryClient` | WIRED | No Android/Room values cross `AppFunctionSdkClient`. |
| DAO history/trim | namespace digest | every SQL predicate | WIRED | Source inspection confirms scoped insert/query/seek/trim. |
| Migration test | forced store factory | `DiagnosticController(..., storeFactory = ...)` | NOT_WIRED | Existing trailing lambda binds `terminalDrainedForTest`, not `storeFactory`. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
|---|---|---|---|---|
| `DiagnosticStore` | `DiagnosticEntity` / `DiagnosticRecord` | terminal callback → fixed redactor → Room transaction → scoped DAO query | Yes | ✓ FLOWING |
| Migration instrumentation | migrated public page | v1/v2 SQL asset → explicit migration → reopened client query | Requires connected execution | ⚠️ UNRUN |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| Wave 4 staged failure and close races | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest' --rerun-tasks` | Failing-store case times out after one minute; close-race case passes | ✗ FAIL |
| Focused controller/storage/no-retry gate | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '…DiagnosticControllerTest' --tests '…DiagnosticHistoryStorageTest' --tests '…AndroidInvocationNoRetryTest' :agent-sdk-android:compileDebugAndroidTestKotlin` | `DiagnosticControllerTest.storageFailureIsUnavailableUntilExplicitReconfiguration` fails; storage and no-retry cases pass; Android test sources compile | ✗ FAIL |
| API-36+ migration/reopen/forced-open | connected instrumentation | No connected target available | ? SKIP / human required |

### Requirements Coverage

| Requirement | Source Plan | Status | Evidence |
|---|---|---|---|
| DIA-01 | 20-01, 20-04 | ✗ BLOCKED | Lifecycle/public boundary and close race are present, but the required enabled failing-store staged regression times out. |
| DIA-02 | 20-02, 20-04 | ✗ BLOCKED | Bounded isolated history passes locally, but its fail-open terminal-invocation proof fails. |
| DIA-03 | 20-03, 20-04 | ✗ BLOCKED | Forced-open failure injection is unwired; migrate/reopen device proof is also unrun. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|---|---|---|---|---|
| `DiagnosticControllerTest.kt` | 72–75 | Ambiguous trailing lambda targets the test drain hook instead of `storeFactory` | 🛑 Blocker | The claimed storage-failure test actually opens the regular Room store. |
| `DiagnosticHistoryMigrationTest.kt` | 61–63 | Same incorrect trailing-lambda injection | 🛑 Blocker | The claimed forced migration/open-failure scenario is not invoked. |
| `DurableDiagnosticsInvocationTest.kt` | 27–45 | One-minute uncompleted coroutine | 🛑 Blocker | The Wave 4 failure-under-staged-invocation claim is not behaviorally proven. |

The prior stale sensitive-code warning is resolved: the large commented SQLite diagnostics/cursor/history block no longer exists in `AppFunctionSdk.kt`; remaining payload references serve the normal Phase 19 invocation-result boundary or Android-test legacy inputs, not an active diagnostics persistence path.

### Human Verification Required

#### 1. API-36+ migration and reopen

**Test:** After fixing the forced-factory wiring, attach an API-36+ emulator/device and run `DiagnosticHistoryMigrationTest` and `DiagnosticHistoryPersistenceTest`.

**Expected:** v1/v2 databases migrate under `agent-sdk-diagnostic-history.db`, reopen through the reserved namespace only, retain safe data, and the forced-open path leaves the original source readable while reporting `Unavailable`.

**Why human:** Connected Android instrumentation is unavailable here; compiled sources are not runtime migration evidence.

### Gaps Summary

Wave 4 resolved the in-flight-close proof and removed stale sensitive diagnostics code, but it did **not** resolve failure-under-staged-invocation: its key test hangs. The related controller and instrumentation failure tests also do not inject failures because of Kotlin trailing-lambda binding. These are implementation/test-wiring gaps, not merely missing device evidence.

_Verified: 2026-08-04T03:23:48Z_  
_Verifier: the agent (gsd-verifier)_
