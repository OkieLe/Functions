---
quick_id: 260807-jkd
description: Rename the canonical persisted SDK diagnostics Room database file to diagnostic-history.db
status: complete
---

# Quick Task Plan

## Objective

Make `diagnostic-history.db` the one canonical Room file for persisted SDK
diagnostic history. This is an intentional fresh-database rename: the
superseded `agent-sdk-diagnostic-history-v1.db` file is an ignored obsolete
input, with no migration, import, dual-read, or compatibility path.

## Verified Current Surface

`DiagnosticStore.DATABASE_NAME` currently opens
`agent-sdk-diagnostic-history-v1.db`. Exact canonical-name assertions exist in
`DiagnosticHistoryStorageTest` and `DiagnosticHistoryPersistenceTest`. The
instrumented persistence test currently treats the pre-v1 SDK name and the
Explorer name as obsolete; after the rename, its obsolete SDK fixture must use
the v1 name. `TodoDiagnosticStoreIsolationTest` currently deletes the pre-v1
SDK name as obsolete, which would delete the new canonical file; its obsolete
cleanup list must instead contain the v1 name and must not contain
`diagnostic-history.db`. Its Todo close/reopen isolation behavior remains
required.

Focused `README.md`, `docs/`, and Explorer README searches found diagnostics
descriptions but no exact old database filename, so this task makes no
user-facing documentation edit.

## Source Coverage Audit

| Source | Required item | Coverage |
|---|---|---|
| GOAL | Canonical persisted SDK diagnostics database is `diagnostic-history.db` | Task 1 updates the production Room default and its exact checks. |
| REQ | SDK diagnostics history remains persistent across close/reopen | Task 1 retains and runs the storage and instrumented reopen tests. |
| RESEARCH | Keep SDK diagnostics isolated from Todo and Explorer persistence | Task 1 revises obsolete-file fixtures without adding storage interoperability. |
| CONTEXT | Fresh database-name change; no migration, import, or dual-read behavior | Task 1 explicitly changes only the selected Room filename and obsolete-input fixtures. |

## Task 1 — Rename the canonical store and preserve persistence/isolation contracts

**Files:**
`agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt`,
`agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt`,
`agent-sdk-api/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt`,
`app/src/androidTest/java/io/github/ole/todo/data/TodoDiagnosticStoreIsolationTest.kt`.

1. Change `DiagnosticStore.DATABASE_NAME` to `diagnostic-history.db`, leaving
   its `open` default and Room builder as the sole canonical-open path. Do not
   add a Room migration, file copy/import, fallback open, dual-read, or
   compatibility alias: opening the new filename must begin a fresh SDK
   history database.
2. Update the exact canonical-name assertion in
   `DiagnosticHistoryStorageTest` to `diagnostic-history.db`, while retaining
   the existing append, close, reopen, and retained redacted-record assertions.
3. Update `DiagnosticHistoryPersistenceTest` so its clean canonical constant
   and exact assertion are `diagnostic-history.db`; change its obsolete SDK
   fixture constant to `agent-sdk-diagnostic-history-v1.db`; retain
   `explorer-history.db` as the separate obsolete Explorer fixture. Preserve
   the test’s seeded-obsolete-files behavior and clean public client reopen
   checks, proving the new canonical history is not hydrated from either
   obsolete file.
4. Replace the SDK entry in `TodoDiagnosticStoreIsolationTest`’s obsolete
   cleanup/seed list with `agent-sdk-diagnostic-history-v1.db`, keeping
   `explorer-history.db`. Ensure `diagnostic-history.db` is never in that
   obsolete list, so Todo isolation cleanup does not delete the new canonical
   SDK database. Retain the Todo create/complete/close/reopen assertion and
   SDK lifecycle call.
5. Scan production, unit-test, and instrumented-test Kotlin/Java source for
   the two SDK filenames. The current v1 filename may remain only where it is
   deliberately identified as an obsolete fixture/cleanup target; the new
   canonical filename must be the production constant and canonical-name test
   expectation. Confirm documentation still has no exact old-name reference;
   do not change documentation unless such a reference is introduced by this
   work.

**Verify:**
Run `./gradlew :agent-sdk-api:testDebugUnitTest`; run
`./gradlew :agent-sdk-api:connectedDebugAndroidTest :app:connectedDebugAndroidTest`
on an available Android 16/API 36+ emulator; then run
`rg -n -g '*.kt' -g '*.java' 'agent-sdk-diagnostic-history-v1\\.db|agent-sdk-diagnostic-history\\.db|diagnostic-history\\.db' agent-sdk-api/src app/src` and inspect that `diagnostic-history.db` is canonical while the v1 filename occurs solely in obsolete-fixture/cleanup contexts.

**Done:** `DiagnosticStore` opens `diagnostic-history.db` by default; all
exact canonical assertions agree; `agent-sdk-diagnostic-history-v1.db` is
handled only as an obsolete ignored/cleanup fixture; no test cleanup deletes
the canonical file; SDK history still survives close/reopen; and SDK vs
Todo/Explorer persistence isolation remains covered without a migration,
import, or dual-read path.

## Completion Criteria

- The only production default database filename is `diagnostic-history.db`.
- The superseded v1 file and Explorer file are ignored obsolete inputs in the
  persistence and Todo-isolation instrumentation coverage.
- Unit and instrumented persistence/isolation checks retain their existing
  behavioral assertions under the new canonical filename.
- No user-facing documentation update is needed because none names either old
  SDK database filename.
