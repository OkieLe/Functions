---
phase: 4
slug: discover-and-diagnose
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-07-22
---

# Phase 4 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric/generated App Function service tests, AndroidX Room and Compose instrumented tests |
| **Config file** | `app/build.gradle.kts`; Room schemas in `app/schemas/` |
| **Quick run command** | `./gradlew :app:testDebugUnitTest` |
| **Full suite command** | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |
| **Estimated runtime** | ~180 seconds |

---

## Sampling Rate

- **After every task commit:** Run the task's focused test class plus `./gradlew :app:testDebugUnitTest` after shared provider/database changes.
- **After every plan wave:** Run `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`.
- **Before `$gsd-verify-work`:** Full suite must be green.
- **Max feedback latency:** 180 seconds.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 04-01-01 | 01 | 1 | DISC-01–05, DIAG-07 | T-04-01 | Service remains platform-permission guarded and metadata/catalog semantics cannot drift | unit + APK metadata | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*' :app:assembleDebug` | ❌ W0 | ⬜ pending |
| 04-02-01 | 02 | 2 | DIAG-01–02, DIAG-06 | T-04-02 | Only service calls persist exact inputs and typed outcomes through bound Room writes | unit/integration | `./gradlew :app:testDebugUnitTest --tests '*AppFunctionInvocationAuditTest*'` | ❌ W0 | ⬜ pending |
| 04-02-02 | 02 | 2 | DIAG-03 | T-04-03 | Aggregate audit rows remain complete and existing Todos survive schema upgrade | instrumented Room | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.InvocationPersistenceTest,io.github.ole.todo.data.TodoDatabaseMigrationTest` | ❌ W0 | ⬜ pending |
| 04-03-01 | 03 | 3 | DIAG-04–05 | T-04-04 | Local diagnostics renders newest-first durable rows without exposing new external endpoints | unit + Compose UI | `./gradlew :app:testDebugUnitTest --tests '*InvocationPresentationTest*' :app:compileDebugAndroidTestKotlin` | ❌ W0 | ⬜ pending |
| 04-03-02 | 03 | 3 | DIAG-04–05, DIAG-07 | T-04-04 | Accessible History/Contract tabs show exact details and matching contract semantics | Compose UI | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt` — exact inventory, instructions, field metadata, catalog parity, and global-service contract for DISC-01–05/DIAG-07.
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt` — all six successes, documented typed failures, exact inputs, ordering, and direct-UI exclusion for DIAG-01–03/DIAG-06.
- [ ] `app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt` — fixed-clock summary, time, status, error, and complete-result formatting for DIAG-04–05.
- [ ] `app/src/androidTest/java/io/github/ole/todo/data/TodoDatabaseMigrationTest.kt` — schema 1→2 validation and preservation of existing Todo rows for DIAG-03.
- [ ] `app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt` — close/reopen durability, aggregate completeness, and newest-first ordering for DIAG-01–03.
- [ ] `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` — navigation, default History, empty state, statuses, details, copying, contract cards/examples, and accessibility for DIAG-04–05/DIAG-07.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed API 36 metadata exposes exactly six globally available functions while the activity is closed | DISC-01–05 | Final installed platform inventory and lifecycle proof crosses the local test boundary; intended-Agent certification remains Phase 5 | Install the debug APK, force-stop the activity, inspect `adb shell cmd app_function` metadata, and execute one authorized shell call before reopening the app. |
| A human can scan History and Contract, distinguish statuses, inspect exact details, and copy a stable ID | DIAG-04–05, DIAG-07 | Final visual hierarchy and copy interaction require device judgment | Invoke one success and one typed failure, open Diagnostics, inspect both rows/detail sheets, copy an ID, and compare an expanded contract card with installed metadata. |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies.
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify.
- [ ] Wave 0 covers all MISSING references.
- [ ] No watch-mode flags.
- [ ] Feedback latency < 180s.
- [ ] `nyquist_compliant: true` set in frontmatter.

**Approval:** pending
