---
phase: 05
slug: verify-end-to-end
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-07-22
---

# Phase 05 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric/App Functions testing, AndroidX Test/Room, Compose UI Test, and installed `adb` verifier |
| **Config file** | `app/build.gradle.kts`, `gradle/libs.versions.toml`, and KSP configuration |
| **Quick run command** | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest` |
| **Full suite command** | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug`, followed by `scripts/verify-installed-phase5.sh` |
| **Estimated runtime** | ~5–10 minutes including emulator execution |

---

## Sampling Rate

- **After every task commit:** Run the narrow relevant test class, `:app:testDebugUnitTest`, or `bash -n scripts/verify-installed-phase5.sh` for shell-only edits.
- **After every plan wave:** Run `:app:testDebugUnitTest`; include `:app:connectedDebugAndroidTest` after Android/UI test changes.
- **Before `$gsd-verify-work`:** One unretried full local + connected + build + fresh-install + installed-verifier run must be green.
- **Max feedback latency:** 10 minutes for the complete device gate; under 2 minutes for task-local checks.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 05-01-01 | 01 | 1 | VERI-01–03 | — | Existing focused coverage is mapped without false completeness claims | audit + unit + connected | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest` | ✅ tests / ❌ matrix | ⬜ pending |
| 05-01-02 | 01 | 1 | VERI-07–08 | — | Project artifacts identify `adb` as approved caller and preserve external-Agent UAT as deferred | source assertions | `rg -n "VERI-07|VERI-08|external Agent|adb" .planning` | ✅ context / ❌ reconciled docs | ⬜ pending |
| 05-02-01 | 02 | 2 | VERI-04–06 | V4/V5/V7 | Exact API/device/function inventory; fixed fixtures; no `eval`; typed failures preserve state | shell syntax + parser tests | `bash -n scripts/verify-installed-phase5.sh` | ❌ W0 | ⬜ pending |
| 05-02-02 | 02 | 2 | VERI-04–07 | V4/V5/V7 | Every installed call force-stops first and emits only normalized asserted evidence | installed E2E | `scripts/verify-installed-phase5.sh` | ❌ W0 | ⬜ pending |
| 05-03-01 | 03 | 3 | VERI-08 | — | Human observations are separate from non-interactive automation | manual UAT | `$gsd-verify-work 5` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `scripts/verify-installed-phase5.sh` — installed API 36 proof for VERI-04–07 under the approved `adb` boundary.
- [ ] `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` — exact VERI-01–08 traceability.
- [ ] `.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` — normalized evidence from one clean run.

No new test framework or shared fixture library is required.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Create mutation is visible | VERI-08 | Final installed human-visible proof | After installed `createTodo`, open Todo UI and confirm exact description, date, pending state, and stable ID. |
| Reschedule mutation is visible | VERI-08 | Final installed human-visible proof | After `changeTodoDueDate`, reopen and confirm the same stable ID has the new due date. |
| Completion mutation is visible | VERI-08 | Final installed human-visible proof | After `completeTodo`, reopen and confirm the same Todo is in Completed. |
| Deletion mutation is visible | VERI-08 | Final installed human-visible proof | After `deleteTodo`, reopen and confirm that stable ID is absent. |
| Six-call Diagnostics history is complete | VERI-08 | Requires human inspection of installed Diagnostics UI | Open Diagnostics after the chain and confirm the six newest calls, exact reverse chronology, inputs, results, timestamps, and stable-ID continuity. |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verification or explicit manual-only justification.
- [ ] Sampling continuity: no three consecutive tasks without automated verification.
- [ ] Wave 0 produces the verifier, matrix, and report artifacts.
- [ ] No watch-mode flags are used.
- [ ] Feedback latency remains below 10 minutes for the complete gate.
- [ ] One clean full run completes without retry.
- [ ] `nyquist_compliant: true` and `wave_0_complete: true` are set after plans and Wave 0 are finalized.

**Approval:** pending
