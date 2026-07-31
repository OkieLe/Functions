# Phase 16: Runtime Policy & Filtered Viewports - Discussion Log

> **Audit trail only.** Decisions are captured in CONTEXT.md.

**Date:** 2026-07-31
**Phase:** 16-Runtime Policy & Filtered Viewports
**Areas discussed:** Capture policy, overflow behavior, filters, time bounds, cursors

---

## Decisions

- Caller-configurable bounded shared request/result limit; capture remains explicitly enabled by one switch.
- Oversize capture stores neither payload and is marked safely skipped.
- Filters combine with AND; time bounds are inclusive.
- Cursor fixes page-one snapshot; invalid/mismatched cursors return a distinct result.
- Policy updates apply only to later invocation attempts.

## Deferred Ideas

None.
