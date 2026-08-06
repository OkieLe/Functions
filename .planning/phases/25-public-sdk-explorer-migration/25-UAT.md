---
status: testing
phase: 25-public-sdk-explorer-migration
source: [25-VERIFICATION.md]
started: 2026-08-06T01:39:41Z
updated: 2026-08-06T01:39:41Z
---

## Current Test

number: 1
name: Live package-scoped workflow and SDK-history recreation
expected: |
  On Android 16+, use a permitted provider package to complete package entry, discovery, supported-argument preparation, review, and one approval. Open history, leave Explorer, relaunch it, and reopen history. Each state is distinct, repeated approval cannot dispatch again, the correlation record persists in SDK history, and recovery never replays or falls back to another target.
awaiting: user response

## Tests

### 1. Live package-scoped workflow and SDK-history recreation
expected: On Android 16+, complete a permitted package-scoped invocation, leave and relaunch Explorer, then confirm its SDK diagnostic history still shows the same correlation record without any local-history cache, clear, replay, or fallback action.
result: pending

## Summary

total: 1
passed: 0
issues: 0
pending: 1
skipped: 0
blocked: 0

## Gaps

