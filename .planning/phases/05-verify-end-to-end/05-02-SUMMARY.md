---
phase: 05-verify-end-to-end
plan: "02"
subsystem: testing
tags: [android-app-functions, adb, installed-verification, shell, api-36]

requires:
  - phase: 05-verify-end-to-end
    plan: "01"
    provides: Approved authorized-adb boundary and exact VERI-01 through VERI-08 proof matrix
provides:
  - Strict non-interactive API 36 verifier for the exact six-function installed contract
  - Normalized installed evidence for inventory, cold-start lifecycle, typed failures, state preservation, and contract edges
  - Truthful execution-history caveat and explicit deferred external-Agent boundary
affects: [05-03-uat-contract, 05-04-human-uat, milestone-verification]

tech-stack:
  added: []
  patterns:
    - One force-stop invocation choke point for all installed success and typed-failure calls
    - Python standard-library parsing for exact metadata, result, query, and shell-error assertions
    - Atomic normalized report publication only after the final fresh-install sequence passes

key-files:
  created:
    - scripts/verify-installed-phase5.sh
    - .planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md
  modified:
    - .planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md
    - .planning/phases/05-verify-end-to-end/05-VALIDATION.md

key-decisions:
  - "Treat a nonzero installed shell exit as an expected typed-failure transport only when its exact documented category or platform code is present."
  - "Verify fresh installation by checking package absence after uninstall rather than depending on device-specific uninstall prose."
  - "Preserve the earlier development-attempt disclosure while treating the subsequent fresh-install sequence as the normalized installed evidence run."

patterns-established:
  - "Installed evidence separation: normalized authorized-adb proof may pass with an explicit execution-history caveat while external-Agent and human visual proof remain open."
  - "Failure preservation: every invalid call is bracketed by canonical full-state searches and exact before/after equality."

requirements-completed: [VERI-04, VERI-05, VERI-06, VERI-07]

coverage:
  - id: D1
    description: The checked-in verifier fail-closes on target/build/inventory mismatches and routes every installed call through one force-stop helper.
    requirement: VERI-06
    verification:
      - kind: other
        ref: 'bash -n scripts/verify-installed-phase5.sh and structural source assertions from Task 1'
        status: pass
    human_judgment: false
  - id: D2
    description: The final fresh-install API 36 sequence proved exact inventory, stable-ID lifecycle, eight typed failures with state preservation, and six contract edges.
    requirement: VERI-05
    verification:
      - kind: e2e
        ref: '.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md — PASS WITH EXECUTION-HISTORY CAVEAT'
        status: pass
    human_judgment: false

duration: 31min
completed: 2026-07-22
status: complete
---

# Phase 5 Plan 2: Installed Six-Function Verification Summary

**A strict API 36 verifier now proves the exact installed six-function inventory, cold-start stable-ID lifecycle, typed failures, state preservation, and contract edges while retaining a truthful execution-history caveat.**

## Performance

- **Duration:** 31 min
- **Started:** 2026-07-22T07:28:00Z
- **Completed:** 2026-07-22T07:58:44Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Delivered one non-interactive verifier that runs the 52-test local gate, 33-test connected gate, debug assembly, fresh install, exact package-scoped metadata equality, and 43 single-attempt cold-start App Function assertions.
- Proved one stable ID across create, reschedule, exclusive deadline list, complete, completed-inclusive search, and delete; all six returned structured results matched exact values.
- Proved all eight documented typed failures preserve canonical Todo state and all six contract-defining edge semantics pass.
- Published concise normalized evidence that explicitly distinguishes authorized-adb provider proof from deferred external-Agent and pending human visual UAT.

## Task Commits

Each task outcome was committed atomically; blocking verifier corrections remain separately auditable:

1. **Task 1: Implement the strict six-function installed verifier** - `5517889` (test)
2. **Task 1 correction: Avoid silent Java preflight exit** - `fef5ffc` (fix)
3. **Task 1 correction: Support spaced Java home paths** - `908b83d` (fix)
4. **Task 1 correction: Verify package removal by installed state** - `96b3c8b` (fix)
5. **Task 2 correction: Validate expected typed shell failures** - `3fc37a1` (fix)
6. **Task 2: Retain normalized installed evidence** - `555217c` (test)

## Files Created/Modified

- `scripts/verify-installed-phase5.sh` - Complete build/install/metadata/invocation/assertion/report gate.
- `.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` - Normalized API 36 evidence with the execution-history caveat.
- `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` - Marks installed VERI-04 through VERI-06 and the installed portion of VERI-07 passed.
- `.planning/phases/05-verify-end-to-end/05-VALIDATION.md` - Marks both Plan 05-02 validation rows and Wave 0 artifacts green.

## Decisions Made

- Expected App Function business failures may exit the shell command nonzero; the verifier accepts them only when the output contains the exact documented category or platform code, then still compares full Todo state before and after.
- A fresh install is proven by querying package state after uninstall, avoiding device/version-specific uninstall text.
- The normalized report does not erase development history: an earlier attempt reached edge calls before the typed-failure transport bug stopped it; a subsequent fresh install reset state before the passing evidence sequence.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Removed a silent Java-version pipeline failure**
- **Found during:** Task 2 preflight
- **Issue:** `java -version | head` could terminate under strict pipe handling before emitting a diagnostic.
- **Fix:** Captured the complete version output, checked the command status, then selected its first line without a pipeline.
- **Files modified:** `scripts/verify-installed-phase5.sh`
- **Verification:** The user-observed final gate reported OpenJDK 21.0.10 and proceeded through the build.
- **Committed in:** `fef5ffc`

**2. [Rule 1 - Bug] Quoted Java homes containing spaces**
- **Found during:** Task 2 preflight
- **Issue:** Android Studio's JBR path contains a space and was not invoked as one executable path.
- **Fix:** Quoted `$JAVA_HOME/bin/java` at the execution boundary.
- **Files modified:** `scripts/verify-installed-phase5.sh`
- **Verification:** Final report records the Android Studio OpenJDK 21 runtime.
- **Committed in:** `908b83d`

**3. [Rule 3 - Blocking] Made fresh-install proof independent of uninstall prose**
- **Found during:** Task 2 fresh-install setup
- **Issue:** Device uninstall output did not reliably distinguish already-absent package state.
- **Fix:** Tolerate uninstall transport output, then fail closed if `pm path` still exposes the package or returns an unexplained error.
- **Files modified:** `scripts/verify-installed-phase5.sh`
- **Verification:** Final report records a new install timestamp and APK hash after package absence was proven.
- **Committed in:** `96b3c8b`

**4. [Rule 1 - Bug] Accepted typed failures only through exact shell-error evidence**
- **Found during:** Task 2 installed failure matrix
- **Issue:** Documented typed failures correctly exited the shell command nonzero, but the first verifier version treated every nonzero exit as infrastructure failure before category validation.
- **Fix:** Capture stdout/stderr and exit status once, allow nonzero transport only for expected-failure calls, and require exact category text or platform code (`1001`/`1500`).
- **Files modified:** `scripts/verify-installed-phase5.sh`
- **Verification:** The final report records all eight categories and state-preservation assertions passing.
- **Committed in:** `3fc37a1`

---

**Total deviations:** 4 auto-fixed (2 blocking environment/device issues, 2 verifier bugs).
**Impact on plan:** Corrections made the verifier portable and truthful without changing the provider contract or weakening any assertion. The final report discloses that an earlier development attempt reached edge calls before correction.

## Issues Encountered

- Two Codex command-wrapper launches returned exit 127 before the script body began. The user subsequently ran the corrected verifier in a terminal and supplied the complete successful terminal evidence.
- An earlier development run reached successful edge calls before stopping at the first expected typed failure. The final fresh install reset that state, and the report preserves this history rather than claiming it was the only development attempt.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 05-03 can scaffold the five-observation human UAT from the exact installed report and stable-ID lifecycle.
- Plan 05-04 must still perform the separate Todo/Diagnostics visual checks; machine evidence does not replace VERI-08 human judgment.
- Intended external-Agent discovery and execution remain explicitly deferred beyond v1.

## Self-Check: PASSED

- The verifier and installed report exist; the report contains exact six-ID inventory, stable-ID lifecycle, eight typed failures, six edge assertions, and the execution-history caveat.
- Commits `5517889`, `fef5ffc`, `908b83d`, `96b3c8b`, `3fc37a1`, and `555217c` exist.
- Matrix and validation artifacts mark installed evidence green while retaining pending human and deferred external-Agent proof.
- `git diff --check` passed before metadata state updates.

---
*Phase: 05-verify-end-to-end*
*Completed: 2026-07-22*
