---
phase: 06-authorized-explorer-foundation
plan: "08"
subsystem: aosp-acceptance
tags: [android-16, aosp, appfunctions, product-authority, d-17]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "09"
    provides: Reusable product-neutral AOSP bundle and integration contract
provides:
  - Immutable Android 16 QPR2 source and BP4A product authority
  - Revision-specific App Functions fixed-flag and service viability evidence
  - Approved current-user-only and bounded metadata-indexing policies
  - D-17 fail-closed boundary for final clean-image re-proof
affects: [06-07, AOSP-02, AOSP-04]

tech-stack:
  added: []
  patterns:
    - Product authority binds a moving AOSP branch to a pinned manifest hash and component revision
    - Host and existing-image evidence remain non-authoritative until clean-image installed proof

key-files:
  created:
    - .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md
  modified: []

key-decisions:
  - "Bind the selected Android 16 product to manifest commit 6dc9af1 and pinned manifest SHA-256 a0464b8e, not the moving branch name alone."
  - "Use only the current interactive Android user and exclude profile-only execution."
  - "Poll metadata every 5 seconds for at most 24 attempts and 120 seconds, retrying only successful empty-index results."
  - "Treat existing BP4A images as target-build evidence only; Plan 06-07 must rebuild and re-prove all installed claims."

patterns-established:
  - "D-17 authority: exact source, product, user, flag, service, integration, indexing, owner, and timestamp precede installed acceptance."
  - "Fail-closed product boundary: missing service, grant, placement, scoped visibility, metadata command, or exact identity is terminal."

requirements-completed: []

coverage:
  - id: D1
    description: "A named product builder approved one pinned Android 16 QPR2 checkout and successfully selected BP4A userdebug product as the Phase 6 implementation authority."
    requirement: AOSP-02
    verification:
      - kind: manual_procedural
        ref: "06-ACCEPTANCE-AUTHORITY.md#immutable-source-authority and #selected-product-and-build-environment"
        status: pass
      - kind: other
        ref: "06-08-PLAN.md automated field contract"
        status: pass
    human_judgment: true
    rationale: "The source checkout, lunch output, build environment, and approval originate in the product-builder environment and require named human authority."
  - id: D2
    description: "Revision-specific fixed-flag and service evidence plus a current-user-only, bounded metadata policy define fail-closed installed verification inputs."
    requirement: AOSP-04
    verification:
      - kind: manual_procedural
        ref: "06-ACCEPTANCE-AUTHORITY.md#app-functions-fixed-flag-viability through #bounded-metadata-indexing-authority"
        status: pass
      - kind: other
        ref: "grep-based 06-08 authority field and fail-closed contract"
        status: pass
    human_judgment: true
    rationale: "Plan 06-07 must still rebuild and boot the selected product before any service, indexing, or Binder runtime claim is accepted."

duration: 34 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 8: Android 16 Acceptance Authority Summary

**Pinned Android 16 QPR2 BP4A product authority with approved user, App Functions viability, integration, and bounded indexing contracts**

## Performance

- **Duration:** 34 min
- **Started:** 2026-07-24T03:55:20Z
- **Completed:** 2026-07-24T04:29:45Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments

- Bound Phase 6 to the `android-latest-release` Android 16 QPR2 source at manifest commit `6dc9af1b583e5c6a4ab9c38e3f5646efd8079b7d`, pinned manifest SHA-256 `a0464b8ed048c8dbdeec261362a542e7a8cd9b22628d3c688c7ddb909771a989`, and frameworks/base revision `d09044b4c46fa4f16916727419b052a2839a3cb6`.
- Recorded a successfully selected `sdk_phone64_arm64-bp4a-userdebug` build authority, exact integration/build commands, same-partition module paths, and revision-specific fixed App Functions flag/service evidence.
- Recorded Le's explicit Ole team approval of the current-user-only policy and the 5-second, 24-attempt, 120-second metadata bounds while keeping existing images and all installed claims outside this plan's authority.

## Task Commits

Each task was committed atomically:

1. **Task 1: Record and approve the Android 16 acceptance authority** - `1b43a55` (docs)

## Files Created/Modified

- `.planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md` - Binding product-builder preflight and D-17 acceptance contract for the selected Android 16 product.

## Decisions Made

- The pinned repo-manifest hash is the full-checkout identity; the moving branch name alone is not sufficient.
- The only accepted execution user is the clean boot's current interactive user. Profiles cannot substitute.
- Metadata polling stops at the first of 24 attempts or 120 elapsed seconds, with five seconds between eligible attempts.
- Only a successful, valid metadata listing that lacks the exact provider/function is retryable. All prerequisite, command, permission, visibility, placement, identity, and bound failures are terminal.
- Existing `system.img` and `product.img` establish only that the selected target has built previously. They cannot satisfy clean-image Explorer acceptance.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The managed sandbox could not write Git metadata. Approved repository-write execution created the task commit with normal hooks.

## Known Stubs

None. Every authority field is populated from the approved product-builder evidence. Values that can exist only after the new clean image boots are expressed as fail-closed Plan 06-07 checks, not placeholders or asserted facts.

## Authentication Gates

None.

## Verification

- The complete automated field contract from `06-08-PLAN.md` passed.
- Additional checks confirmed the pinned manifest hash, selected lunch target, 120-second ceiling, `service check app_function`, no-application-fallback rule, and clean-image non-authority wording.
- `git diff --check` passed.
- Stub scan found no `TODO`, `FIXME`, `TBD`, placeholder, or hardcoded empty authority value.

## User Setup Required

None for the authority record. Plan 06-07 still requires the product builder's selected AOSP environment, a newly integrated clean image, exactly one connected Android 16 target, and visible human review.

## Next Phase Readiness

- Plan 06-07 may use this exact branch/revision, lunch target, current-user policy, integration contract, and metadata bounds.
- AOSP-02 and AOSP-04 remain open until Plan 06-07 proves actual `/product` placement, grant, scoped visibility, indexed metadata, distinct package/UID identity, and one human-authorized Binder result on the rebuilt clean image.
- Any mismatch from this authority is a blocking product/configuration failure, not an application workaround.

## Self-Check: PASSED

- The authority record exists and is nonempty.
- Task commit `1b43a55` exists in repository history.
- All task acceptance criteria and plan-level verification checks passed.
- No clean-image acceptance, installed service, permission grant, metadata, or Binder result was claimed.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
