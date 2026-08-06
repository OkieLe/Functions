---
phase: 26
slug: release-privileged-acceptance
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-06
---

# Phase 26 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit + Robolectric API 36; shell refusal-contract tests |
| **Config file** | Module Gradle scripts; no separate test config |
| **Quick run command** | `./scripts/test-phase6-validators.sh` |
| **Full suite command** | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` |
| **Estimated runtime** | ~120 seconds, excluding qualified AOSP acceptance |

---

## Sampling Rate

- **After every task commit:** Run `./scripts/test-phase6-validators.sh` plus the affected module test.
- **After every plan wave:** Run `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest`.
- **Before `$gsd-verify-work`:** Full suite must be green and the qualified AOSP acceptance report must pass, or a D-12 blocked record must state why it cannot run.
- **Max feedback latency:** 120 seconds for local feedback; authorized AOSP execution is a manual environment gate.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 26-01-01 | 01 | 1 | REL-01 | T-26-01 | Staged-only artifact fixture has no source/internal SDK dependency | Robolectric/integration | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe` | ⚠️ extend fixture | ⬜ pending |
| 26-02-01 | 02 | 2 | AOSP-01 | T-26-02 | Generic privileged configuration rejects broad visibility and stale/tracked generated APKs | shell/refusal | `./scripts/validate-phase6-aosp-bundle.sh && ./scripts/test-phase6-validators.sh` | ✅ migrate semantics | ⬜ pending |
| 26-03-01 | 03 | 3 | AOSP-02 | T-26-03 | Exactly one reviewed Todo search, privacy-safe correlation, and reopen history are mandatory | machine + manual UAT | evolved `scripts/verify-installed-phase6.sh` | ⚠️ extend script/tests | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Extend the binary-only fixture with a provider-neutral public staged-workflow happy path for REL-01.
- [ ] Add refusal fixtures for Todo metadata/preflight, missing history, mismatched correlation, count other than one, and accidental second dispatch.
- [ ] Migrate documentation/readiness assertions from smoke-only privileged proof to mandatory Todo acceptance or D-12 blocked evidence.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Authorized AOSP Todo journey | AOSP-02 | Requires an authorized Android 16+/AOSP image and human confirmation/review | Run the evolved installed verifier with the qualified image and review evidence. Confirm exact Todo package, one `searchTodos` approval, visible Todo row, then relaunch Explorer and match SDK correlation history. |
| Blocked-environment evidence | AOSP-02 | An unavailable privileged image cannot be simulated honestly | Run preflight; preserve failed stage/message, available identity, source/artifact hashes, command, and concrete rerun prerequisite in a separate blocked record. |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verification or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all missing references
- [ ] No watch-mode flags
- [ ] Feedback latency < 120 seconds for local feedback
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
