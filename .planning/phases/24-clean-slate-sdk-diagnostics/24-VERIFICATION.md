---
phase: 24-clean-slate-sdk-diagnostics
verified: 2026-08-05T09:37:29Z
status: human_needed
score: 5/6 must-haves verified
behavior_unverified: 1
overrides_applied: 0
behavior_unverified_items:
  - truth: "Opening the new SDK history around obsolete diagnostic filenames leaves all persisted Todo fields in todo.db unchanged after reopen (D-02)."
    test: "On API 36, persist a Todo, create the obsolete SDK/Explorer diagnostic filenames, call diagnosticHistory() on a configured SDK client, close it, remove the obsolete files, and reopen the Todo database."
    expected: "The public history call opens agent-sdk-diagnostic-history-v1.db without reading legacy files; the Todo retains its identical ID, description, due date, and completed state."
    why_human: "The committed Todo instrumentation creates and immediately closes AppFunctionSdk. DiagnosticStore is lazy and opens only from diagnosticHistory() or an appended terminal diagnostic, so its passing path never exercises the SDK history-store transition it claims."
human_verification:
  - test: "Run the API 36 sequence above (or add it to TodoDiagnosticStoreIsolationTest)."
    expected: "A real SDK history read coexists with obsolete filenames and leaves the reopened Todo row unchanged."
    why_human: "Source wiring proves store-name separation, but the exact cross-store runtime transition has no committed behavioral test."
---

# Phase 24: Clean-Slate SDK Diagnostics Verification Report

**Phase Goal:** Hosts can inspect fresh SDK-owned diagnostic history without legacy migration baggage or impact on Todo persistence.
**Verified:** 2026-08-05T09:37:29Z
**Status:** human_needed
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Fresh SDK diagnostics use a distinct private Room v1 store with no unpublished import/migration path. | ✓ VERIFIED | `DiagnosticHistoryDatabase` is `@Database(version = 1)` and `DiagnosticStore` opens only `agent-sdk-diagnostic-history-v1.db` with a bare `Room.databaseBuilder`. The executable artifact guard passed and permits exactly one v1 schema export. |
| 2 | Hosts can reopen and query bounded, newest-first, privacy-safe history with stable signed cursor paging. | ✓ VERIFIED | `DiagnosticStore` normalizes limits, seeks a fixed snapshot descending by completion time/sequence, HMAC-binds cursors to query/namespace, retains 500 rows per namespace, and maps a fixed allowlist. The focused storage suite passed. |
| 3 | Obsolete SDK and Explorer diagnostic files are ignored by a public configured SDK client. | ✓ VERIFIED | API 36 `DiagnosticHistoryPersistenceTest` created recognizable SQLite files at both old names, called public `diagnosticHistory`, received an empty clean page, closed/recreated the client, and passed. |
| 4 | A staged release-AAR consumer uses public SDK types only and retains a working clean history lifecycle after close/recreate. | ✓ VERIFIED | The isolated consumer imports public `AppFunctionSdk`/API types only; its artifact-only and public-source guards ran as part of the passing Phase 24 probe and release aggregate. |
| 5 | Todo production remains SDK-independent and Explorer production history remains untouched for Phase 25. | ✓ VERIFIED | The SDK dependency is only `androidTestImplementation` in `app/build.gradle.kts`; no Phase 24 diff changes `app/src/main` or `explorer/src/main`. `TodoDatabase` independently opens `todo.db`. |
| 6 | Opening the new SDK history around obsolete diagnostic filenames leaves every persisted Todo field unchanged after reopen. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | `TodoDiagnosticStoreIsolationTest` persists/reopens and compares the full Todo successfully, but `AppFunctionSdk.create(...).close()` never triggers lazy `DiagnosticStore.open`; it does not call `diagnosticHistory()` or append a terminal diagnostic. |

**Score:** 5/6 truths verified (1 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-android/.../DiagnosticHistoryDatabase.kt` | Private v1 diagnostic Room declaration | ✓ VERIFIED | Substantive entity/DAO, v1 annotation, no migration declarations. |
| `agent-sdk-android/.../DiagnosticStore.kt` | Distinct, private clean-store open/read/write path | ✓ VERIFIED | Bare builder, v1 filename, transaction/trim, signed cursor page mapping. |
| `agent-sdk-android/.../DiagnosticHistoryPersistenceTest.kt` | API 36 ignored-file/reopen proof | ✓ VERIFIED | Uses only public SDK APIs; passed on `Phone_API_36`. |
| `agent-sdk-android/schemas/.../DiagnosticHistoryDatabase/1.json` | Sole generated clean v1 schema | ✓ VERIFIED | Version 1, nine fixed diagnostic columns; artifact guard passed. |
| `agent-sdk-host-fixture/.../IsolatedReleaseDiagnosticsRuntimeTest.kt` | Staged public-AAR clean/reopen probe | ✓ VERIFIED | Artifact-only resolution and public-only source assertions run before the passing test. |
| `app/.../TodoDiagnosticStoreIsolationTest.kt` | Cross-store Todo preservation proof | ⚠️ PARTIAL | Todo persistence assertion is substantive and passed on API 36, but it never opens the lazy SDK history store. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionSdk.create` | `DiagnosticController` | `AndroidSdkClientComposition.create` | ✓ WIRED | Composition owns a private controller and public client delegates `diagnosticHistory` to it. |
| `DiagnosticController` | clean Room store | lazy `getStore()` → `DiagnosticStore.open` | ✓ WIRED | `history()` calls `getStore().history()` on IO; store selects only the v1 filename. |
| `DiagnosticStore` | public page | DAO snapshot/seek + HMAC cursor | ✓ WIRED | Query normalization, snapshot, `limit + 1`, mapping, and cursor encode/decode are all connected. |
| staged AAR | isolated consumer | Maven coordinates + probe task | ✓ WIRED | `phase24IsolatedReleaseDiagnosticsRuntimeProbe` stages the release AAR and runs the nested public-only test. |
| Todo row | SDK history | obsolete files + configured client | ⚠️ PARTIAL | The test wires client construction but not the lazy history read, so the clean-store open transition is absent. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `DiagnosticStore.kt` | `pageRows` | Room `newestInSnapshot` query | Persisted `diagnostic_records`, not static data | ✓ FLOWING |
| `TodoDiagnosticStoreIsolationTest.kt` | `restored` Todo | Reopened `TodoDatabase` → `TodoRepository.observeTodos()` | Persisted Todo row | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Bounded/redacted/cursor-stable SDK history | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' :agent-sdk-android:verifyCleanDiagnosticHistoryArtifacts` | BUILD SUCCESSFUL | ✓ PASS |
| SDK ignored-file clean reopen on API 36 | `./gradlew :agent-sdk-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest` | 1 test on `Phone_API_36`; BUILD SUCCESSFUL | ✓ PASS |
| Staged public-AAR clean reopen | `./gradlew :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe` | BUILD SUCCESSFUL | ✓ PASS |
| Todo isolation on API 36 | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoDiagnosticStoreIsolationTest` | 1 test on `Phone_API_36`; BUILD SUCCESSFUL | ⚠️ PASS, but does not open history |
| Release aggregate invokes clean probe | `./gradlew releaseReadinessCheck` | BUILD SUCCESSFUL; includes `phase24IsolatedReleaseDiagnosticsRuntimeProbe` | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- |
| DIA-01 | 24-01, 24-02 | New private Room v1 store with no legacy graph/import. | ✓ SATISFIED | Distinct v1 filename/schema, bare builder, artifact guard, API 36 ignored-file and staged-AAR tests. |
| DIA-02 | 24-01, 24-02 | Obsolete stores cannot affect Todo; history is private, safe, bounded, queryable, restart-safe. | ? NEEDS HUMAN | All history properties and source separation are verified; the exact Todo-plus-open-history transition is not exercised. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| `TodoDiagnosticStoreIsolationTest.kt` | 53–56 | Client create/close without history call | ⚠️ Warning | Passing API 36 test does not prove the clean SDK Room store opened in the coexistence scenario. |

No `TBD`, `FIXME`, or `XXX` markers were found in Phase 24 implementation/test artifacts. No production Todo or Explorer history source was changed by Phase 24.

### Human Verification Required

### 1. Actual cross-store history open

**Test:** Persist the known Todo and create the two obsolete filenames; call `diagnosticHistory(DiagnosticHistoryQuery())` on the configured SDK client before closing it, then remove the obsolete files and reopen the Todo database.

**Expected:** History is a clean public page from `agent-sdk-diagnostic-history-v1.db`, and the Todo's ID, description, due date, and completed state are identical.

**Why human:** The current API 36 instrumentation demonstrates Todo persistence around client creation/closure but not around the lazy history-store open.

---

_Verified: 2026-08-05T09:37:29Z_
_Verifier: the agent (gsd-verifier)_
