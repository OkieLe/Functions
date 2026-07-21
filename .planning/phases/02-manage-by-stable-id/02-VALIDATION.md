---
phase: 2
slug: manage-by-stable-id
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-07-21
---

# Phase 2 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution. Task IDs are finalized when the planner writes the two roadmap plans.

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
| 02-01-W0 | 01 | 1 | UI-03–06, FUNC-03–07 | T-02-01 | ID-addressed mutations cannot alter a different row | Room instrumented | `./gradlew :app:compileDebugAndroidTestKotlin` | ❌ W0 | ⬜ pending |
| 02-01-UI | 01 | 1 | UI-03–06 | T-02-02 | Destructive UI deletion requires named confirmation | Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ❌ W0 | ⬜ pending |
| 02-02-AF | 02 | 2 | FUNC-03–07 | T-02-01 / T-02-03 | Unknown IDs and invalid dates return typed failures without partial mutation | Robolectric generated-service | `./gradlew :app:testDebugUnitTest --tests '*ManageTodoAppFunctionTest*'` | ❌ W0 | ⬜ pending |
| 02-02-EVT | 02 | 2 | D-16–20 | T-02-04 | Feedback emits only after commit, remains stable-ID correlated, sequential, and replay-0 | Robolectric coroutine/reactive | `./gradlew :app:testDebugUnitTest --tests '*TodoMutationReactiveTest*'` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠ flaky. Symbolic task suffixes are replaced with final task IDs during planning.*

---

## Wave 0 Requirements

- [ ] `app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt` — atomicity, idempotence, exact-row behavior, and invalid-date preservation.
- [ ] `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — checkbox, completed grouping, overflow actions, reschedule, named deletion, ID/copy/snackbar, and semantics.
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` — generated dispatch, metadata, result serialization, and typed errors.
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt` — post-commit sequential Agent events and no replay.
- [ ] Update `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt` for the expanded function inventory.
- [ ] Update `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt` fake DAO for the expanded ID-mutation seam.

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

- [ ] Final PLAN task IDs replace symbolic validation rows.
- [ ] All tasks have focused automated verification or a Wave 0 dependency.
- [ ] Sampling continuity: no three consecutive tasks lack automated verification.
- [ ] Wave 0 owns every missing test file referenced by plans.
- [ ] No watch-mode flags are used.
- [ ] Focused local feedback latency remains under 30 seconds.
- [ ] `nyquist_compliant: true` is set after final plan alignment.

**Approval:** Pending plan alignment.
