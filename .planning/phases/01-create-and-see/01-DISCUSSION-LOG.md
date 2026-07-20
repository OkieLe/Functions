# Phase 1: Create and See - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-20
**Phase:** 01-create-and-see
**Areas discussed:** App identity, Creation flow, Todo list presentation, Walking-skeleton proof

---

## App Identity

| Decision | Alternatives considered | Selected |
|----------|-------------------------|----------|
| Application ID | `com.example.functionstodo`; `com.lxing.functionstodo`; agent discretion; custom | `io.github.ole.todo` ✓ |
| Launcher name | Functions Todo; Agent Todo; Todo; custom | Todo - AI ✓ |
| Visual identity | AI accent; classic Todo; high-visibility test app; agent discretion | AI accent with checkmark/sparkle ✓ |
| Color behavior | Dynamic colors with indigo fallback; fixed violet; fixed brand with system light/dark | Dynamic colors with indigo fallback ✓ |

**User's choice:** Stable GitHub-style package ID, custom launcher name, AI-accent identity, and native dynamic theming.
**Notes:** The package identity is the stable value the external Agent will use to address the provider.

---

## Creation Flow

| Decision | Alternatives considered | Selected |
|----------|-------------------------|----------|
| Entry point | FAB and bottom sheet; inline form; dedicated screen | FAB and modal bottom sheet ✓ |
| Due-date input | Material date picker; ISO text field; picker plus visible ISO | Material date picker ✓ |
| Validation timing | Live; on Create; hybrid | Live with Create disabled until valid ✓ |
| Success behavior | Close and reveal; keep open for batch entry; close with snackbar | Close and reveal in sorted position ✓ |

**User's choice:** A compact Material creation flow optimized for one Todo at a time.
**Notes:** The primary UI is human-friendly; ISO date semantics remain at the App Function boundary.

---

## Todo List Presentation

| Decision | Alternatives considered | Selected |
|----------|-------------------------|----------|
| Item surface | Compact card; divider list; oversized verification card | Compact Material card ✓ |
| Date text | Localized plus ISO; localized only; ISO only | Localized only ✓ |
| Empty state | Friendly illustration and Add guidance; minimal message; Agent-oriented message | Friendly illustrated state ✓ |
| Agent insertion | Brief highlight; normal insertion; permanent AI badge | Brief tonal highlight ✓ |
| Overdue styling | Error-colored date; tinted card; no special styling | Error-colored date ✓ |
| Long descriptions | Three-line wrap; single-line ellipsis; unlimited wrap | Single-line ellipsis ✓ |
| List grouping | Continuous; per-date headers; near-term grouping | Near-term grouping ✓ |
| Group definitions | Overdue/Today/Upcoming; Today/Upcoming; Today/Later | Overdue/Today/Upcoming ✓ |

**User's choice:** A compact normal Todo experience with lightweight visual verification signals.
**Notes:** Due-date-then-ID ordering remains deterministic inside the three calendar groups.

---

## Walking-Skeleton Proof

| Decision | Alternatives considered | Selected |
|----------|-------------------------|----------|
| Proof order | Both entry points together; Agent first; UI first | UI persistence first ✓ |
| Initial polish | Functional Material shell; bare diagnostics; near-final UI | Functional Material shell ✓ |
| App Function proof | Installed API 36 platform proof; local test rule only; external Agent now | Installed API 36 platform proof ✓ |
| Skeleton cases | One happy path each; add invalid input; all Phase 1 criteria | One happy path per entry point ✓ |

**User's choice:** Establish persistence through the UI, then prove an installed background App Function path before UI refinement.
**Notes:** Full validation, duplicate-ID, reactive-update, and presentation coverage remain in Phase 1 but are not prerequisites for the earliest skeleton checkpoint.

---

## the agent's Discretion

- Low-level architecture, Room schema naming, dependency wiring, ID generation, mappings, detailed visual tokens, animation timing, exact test split, and accessibility implementation.

## Deferred Ideas

None.
