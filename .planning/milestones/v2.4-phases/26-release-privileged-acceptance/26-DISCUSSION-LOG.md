# Phase 26: Release & Privileged Acceptance - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-06
**Phase:** 26-release-privileged-acceptance
**Areas discussed:** Artifact-consumer proof, AOSP integration contract, installed acceptance evidence, blocked-environment handling, real-Todo product bundle, single Todo scenario, privacy-safe correlation

---

## Artifact-consumer proof

**User's choice:** No additional design discussion; keep REL-01 mandatory and let planning extend the existing isolated artifact fixture rather than add a standalone consumer module.

## AOSP integration contract

**User's choice:** Generic, reusable assets; Explorer at `/product/priv-app` with only `EXECUTE_APP_FUNCTIONS`; retain the smoke provider as a supporting product component; keep generated APKs untracked with existing provenance checks.

## Installed acceptance evidence

**User's choice:** Require a machine report plus human review evidence and full run identity. Final acceptance uses the shipped Todo provider and reopened, matching SDK history—not only smoke evidence.

## Blocked-environment handling

**User's choice:** An unavailable authorized AOSP environment blocks the phase. Retain an actionable blocked record; lower-fidelity proof cannot clear it; later passing evidence is a separate report.

## Real-Todo product bundle

**User's choice:** Keep Explorer plus the smoke provider in the generic product fragment for preflight. Manually install the exact `io.github.ole.todo` fixture after boot via a recorded preflight. Existing fixture state may be used, without mandatory APK identity or reset.

## Single Todo scenario

**User's choice:** Make exactly one `searchTodos` invocation for a visually confirmed unique fixture phrase. The result must contain exactly one matching row with the stable ID and Todo details, and the review evidence records the package, function, argument, immutable snapshot, one dispatch, count, and correlation.

## Privacy-safe correlation

**User's choice:** SDK history carries correlation ID, package/function, success, and diagnostics only. Fixture phrase and Todo ID stay in human/Todo UI evidence; the machine report references it by path and SHA-256. Missing matching history fails acceptance.

## the agent's Discretion

- Fixture phrase format, report schema, command names, and narrowest release-fixture/source refactor.
- Supporting smoke checks may remain only as preflight diagnostics.

## Deferred Ideas

None.
