---
phase: 03
slug: find-and-list
status: passed
nyquist_compliant: true
wave_0_complete: true
created: 2026-07-21
---

# Phase 03 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Post-execution reconciliation — 2026-07-23

This status update is a later reconciliation, not a backdated execution record. Every changed task, Wave 0, and sign-off target is individually mapped by target ID in `../05.1-address-milestone-audit-tech-debt/05.1-VALIDATION-SOURCES.md` to an inspected Phase 3 summary or `03-VERIFICATION.md`. Rows marked there as requiring qualitative UAT are additionally supported by the exact-hash fixed-build observations in `../05.1-address-milestone-audit-tech-debt/05.1-UAT.md`; those observations do not establish intended external-Agent execution or real TalkBack behavior.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, Robolectric 4.16.1 (SDK 36), Compose UI Test 1.11.4 |
| **Config file** | `app/build.gradle.kts`; Robolectric SDK annotations on test classes |
| **Quick run command** | `./gradlew :app:testDebugUnitTest --tests '*TodoQuery*' --tests '*QueryTodoAppFunctionTest*'` |
| **Full suite command** | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |
| **Estimated runtime** | Targeted tests under 30 seconds; connected suite device-dependent |

---

## Sampling Rate

- **After every task commit:** Run the task's targeted test class command from the map below.
- **After every plan wave:** Run `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`.
- **Before `$gsd-verify-work`:** Run `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug`; the full suite must be green.
- **Max feedback latency:** 30 seconds for targeted host tests; connected UI checks run at the phase gate.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 03-01-01 | 01 | 1 | QURY-01–QURY-04, QURY-09; D-09–D-17, D-19–D-20 | T-03-01, T-03-03, T-03-04 | RED proof covers bound deadline selection, typed full/empty results, sanitized sequential replay-zero feedback, and row-neutral UI behavior | repository + generated dispatch + reactive unit | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*' --tests '*TodoQueryReactiveTest*'` | ✅ retained | ✅ green |
| 03-01-02 | 01 | 1 | QURY-01–QURY-04, QURY-09; D-09–D-17, D-19–D-20 | T-03-01, T-03-03 | Strict date parsing precedes a fixed bound Room read; generated transport returns full ordered snapshots without exposing raw input | repository + generated dispatch | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*'` | ✅ retained | ✅ green |
| 03-01-03 | 01 | 1 | D-13–D-16 | T-03-03, T-03-04 | Accessible input-free deadline feedback is sequential, replay zero, and cannot highlight, expand, scroll, or mutate rows | reactive unit + Compose instrumentation | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryReactiveTest*' && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ✅ retained | ✅ green |
| 03-02-01 | 02 | 2 | QURY-05–QURY-09; D-01–D-16, D-18–D-20 | T-03-02, T-03-03, T-03-06 | RED proof covers literal ICU search, blank-before-read validation, full typed results, sanitized events, and row-neutral UI behavior | domain + repository + generated dispatch + reactive unit | `./gradlew :app:testDebugUnitTest --tests '*TodoSearchTextTest*' --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*' --tests '*TodoQueryReactiveTest*'` | ✅ retained | ✅ green |
| 03-02-02 | 02 | 2 | QURY-05–QURY-09; D-01–D-16, D-18–D-20 | T-03-02, T-03-03, T-03-05, T-03-06 | Fixed ordered candidate reads plus `CaseMap.fold().apply` literal matching keep search locale-independent, injection-resistant, typed, sanitized, and non-replaying | domain + repository + generated dispatch + reactive unit + Compose instrumentation | `./gradlew :app:testDebugUnitTest --tests '*TodoSearchTextTest*' --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*' --tests '*TodoQueryReactiveTest*' && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ✅ retained | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Required Search Test Matrix

- ASCII and non-ASCII case pairs, including `TODO`/`todo`, `Ä`/`ä`, and full-fold expansion `Straße`/`STRASSE`.
- Precomposed and decomposed canonical equivalence in both directions (`é` and `e\u0301`).
- Accent sensitivity: `cafe` must not match `café`.
- Locale independence under at least English and Turkish default locales, restoring global locale in `finally`.
- Literal `%`, `_`, and backslash, plus preserved repeated internal spaces, tab, and newline.
- Pending and completed search inclusion, empty results, duplicate descriptions, same-date ID tie-breaks, and different-date ordering.
- Strict exclusive deadline behavior, including an item exactly on the boundary and completed items before it.

---

## Wave 0 Requirements

- [x] `app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt` — Unicode, canonical, accent, locale, literal-character, and whitespace matrix.
- [x] `app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt` — real Room deadline/search semantics, empty results, and ordering.
- [x] `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt` — metadata, nested list decoding, full snapshots, empty wrapper, and typed errors.
- [x] `app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt` — success/failure values, sequential delivery, sanitized content, and replay zero.
- [x] Extend `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — accessible query feedback with no row effects or recreation replay.
- [x] Extend its `FakeTodoDao` for new DAO methods so instrumentation tests compile.
- Framework install: none; current dependencies cover the phase.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed Agent invocation displays transient query feedback | D-13–D-16 | Final platform-to-UI behavior crosses installed App Functions and human perception | With UI open, invoke each installed query; confirm function/count or actionable invalid-input feedback, no input echo, no row effect, and no replay after reopening. |

---

## Validation Sign-Off

- [x] All planned capability groups have targeted automated verification or Wave 0 dependencies.
- [x] Sampling continuity: no three consecutive implementation tasks lack automated verification.
- [x] Wave 0 covers every currently missing test reference.
- [x] Commands use one-shot test tasks and no watch-mode flags.
- [x] Targeted host-test feedback is designed for under 30 seconds.
- [x] `nyquist_compliant: true` is set in frontmatter.

**Approval:** Reconciled after execution on 2026-07-23 from the closed retained-source manifest and exact-hash Phase 05.1 UAT.
