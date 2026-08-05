---
status: testing
phase: 24-clean-slate-sdk-diagnostics
source: [24-VERIFICATION.md]
started: 2026-08-05T09:37:29Z
updated: 2026-08-05T09:37:29Z
---

## Current Test

number: 1
name: Actual cross-store history open
expected: |
  A configured SDK client calls diagnosticHistory(DiagnosticHistoryQuery()) while obsolete SDK and Explorer diagnostic filenames exist, returns a clean public page from agent-sdk-diagnostic-history-v1.db, and leaves the reopened Todo's ID, description, due date, and completed state identical.
awaiting: user response

## Tests

### 1. Actual cross-store history open
expected: A real SDK history read coexists with obsolete diagnostic filenames and leaves the reopened Todo row unchanged.
result: pending

## Summary

total: 1
passed: 0
issues: 0
pending: 1
skipped: 0
blocked: 0

## Gaps

- The committed Todo isolation instrumentation test creates and closes the client but does not call the lazy `diagnosticHistory()` path. Verify this behavior manually or add it to `TodoDiagnosticStoreIsolationTest` before closing Phase 24.
