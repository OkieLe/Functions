---
phase: 20-durable-diagnostics
verified: 2026-08-04T03:41:04Z
status: gaps_found
score: 9/11 must-haves verified
behavior_unverified: 1
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 8/11
  gaps_closed:
    - "An explicitly enabled client whose diagnostic store fails during a staged terminal invocation returns the same selected terminal outcome as the disabled control, dispatches exactly once, and returns typed DiagnosticHistoryResult.Unavailable."
  gaps_remaining:
    - "The connected forced-open/migration failure test still binds its trailing lambda to DiagnosticController's terminalDrainedForTest parameter, not storeFactory."
  regressions: []
gaps:
  - truth: "A failed diagnostic store/migration leaves diagnostics unavailable without changing invocation behavior or destroying legacy data."
    status: failed
    reason: "DiagnosticHistoryMigrationTest's forced-open case constructs DiagnosticController with a positional configuration followed by a trailing lambda. Kotlin assigns that lambda to terminalDrainedForTest, so the default Room store factory is used and no open failure is injected."
    artifacts:
      - path: "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt"
        issue: "forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable does not wire storeFactory = { error(...) }."
    missing:
      - "Pass the injected failure as storeFactory = { error(\"forced Room migration/open failure\") }, then run the named API-36+ connected migration tests."
behavior_unverified_items:
  - truth: "v1 and v2 legacy histories migrate under the original filename, survive close/reopen, and are queryable only from the reserved namespace."
    test: "Attach an API-36+ emulator/device and run DiagnosticHistoryMigrationTest plus DiagnosticHistoryPersistenceTest."
    expected: "Both legacy inputs migrate to the current Room schema, reopen through the reserved namespace, remain isolated from another namespace, and expose only the safe envelope."
    why_human: "The instrumentation sources compile, but no connected API-36+ target is available; compilation cannot prove Room migration/reopen runtime behavior."
---

# Phase 20: Durable Diagnostics Verification Report

**Phase Goal:** Hosts can manage observational diagnostics over their own lifecycle and inspect bounded, privacy-safe terminal history without storage behavior affecting invocation.

**Verified:** 2026-08-04T03:41:04Z
**Status:** gaps_found  
**Re-verification:** Yes — after commit `d2d1eaf`

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host configures and owns Android/Room-free diagnostics for its lifecycle. | ✓ VERIFIED | `DiagnosticModels.kt` contains the portable API; `AppFunctionSdkClient` delegates lifecycle/history to the private Android controller. |
| 2 | Diagnostics are disabled without an explicit namespace and do not open a store. | ✓ VERIFIED | `DiagnosticController.history()` returns `Unavailable` before `getStore`; `disabledControllerIsUnavailableAndNeverOpensStore` passes. |
| 3 | A terminal invocation is observed only after Phase 19 selects its terminal result. | ✓ VERIFIED | `AndroidDiscoveryClient.invoke()` passes its route snapshot to `AndroidInvocationCoordinator`; the callback only sends the coordinator's terminal value to `observeTerminal`. |
| 4 | A host retrieves bounded newest-first, fixed-redacted history correlated to terminal calls. | ✓ VERIFIED | Transactional insert/trim is capped at 500; DAO ordering is timestamp then sequence; focused storage suite passes. |
| 5 | Namespaces are isolated and cursors cannot be reused for a changed selector. | ✓ VERIFIED | DAO predicates use `namespaceDigest`; cursor HMAC binds namespace and normalized query; focused storage suite passes. |
| 6 | An enabled client with a failing diagnostic store leaves the staged terminal outcome and dispatch count intact, then reports typed unavailability. | ✓ VERIFIED | Fresh `DurableDiagnosticsInvocationTest` run passes. Its test exercises public discover → choose → prepare → invoke for disabled/control and enabled/failing-store clients, asserts one dispatch each, waits for the terminal drain, and asserts `Unavailable`. |
| 7 | Client close is bounded best effort and cannot alter an in-flight invocation. | ✓ VERIFIED | Fresh named test passes: close completes under 300 ms after one dispatch; completing the pending callback yields the control-equivalent outcome with no replay. |
| 8 | v1/v2 history migrates under the original filename, reopens, and is accessible only in the reserved namespace. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Explicit direct migrations, filename fixtures, public reopen test code, and Android-test compilation exist, but connected API-36+ execution is unrun. |
| 9 | A failed diagnostic store/migration leaves diagnostics unavailable without changing invocation behavior or destroying legacy data. | ✗ FAILED | The local staged store-failure invariant now passes, but the legacy migration test's failure factory is still not wired. Its intended forced-open assertion would open the normal Room store instead. |
| 10 | Records expose only the fixed safe envelope, with no host redaction/retention control. | ✓ VERIFIED | `DiagnosticRecord` exposes only correlation, identity, outcome, timestamp, code, and message; `DiagnosticStore` owns fixed redaction and the cap. |
| 11 | Room has no destructive-migration fallback. | ✓ VERIFIED | `DiagnosticStore.open()` registers `ALL_MIGRATIONS`; source scan finds no `fallbackToDestructiveMigration`. |

**Score:** 9/11 truths verified (1 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../DiagnosticModels.kt` | Portable configuration/history values | ✓ VERIFIED | Substantive serializable values with no Android or Room imports. |
| `DiagnosticController.kt` / `DiagnosticStore.kt` / `DiagnosticHistoryDatabase.kt` | Private bounded fail-open Room path | ✓ VERIFIED | Capacity-64 queue, 250 ms close bound, scoped transactional trim, explicit migrations, and no destructive fallback. |
| `DiagnosticCursorCodec.kt` | Authenticated query-bound paging cursor | ✓ VERIFIED | HMAC binds namespace, selector, snapshot, and seek key. |
| `DurableDiagnosticsInvocationTest.kt` | Staged failure and close race regressions | ✓ VERIFIED | Both named lifecycle regressions passed after `d2d1eaf`; `TestInvocationPlatform` now forwards the bridge diagnostic observer. |
| `DiagnosticHistoryMigrationTest.kt` | v1/v2 migration, reopen, forced failure | ✗ PARTIAL | Migration/reopen paths compile, but forced failure is not injected because the lambda is bound to the wrong constructor parameter. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AndroidDiscoveryClient.invoke` | `DiagnosticController.observeTerminal` | `terminalObserver(diagnosticRoute)` downstream of coordinator | WIRED | Diagnostic callback receives the already-selected terminal record and swallows observation errors. |
| Test tracer | private `AndroidDiscoveryClient` controller | reflected `createStaged` factory | WIRED | The tracer passes configuration, optional store factory, and drain hook; public `create` retains the normal factory. |
| `TestInvocationPlatform` bridge proxy | diagnostic terminal observer | `args[5]` forwarded through reflected observer | WIRED | This was the missing link in the previous report; `d2d1eaf` invokes it. |
| Migration forced-failure test | `DiagnosticController.storeFactory` | constructor argument | NOT_WIRED | A trailing lambda selects the final `terminalDrainedForTest` parameter, leaving `storeFactory` at its default. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `DiagnosticStore` | `DiagnosticEntity` / `DiagnosticRecord` | terminal callback → redactor → Room transaction → scoped DAO query | Yes | ✓ FLOWING |
| Migration instrumentation | migrated public page | v1/v2 fixture → explicit migration → reopened public client query | Requires connected execution | ⚠️ UNRUN |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Staged failing-store and close races | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '…DurableDiagnosticsInvocationTest' --tests '…DiagnosticControllerTest' --rerun-tasks` | BUILD SUCCESSFUL; all named tests passed. | ✓ PASS |
| Focused diagnostics/no-retry gate and Android-test source compilation | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '…DurableDiagnosticsInvocationTest' --tests '…DiagnosticControllerTest' --tests '…DiagnosticHistoryStorageTest' --tests '…AndroidInvocationNoRetryTest' :agent-sdk-android:compileDebugAndroidTestKotlin` | BUILD SUCCESSFUL. | ✓ PASS |
| API-36+ migration/reopen/forced-open | connected instrumentation | `adb` could not start/connect in this environment; no eligible target available. | ? SKIP / manual |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| DIA-01 | 20-01, 20-04 | Client-owned Android-free diagnostics remain fail-open. | ✓ SATISFIED | Public boundary, disabled behavior, staged failure proof, and close-race proof are source-checked and locally executed. |
| DIA-02 | 20-02, 20-04 | Bounded, private, privacy-safe history remains fail-open. | ✓ SATISFIED | Storage/cursor behavior and the staged diagnostic failure path pass the focused local gate. |
| DIA-03 | 20-03, 20-04 | Supported Room history migrations/reopen are proven without storage internals. | ✗ BLOCKED | Connected runtime proof is unrun and the forced-open failure test is presently unwired. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `DiagnosticHistoryMigrationTest.kt` | 61–63 | Trailing lambda attaches to `terminalDrainedForTest`, not `storeFactory`. | 🛑 Blocker | The claimed forced Room-open/migration failure proof is a false positive. |

### Human Verification Required

### 1. API-36+ migration and reopen

**Test:** Attach an API-36+ emulator/device and run `DiagnosticHistoryMigrationTest` plus `DiagnosticHistoryPersistenceTest`.

**Expected:** v1 and v2 data migrates from the original filename, a reopened client sees the safe legacy record only in the reserved namespace, and other namespaces see no record.

**Why human:** Room migration/reopen behavior requires a connected Android runtime; source compilation cannot establish it.

### Gaps Summary

Commit `d2d1eaf` closes the two former local blockers: failure injection now reaches the staged diagnostic observer and both staged failure/close-race regressions pass. The remaining blocker is independent and observable in source: the API-36+ forced-open test still does not inject its failure. Change that constructor call to use the named `storeFactory` argument, then run the named connected suite on an API-36+ target. No later roadmap phase explicitly covers DIA-03 migration proof, so it is not deferred.

---

_Verified: 2026-08-04T03:41:04Z_
_Verifier: the agent (gsd-verifier)_
