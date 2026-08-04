---
phase: 19-exact-invocation-reliability
plan: 00
subsystem: android-runtime-evidence
tags: [android-api-37, app-functions, exact-invocation]
requires:
  - phase: 18-public-contract-reset
    provides: staged prepared-invocation contract and private Android exact-recheck seam
provides:
  - observed API-37 state-surface availability and no-token conclusion
  - stable-field-only private fingerprint rule for Plan 19-02
affects: [19-02, AndroidInvocationCoordinator, exact fingerprint]
tech-stack:
  added: []
  patterns: ["Probe the resolved platform artifact before using private exactness evidence."]
key-files:
  created:
    - .planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md
  modified: []
key-decisions:
  - "API-37 exposes current enabled state but no reliable per-function revision/version token."
  - "Use the D-17 stable-field-only fingerprint branch; never invent a platform token."
patterns-established:
  - "Platform state remains Android-internal and only validates an already selected target."
requirements-completed: []
coverage:
  - id: D1
    description: "API-37 exact-evidence probe record"
    requirement: RUN-01
    verification:
      - kind: other
        ref: "./gradlew :agent-sdk-android:compileDebugUnitTestKotlin"
        status: unknown
    human_judgment: true
    rationale: "The executor sandbox denied Gradle's shared cache/native library, so the required compile remains unrun."
duration: 0min
completed: 2026-08-03
status: blocked
---

# Phase 19 Plan 00: API-37 Probe Summary

**Observed API-37 current enabled-state surface with no per-function revision token, selecting the private stable-field-only fingerprint branch.**

## Performance

- **Tasks:** 0/1 completed
- **Files modified:** 1

## Accomplishments

- Inspected the project-resolved `android-37.0/android.jar` and recorded `getAppFunctionStates` / `AppFunctionState.isEnabled()` semantics.
- Recorded that neither `AppFunctionState` nor `AppFunctionMetadata` exposes a usable revision, version, timestamp, or opaque change token.
- Specified the D-17 stable-field-only private fingerprint branch for Plan 19-02.

## Task Commits

No task commit was created: the executor sandbox denied creation of `.git/index.lock`.

## Files Created/Modified

- `.planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md` - Resolved API-37 evidence and required fingerprint branch.

## Decisions Made

- Treat the API-37 state API as an internal current-enabled-state witness only.
- Do not introduce or expose a guessed platform version token.

## Deviations from Plan

None in scope. The API conclusion follows the planned resolved-artifact inspection.

## Issues Encountered

- `./gradlew :agent-sdk-android:compileDebugUnitTestKotlin` could not start in this executor sandbox: access to Gradle's shared wrapper-cache lock was denied, and direct Gradle startup could not load `libnative-platform.dylib`.
- Git could not create `.git/index.lock`, including after the available escalation path, so the required atomic commit could not be made.

## Known Stubs

None.

## Next Phase Readiness

Plan 19-02 has its required deterministic fingerprint decision. Before this plan can be marked complete, rerun the recorded Gradle compile in the normal project environment and commit the probe and this summary.

## Self-Check: FAILED

- Missing required task commit because the environment blocked `.git/index.lock` creation.
- Required Gradle compile is unrun due to the sandbox's shared-cache/native-library restriction.

---

*Phase: 19-exact-invocation-reliability*
*Status: blocked*
