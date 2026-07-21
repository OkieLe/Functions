---
status: testing
phase: 02-manage-by-stable-id
source: [02-VERIFICATION.md]
started: 2026-07-21T08:54:41Z
updated: 2026-07-21T08:54:41Z
---

## Current Test

number: 1
name: MVP direct-human exact-ID flow
expected: |
  Only the selected stable ID changes, every result is immediately visible,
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
