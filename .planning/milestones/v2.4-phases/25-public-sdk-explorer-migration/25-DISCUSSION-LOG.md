# Phase 25: Public-SDK Explorer Migration - Discussion Log

> **Audit trail only.** Decisions are captured in CONTEXT.md.

**Date:** 2026-08-05
**Phase:** 25-public-sdk-explorer-migration
**Areas discussed:** Package-scoped discovery, Preparation and confirmation, Approval and recovery, History migration and boundary proof

## Decisions

- Exact package entry with explicit discovery; separate results, empty, and typed-failure screens.
- Live validation, supported forms only, immutable prepared SDK snapshots, and Back discards authority.
- Approval is one-shot; outcomes provide recovery only through a fresh public SDK flow.
- SDK-owned bounded history replaces Explorer Room history; strict source/build guards enforce the boundary.

## Deferred Ideas

- No global catalog, raw JSON fallback, recursive schema rendering, local history cache, or automatic retry/replay.
