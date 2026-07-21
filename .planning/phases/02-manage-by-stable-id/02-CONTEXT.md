# Phase 2: Manage by Stable ID - Context

**Gathered:** 2026-07-21
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 2 lets a human or authorized App Function caller complete, reschedule, and delete exactly one persisted Todo using its opaque stable ID. The Android UI also exposes and copies that ID, reflects every mutation from the shared Room source of truth, and makes live Agent-originated mutations visibly obvious.

This phase does not add reopening a completed Todo, deadline or description queries, persistent invocation history, complete six-function discovery hardening, or external-Agent end-to-end certification. Those capabilities remain outside this phase or assigned to later roadmap phases.

</domain>

<decisions>
## Implementation Decisions

### Card Actions and Completed Todos

- **D-01:** Put a leading checkbox on each pending Todo card for direct completion.
- **D-02:** Put reschedule, View ID, and delete actions in the card's overflow menu; do not make swipe gestures or a detail screen the primary action surface.
- **D-03:** Completion is one-way in this phase. A completed Todo's checked control communicates status rather than reopening it.
- **D-04:** Move completed Todos into a separate **Completed** group after Upcoming.
- **D-05:** Render completed cards with a checked indicator, muted colors, a struck-through description, and the due date still visible.
- **D-06:** The Completed group is collapsed by default and its header shows the completed-item count. A human can expand or collapse it.

### Stable-ID Visibility and Copying

- **D-07:** The overflow menu's **View ID** action opens a small sheet instead of putting long IDs on every compact card.
- **D-08:** The ID sheet shows the Todo description, the full opaque stable ID, and a dedicated **Copy ID** button.
- **D-09:** Render the full ID as monospaced text that wraps across lines without truncation.
- **D-10:** Confirm a successful copy with a brief, accessible “Todo ID copied” snackbar and keep the sheet open.

### Mutation Semantics and Safety

- **D-11:** `completeTodo(todoId)` is idempotent: an already-completed Todo returns successful unchanged completed details.
- **D-12:** Any existing Todo, including a completed one, can be rescheduled.
- **D-13:** Rescheduling to the current due date is idempotent and returns successful unchanged Todo details.
- **D-14:** Direct UI deletion requires a confirmation dialog that names the Todo. Agent `deleteTodo` executes directly when an authorized caller invokes it.
- **D-15:** Preserve the roadmap contracts: every unknown stable ID produces an element-not-found error without mutating another row, and an invalid reschedule date produces invalid-argument without changing the prior due date.

### Live Agent-Operation Feedback

- **D-16:** Every successful live Agent mutation produces a brief snackbar naming the operation and affected Todo, plus a mutation-specific card or group animation.
- **D-17:** If an Agent completes a Todo while Completed is collapsed, expand the group, scroll to and highlight the completed card, and leave the group expanded.
- **D-18:** If Agent rescheduling moves a Todo to another group or position, scroll to its new position and briefly highlight it.
- **D-19:** If an Agent deletes a currently visible Todo, animate the card out and show a snackbar naming the deleted Todo. If it is off-screen, the snackbar remains the explicit proof.
- **D-20:** Carry forward Phase 1's transient-event rule: live Agent feedback is correlated by stable ID, is not persisted, and does not replay after recreation. Durable Todo state remains authoritative.

### the agent's Discretion

- Exact overflow and checkbox icons, menu wording, confirmation-dialog wording, snackbar duration, animation timing/easing, and completed-header styling, provided the selected behaviors and accessibility semantics remain intact.
- Exact ViewModel event/state representation, DAO transaction shapes, repository result types, and App Function DTO mapping.
- Error wording beyond the required typed categories and actionable identification of the failing ID or date.
- Whether normal human-triggered completion automatically scrolls to Completed; the locked automatic reveal behavior applies specifically to live Agent completion.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product and Scope

- `.planning/PROJECT.md` — Core value, stable-ID identity contract, calendar-only dates, local-only scope, and Phase 1 validated foundation.
- `.planning/REQUIREMENTS.md` — Phase 2 requirements UI-03–06 and FUNC-03–07, including typed failure behavior.
- `.planning/ROADMAP.md` § Phase 2 — Fixed goal, five success criteria, dependencies, and two planned vertical slices.
- `.planning/STATE.md` — Current Phase 2 position and the preview App Functions/environment concerns.
- `.planning/phases/01-create-and-see/01-CONTEXT.md` — Carried-forward UI, stable-ID, App Function, and non-replaying visual-feedback decisions.

### Technical Foundation

- `.planning/research/ARCHITECTURE.md` — Shared repository entry points, process-safe data flow, and service/UI convergence.
- `.planning/research/STACK.md` — Pinned Android, Compose, Room, and App Functions stack guidance.
- `.planning/research/PITFALLS.md` — Typed errors, serialization, lifecycle, discovery, cold-start, and reactive-state risks.

No external specifications or ADRs were referenced during this discussion.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` — Existing validation, stable-ID creation, Room-backed observation, and replay-0 origin-event pattern are the shared mutation boundary to extend.
- `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt` — Existing deterministic due-date-then-ID query and transaction pattern can gain ID-addressed update/delete operations.
- `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt` — Existing shared UI state, coroutine mutation handling, stable-ID correlation, and Agent highlight consumption provide the mutation-feedback seam.
- `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` — Existing grouped keyed cards, list-state scrolling, Material snackbar host insertion point, and highlight animation are reusable for action and movement feedback.
- `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` and `TodoFunctionResult.kt` — Existing generated service entry point, instructions, result mapping, and validation-error conversion establish the provider contract pattern.

### Established Patterns

- The UI and App Function service resolve one Application-lifetime repository over Room, so all mutations must flow through that source of truth.
- Room emits deterministically ordered Todos through `Flow`; UI grouping is presentation-only and uses stable IDs as Compose keys.
- Durable state and transient Agent-origin feedback are deliberately separate. Process recreation restores rows but not past animations.
- App Function boundaries use ISO `YYYY-MM-DD`; the UI uses Material date selection and localized display.

### Integration Points

- Extend the DAO and repository with transactional lookup-by-ID mutations that can return the exact before/after Todo needed by App Function results.
- Extend the ViewModel with direct UI actions and stable-ID-correlated live Agent mutation events without storing presentation origin in Room.
- Extend `TodoCard`/`GroupedTodoList` with checkbox, overflow actions, completed grouping, ID sheet, dialogs, snackbar host, scrolling, and mutation animations.
- Add three annotated functions to `BaseTodoAppFunctionService`, mapping missing IDs to element-not-found and bad dates to invalid-argument while reusing `TodoFunctionResult` where appropriate.

</code_context>

<specifics>
## Specific Ideas

- The compact list stays readable because full UUID-like identifiers live in a focused View ID sheet rather than on every card.
- Mutation proof should identify both what happened and which Todo was affected: text snackbar plus stable-ID-correlated motion.
- Agent completion intentionally overrides the default collapsed Completed state so a verifier can see the exact moved card.
- UI deletion is cautious and named; Agent deletion remains a deterministic function call rather than introducing a confirmation protocol.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within the Phase 2 boundary.

</deferred>

---

*Phase: 02-manage-by-stable-id*
*Context gathered: 2026-07-21*
