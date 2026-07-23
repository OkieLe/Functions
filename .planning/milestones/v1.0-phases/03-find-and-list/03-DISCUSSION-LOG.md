# Phase 3: Find and List - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-21
**Phase:** 3-find-and-list
**Areas discussed:** Search input rules, Case matching, Result contract, Visible feedback

---

## Search Input Rules

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Surrounding whitespace | Trim surrounding whitespace; match exactly as supplied; agent discretion | Trim surrounding whitespace |
| Whitespace-only query | Invalid argument; successful empty list; agent discretion | Invalid argument |
| SQL wildcard characters | Treat `%` and `_` literally; allow wildcard syntax; reject them; agent discretion | Treat literally |
| Internal whitespace | Preserve exactly; collapse whitespace; agent discretion | Preserve exactly |

**User's choice:** Selected the recommended option for all four decisions.
**Notes:** Creation already trims descriptions. The resulting search contract trims only the outside, rejects blank normalized input, and otherwise preserves literal caller text.

---

## Case Matching

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Case-insensitive scope | Unicode-aware; SQLite `NOCASE`; agent discretion | Unicode-aware |
| Accent handling | Accents significant; ignore accents; agent discretion | Accents significant |
| Locale behavior | Locale-independent; device locale; agent discretion | Locale-independent |
| Canonical Unicode forms | Normalize equivalent forms; compare raw sequences; agent discretion | Normalize equivalent forms |

**User's choice:** Selected the recommended option for all four decisions.
**Notes:** Search must behave deterministically across devices while matching visually identical composed/decomposed Unicode text without turning accent-sensitive substring search into fuzzy search.

---

## Result Contract

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Top-level return shape | Structured response wrapper; direct Todo list; agent discretion | Structured response wrapper |
| Explicit result count | Include `count`; derive from list; agent discretion | Include `count` |
| Type sharing | Shared `TodoQueryResult`; separate per-function result types; agent discretion | Shared `TodoQueryResult` |
| Empty success | `todos: []`, `count: 0`; omit list; null list; agent discretion | `todos: []`, `count: 0` |

**User's choice:** Selected the recommended option for all four decisions.
**Notes:** The common wrapper gives both functions an identical non-null collection contract and makes the number of recovered candidates explicit.

---

## Visible Feedback

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Successful live call | Transient summary; no UI feedback; highlight matching Todos; agent discretion | Transient summary |
| Success message detail | Function and count only; include input; generic confirmation; agent discretion | Function and count only |
| Invalid live call | Actionable error; generic failure; no UI feedback; agent discretion | Actionable error |
| Replay behavior | Live calls only; replay latest query; persist until dismissed; agent discretion | Live calls only |

**User's choice:** Selected the recommended option for all four decisions.
**Notes:** Query calls should be visibly verifiable in the open app without changing the Todo presentation, leaking inputs into transient UI, or preempting Phase 4's persistent diagnostics.

---

## the agent's Discretion

- Exact normalization/case-folding algorithm, DTO annotations, event plumbing, and feedback wording remain implementation choices within the locked behavior.

## Deferred Ideas

- Persistent invocation history and the dedicated diagnostics UI remain Phase 4 work.
- Result pagination remains a v2 requirement.
