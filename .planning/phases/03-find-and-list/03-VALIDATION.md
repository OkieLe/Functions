---
phase: 03
slug: find-and-list
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-21
---

# Phase 03 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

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
| 03-01-01 | 01 | 1 | QURY-01, QURY-03, QURY-04 | T-03-01 | Bound Room query and strict parsed date prevent query manipulation | Robolectric repository | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*'` | ❌ W0 | ⬜ pending |
| 03-01-02 | 01 | 1 | QURY-05, QURY-06, QURY-08 | T-03-02 | Literal ICU-folded matching; blank input never reaches DAO | unit + Robolectric | `./gradlew :app:testDebugUnitTest --tests '*TodoSearchTextTest*' --tests '*TodoQueryRepositoryTest*'` | ❌ W0 | ⬜ pending |
| 03-01-03 | 01 | 1 | QURY-07, QURY-09 | — | Deterministic order and non-null empty results | Robolectric repository | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*'` | ❌ W0 | ⬜ pending |
| 03-02-01 | 02 | 2 | QURY-01–QURY-09 | T-03-03 | Typed transport, metadata, safe validation errors, no raw-input feedback | generated dispatch | `./gradlew :app:testDebugUnitTest --tests '*QueryTodoAppFunctionTest*'` | ❌ W0 | ⬜ pending |
| 03-02-02 | 02 | 2 | D-13–D-16 | T-03-04 | Sequential replay-0 feedback excludes query inputs | reactive unit | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryReactiveTest*'` | ❌ W0 | ⬜ pending |
| 03-02-03 | 02 | 2 | D-13–D-16 | T-03-04 | Accessible live snackbar without row highlighting, expansion, or replay | Compose instrumentation | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ⚠️ extend | ⬜ pending |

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

- [ ] `app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt` — Unicode, canonical, accent, locale, literal-character, and whitespace matrix.
- [ ] `app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt` — real Room deadline/search semantics, empty results, and ordering.
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt` — metadata, nested list decoding, full snapshots, empty wrapper, and typed errors.
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt` — success/failure values, sequential delivery, sanitized content, and replay zero.
- [ ] Extend `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — accessible query feedback with no row effects or recreation replay.
- [ ] Extend its `FakeTodoDao` for new DAO methods so instrumentation tests compile.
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

**Approval:** pending
