---
status: testing
phase: 03-find-and-list
source: [03-VERIFICATION.md]
started: 2026-07-22T02:19:01Z
updated: 2026-07-22T02:19:01Z
---

## Current Test

number: 1
name: Installed external query invocation and live proof
expected: |
  With the Todo UI open on the installed API 36 build, invoke valid and invalid
  listTodosBefore and searchTodos calls from an authorized external App Functions
  caller. The caller receives the documented ordered TodoQueryResult or typed
  invalid-argument error. The UI shows exactly one input-free function/count or
  actionable error message per live call, changes or highlights no Todo row, and
  replays no prior query message after the activity is reopened.
awaiting: user response

## Tests

### 1. Installed external query invocation and live proof
expected: With the Todo UI open, valid and invalid listTodosBefore and searchTodos calls return the documented results/errors, show sanitized sequential live feedback, cause no row effects, and do not replay after reopening.
result: [pending]

## Summary

total: 1
passed: 0
issues: 0
pending: 1
skipped: 0
blocked: 0

## Gaps
