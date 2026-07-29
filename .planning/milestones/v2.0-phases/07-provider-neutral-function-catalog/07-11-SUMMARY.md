---
phase: 07-provider-neutral-function-catalog
plan: "11"
subsystem: installed-discovery
tags: [catalog, stale-snapshot, refresh, adb, manual-verification]
requires:
  - phase: 07-provider-neutral-function-catalog
    provides: healthy installed catalog snapshot and silent-refresh evidence
provides:
  - separately recorded refresh-failure setup attempt and operator-reported stale-state checklist evidence
affects: [07-12-and-later-installed-verification]
tech-stack:
  added: []
  patterns: [separate approval records, installed-versus-local authority distinction]
key-files:
  created: [.planning/phases/07-provider-neutral-function-catalog/07-11-SUMMARY.md]
  modified: []
key-decisions:
  - "Do not claim an installed stale failure category when the approved permission-revocation setup could not be induced on this image."
  - "Treat the user's pass as operator-provided checklist evidence, not as an observed exact error category."
requirements-completed: [DISC-03, DISC-05]
coverage:
  - id: D1
    description: "Refresh-failure setup and stale-refresh evidence are recorded as separate approval boundaries."
    requirement: DISC-03
    verification:
      - kind: manual_procedural
        ref: "Operator-provided response pass to the stale-state checklist"
        status: pass
    human_judgment: true
    rationale: "Installed stale-state presentation and approval boundaries require operator observation; no local test can establish installed authority."
  - id: D2
    description: "Last-good rows, Stale marker, bounded remediation, and Retry checklist markers were reported for the failing Refresh probe."
    requirement: DISC-05
    verification:
      - kind: manual_procedural
        ref: "User reported pass against retained rows / Stale / remediation / Retry checklist"
        status: pass
    human_judgment: true
    rationale: "The evidence is explicitly operator-provided and does not include an independently captured installed artifact."
metrics:
  duration: "~10 min"
  completed: "2026-07-24"
status: complete
---

# Phase 07 Plan 11: Installed Stale-Snapshot Closeout Summary

**Permission-revocation setup was rejected as non-changeable on the target image; the user nevertheless reported `pass` against the separately approved stale-state checklist, while the exact installed failure category remains unobserved.**

## Task 1 — Separately approved refresh-failure setup

- **Approval/action:** Under explicit approval, attempted exactly one setup command:
  `adb -s emulator-5554 shell pm revoke --user 0 io.github.ole.funcexplorer android.permission.EXECUTE_APP_FUNCTIONS`.
- **Result:** Setup failed before any Refresh or stale-state control interaction. Android reported:
  `java.lang.SecurityException: Permission android.permission.EXECUTE_APP_FUNCTIONS requested by package io.github.ole.funcexplorer is not a changeable permission type`
  (with the accompanying full ADB stack trace).
- **Boundary:** No automatic device retry, alternate setup, permission substitution, or further device interaction was performed. The planned stale failure could not be induced by this permission command on this image.
- **Authority:** This is an installed setup-attempt result, but it is not evidence of an installed Refresh failure category.

## Task 2 — Separately approved failing-Refresh observation

- **Manual evidence:** After receiving the stale-state verification instructions, the user replied `pass`.
- **Interpretation:** This is operator-provided manual evidence that the checklist matched. The report is explicitly against these expected markers: retained last-good rows remained browsable; an explicit `Stale` category/marker was present; bounded remediation was shown; `Retry` was present; the result was not an empty/no-match replacement; and no replacement snapshot superseded the retained rows.
- **Important limitation:** The user response does not establish or name an exact observed error category. This summary therefore does not claim one.
- **Approval separation:** The setup attempt and the reported stale-state observation are recorded as distinct approvals/evidence records. Retry was observed as present but was not activated, and no restoration action was performed under this plan.
- **Installed authority:** The stale-state checklist evidence is operator-provided for the installed flow. It must not be conflated with local automated tests.

## Local automated verification (non-installed authority)

`JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest' --tests '*CatalogScreenTest'` — **BUILD SUCCESSFUL**. These tests verify the modeled stale retention and UI semantics locally; they do not prove the failed installed Refresh or its exact platform category.

## Deviations and limitations

1. **Planned failure setup could not be induced:** `pm revoke` rejected `EXECUTE_APP_FUNCTIONS` as a non-changeable permission type on `emulator-5554`; no alternate setup was attempted.
2. **Manual evidence is checklist-level:** The only installed stale-state result available for closeout is the user-provided `pass`; no exact error category is inferred and no additional device evidence is claimed.

## Known Stubs

None.

## Threat Flags

None beyond the explicitly approved external-failure-setup → installed-Refresh boundary.

## Self-Check: PASSED

- Summary records the exact setup command and SecurityException, the absence of retries/alternate setup, and the separate operator-provided `pass` evidence.
- Retained rows, explicit Stale, remediation, Retry, non-empty/no-match, and no-replacement checklist markers are stated as expected/reporting markers, without inventing an exact observed category.
- Local test success is clearly distinguished from installed authority.
- Plan 07-12 was not started.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-24*
