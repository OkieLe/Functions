# Phase 1: Create and See - Context

**Gathered:** 2026-07-20
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 1 delivers the Android 16 walking skeleton and the complete create-and-view slice. A user can create a valid, dated Todo in the UI; an authorized platform caller can invoke `createTodo` while the activity is closed; both entry points use one persisted source of truth; and the same deterministically ordered Todos appear in the UI.

This phase does not add completion, deletion, rescheduling, search, deadline listing, persistent invocation diagnostics, or full external-Agent UAT. Those capabilities remain assigned to later roadmap phases.

</domain>

<decisions>
## Implementation Decisions

### App Identity

- **D-01:** Use `io.github.ole.todo` as the Android application ID and Agent-facing package identity.
- **D-02:** Use **Todo - AI** as the launcher label.
- **D-03:** Use a Material 3 checkmark/Todo identity with a subtle AI sparkle motif.
- **D-04:** Enable Material dynamic colors when available, with an indigo fallback palette.

### Creation Flow

- **D-05:** A floating action button opens Todo creation in a modal bottom sheet.
- **D-06:** Due-date entry uses a Material date picker; the creation form does not expose an editable ISO text field.
- **D-07:** Validate fields live and keep the Create action disabled until the description and due date are valid.
- **D-08:** After successful creation, close the bottom sheet and ensure the created Todo is revealed in its sorted list position.

### Todo List Presentation

- **D-09:** Render each Todo as a compact, touch-friendly Material card.
- **D-10:** Display due dates in localized human-readable form; do not show the ISO value in the primary list UI.
- **D-11:** The empty list uses a friendly checkmark/sparkle illustration, “No todos yet” messaging, and guidance to use the Add button.
- **D-12:** When a Todo created through App Functions appears while the list is visible, apply a brief tonal highlight animation, then return it to normal card styling.
- **D-13:** Keep cards neutral and render overdue due dates with the Material error color.
- **D-14:** Render long descriptions on one line with an ellipsis.
- **D-15:** Divide the list into **Overdue**, **Today**, and **Upcoming** groups.
- **D-16:** Within each group, preserve the locked due-date-then-stable-ID ordering.

### Walking-Skeleton Proof

- **D-17:** Build the walking skeleton UI-first: prove a Todo created in the UI persists across app/process recreation before connecting `createTodo`.
- **D-18:** The first skeleton UI is a functional Material shell using the final app identity, a basic list, the add bottom sheet, and the date picker. Refined grouping, animation, and illustration can follow later within the phase.
- **D-19:** The App Function skeleton proof uses an installed API 36 build, inspects generated metadata with platform tooling, invokes `createTodo` through supported platform tooling or a test harness while the activity is closed, then verifies the item after reopening.
- **D-20:** The walking-skeleton gate requires one successful persisted UI creation and one successful background `createTodo`. Invalid-input, duplicate-description, distinct-ID, and full reactive behavior coverage follow later in Phase 1.

### the agent's Discretion

- Android module/package structure, dependency injection approach, Room table/DAO names, stable-ID generation mechanism, and model-to-DTO mapping details.
- Exact indigo fallback color values, icon artwork execution, typography, spacing, card elevation, animation duration, and localized date-format pattern.
- Exact testing libraries and division between local, Robolectric, instrumented, and shell-driven checks, provided the installed API 36 proof remains present.
- Error-message wording, accessibility labels, keyboard behavior, and focus management consistent with the locked flow.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product and Scope

- `.planning/PROJECT.md` — Core value, Android 16 boundary, stable-ID/date decisions, and product exclusions.
- `.planning/REQUIREMENTS.md` — Atomic Phase 1 requirements TODO-01–05, UI-01–02/UI-07, and FUNC-01–02.
- `.planning/ROADMAP.md` § Phase 1 — Phase goal, success criteria, MVP mode, and phase boundary.
- `.planning/STATE.md` — Current position, preview-API concern, and intended Agent-environment concern.

### Technical Research

- `.planning/research/SUMMARY.md` — Recommended phase ordering, alpha10 API warning, architecture direction, and verification gaps.
- `.planning/research/STACK.md` — Current Android/AppFunctions/Compose/Room build stack and compatibility guidance.
- `.planning/research/ARCHITECTURE.md` — Shared-repository entry points, process-safe data flow, and suggested project structure.
- `.planning/research/PITFALLS.md` — Stale-alpha, discovery, serialization, lifecycle, metadata, and cold-start pitfalls.

No external specifications or ADRs were referenced during discussion.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- None. The repository contains no application source or reusable UI assets.

### Established Patterns

- No code patterns exist yet. Phase 1 establishes the Android build, package structure, Compose conventions, persistence boundary, and App Functions integration pattern used by later phases.
- `AGENTS.md` carries the generated project stack and workflow constraints.

### Integration Points

- New Android project at repository root with application ID `io.github.ole.todo`.
- Compose activity/UI and the generated service-backed App Function entry point must converge on the same persisted Todo repository.
- API 36 installation and platform App Functions metadata are mandatory external seams for the skeleton.

</code_context>

<specifics>
## Specific Ideas

- The installed app should be immediately recognizable as **Todo - AI**, with a checkmark and subtle sparkle.
- Normal human presentation takes priority in the list: localized dates are shown there even though App Function boundaries use ISO `YYYY-MM-DD`.
- Agent-created items should be visually noticeable without permanently storing or displaying a “Created by AI” badge.
- The first vertical proof intentionally proceeds UI persistence → background App Function → refined Phase 1 presentation.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within the Phase 1 boundary.

</deferred>

---

*Phase: 01-create-and-see*
*Context gathered: 2026-07-20*
