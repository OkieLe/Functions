---
status: testing
phase: 02-manage-by-stable-id
source: [02-VERIFICATION.md]
started: 2026-07-21T08:54:41Z
updated: 2026-07-21T09:30:56Z
---

## Current Test

number: 1
name: MVP direct-human exact-ID flow
expected: |
  Only the selected stable ID changes, every result is immediately visible,
  the Completed header aligns with the other section headers,
  and durable state remains correct after reopening.
awaiting: user response

## Tests

### 1. MVP direct-human exact-ID flow
expected: Create duplicate-description Todos, view/copy their IDs, complete one, reschedule pending and completed items, cancel then confirm a named deletion. Only the selected stable ID should change, every result should be immediately visible, and durable state should remain correct after reopening.
result: [pending]

### 2. Live Agent feedback and typed failure flow
expected: With the UI open, invoke all three mutation App Functions, then invoke an unknown ID and an invalid date. Success responses should match the visibly changed or deleted Todo; completion and rescheduling should reveal and highlight the right row; deletion should remove and name it; failures should leave state unchanged.
result: [pending]

## Summary

total: 2
passed: 0
issues: 0
pending: 2
skipped: 0
blocked: 0

## Gaps

- truth: "The Completed section header is aligned with the other Todo section headers during the exact-ID management flow"
  status: resolved
  reason: "User reported: The Completed section header is not aligned with other section headers"
  severity: cosmetic
  test: 1
  root_cause: "The Completed header is a Material 3 TextButton without a contentPadding override, so its default 12dp start padding shifts the label right; ordinary date headers are direct Text children with vertical-only padding."
  artifacts:
    - path: "app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt"
      issue: "Completed uses TextButton default horizontal content padding while ordinary headers have no equivalent inset."
    - path: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt"
      issue: "Completed behavior is covered, but horizontal alignment is not asserted."
  missing:
    - "Explicitly control the Completed button's internal content padding while preserving its full-row 48dp click target."
    - "Add an instrumented assertion comparing the left bounds of an ordinary section label and the Completed label."
  debug_session: ".planning/debug/completed-header-alignment.md"
