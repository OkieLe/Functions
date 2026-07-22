---
status: testing
phase: 04-discover-and-diagnose
source: [04-VERIFICATION.md]
started: 2026-07-22T06:01:15Z
updated: 2026-07-22T06:01:15Z
---

## Current Test

number: 1
name: Installed discovery and closed-activity execution
expected: |
  Exactly six documented functions are discoverable; calls execute without an activity and produce visible success or typed-failure history.
awaiting: user response

## Tests

### 1. Installed discovery and closed-activity execution

expected: With Todo - AI closed, authorized Android App Functions tooling discovers exactly createTodo, completeTodo, deleteTodo, changeTodoDueDate, listTodosBefore, and searchTodos; calls execute without opening an activity and appear in Diagnostics > History.
result: pending

### 2. Diagnostics visual and large-font usability

expected: At normal and large font sizes, History and Contract remain readable and scrollable; newest-first status, inputs, timestamps, complete results or typed errors are clear; stable IDs copy correctly; all six contract cards are usable.
result: pending

## Summary

total: 2
passed: 0
issues: 0
pending: 2
skipped: 0
blocked: 0

## Gaps

