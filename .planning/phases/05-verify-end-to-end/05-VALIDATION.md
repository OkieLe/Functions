---
phase: 05
slug: verify-end-to-end
status: complete
nyquist_compliant: true
wave_0_complete: true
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
| **Quick run command** | `JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest` (API 36 Robolectric requires Java 21) |
| **Full suite command** | `scripts/verify-installed-phase5.sh` (internally runs unit, connected, assemble, fresh install, and installed assertions exactly once for final evidence) |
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
| 05-01-01 | 01 | 1 | VERI-07–08 | T-05-01 | Canonical artifacts name authorized adb proof and preserve external-Agent UAT as deferred | source assertions | `rg -n "authorized.*adb|VERI-07|VERI-08|defer" .planning/PROJECT.md .planning/REQUIREMENTS.md .planning/ROADMAP.md .planning/STATE.md` | ✅ reconciled docs | ✅ green |
| 05-01-02 | 01 | 1 | VERI-01–03, VERI-07–08 | T-05-02 | Existing focused coverage is mapped exactly without false completeness claims | audit + unit + compile | `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin` | ✅ tests and matrix | ✅ green |
| 05-02-01 | 02 | 2 | VERI-04–07 | T-05-04, T-05-05, T-05-07 | Exact API/device/function inventory, fixed fixtures, no dynamic evaluation, typed failures preserve state | shell syntax + structural checks | `bash -n scripts/verify-installed-phase5.sh` | ✅ verifier | ✅ green |
| 05-02-02 | 02 | 2 | VERI-04–07 | T-05-04–T-05-09 | The final fresh-install evidence sequence runs without an intra-run retry; the report preserves the earlier development-attempt caveat | installed E2E + report inspection | `test -f .planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md &amp;&amp; rg -n "Final status|PASS WITH EXECUTION-HISTORY CAVEAT" .planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` | ✅ normalized report | ✅ green |
| 05-03-01 | 03 | 3 | VERI-07–08 | T-05-10–T-05-12 | Canonical pending UAT separates human judgment from the non-interactive verifier | artifact structure | `test -f .planning/phases/05-verify-end-to-end/05-UAT.md &amp;&amp; rg -n "pending|Diagnostics|stable ID" .planning/phases/05-verify-end-to-end/05-UAT.md` | ✅ pending UAT contract | ✅ green |
| 05-04-01 | 04 | 4 | VERI-07–08 | T-05-13–T-05-15 | Executor drove adb; human recorded five explicit visual PASS results and external-Agent proof stays deferred | blocking human checkpoint + artifact inspection | `rg -n "status: complete|result: pass" .planning/phases/05-verify-end-to-end/05-UAT.md` after all five human passes | ✅ completed UAT | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [x] `scripts/verify-installed-phase5.sh` — installed API 36 proof for VERI-04–07 under the approved `adb` boundary.
- [x] `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` — exact VERI-01–08 traceability.
- [x] `.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` — normalized evidence from the passing final fresh-install sequence, including its execution-history caveat.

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

- [x] All six planned tasks/checkpoints have `<automated>` verification or an explicit human-judgment checkpoint.
- [x] Sampling continuity: no three consecutive tasks lack automated verification.
- [x] Wave 0 produces the verifier, matrix, and report artifacts.
- [x] No watch-mode flags are used.
- [x] Feedback latency remained below 10 minutes for the complete gate (final user-observed Gradle build: 45 seconds; report window: 59 seconds).
- [x] The final fresh-install App Function assertion sequence completed without an intra-run retry; `05-INSTALLED-REPORT.md` preserves the earlier development-attempt caveat.
- [x] `nyquist_compliant: true` reflects complete task coverage and `wave_0_complete: true` reflects the created verifier, matrix, and report.
- [x] All five Plan 05-04 human-visible checkpoints passed using stable ID `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2`; Diagnostics showed exactly the six newest successful lifecycle records in reverse order.

**Approval:** Plan 05-02 runtime gates passed with the documented execution-history caveat. Plan 05-04 completed the canonical five-observation UAT with five explicit human PASS results. VERI-07 and VERI-08 are complete at the approved authorized-adb boundary; intended external-Agent UAT remains deferred.
