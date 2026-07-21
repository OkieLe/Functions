---
status: testing
phase: 01-create-and-see
source: [01-VERIFICATION.md]
started: 2026-07-21T06:18:33Z
updated: 2026-07-21T06:18:33Z
---

## Current Test

number: 1
name: Direct create and reopen flow
expected: |
  A Todo created with a valid description and Material date picker appears in its correct group with a localized date, then remains unchanged after closing and reopening Todo - AI.
awaiting: user response

## Tests

### 1. Direct create and reopen flow
expected: A Todo created with the date picker appears in deterministic order and remains visible with the same description and localized due date after reopening the app.
result: pending

### 2. Live Agent insertion, highlight, and fade
expected: With Todo - AI already visible, an authorized createTodo invocation inserts the row without restart in the correct group, highlights it once with primary-container emphasis, then fades it to neutral.
result: pending

### 3. No highlight replay
expected: Recreated/restored rows and Todos created directly in the UI remain neutral; only a fresh Agent-created row receives transient emphasis.
result: pending

### 4. Visual, accessibility, responsive, and retry behavior
expected: Light/dark, landscape, large-font, keyboard, and TalkBack presentations remain readable and operable; a forced persistence failure is announced, preserves entered values, and permits retry.
result: pending

## Summary

total: 4
passed: 0
issues: 0
pending: 4
skipped: 0
blocked: 0

## Gaps
