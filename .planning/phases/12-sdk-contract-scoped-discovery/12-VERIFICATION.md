---
phase: 12
status: gaps_found
verified: 2026-07-29
---

# Phase 12 Verification

## Result

Phase 12 is incomplete. SDKI-05 is verified; SDKD-01 and SDKD-03 need gap closure.

## Required fixes

1. **Descriptor provenance:** selection must only be creatable from a descriptor returned by discovery. Publicly fabricated descriptors/selections must not bypass snapshot membership/provenance.
2. **Bounded normalized metadata:** bound total node/cardinality growth for parameters, object properties, components, and enum/text values. Emit explicit truncation/cycle markers; add cardinality, node-budget, and cycle tests.
3. **API 37 reconciliation:** platform-only scope identities must become `RejectedFunction` entries (identity when available, closed category, bounded reason), not be silently omitted. Add the missing-counterpart test.

## Verified constraints to retain

- API 36 standard service-declared functions are Global and selectable only when enabled.
- API 37 platform metadata is scope-authoritative; activity/unknown are unselectable.
- A confirmed visible package with zero functions is `Success(emptyList())`.
- Public API remains Android, AndroidX, Todo, Explorer, Room, Bundle, Parcelable, diagnostics, and invocation free.
