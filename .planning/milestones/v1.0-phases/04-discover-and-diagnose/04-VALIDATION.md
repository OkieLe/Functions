---
phase: 4
slug: discover-and-diagnose
status: passed
nyquist_compliant: true
wave_0_complete: true
created: 2026-07-22
updated: 2026-07-23
---

# Phase 4 — Validation Strategy

> The original execution-ready contract is reconciled below against retained post-execution evidence; the later status does not rewrite the planning-time state.

## Post-execution reconciliation — 2026-07-23

This status update is a later reconciliation, not a backdated execution record. Every changed task, Wave 0, and sign-off target is individually mapped by target ID in `../05.1-address-milestone-audit-tech-debt/05.1-VALIDATION-SOURCES.md` to an inspected Phase 4 summary or `04-VERIFICATION.md`. Rows marked there as requiring qualitative UAT are additionally supported by the exact-hash fixed-build observations in `../05.1-address-milestone-audit-tech-debt/05.1-UAT.md`; those observations do not establish intended external-Agent execution or real TalkBack behavior.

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

- **After every task commit:** Run the exact focused command in the map; shared provider/database tasks also run their listed regression classes.
- **After every plan wave:** Run `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`.
- **Before `$gsd-verify-work`:** Run the full suite command.
- **Max feedback latency:** 180 seconds.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirements | Threat Ref | Secure Behavior | Test Type | Exact Automated Command | Test State |
|---------|------|------|--------------|------------|-----------------|-----------|-------------------------|------------|
| 04-01-01 | 01 | 1 | DISC-01–05, DIAG-07 | T-04-01, T-04-02, T-04-03 | Protected six-function inventory and metadata/catalog semantics cannot drift | Robolectric metadata | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*'` | W0 planned |
| 04-01-02 | 01 | 1 | DISC-01–05, DIAG-07 | T-04-01, T-04-02, T-04-03 | Catalog constants drive generated metadata without changing provider behavior | unit + APK | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*' --tests '*CreateTodoAppFunctionTest*' --tests '*ManageTodoAppFunctionTest*' --tests '*QueryTodoAppFunctionTest*' :app:assembleDebug` | W0 dependency |
| 04-02-01 | 02 | 2 | DIAG-01, DIAG-02, DIAG-06 | T-04-05 | Every decoded provider success/failure is specified and direct repository calls remain unaudited | Robolectric audit | `./gradlew :app:testDebugUnitTest --tests '*AppFunctionInvocationAuditTest*'` | W0 planned |
| 04-02-02 | 02 | 2 | DIAG-01, DIAG-02 | T-04-04, T-04-06 | Bound transactional aggregate storage preserves exact structured fields | compile | `./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin` | production compile |
| 04-02-03 | 02 | 2 | DIAG-01, DIAG-02, DIAG-06 | T-04-05 | Only six typed provider methods audit; infrastructure failures are not fabricated business errors | unit/integration | `./gradlew :app:testDebugUnitTest --tests '*AppFunctionInvocationAuditTest*' --tests '*CreateTodoAppFunctionTest*' --tests '*ManageTodoAppFunctionTest*' --tests '*QueryTodoAppFunctionTest*'` | W0 dependency |
| 04-03-01 | 03 | 3 | DIAG-01–03 | T-04-04, T-04-08 | Real v1 upgrade and close/reopen specifications cover complete aggregates | Android test compile | `./gradlew :app:compileDebugAndroidTestKotlin` | W0 planned |
| 04-03-02 | 03 | 3 | DIAG-01–03 | T-04-04, T-04-08 | Explicit non-destructive migration and reopen preserve Todo/history integrity | instrumented Room | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoDatabaseMigrationTest,io.github.ole.todo.data.InvocationPersistenceTest` | W0 dependency |
| 04-04-01 | 04 | 4 | DIAG-04, DIAG-05 | T-04-10, T-04-12 | Fixed-clock mapping makes status/time/details deterministic and color-independent | unit | `./gradlew :app:testDebugUnitTest --tests '*InvocationPresentationTest*'` | W0 planned |
| 04-04-02 | 04 | 4 | DIAG-04, DIAG-05 | T-04-09, T-04-10, T-04-12 | In-app History/details expose exact local evidence without an external endpoint | unit + Android test compile | `./gradlew :app:testDebugUnitTest --tests '*InvocationPresentationTest*' :app:compileDebugAndroidTestKotlin` | W0 dependency |
| 04-04-03 | 04 | 4 | DIAG-04, DIAG-05 | T-04-09 | Closed in-app navigation reaches History with accessible controls and no exported destination | unit + compile + APK | `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug` | existing + W0 dependency |
| 04-05-01 | 05 | 5 | DIAG-04, DIAG-05, DIAG-07 | T-04-09, T-04-11, T-04-12 | Connected acceptance specifies protected local details and shared contract semantics | Android test compile | `./gradlew :app:compileDebugAndroidTestKotlin` | W0 planned |
| 04-05-02 | 05 | 5 | DIAG-04, DIAG-05, DIAG-07 | T-04-09, T-04-11, T-04-12 | Contract UI consumes shared catalog and complete connected journey remains accessible | metadata unit + Compose UI | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*' && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest` | W0 dependency |

*W0 planned means execution creates the test before production implementation. W0 dependency means the task makes or consumes that preceding test gate.*

---

## Wave 0 Requirements

- [x] `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt` — exact inventory, instructions, field metadata, catalog parity, and global-service contract for DISC-01–05/DIAG-07.
- [x] `app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt` — all six decoded successes, documented typed failures, exact inputs, ordering, direct-UI exclusion, and infrastructure-error non-remapping for DIAG-01/02/06.
- [x] `app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt` — fixed-clock summary, time, status, error, and complete-result formatting for DIAG-04/05.
- [x] `app/src/androidTest/java/io/github/ole/todo/data/TodoDatabaseMigrationTest.kt` — schema 1→2 validation and existing Todo preservation for DIAG-03.
- [x] `app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt` — close/reopen durability, aggregate completeness, and newest-first ordering for DIAG-01–03.
- [x] `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` — navigation, History default/empty/status/details/copy, Contract cards/examples, and accessibility for DIAG-04/05/07.

These files were created and run by their owning tasks; the retained verification authority and source manifest map each completed requirement.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed API 36 metadata exposes exactly six global functions while the activity is closed | DISC-01–05 | Final installed platform inventory/lifecycle proof crosses local test boundaries; intended-Agent certification remains Phase 5 | Install debug APK, force-stop activity, inspect `adb shell cmd app_function` metadata, and execute one authorized shell call before reopening. |
| Human can scan History/Contract, distinguish statuses, inspect exact details, and copy an ID | DIAG-04/05/07 | Final visual hierarchy and clipboard interaction require device judgment | Invoke one success and typed failure, open Diagnostics, inspect rows/sheets, copy an ID, and compare a contract card with installed metadata. |

---

## Validation Sign-Off

- [x] All 12 planned tasks have exact `<automated>` verification commands.
- [x] Sampling continuity: no three consecutive tasks lack automated behavioral feedback.
- [x] Every missing test is owned by an explicit Wave 0 task before dependent production acceptance.
- [x] Threat references match the owning plan registers: audit T-04-04–08 and UI T-04-09–12.
- [x] No watch-mode flags or manual-only task gates.
- [x] Feedback latency target is at most 180 seconds.
- [x] Frontmatter is `status: passed` and `nyquist_compliant: true`; `wave_0_complete: true` records the later evidence reconciliation.

**Approval:** Reconciled after execution on 2026-07-23 from the closed retained-source manifest and exact-hash Phase 05.1 UAT.
