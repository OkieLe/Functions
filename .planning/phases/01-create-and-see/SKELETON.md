# Walking Skeleton — Functions Todo

**Phase:** 1
**Generated:** 2026-07-20

## Capability Proven End-to-End

> A human can create a dated Todo through the Compose UI, an authorized platform caller can create one while the activity is closed, and both items are read from the same file-backed Room database and shown in **Todo - AI**.

## Architectural Decisions

| Decision | Choice | Rationale |
|---|---|---|
| Framework | Native Android, Kotlin, Jetpack Compose Material 3, API 36 | The product exists to exercise Android 16 App Functions and needs a directly observable native UI. |
| Data layer | Room 2.8.4 with a single application-scoped `TodoRepository` | A file-backed observable store survives process recreation and gives UI and App Functions one source of truth. |
| Auth | Android system-managed App Functions permissions | The provider must retain `BIND_APP_FUNCTION_SERVICE`; the external privileged Agent remains outside this repository. |
| External execution | Jetpack App Functions 1.0.0-alpha10 generated service | `@AppFunctionServiceEntryPoint` supplies the current provider/metadata bridge without a custom Binder protocol. |
| Runtime target | Local API 36 emulator/device installed with `adb` | Installed metadata and activity-closed execution are authoritative; local `AppFunctionTestRule` remains a fast simulation. |
| Directory layout | One `app` module with `data/local`, `domain`, `appfunctions`, and `ui` packages | Feature seams stay explicit without introducing multi-module or DI-framework setup before the first end-to-end proof. |

## Stack Touched in Phase 1

- [ ] Project scaffold — Gradle 9.5, AGP 9.3, built-in Kotlin, KSP, build, lint, and test source sets
- [ ] Routing/application entry — launcher `MainActivity` and application-owned container
- [ ] Database — one real Room write and observable/file-reopen read
- [ ] UI — FAB, modal creation sheet, Material date picker, and persisted list
- [ ] App Function — generated `createTodo` service, metadata, typed result/error, and shared repository
- [ ] Installed environment — API 36 metadata inspection and activity-closed execution captured in `01-INSTALLED-UAT.md`

## Out of Scope (Deferred to Later Slices)

- Completion, rescheduling, deletion, and stable-ID display/copy
- Deadline listing and partial-description search
- Persistent invocation diagnostics and in-app contract reference
- Runtime function controls, diagnostics export, and history retention controls
- Accounts, cloud synchronization, reminders, recurring Todos, and collaboration
- The external privileged AI Agent application and its final end-to-end UAT

## Subsequent Slice Plan

Phase 1 reaches the skeleton through seven dependency-ordered plans: buildable final identity, durable Todo core, direct UI creation, App Function creation, installed lifecycle proof, approved UI refinement, and reactive Agent feedback.

Each later phase adds one vertical slice on top of this skeleton without altering its architectural decisions:

- Phase 2: Complete, reschedule, and delete exactly one Todo by stable ID.
- Phase 3: Recover stable IDs through deterministic deadline and description queries.
- Phase 4: Discover the complete function contract and inspect persistent invocation evidence.
- Phase 5: Prove installed cold-start behavior and the full contract with the intended external Agent.
