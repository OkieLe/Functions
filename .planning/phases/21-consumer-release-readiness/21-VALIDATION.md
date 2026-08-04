---
phase: 21
slug: consumer-release-readiness
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-04
---

# Phase 21 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, Robolectric 4.16.1, AndroidX tests, and Kotlin ABI validation |
| **Config file** | `agent-sdk-api/build.gradle.kts`, `agent-sdk-android/build.gradle.kts`, `agent-sdk-host-fixture/build.gradle.kts` |
| **Quick run command** | `./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` (confirm exact ABI task names in Wave 0) |
| **Full suite command** | API compatibility checks, Android/fixture unit tests, then `:agent-sdk-android:connectedDebugAndroidTest` when an API-36 device is available |
| **Estimated runtime** | ~2–5 minutes for local checks; device evidence varies |

---

## Sampling Rate

- **After every task commit:** Run the narrow affected Gradle task and `git diff --check`.
- **After every plan wave:** Run `./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest`.
- **Before `$gsd-verify-work`:** Run the full local aggregate; run API-36 connected tests only when an available device is recorded in the evidence matrix.
- **Max feedback latency:** 5 minutes for local feedback.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 21-01-01 | 01 | 1 | REL-01 | T-21-01 | Published API and Android facade changes fail release checks | build contract | ABI/facade check tasks selected in Wave 0 | ✅ / ❌ aggregate gap | ⬜ pending |
| 21-01-02 | 01 | 1 | REL-02 | T-21-01 | Fixture has no SDK project/internal/test-support classpath | Gradle contract | clean artifact-consumer verification task | ❌ Wave 0 | ⬜ pending |
| 21-02-01 | 02 | 2 | REL-02 | T-21-02 | Minified artifacts load and complete a controlled public flow at API 36 | Robolectric integration | artifact fixture smoke test | ❌ Wave 0 | ⬜ pending |
| 21-02-02 | 02 | 2 | REL-01 | T-21-03 | One-shot, no-replay, outcome-code, and diagnostics fail-open behavior stay covered | unit/Robolectric | focused SDK contract tests | ✅ / expanded in phase | ⬜ pending |
| 21-03-01 | 03 | 3 | REL-03 | T-21-04 | Matrix distinguishes passed, unrun, N/A, and blocked evidence truthfully | document assertion | release-matrix structural check | ❌ Wave 0 | ⬜ pending |
| 21-03-02 | 03 | 3 | REL-04 | T-21-05 | Guide maps all five Explorer flows without adding Explorer dependency | fixture/docs | public fixture scenario task + documentation check | ❌ Wave 0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Confirm Kotlin legacy ABI `check`/`update` task names with `./gradlew :agent-sdk-api:tasks --all` and bind the aggregate to the actual task.
- [ ] Establish artifact-only fixture Gradle configurations, classpath, and import/dependency guard.
- [ ] Add the API-36 released-artifact smoke-test harness and its controlled public flow.
- [ ] Add a structural check for the version-controlled reliability matrix.
- [ ] Keep unrun API-36 or privileged-AOSP rows visible rather than substituting Robolectric evidence.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| API-36 device/emulator runtime evidence | REL-02, REL-03 | Requires an available API-36 device/emulator and host-side adb access | Run the documented smoke task on API 36; record command, artifact identity, status, and result in the matrix. |
| Privileged-AOSP host dispatch | REL-03 | Requires an authorized product image and privileged host, intentionally deferred | Keep the affected matrix rows `unrun` with named prerequisite and owner; never present them as passed. |

---

## Validation Sign-Off

- [ ] All tasks have automated verification or Wave 0 dependencies.
- [ ] Sampling continuity: no three consecutive tasks without automated verification.
- [ ] Wave 0 covers all missing fixture, aggregate, and matrix checks.
- [ ] No watch-mode flags.
- [ ] Feedback latency is below 5 minutes for local evidence.
- [ ] `nyquist_compliant: true` set in frontmatter.

**Approval:** pending
