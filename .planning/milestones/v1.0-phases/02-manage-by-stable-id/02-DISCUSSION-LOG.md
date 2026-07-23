# Phase 2: Manage by Stable ID - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-21
**Phase:** 02-manage-by-stable-id
**Areas discussed:** Card actions and completed-item display, stable-ID visibility and copying, mutation edge cases, Agent-operation feedback

---

## Card Actions and Completed-Item Display

### Main actions

| Option | Description | Selected |
|--------|-------------|----------|
| Checkbox plus overflow | Leading checkbox completes; overflow contains reschedule, copy ID, and delete | ✓ |
| Card action sheet | Tap the card to open every action | |
| Swipe gestures | Swipe for completion/deletion and use a menu for the rest | |

**User's choice:** Checkbox plus overflow.

### Completed-item location

| Option | Description | Selected |
|--------|-------------|----------|
| Separate Completed group | Place completed items after Upcoming | ✓ |
| Original date group | Keep completed items among pending date groups | |
| Hidden | Remove completed items from the main list | |

**User's choice:** Separate Completed group.

### Completed-card styling

| Option | Description | Selected |
|--------|-------------|----------|
| Checked, muted, struck-through | Retain the due date and make completion visually strong | ✓ |
| Checked and muted | Omit strike-through | |
| Checkbox only | Preserve normal card styling | |

**User's choice:** Checked, muted, and struck-through, with due date retained.

### Completed-group default

| Option | Description | Selected |
|--------|-------------|----------|
| Expanded | Keep completed items visible by default | |
| Collapsed with count | Compact default with completion total in header | ✓ |
| Remember last choice | Persist the user's expansion preference | |

**User's choice:** Collapsed by default with count.

---

## Stable-ID Visibility and Copying

### ID location

| Option | Description | Selected |
|--------|-------------|----------|
| View ID sheet | Overflow action opens a focused full-ID sheet | ✓ |
| Short ID on card | Show a short form with access to the full value | |
| Full ID on card | Always render the full identifier in the list | |

**User's choice:** View ID sheet from the overflow menu.

### ID-sheet context

| Option | Description | Selected |
|--------|-------------|----------|
| Description, ID, Copy button | Identify the Todo and provide the copy action | ✓ |
| ID and Copy button only | Minimal sheet | |
| Full Todo details | Also include due date and completion state | |

**User's choice:** Description, full ID, and Copy ID button.

### Copy confirmation

| Option | Description | Selected |
|--------|-------------|----------|
| Snackbar | Brief “Todo ID copied” confirmation | ✓ |
| Button-label change | Temporarily show “Copied” on the button | |
| Close sheet | Dismiss immediately after copying | |

**User's choice:** Snackbar confirmation.

### Long-ID rendering

| Option | Description | Selected |
|--------|-------------|----------|
| Monospaced wrapping | Show the complete value across lines | ✓ |
| Horizontal scrolling | Keep the full value on one line | |
| Truncated | Rely on Copy ID for the full value | |

**User's choice:** Fully visible monospaced wrapped text.

---

## Mutation Edge Cases

### Repeated completion

| Option | Description | Selected |
|--------|-------------|----------|
| Idempotent success | Return the unchanged completed Todo | ✓ |
| Invalid-state error | Reject an already-completed Todo | |
| Toggle pending | Reopen it | |

**User's choice:** Idempotent success.

### Rescheduling completed Todos

| Option | Description | Selected |
|--------|-------------|----------|
| Allow everywhere | Every existing Todo can be rescheduled | ✓ |
| Reject completed | Hide UI action and return invalid state | |
| UI only | Permit direct UI but not App Function rescheduling | |

**User's choice:** Allow rescheduling for completed Todos.

### Same-date rescheduling

| Option | Description | Selected |
|--------|-------------|----------|
| Idempotent success | Return the unchanged Todo | ✓ |
| Invalid-state error | Reject because no value changed | |
| UI only | Accept in UI but reject through App Functions | |

**User's choice:** Idempotent success.

### Direct UI deletion

| Option | Description | Selected |
|--------|-------------|----------|
| Confirmation dialog | Name the Todo before deleting | ✓ |
| Delete plus Undo | Delete immediately with snackbar restoration | |
| Immediate delete | No confirmation or undo | |

**User's choice:** Named confirmation dialog. Agent deletion remains direct.

---

## Agent-Operation Feedback

### Common success feedback

| Option | Description | Selected |
|--------|-------------|----------|
| Snackbar plus animation | Name the operation/Todo and animate its affected UI | ✓ |
| Animation only | No explicit text | |
| Snackbar only | No card/group motion | |

**User's choice:** Snackbar plus targeted animation.

### Completion into collapsed group

| Option | Description | Selected |
|--------|-------------|----------|
| Expand and reveal | Expand, scroll to, highlight, and leave expanded | ✓ |
| Header animation | Keep collapsed and animate count/header | |
| Snackbar only | Keep collapsed without group animation | |

**User's choice:** Expand and reveal the exact completed card.

### Rescheduling movement

| Option | Description | Selected |
|--------|-------------|----------|
| Scroll and highlight | Follow the card to its new sorted position | ✓ |
| Preserve viewport | Highlight only if still visible | |
| Snackbar only | Do not move the viewport | |

**User's choice:** Scroll to and highlight the new position.

### Visible deletion

| Option | Description | Selected |
|--------|-------------|----------|
| Removal animation plus snackbar | Animate out and name the deleted Todo | ✓ |
| Immediate removal plus snackbar | Skip removal animation | |
| Deleted placeholder | Show a temporary tombstone before removal | |

**User's choice:** Removal animation followed by snackbar.

---

## the agent's Discretion

- Exact icons, strings, durations, easing, spacing, and accessible announcements.
- Internal repository/DAO/ViewModel implementation and App Function result mapping.
- Whether normal human completion automatically scrolls to Completed; automatic reveal is locked for live Agent completion.

## Deferred Ideas

None. The discussion stayed within Phase 2 scope.
