---
phase: 1
slug: create-and-see
status: passed
nyquist_compliant: true
wave_0_complete: true
created: 2026-07-20
updated: 2026-07-23
---

# Phase 1 — Validation Strategy

> The plan set is structurally Nyquist-compliant. The dated reconciliation below records later execution evidence without changing the original planning chronology.

## Post-execution reconciliation — 2026-07-23

This status update is a later reconciliation, not a backdated execution record. Every changed task, Wave 0, and sign-off target is individually mapped by target ID in `../05.1-address-milestone-audit-tech-debt/05.1-VALIDATION-SOURCES.md` to an inspected Phase 1 summary or `01-VERIFICATION.md`. Rows marked there as requiring qualitative UAT are additionally supported by the exact-hash fixed-build observations in `../05.1-address-milestone-audit-tech-debt/05.1-UAT.md`; those observations do not establish intended external-Agent execution or real TalkBack behavior.

## Test Infrastructure

| Property | Value |
|---|---|
| Framework | JUnit 4, coroutine test, Robolectric/AppFunctionTestRule, AndroidX Test/Room, Compose UI Test |
| Wave 0 owner | 01-01 establishes Gradle/JDK/app test source sets; later plans create only their named tests |
| Quick command | `./gradlew :app:testDebugUnitTest` |
| Full command | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |
| Installed gate | 01-05 on one authorized API 36 target |

## Sampling Rate

- After each task, run its focused command plus `:app:assembleDebug` when the focused command does not already build.
- After each plan, run every test class created or modified by that plan.
- At 01-05, block on installed metadata, activity-closed create, reopen correlation, reboot, boot completion, and second reopen.
- Before verification, run the full local/connected suite and review `01-INSTALLED-UAT.md`.

## Per-Task Verification Map

| Task ID | Wave | Requirements/Decisions | Automated check or Wave 0 dependency | Execution |
|---|---:|---|---|---|
| 01-01-01 | 1 | toolchain research disposition | JDK 17 assertion plus complete Gradle 9.5 wrapper artifact/version checks | ✅ green |
| 01-01-02 | 1 | UI-02 preparation; D-01–D-02 | JDK 17 and Gradle 9.5 assertions plus `./gradlew :app:assembleDebug` real-project build | ✅ green |
| 01-02-01 | 2 | TODO-05 | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.domain.TodoDateTest` | ✅ green |
| 01-02-02 | 2 | TODO-01–TODO-05, UI-01; D-16/D-17 | `./gradlew :app:assembleDebug` | ✅ green |
| 01-02-03 | 2 | TODO-01–TODO-05, UI-01 | `adb devices && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoPersistenceTest` | ✅ green |
| 01-03-01 | 3 | TODO-03, UI-02; D-03–D-04 | `./gradlew :app:assembleDebug` | ✅ green |
| 01-03-02 | 3 | UI-02; D-05–D-08, D-18 | `./gradlew :app:assembleDebug` | ✅ green |
| 01-03-03 | 3 | TODO-03, UI-02; D-17/D-20 | `adb devices && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoWalkingSkeletonTest` | ✅ green |
| 01-04-01 | 4 | FUNC-01; D-19 | `./gradlew :app:compileDebugKotlin` after annotated provider/result source exists | ✅ green |
| 01-04-02 | 4 | FUNC-01, FUNC-02; D-20 | Exact generated `TodoAppFunctionService.kt`/`todo_app_functions.xml`/merged-manifest assertions, then `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.appfunctions.CreateTodoAppFunctionTest` | ✅ green |
| 01-05-01 | 5 | TODO-03, FUNC-01; D-19/D-20 | `bash -n scripts/verify-installed-phase1.sh` plus evidence-template field assertion | ✅ green |
| 01-05-02 | 5 | TODO-03, FUNC-01; D-19/D-20 | Independent PASS assertions; non-placeholder UUID and returned details; exact ID/description/dueDate/completed equality after first reopen and reboot | ✅ green |
| 01-06-01 | 6 | UI-01, UI-02; D-09–D-11, D-13–D-16 | `./gradlew :app:compileDebugAndroidTestKotlin`; behavioral run follows implementation in the same plan | ✅ green |
| 01-06-02 | 6 | UI-01, UI-02; D-09–D-16 | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoScreenTest` | ✅ green |
| 01-06-03 | 6 | D-04 and UI contract | `TodoScreenTest` plus `:app:assembleDebug` | ✅ green |
| 01-07-01 | 7 | UI-07; D-12 | `./gradlew :app:compileDebugUnitTestKotlin`; behavioral run follows implementation in the same plan | ✅ green |
| 01-07-02 | 7 | UI-07; D-12 | Focused reactive class plus full unit/connected/build suite | ✅ green |

*Status legend: ⬜ pending · ✅ green · ❌ failed · ⚠ flaky.*

## Wave 0 Dependencies

- [x] Official JDK 17 selected and recorded.
- [x] Gradle 9.5 wrapper and root/app build files resolve.
- [x] API 36 SDK and Android test runner are available.
- [x] One API 36 emulator/device is available before the first connected task.
- [x] App Functions alpha10/Room/Compose test dependencies resolve before their named tests are created.

These are owned by Plan 01-01 or explicit device preflights. Test files are not falsely claimed to exist before their owning tasks execute.

## Installed API 36 Blocking Proof

Plan 01-05 must record:

1. supported API level, authorized serial, fingerprint, and `sys.boot_completed=1`;
2. successful `app_function` shell-service preflight and generated metadata listing;
3. activity-closed `createTodo` input and returned stable ID/details;
4. matching row/details after reopening Todo - AI;
5. `adb reboot`, wait-for-device, boot-completion wait, and matching row/details after the second reopen.

The intended external Agent's privilege is an environment precondition outside this provider repository. Phase 1 uses shell/harness proof; real Agent E2E remains Phase 5.

## Manual Verifications

| Behavior | Why human review remains useful |
|---|---|
| Installed service registration and background execution | Local AppFunctionTestRule cannot prove real platform registration. |
| Reboot/reopen persistence | Requires a real target lifecycle and visible correlation. |
| Transient Agent tonal highlight | Timing, placement, and animation-scale behavior benefit from observation after automated state tests. |
| Landscape, large font, keyboard, TalkBack, light/dark | Compose assertions cover semantics/layout constraints; final presentation still needs end-of-phase observation. |

## Validation Sign-Off

- [x] Every actual plan task maps to a focused automated check or explicit Wave 0 dependency.
- [x] No bare-negation expected-red command can accept an infrastructure failure.
- [x] No three consecutive tasks lack automated verification.
- [x] All referenced test/evidence files have one owning task.
- [x] Installed activity-closed and device-reboot proof is blocking.
- [x] `nyquist_compliant: true` reflects structural planning compliance.
- [x] Wave 0 has executed successfully.
- [x] All task checks are green.
- [x] Installed API 36 evidence is approved.

**Approval:** Reconciled after execution on 2026-07-23 from the closed retained-source manifest and exact-hash Phase 05.1 UAT.
