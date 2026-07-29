---
phase: 09-confirmed-single-flight-invocation
source: roadmap-requirements-and-phase-artifacts
status: complete
---

# Phase 9 Research: Confirmed Single-Flight Invocation

## Goal and Boundaries

Phase 9 turns Phase 8's validated `CanonicalArguments` and `AppFunctionData` serializer into an explicitly confirmed invocation flow. Every dispatch must be bound to a freshly reviewed immutable target and arguments. Execution must remain provider-neutral and must not add automatic retries, raw payload editing, or implicit confirmation. Phase 10 owns durable sanitized history; Phase 9 should expose an event/result seam that history can consume without storing raw cross-app content.

Requirements are EXEC-01 through EXEC-06: review exact package/function/canonical arguments; re-review after metadata or enabled-state drift; dispatch only the frozen reviewed request; prevent duplicate/concurrent calls and restored authorization; render bounded structured success; and classify failures without retrying uncertain calls.

## Existing Seams and Reusable Patterns

- `CatalogViewModel.detail(FunctionKey)` resolves a function only from the current coherent snapshot. A form route should capture the current `CatalogFunction`/raw metadata snapshot and never re-resolve silently at confirmation.
- Phase 8 provides `FormSchema`, `ArgumentDraft`, `FormValidator`, `CanonicalArguments`, and `AppFunctionArgumentSerializer`. Validation must run again immediately before review creation and again after fresh metadata/enabled-state revalidation.
- `AppFunctionGateway` already isolates AndroidX alpha10 and exposes `hasTargetMetadata`, `isTargetEnabled`, and smoke execution. Add a provider-neutral invocation method returning structured success/error, rather than leaking `AppFunctionManager` into UI.
- `SmokeStateMachine` demonstrates the required compare-and-set single-flight pattern: `Ready -> Reviewing(token) -> Dispatching(frozen request) -> terminal`, with authorization consumed before suspension. Its token is ephemeral and not restorable, so recreation cannot replay a call.

## Recommended State Machine

Use an immutable `ReviewedInvocation` containing `FunctionKey`, canonical argument summary/data, metadata identity/version if available, and a one-time authorization token. Recommended states:

`Unavailable/Editing -> Reviewing(reviewedRequest, token) -> Revalidating -> Dispatching(frozenRequest) -> Succeeded(result) | Failed(typedCategory) | Unknown`

- `Reviewing` is created only from a valid Phase 8 result.
- Confirmation atomically consumes the token and transitions to `Revalidating`; a second tap observes non-reviewing state and returns false.
- Revalidation calls targeted metadata and enabled-state checks. Any missing target, changed schema/requiredness, disabled target, or serializer mismatch returns a contract-changed failure and clears the review; the user must return to form/review.
- Dispatch receives only the frozen serialized request. Never rebuild arguments from mutable UI state after confirmation.
- `Dispatching` is non-reentrant and disables confirmation controls. Process recreation must not restore a token or dispatching authorization; if Phase 10 persistence is present, an interrupted pre-dispatch attempt becomes `Unknown`, never replayed.
- Do not retry on timeout, cancellation ambiguity, binder/platform error, or provider error. Surface the typed category and offer only a new explicit review cycle.

## Result and Error Mapping

Define provider-neutral result DTOs with bounded tree nodes: scalar values supported by the transport, nested objects up to an explicit depth/node budget, and `Unsupported(path, reason)` or `Truncated(path, limit)` nodes for everything outside the display boundary. Never expose raw `AppFunctionData`/GenericDocument objects to Compose.

Map alpha10 outcomes into stable categories such as `MetadataChanged`, `Disabled`, `PermissionDenied`, `Unsupported`, `ProviderError`, `PlatformError`, `TimeoutOrUnknown`, and `MalformedResult`. Preserve cancellation semantics for coroutine cancellation, but classify non-cancellation exceptions deterministically. Do not include provider messages, exception extras, stack traces, or raw result payloads in future history.

## UI and Review Contract

The review screen must show the exact package, function identifier, field paths, presence (`omitted`, `explicit null`, `entered`), canonical type, and bounded shape summary. It must provide one explicit Confirm action and a Back/edit path. It must not show a raw serialized payload, credentials, provider-specific controls, or an implicit execute-on-save path. After confirmation, show progress and then a structured bounded result or typed error; no automatic retry button should dispatch the old request.

## Concurrency and Test Strategy

Unit-test the state machine with a controllable fake dispatcher:

1. repeated concurrent `confirm(token)` calls produce exactly one dispatcher call;
2. stale/wrong tokens, restored state, and confirm-after-terminal return false;
3. metadata/enabled drift blocks dispatch and requires a new review;
4. the dispatcher receives the exact frozen target and canonical arguments, not later draft mutations;
5. success maps bounded scalar/object results and marks unsupported/truncated nodes;
6. every failure category is terminal for that authorization cycle and no retry occurs;
7. cancellation/uncertain completion never replays automatically.

Compose tests should prove review text order, confirm disabling while dispatching, error/result visibility, and absence of raw payload/retry/execute affordances. Instrumented tests must separately verify installed metadata drift and one actual provider result; no test should combine review approval, duplicate-tap, and provider mutation claims into one ambiguous assertion.

## Installed Verification Boundaries

Installed evidence requires fresh approval for each interaction sequence. Verify one supported target: open form, review exact request, change metadata/enabled state if the fixture supports it, confirm once, and observe one result/error. Verify duplicate taps/concurrent confirmation with UI only; never invoke twice to prove prevention. Record FunctionKey, target package, review contents, revalidation outcome, dispatch count, bounded result/error category, and absence of retry. Keep ADB/build/deployment authority separate from human authorization and do not claim provider state/history persistence until Phase 10 evidence exists.

## Risks and Open Decisions

- Alpha10 response metadata/value APIs may expose more types than the bounded UI contract; inspect and normalize at a standalone result boundary just as Phase 8 did for arguments.
- A timeout or process death after Binder dispatch is inherently uncertain. Treat it as `Unknown` and require a fresh review; never infer success or retry.
- If metadata lacks a stable version, compare normalized schema identity plus enabled state and target key. A mismatch must invalidate the review.
- Keep authorization tokens in ViewModel memory only. Saved-state restoration may restore display drafts, but never a confirmed token or dispatching state.
