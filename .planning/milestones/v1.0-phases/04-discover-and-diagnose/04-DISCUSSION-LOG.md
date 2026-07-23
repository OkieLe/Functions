# Phase 4: Discover and Diagnose - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-22
**Phase:** 4-discover-and-diagnose
**Areas discussed:** History row contents, Input and outcome presentation, Diagnostics navigation, Contract reference format

---

## History Row Contents

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Collapsed row contents | Function/status/time/input summary; function/status/time only; all details inline | Function/status/time/input summary |
| Timestamp | Relative row + exact details; exact everywhere; compact row + precise details | Relative row + exact details |
| Status distinction | Icon + label + semantic color; icon + color; label only | Icon + label + semantic color |
| Row interaction | Detail sheet; inline expansion; noninteractive | Detail sheet |

**User's choice:** Selected the recommended compact, accessible row and full detail-sheet flow.
**Notes:** No additional clarification requested.

---

## Input and Outcome Presentation

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Inputs | Labeled exact fields; raw JSON; paraphrased sentences | Labeled exact fields |
| Stable IDs | Full monospaced + Copy; ordinary selectable text; truncated/reveal | Full monospaced + Copy |
| Success result | Every returned field; short sentence; sentence + IDs | Every returned field |
| Failure result | Typed category + message; message only; raw exception string | Typed category + message |

**User's choice:** Selected complete structured inputs and outcomes with copyable stable IDs.
**Notes:** No redaction or abbreviation was requested for stored/displayed exact values.

---

## Diagnostics Navigation

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Entry point | Top-bar Diagnostics icon; overflow entries; bottom navigation | Top-bar Diagnostics icon |
| History/Contract switch | Two tabs; Contract app-bar icon; destination cards | Two tabs |
| Default tab | Always History; remember in process; persist selection | Always History |
| Empty history | Agent-specific guidance; minimal message; sample rows | Agent-specific guidance |

**User's choice:** Selected a dedicated Diagnostics screen with History and Contract tabs.
**Notes:** History is the primary destination and always opens first.

---

## Contract Reference Format

| Question | Options considered | Selected |
|----------|--------------------|----------|
| Function presentation | Expandable cards; expanded cards; table + details | Expandable cards |
| Expanded contents | Complete typed contract; reduced summary; verbatim metadata | Complete typed contract |
| Examples | One valid example each; valid + invalid each; none | One valid example each |
| Metadata fidelity | Human-friendly but semantically identical; verbatim; shorter summaries | Human-friendly but semantically identical |

**User's choice:** Selected scannable expandable cards without sacrificing complete contract semantics.
**Notes:** Each card includes one valid input and abbreviated successful result.

## the agent's Discretion

- Visual tokens, exact layouts, relative-time thresholds, storage/serialization mechanics, summary wording, example values, and metadata-sharing implementation remain implementation discretion within the locked decisions.

## Deferred Ideas

- History retention/clearing/export remains v2.
- Intended external-Agent end-to-end certification remains Phase 5.
