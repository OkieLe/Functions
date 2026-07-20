---
phase: 1
slug: create-and-see
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-07-20
---

# Phase 1 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4 + Kotlin coroutine test + Robolectric/AppFunctionTestRule + AndroidX Test/Room + Compose UI Test |
| **Config file** | None — Wave 0 creates the greenfield Gradle project, test dependencies, and source sets |
| **Quick run command** | `./gradlew :app:testDebugUnitTest` |
| **Full suite command** | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |
| **Estimated runtime** | Quick suite under 30 seconds after dependency resolution; connected suite device-dependent |

---

## Sampling Rate

- **After every task commit:** Run the focused test class named by the task plus `./gradlew :app:assembleDebug`.
- **After every plan wave:** Run `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`.
- **At the walking-skeleton checkpoint:** Install the API 36 build, inspect generated App Function metadata, and execute one `createTodo` while the activity is closed.
- **Before `$gsd-verify-work`:** The full suite and installed API 36 checks must be green.
- **Max feedback latency:** 30 seconds for local task checks after dependency resolution.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 01-01-01 | 01 | 1 | FUNC-01 | T-01-01 | Generated service is protected by `BIND_APP_FUNCTION_SERVICE` and exposes only the intended function metadata | build/source assertion | `./gradlew :app:assembleDebug` | ❌ W0 | ⬜ pending |
| 01-01-02 | 01 | 1 | TODO-03, UI-02 | UI-created row survives database close/reopen | device integration | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoPersistenceTest` | ❌ W0 | ⬜ pending |
| 01-01-03 | 01 | 1 | FUNC-01 | T-01-01 | Installed API 36 service is discoverable and executes while the activity is closed | installed UAT | `adb shell cmd app_function help` followed by metadata listing and execution | ❌ W0 | ⬜ pending |
| 01-02-01 | 02 | 2 | TODO-01, TODO-02, TODO-04 | T-01-03 | Parameterized Room APIs persist distinct opaque IDs and allow duplicate descriptions | device integration | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoRepositoryTest` | ❌ W0 | ⬜ pending |
| 01-02-02 | 02 | 2 | TODO-05, FUNC-02 | T-01-02 | Blank descriptions and malformed/impossible dates fail before insertion | JVM unit | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.domain.TodoDateTest` | ❌ W0 | ⬜ pending |
| 01-02-03 | 02 | 2 | TODO-03, UI-01 | T-01-03 | File-backed rows persist and queries order by due date then ID | device integration | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoPersistenceTest` | ❌ W0 | ⬜ pending |
| 01-03-01 | 03 | 3 | UI-01, UI-02 | — | Form validation, creation, grouping, ordering, and reveal behavior match the UI contract | Compose UI | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoScreenTest` | ❌ W0 | ⬜ pending |
| 01-03-02 | 03 | 3 | FUNC-01, FUNC-02 | T-01-01, T-01-02 | Structured results are persisted; invalid arguments return typed errors without inserting rows | Robolectric integration | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.appfunctions.CreateTodoAppFunctionTest` | ❌ W0 | ⬜ pending |
| 01-03-03 | 03 | 3 | UI-07 | T-01-04 | Background App Function mutation appears reactively without logging Todo descriptions | integration + installed UAT | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.appfunctions.CreateTodoReactiveTest` | ❌ W0 | ⬜ pending |

*Threat references: T-01-01 unprivileged binding; T-01-02 malformed input; T-01-03 SQL manipulation; T-01-04 diagnostic data leakage.*

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Gradle 9.5 wrapper, root settings/build files, version catalog, and `app` module.
- [ ] `TodoDateTest.kt` for exact date grammar and calendar validity.
- [ ] `TodoRepositoryTest.kt` and `TodoPersistenceTest.kt` for IDs, duplicates, ordering, atomic rejection, and reopen.
- [ ] `CreateTodoAppFunctionTest.kt` with `AppFunctionTestRule`, metadata assertions, execution, and typed failures.
- [ ] `CreateTodoReactiveTest.kt` for repository-to-UI background mutation propagation.
- [ ] `TodoScreenTest.kt` for form validation, creation, grouping/order, restored rows, and reactive update.
- [ ] API 36 installed-UAT checklist capturing service availability, metadata, execution result, stable ID, and visible persisted row.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Generated provider is exposed by the real Android 16 App Functions service | FUNC-01 | Local `AppFunctionTestRule` simulates cross-app behavior and cannot prove installed platform registration | Install the debug APK on API 36, run `adb shell cmd app_function help`, list the package metadata, and record the generated function ID |
| Background execution persists and is visible after reopening | TODO-03, FUNC-01 | Requires a booted platform service and activity lifecycle boundary | Close the activity, execute `createTodo` with the exact listed ID, capture the structured result, reopen **Todo - AI**, and confirm the same stable ID's row is visible |
| Visible Agent insertion receives the transient tonal highlight | UI-07 | Animation timing and process interaction require observation on the target device | Keep the list visible, invoke `createTodo`, confirm immediate sorted insertion, brief `primaryContainer` highlight, and return to neutral styling |
| Process/device lifecycle persistence | TODO-03 | Device restart and ordinary process recreation are platform lifecycle behaviors | Create a Todo, recreate/kill the app process without clearing data, reopen, reboot the device, and confirm the row remains |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verification or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verification
- [ ] Wave 0 covers all missing test references
- [ ] No watch-mode flags
- [ ] Local feedback latency is below 30 seconds after dependency resolution
- [ ] Installed API 36 App Functions gate passes
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
