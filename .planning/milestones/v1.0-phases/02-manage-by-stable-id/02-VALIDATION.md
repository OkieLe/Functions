---
phase: 2
slug: manage-by-stable-id
status: passed
nyquist_compliant: true
wave_0_complete: true
created: 2026-07-21
---

# Phase 2 — Validation Strategy

> Per-phase validation contract aligned to the three executable vertical-slice plans and their final task IDs.

## Post-execution reconciliation — 2026-07-23

This status update is a later reconciliation, not a backdated execution record. Every changed task, Wave 0, and sign-off target is individually mapped by target ID in `../05.1-address-milestone-audit-tech-debt/05.1-VALIDATION-SOURCES.md` to an inspected Phase 2 summary or `02-VERIFICATION.md`. Rows marked there as requiring qualitative UAT are additionally supported by the exact-hash fixed-build observations in `../05.1-address-milestone-audit-tech-debt/05.1-UAT.md`; those observations do not establish intended external-Agent execution or real TalkBack behavior.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, Robolectric 4.16.1, AndroidX Compose UI Test 1.11.4, Android instrumented Room tests |
| **Config file** | `app/build.gradle.kts` |
| **Quick run command** | `./gradlew :app:testDebugUnitTest --tests '*TodoMutation*' --tests '*ManageTodoAppFunctionTest'` |
| **Full suite command** | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |
| **Estimated runtime** | Quick: under 30 seconds after focused classes exist; full: device-dependent |

---

## Sampling Rate

- **After every task commit:** Run the focused local class for the changed layer; run `:app:compileDebugAndroidTestKotlin` for instrumented-only UI/data changes.
- **After every plan wave:** Run `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`.
- **Before `$gsd-verify-work`:** `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` must be green.
- **Max feedback latency:** 30 seconds for focused local checks; connected checks run at wave boundaries.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 02-01-01 | 01 | 1 | UI-03 | T-02-01 / T-02-02 | Exact-ID completion, missing-ID no-op, and idempotence are specified before production changes | Room + Compose instrumented RED | `./gradlew :app:compileDebugAndroidTestKotlin`, then focused `:app:connectedDebugAndroidTest` for both classes; Plan verify requires aggregate JUnit failures > 0 and errors = 0 for each suite | ✅ retained | ✅ green |
| 02-01-02 | 01 | 1 | UI-03 | T-02-01 / T-02-02 | Checkbox completion crosses the real Room→repository→ViewModel→UI path | Room + Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoMutationPersistenceTest,io.github.ole.todo.ui.TodoManagementScreenTest` | owned by 02-01-01 | ✅ green |
| 02-01-03 | 01 | 1 | UI-03 | T-02-02 / T-02-03 | Completed grouping is exclusive, count-bearing, collapsed by default, and accessible | Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest,io.github.ole.todo.ui.TodoScreenTest` | owned by 02-01-01 | ✅ green |
| 02-02-01 | 02 | 2 | UI-04–06 | T-02-04 / T-02-05 / T-02-06 | Reschedule/delete/copy and atomic negative cases are specified before production changes | Room + Compose instrumented RED | `./gradlew :app:compileDebugAndroidTestKotlin`, then focused `:app:connectedDebugAndroidTest` for both classes; Plan verify requires aggregate JUnit failures > 0 and errors = 0 for each suite | extends W0 files | ✅ green |
| 02-02-02 | 02 | 2 | UI-04–05 | T-02-04 / T-02-05 / T-02-07 | Validated reschedule and named-confirmation delete mutate only the captured ID | Room + Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoMutationPersistenceTest,io.github.ole.todo.ui.TodoManagementScreenTest` | owned by 02-01-01 | ✅ green |
| 02-02-03 | 02 | 2 | UI-06 | T-02-06 | Copy exposes only the full opaque ID, leaves the sheet open, and announces feedback | Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | owned by 02-01-01 | ✅ green |
| 02-03-01 | 03 | 3 | FUNC-03–07 | T-02-08 / T-02-09 / T-02-10 | Generated dispatch, typed atomic errors, and sequential replay-0 events are specified first | Robolectric generated-service + coroutine RED | `./gradlew :app:compileDebugUnitTestKotlin`, then focused `:app:testDebugUnitTest` for Create/Manage/Reactive; Plan verify requires Manage behavioral failures and both new suites to execute with errors = 0 | ✅ retained | ✅ green |
| 02-03-02 | 03 | 3 | FUNC-03–07 | T-02-08 / T-02-09 | Production-generated service returns exact snapshots and narrow typed failures | Robolectric generated-service | `./gradlew :app:testDebugUnitTest --tests '*CreateTodoAppFunctionTest*' --tests '*ManageTodoAppFunctionTest*'` | owned by 02-03-01 | ✅ green |
| 02-03-03 | 03 | 3 | FUNC-03–07, D-16–20 | T-02-10 / T-02-11 / T-02-12 | Feedback emits after commit, stays stable-ID correlated and sequential, never replays, and reveals completed reschedules from collapsed Completed | Robolectric coroutine + Compose instrumented | `./gradlew :app:testDebugUnitTest --tests '*TodoMutationReactiveTest*' && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest && ./gradlew :app:assembleDebug` | owned by 02-03-01; UI case extends 02-01-01 suite | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠ flaky. All rows use final PLAN task IDs.*

---

## Wave 0 Requirements

- [x] **02-01-01 owns** `app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt` — atomicity, idempotence, exact-row behavior, invalid-date preservation, and snapshot return.
- [x] **02-01-01 owns** `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — checkbox, completed grouping, overflow actions, reschedule, named deletion, ID/copy/snackbar, and semantics; 02-02-01 extends it before the second slice.
- [x] **02-03-01 owns** `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` — generated dispatch, metadata, result serialization, idempotence, and typed errors.
- [x] **02-03-01 owns** `app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt` — post-commit sequential Agent events, back-to-back calls, and no replay.
- [x] **02-03-01 owns** the expanded exact inventory assertion in `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt`.
- [x] **02-01-01 owns** the expanded ID-mutation fake seam in `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt`; 02-02-01 extends its reschedule/delete behavior.
- [x] **02-03-03 extends** `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` with Agent rescheduling of a completed Todo while Completed begins collapsed; the test proves expansion precedes rendered-index lookup and remains expanded after reveal/highlight.

Existing test dependencies cover the phase; no new framework installation is required.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Completed group expands and reveals the exact Agent-completed card | UI-03 / D-17 | Scroll, expansion, and highlight timing require end-to-end observation | Keep UI open, invoke `completeTodo`, and observe group expansion, scroll, highlight, and snackbar. |
| Agent reschedule and deletion feedback are unmistakable | UI-04–05 / D-18–19 | Movement/removal animation quality is visual | Invoke each mutation on a visible row and observe scroll/highlight or removal plus named snackbar. |
| Stable-ID sheet and clipboard feedback remain accessible | UI-06 | Clipboard and TalkBack announcement quality is platform/runtime behavior | Open View ID, copy the full wrapped ID, verify sheet remains open and snackbar is announced. |

---

## Validation Sign-Off

- [x] Final PLAN task IDs replace symbolic validation rows.
- [x] All tasks have focused automated verification or a Wave 0 dependency.
- [x] Sampling continuity: no three consecutive tasks lack automated verification.
- [x] Wave 0 owns every missing test file referenced by plans.
- [x] No watch-mode flags are used.
- [x] Focused local compile/unit feedback targets under 30 seconds; connected checks remain explicit slice/wave gates.
- [x] `nyquist_compliant: true` is set after final plan alignment.

**Approval:** Reconciled after execution on 2026-07-23 from the closed retained-source manifest and exact-hash Phase 05.1 UAT.
