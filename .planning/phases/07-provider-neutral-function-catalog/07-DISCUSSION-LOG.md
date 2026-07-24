# Phase 7: Provider-Neutral Function Catalog - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-24
**Phase:** 07-provider-neutral-function-catalog
**Areas discussed:** Catalog navigation, Search behavior, Function details, Refresh and stale states

---

## Catalog Navigation

| Question | Options considered | Selected |
|---|---|---|
| Main organization | Expandable application groups; application-first navigation; adaptive split layout | Expandable application groups |
| Deterministic ordering | Label/package then function identifier; package/identifier; prose-driven order | Label with package tie-breaker; functions by identifier |
| Initial expansion | Expanded; collapsed; remember session state | Expanded |
| Function row content | Identifier/description/enabled state; identifier/state only; full metadata | Identifier, short description, enabled state |

**User's choice:** Selected the recommended grouped, expanded, human-readable catalog with stable technical tie-breakers.
**Notes:** Full details open from the complete function row.

---

## Search Behavior

| Question | Options considered | Selected |
|---|---|---|
| Filter trigger | Immediate local filtering; explicit submit; minimum query length | Immediate local filtering |
| Match semantics | Case-insensitive literal substring; mixed prefix/substring; fuzzy matching | Case-insensitive literal substring |
| Grouped filtered results | Hide nonmatches and expand matches; retain zero-match groups; whole-group app matches | Hide nonmatches and expand matching groups |
| No-match state | Dedicated state with query/count/Clear; empty list; nearest matches | Dedicated no-match state |

**User's choice:** Selected deterministic immediate filtering over the loaded snapshot.
**Notes:** Filtering never performs discovery and a no-match view must remain distinct from a genuinely empty catalog.

---

## Function Details

| Question | Options considered | Selected |
|---|---|---|
| Detail surface | Dedicated screen; inline expansion; bottom sheet | Dedicated screen |
| Section order | Summary first; technical identity first; tabs | Summary first |
| Schema presentation | Hierarchical structured rows; compact signature; raw metadata | Hierarchical structured rows |
| Missing metadata | Visible `Not advertised`; hide empty sections; raw nulls | Visible `Not advertised` |

**User's choice:** Selected a dedicated, structured, summary-first inspection screen.
**Notes:** Deprecation must be prominent, while parameters and response remain read-only until Phase 8.

---

## Refresh and Stale States

| Question | Options considered | Selected |
|---|---|---|
| Refresh presentation | Keep prior catalog; clear for loading; blocking overlay | Keep prior catalog |
| Change feedback | Transient counts; persistent row highlights; timestamp only | Transient added/removed/updated counts |
| Failed refresh | Retain explicit stale snapshot; remove catalog; generic failure | Retain explicit stale snapshot |
| Automatic discovery | Initial load then manual; every foreground; package broadcasts | Initial load then manual refresh only |

**User's choice:** Selected explicit, manual snapshot refresh with useful stale-data retention.
**Notes:** Initial loading/error states remain distinct because they have no last-good snapshot.

---

## the agent's Discretion

- Exact visual styling, internal immutable models, diff implementation, schema-tree affordances, and transient-summary duration.
- Session handling for manual group collapse, subject to forced expansion of matching groups.

## Deferred Ideas

None. Forms, general execution, durable history, and Todo-specific verification remain in their planned later phases.
