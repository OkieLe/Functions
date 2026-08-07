---
status: resolved
trigger: "Fix the three agent-sdk-api defects found in review and commit each fix separately."
created: 2026-08-07
updated: 2026-08-07
---

# SDK API Review Findings

## Symptoms

- Expected: opted-in durable diagnostic history retains every accepted terminal record. Actual: `DiagnosticController` discards a terminal when its 64-item writer channel is full.
- Expected: cancellation diagnostics distinguish whether Android dispatch was actually entered. Actual: `AndroidInvocationBridge` sets `dispatchStarted` before `executor.execute`, so cancellation in that interval is mislabeled as after-dispatch.
- Expected: a public SDK client safely supports concurrent discovery and selection. Actual: `AndroidAuthorityRegistry` and `AndroidDiscoveryAuthority` mutate identity maps/deques without synchronization.

## Current Focus

reasoning_checkpoint:
  hypothesis: "`AndroidAuthorityRegistry` mutates three non-thread-safe identity collections and `AndroidDiscoveryAuthority` mutates `selectionObservers` without synchronization; concurrent discovery and selection can race, so every collection access must be covered by its owner lock and discovery recording plus issue must share an authority lock."
  confirming_evidence:
    - "`AndroidAuthorityRegistry.record` changes `snapshots`, `selections`, and `order`, while `issue`, `descriptorFor`, and `rawMetadataFor` access the same maps without a lock."
    - "`AndroidDiscoveryAuthority.discover` records `selectionObservers` and registry witnesses while `issue` reads the observer and issues a selection, with no common synchronization."
  falsification_test: "A source-level regression should fail if any authority collection operation loses its synchronized boundary; a bounded concurrent registry test should retain all selections when fewer than 64 snapshots are recorded."
  fix_rationale: "Synchronizing registry operations protects its identity maps/deque, and an authority lock makes observer recording and registry issuance coherent for one client instance without altering public APIs or identity semantics."
  blind_spots: "The platform discovery call remains outside the lock by design, so simultaneous discoveries can complete in either order; only witness registration and selection state need atomicity."
  candidate_causes:
    - "code: mutable Java identity collections are accessed concurrently without synchronization."
    - "environment: concurrent caller threads expose the collection race, but no Android configuration causes it."
  and_gate: "yes — the failure requires both the missing code synchronization and overlapping client calls."
bug_class: concurrency
next_action: Resolved after approved Android end-to-end verification; session retained as the closeout record.

## Constraints

- Commit each of the three fixes separately, with its focused tests included in the corresponding commit.
- Preserve the Android facade and existing public API compatibility.

## Evidence

- timestamp: 2026-08-07
  checked: Android end-to-end SDK client workflow
  found: The human verifier approved creation of the public SDK client, discovery of a known app function, and selection of that function.
  implication: The final acceptance gate for the three committed fixes is satisfied; the session is resolved without further production changes.

- timestamp: 2026-08-07
  checked: `DiagnosticController.observeTerminal` and existing `DiagnosticControllerTest` hooks
  found: `observeTerminal` uses `Channel(capacity = 64)` and ignores `queue.trySend(queued)`; the existing `beforeAppend` hook can deterministically hold the sole writer after it receives the first item.
  implication: A queue-saturation test can directly prove or disprove terminal loss without changing production behavior.
- timestamp: 2026-08-07
  checked: `AndroidInvocationBridge.invoke`, `AndroidAuthorityRegistry`, and `AndroidDiscoveryAuthority`
  found: `dispatchStarted` is set before `executor.execute`; the registry's identity maps/deques and `selectionObservers` map have no synchronization.
  implication: The other two review findings are code-level, respectively an admission-order race and concurrent shared-state mutation; each needs its own focused reproduction after the queue defect.
- timestamp: 2026-08-07
  checked: focused `DiagnosticControllerTest.acceptedTerminalsAreNotLostWhenTheWriterQueueIsSaturated`
  found: The test failed at its `assertEquals(66, records.size)` assertion after submitting one held terminal plus 65 queued terminals.
  implication: The bounded channel's silent `trySend` rejection is a reproducible root cause of accepted diagnostic loss.
- timestamp: 2026-08-07
  checked: complete `AndroidInvocationBridge`, `AndroidInvocationPlatformBridge`, and invocation test fixture
  found: The bridge's `Executor` abstraction has no way to mark the actual Android handoff, while its only production implementation invokes `manager.executeAppFunction` inside `execute`.
  implication: A private executor callback can make the dispatch boundary precise and let a fixture deterministically cancel before Android receives the request.
- timestamp: 2026-08-07
  checked: `AndroidInvocationNoRetryTest.cancellationBeforeExecutorPlatformHandoffIsRecordedAsBeforeDispatch`
  found: With the original early marker restored, the deterministic test failed; after reapplying the executor-owned handoff marker it passed, along with `AndroidInvocationBridgeTest`.
  implication: The callback placement, rather than an unrelated test change, determines the cancellation classification.
- timestamp: 2026-08-07
  checked: `AndroidAuthorityRegistryTest` before and after synchronization
  found: Before the fix, the explicit-boundary test failed and the bounded 32-thread registry admission test threw `ArrayIndexOutOfBoundsException`; after locking, both passed and the concurrent test passed five consecutive runs.
  implication: Unsynchronized identity collection access is directly reproducible and the owner locks eliminate the observed structural race.

## Resolution

root_cause: "`AndroidAuthorityRegistry` and `AndroidDiscoveryAuthority` accessed mutable identity collections without synchronization, allowing concurrent discovery and selection to corrupt or lose authority witnesses."
fix: "Synchronized registry collection operations and added one authority lock around observer registration, witness recording, selection, and selection lookups."
oracle_type: "derived — an issued selection must retain its exact descriptor and metadata witness while fewer than the documented 64 snapshots are admitted."
verification: |
  target_test: { result: pass, suite: "AndroidAuthorityRegistryTest" }
  mutation_check: { result: skipped, reason_if_skipped: "No Stryker configuration or executable is present in this Gradle/Kotlin project." }
  no_op_deletion: { result: pass, deletion_justified_by_rca: false, evidence: "The diff adds synchronization boundaries and a concurrent regression; no behavior is deleted or short-circuited." }
  adjacent_tests: { result: pass, suites_run: ["AndroidAuthorityRegistryTest", "StagedWorkflowTracerTest", "agent-sdk-api:testDebugUnitTest"] }
  revert_and_reconfirm: { result: pass, bug_returned_on_revert: true, fixed_on_reapply: true, evidence: "The regression failed before the exact lock diff with an ArrayIndexOutOfBoundsException and passed after it was applied." }
  guardrail_verdict: accepted
files_changed:
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAuthorityRegistryTest.kt

## Prevention

- why_not_caught: No prior concurrent public-client acceptance check exercised the shared authority witness collections while discovery and selection overlapped.
- recurrence_guard: `AndroidAuthorityRegistryTest` retains explicit synchronization-boundary and bounded concurrent-admission regressions; approved Android end-to-end discovery and selection confirms the public client workflow remains usable.
