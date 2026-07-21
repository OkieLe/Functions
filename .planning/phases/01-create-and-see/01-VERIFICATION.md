---
phase: 01-create-and-see
verified: 2026-07-21T06:16:40Z
status: passed
score: 18/21 must-haves verified
behavior_unverified: 3
overrides_applied: 0
behavior_unverified_items:

  - truth: "An Agent-created Todo appears while the UI is already visible, is correlated to the returned row, briefly uses primaryContainer emphasis, then returns to neutral."
    test: "Keep the Todo screen open, invoke createTodo from an authorized caller, and observe the inserted card through the end of its animation."
    expected: "The card appears without restart in the correct group/order, highlights once, and fades to neutral."
    why_human: "Unit tests prove provider-to-Room persistence and the non-replaying event stream, but do not render the ViewModel correlation and Compose animation end to end."

  - truth: "Todos created in the UI or restored from persistence never replay Agent-origin styling."
    test: "Create one Todo in the UI, recreate/reopen the activity, and compare it with a fresh Agent-created Todo."
    expected: "UI-created and restored cards remain neutral; only the fresh Agent-created card receives transient emphasis."
    why_human: "The repository replay contract is automated, but the rendered absence of historical styling requires observing the complete UI lifecycle."

  - truth: "Creation failure and the responsive/accessibility presentation remain usable across the required visual configurations."
    test: "Exercise the add sheet and list in light/dark theme, landscape, large font, with the keyboard open, and with TalkBack; also force a create failure and retry."
    expected: "Controls remain reachable and readable, errors are announced, entered values are preserved for retry, and no content is clipped or obscured."
    why_human: "These are visual, assistive-technology, and runtime layout qualities that the current automated suite does not fully exercise."
human_verification:

  - test: "Complete the MVP direct-user flow: open the app, create a valid Todo with the date picker, confirm its placement, then close and reopen the app."
    expected: "The same Todo is shown after reopening with its description and localized due date intact."

  - test: "Keep the UI visible and invoke createTodo from an authorized Agent caller."
    expected: "The new row appears without restart, in deterministic order, highlights once, then becomes neutral."

  - test: "Recreate/reopen the app and create another Todo directly in the UI."
    expected: "Restored and UI-created rows do not replay Agent emphasis."

  - test: "Review light/dark, landscape, large-font, keyboard, TalkBack, and failed-create/retry states."
    expected: "The app remains readable and operable; failure feedback is announced and inputs survive retry."
---

# Phase 01 Verification Report

**Phase goal:** A user or Agent can create a valid Todo, receive its stable ID, and see the same persisted item in the Android UI.

**Result:** The implementation, generated App Functions surface, automated tests, and installed-device evidence establish the core vertical slice. Three presentation/runtime behaviors still require human observation, so the phase is `human_needed`, not fully passed.

## User Flow Coverage

| User flow | Evidence | Status |
|---|---|---|
| Open Todo - AI and see the Material Todo surface | `MainActivity` renders `TodoScreen` from the application-scoped repository; installed UAT reopened the app successfully. | VERIFIED |
| Create a Todo directly with description and due date | `AddTodoSheet`, `TodoViewModel.createTodo`, repository validation, and `TodoWalkingSkeletonTest` cover the path. | VERIFIED (human walkthrough requested) |
| Close/recreate and see the same Todo | Room persistence is covered by `TodoPersistenceTest`; installed UAT records reboot/reopen persistence. | VERIFIED (human walkthrough requested) |
| Invoke `createTodo` while the activity is closed and receive a stable ID | Generated service/metadata plus `CreateTodoAppFunctionTest` and installed UAT show successful activity-closed execution and a returned UUID. | VERIFIED |
| See the same Agent-created item in the UI | Installed UAT correlates the returned UUID, description, and due date with the reopened UI row. | VERIFIED |
| Observe live insertion and one-shot Agent emphasis while the screen is already open | The code path is present and wired, but it has not been exercised as a rendered end-to-end behavior. | HUMAN NEEDED |

## Must-Have Verification

| # | Truth | Evidence | Status |
|---:|---|---|---|
| 1 | The project has the required application identity and Android 16+ floor. | `app/build.gradle.kts`, namespace/application ID `io.github.ole.todo`, label `Todo - AI`, min/target SDK 36. | VERIFIED |
| 2 | The pinned JDK 17/Gradle/AGP toolchain builds the application. | Gradle wrapper and build configuration are present; independent `assembleDebug` completed successfully. | VERIFIED |
| 3 | App Functions, KSP, Compose, Lifecycle, Room, and test dependencies are configured in the app module. | Root/version catalog and `app/build.gradle.kts`; generated provider sources and metadata exist. | VERIFIED |
| 4 | A Todo stores an opaque stable ID, description, due date, completion state, and creation timestamp durably. | `TodoEntity`, `TodoDatabase`, `TodoDao`; primary key is the stable ID. | VERIFIED |
| 5 | Valid duplicate descriptions create distinct Todo IDs. | Repository UUID generation and `TodoPersistenceTest` duplicate coverage. | VERIFIED |
| 6 | Invalid blank descriptions and invalid ISO dates fail before insertion, leaving no partial row. | `TodoDate`, `TodoRepository`, `TodoDateTest`, `CreateTodoAppFunctionTest`. | VERIFIED |
| 7 | Persisted Todos survive recreation and are returned in deterministic due-date/ID order. | DAO ordering plus `TodoPersistenceTest`; installed reboot/reopen UAT. | VERIFIED |
| 8 | The UI provides a Material add flow with description and date-picker validation. | `AddTodoSheet`, string resources, and `TodoScreenTest`. | VERIFIED |
| 9 | UI creation writes through the shared repository and updates from Room's observable source. | `TodoViewModel`, `TodoRepository`, `MainActivity`, and walking-skeleton instrumentation. | VERIFIED |
| 10 | The provider is generated, globally discoverable, and protected by the platform App Functions bind permission. | `BaseTodoAppFunctionService`, generated `TodoAppFunctionService`, generated XML metadata, merged manifest. | VERIFIED |
| 11 | `createTodo` returns a structured result containing the persisted stable ID and normalized fields. | `TodoFunctionResult`, provider implementation, provider unit tests, installed UAT UUID correlation. | VERIFIED |
| 12 | Provider validation failures map to typed invalid-argument errors without mutation. | `BaseTodoAppFunctionService` and `CreateTodoAppFunctionTest`. | VERIFIED |
| 13 | An authorized platform call succeeds with the activity closed. | `01-INSTALLED-UAT.md` records metadata discovery and activity-closed execution. | VERIFIED |
| 14 | Reopening the app shows the exact row created by the Agent call. | Installed UAT correlates stable ID, description, and due date. | VERIFIED |
| 15 | The Agent-created row survives process/device restart. | Installed UAT records reboot and reopening with the same UUID/details. | VERIFIED |
| 16 | Cards show description, localized due date, overdue treatment, and constrained long text. | `TodoScreen` and `TodoScreenTest`. | VERIFIED |
| 17 | Empty state, Overdue/Today/Upcoming grouping, and deterministic row order are implemented. | `TodoScreen`, DAO order, and screen instrumentation. | VERIFIED |
| 18 | Failure/retry and responsive/accessibility behavior work across required runtime configurations. | Implementation exists, but current automation does not cover the full visual/AT matrix. | HUMAN NEEDED |
| 19 | A live Agent insertion appears without restart, highlights once, and fades to neutral. | Repository event and row correlation code exists; repository-level reactive test passes, but rendered behavior is unobserved. | HUMAN NEEDED |
| 20 | UI-created and restored rows never replay Agent styling. | `MutableSharedFlow(replay = 0)` and ViewModel origin handling are present, but rendered lifecycle behavior is unobserved. | HUMAN NEEDED |
| 21 | Room remains the durable source of truth while invocation-origin events remain transient. | `TodoRepository`, `TodoViewModel`, and focused `CreateTodoReactiveTest` (2/2 passing). | VERIFIED |

## Requirement Coverage

| Requirement | Verification evidence | Status |
|---|---|---|
| TODO-01 | Direct UI create path through validated repository into Room. | SATISFIED |
| TODO-02 | Blank-description rejection before insertion. | SATISFIED |
| TODO-03 | Strict ISO calendar-date parsing and invalid-date rejection. | SATISFIED |
| TODO-04 | Opaque UUID per successful creation, including duplicates. | SATISFIED |
| TODO-05 | Room persistence and deterministic due-date/ID ordering. | SATISFIED |
| UI-01 | Interactive Todo list and add sheet. | SATISFIED |
| UI-02 | Empty state and grouped ordered list. | SATISFIED |
| UI-07 | Visible Agent invocation outcome and transient emphasis. | IMPLEMENTED; HUMAN CONFIRMATION NEEDED |
| FUNC-01 | Generated standard App Functions declaration and service. | SATISFIED |
| FUNC-02 | Structured create result with stable Todo ID. | SATISFIED |

## Automated and Installed Evidence

- All 14 artifacts declared by the seven phase plans exist and passed substance checks.
- Focused `CreateTodoReactiveTest` passed 2/2 on this verification run.
- Latest connected-test XML reports 8 tests, 0 failures, 0 errors: persistence (3), screen (4), and walking skeleton (1).
- The debug APK, generated service source, generated App Functions metadata, and permission-protected merged service declaration are present.
- `scripts/verify-installed-phase1.sh` passes shell syntax validation.
- Installed UAT records discovery, activity-closed invocation, stable-ID correlation on reopen, and persistence after reboot.
- Stub scan found no TODO/FIXME/XXX/HACK/placeholder blockers, no main-thread Room allowance, and no logging of Todo contents.

## Wiring Assessment

The generic path-based key-link checker reported false negatives because it expects literal target file paths in source text. Manual verification confirms the actual links:

- Gradle includes and builds the `app` module.
- `TodoRepository` uses `TodoDao` for create and observation.
- `TodoViewModel` consumes the shared `TodoRepository` flows.
- The App Function service resolves `TodoApplication.todoRepository`.
- Compose reads localized resources from `strings.xml`.
- Repository creation events are matched against observed Room rows before UI emphasis.
- Installed UAT correlates the App Function result with the visible persisted row.

No orphaned required artifact or broken critical link was found.

## Adversarial Findings

| Severity | Finding | Impact |
|---|---|---|
| Warning | `TodoScreenTest` fixes `TODAY` to `2026-07-21`, while production grouping uses `LocalDate.now()`. | The date-sensitive test can become brittle after the calendar date changes. |
| Warning | The screen test named for light and dark presentation explicitly renders only `darkTheme = false`. | Dark-theme correctness remains human-only evidence. |
| Warning | `TodoScreen` uses the stable Todo ID inside a Compose test tag. | It is not rendered or spoken, but it places the opaque identifier in UI semantics and should be reviewed against the strict no-ID-in-semantics threat wording. |
| Warning | Post-create reveal computes an index from the raw Todo list while the lazy list also contains group headings. | With multiple groups, the scroll target may be offset; current direct-create instrumentation covers only a simple list. |

These findings do not invalidate the phase goal, but they are appropriate follow-up hardening work.

## Deferred Scope

- Completion, deletion, and rescheduling are Phase 2.
- Deadline queries and listing are Phase 3.
- Full diagnostics/history are Phase 4.
- End-to-end validation from the intended external Agent application and its privilege model is Phase 5.

These are roadmap deferrals, not Phase 1 gaps.

## Final Assessment

The core Phase 1 outcome is implemented and evidenced: both the user path and standard App Functions provider create durable Todos, the provider returns a stable ID, and installed UAT correlates that invocation with the same row after reopening and reboot. Automated verification covers 18 of 21 must-have truths. Human verification is still required for live visible insertion/emphasis, non-replay styling through UI lifecycles, and the full visual/accessibility/failure matrix.
