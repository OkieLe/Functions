---
phase: 12
status: passed
verified: 2026-07-29
---

# Phase 12 Verification

## Result

Phase 12 is verified complete.

## Verified evidence

- The release AAR exposes `AppFunctionSdk.create(Context)` as the sole production construction route; compiled same-package Java adversaries cannot construct or inject discovery internals.
- Package-scoped discovery returns closed serializable outcomes, including a successful empty snapshot for a confirmed visible package.
- Only a discovery-issued client-owned witness can authorize production selection; fresh revalidation returns `Valid` or `Stale` without substitution.
- Metadata normalization has bounded pre-materialization collections, explicit loss evidence, deterministic fingerprints, and terminal exhaustion behavior.
- API 36 service functions are global; API 37 scope metadata is authoritative, with activity/unknown functions unselectable.
- The public API has no AndroidX App Functions, Todo, Explorer, Room, Bundle, or Parcelable dependency.

## Verified constraints to retain

- API 36 standard service-declared functions are Global and selectable only when enabled.
- API 37 platform metadata is scope-authoritative; activity/unknown are unselectable.
- A confirmed visible package with zero functions is `Success(emptyList())`.
- Public API remains Android, AndroidX, Todo, Explorer, Room, Bundle, Parcelable, diagnostics, and invocation free.
