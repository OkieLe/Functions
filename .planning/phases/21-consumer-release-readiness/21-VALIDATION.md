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
| **Quick run command** | Run `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe`; Wave 0 then records the exact pinned-build ABI command in `21-WAVE-0.md`, followed by `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` |
| **Full suite command** | `./gradlew releaseReadinessCheck`, then `:agent-sdk-android:connectedDebugAndroidTest` when an API-36 device is available |
| **Estimated runtime** | ~2–5 minutes for local checks; device evidence varies |

---

## Sampling Rate

- **After every task commit:** Run the narrow affected Gradle task and `git diff --check`.
- **After every plan wave:** Run the exact ABI task recorded in `21-WAVE-0.md` plus `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest`.
- **Before `$gsd-verify-work`:** Run the full local aggregate; run API-36 connected tests only when an available device is recorded in the evidence matrix.
- **Max feedback latency:** 5 minutes for local feedback.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 21-00-01 | 00 | 1 | REL-01, REL-02 | T-21-00, T-21-01 | Actual ABI gate and generated-artifact-only compile/run route are proven before dependent work | isolated Gradle consumer probe | `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` | ❌ planned | ⬜ pending |
| 21-00-02 | 00 | 1 | REL-03, REL-04 | T-21-00 | Validation map tracks the proof dependency and truthful unrun evidence | planning contract | `rg -F '21-WAVE-0.md' 21-VALIDATION.md` | ✅ | ⬜ pending |
| 21-01-01 | 01 | 2 | REL-02 | T-21-01 | Minified artifacts load and complete a controlled public flow at API 36 | Robolectric integration | `:agent-sdk-host-fixture:testDebugUnitTest --tests '*ReleasedArtifactSmokeTest'` | ❌ planned | ⬜ pending |
| 21-01-02 | 01 | 2 | REL-02 | T-21-01 | Fixture rejects SDK project, internal, and test-support classpath leakage | repository/Gradle contract | `:agent-sdk-api:test --tests '*ApiBoundaryTest'` | ✅ / expanded in phase | ⬜ pending |
| 21-02-01 | 02 | 3 | REL-01 | T-21-03 | ABI and two-factory Android facade drift fail release checks | build/artifact contract | exact ABI task from `21-WAVE-0.md` plus `*AndroidSdkAbiTest` | ✅ / expanded in phase | ⬜ pending |
| 21-02-02 | 02 | 3 | REL-01 | T-21-04, T-21-05 | Outcome-code, no-replay, and diagnostics fail-open behavior stay covered | unit/Robolectric | `*AndroidInvocationNoRetryTest` and `*DurableDiagnosticsInvocationTest` | ✅ / expanded in phase | ⬜ pending |
| 21-03-01 | 03 | 4 | REL-03, REL-04 | T-21-06, T-21-07 | Discriminating repository-file documentation test rejects incomplete matrix or Explorer fit claims | document assertion | `:agent-sdk-host-fixture:testDebugUnitTest --tests '*ReleaseReadinessDocumentationTest'` | ❌ planned | ⬜ pending |
| 21-03-02 | 03 | 4 | REL-03, REL-04 | T-21-06, T-21-07 | Checked matrix and five-flow guide make the release record and aggregate green | aggregate/docs | `./gradlew releaseReadinessCheck` | ❌ planned | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Plan 21-00 records the actual Kotlin legacy ABI `check`/`update` task names and binds the aggregate to the discovered check task.
- [ ] Plan 21-00 proves the artifact-only fixture resolution route before Plan 21-01 implements it.
- [ ] `phase21IsolatedArtifactConsumerProbe` compiles and runs the checked-in independent consumer against only the generated API JAR and minified AAR, and `21-WAVE-0.md` records its PASS result.
- [ ] Plan 21-01 adds the API-36 released-artifact smoke-test harness and controlled public flow.
- [ ] Plan 21-03 starts with a discriminating structural test for the version-controlled reliability matrix and Explorer guide.
- [ ] Plans 21-00 and 21-03 keep unrun API-36 or privileged-AOSP rows visible rather than substituting Robolectric evidence.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| API-36 device/emulator runtime evidence | REL-02, REL-03 | Requires an available API-36 device/emulator and host-side adb access | Run the documented smoke task on API 36; record command, artifact identity, status, and result in the matrix. |
| Privileged-AOSP host dispatch | REL-03 | Requires an authorized product image and privileged host, intentionally deferred | Keep the affected matrix rows `unrun` with named prerequisite and owner; never present them as passed. |

---

## Validation Sign-Off

- [ ] All tasks have automated verification and every post-Wave-0 task depends on Plan 21-00.
- [ ] Sampling continuity: no three consecutive tasks without automated verification.
- [ ] Wave 0 has executed its ABI/classpath proof and the recorded commands replace planning assumptions.
- [ ] No watch-mode flags.
- [ ] Feedback latency is below 5 minutes for local evidence.
- [ ] `wave_0_complete: true` and `nyquist_compliant: true` are set in frontmatter only after every automated command is green.

**Approval:** pending
