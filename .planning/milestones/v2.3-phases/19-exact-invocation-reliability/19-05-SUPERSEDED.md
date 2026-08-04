---
phase: 19-exact-invocation-reliability
plan: "05"
type: execute
wave: 4
depends_on: [19-04]
files_modified:
  - agent-sdk-android/build.gradle.kts
  - agent-sdk-android/proguard-rules.pro
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
autonomous: true
gap_closure: true
requirements: [RUN-04]
must_haves:
  truths:
    - "A Java or Kotlin consumer of the assembled release AAR can use the documented AppFunctionSdk.create host factories, while Android metadata, raw request/callback, cancellation, and execution-control authority remains bytecode-inaccessible."
    - "The exact-issued-target, single-dispatch, cancellation, first-terminal-wins, and fail-open diagnostic behavior from Phase 19 remains intact after the implementation seam is made JVM-private."
    - "The ABI regression test inventories every class and every public/protected declaration in release classes.jar, positively permits only the documented facade contract and signature-safe dependencies, and reports the owning leaked declaration."
  artifacts:
    - path: agent-sdk-android/proguard-rules.pro
      provides: release shrinker policy that retains the documented facade without widening implementation accessibility
    - path: agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
      provides: public host facade with release-private construction, discovery, and dispatch controls
    - path: agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
      provides: release-private Android request, callback, cancellation, and terminal-arbitration implementation
    - path: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
      provides: complete release-AAR exported-JVM-surface regression gate
  key_links:
    - from: AppFunctionSdk.create overloads
      to: AppFunctionSdkClient
      via: exact documented Java signatures retained by the release keep policy
      pattern: "AppFunctionSdk.create"
    - from: private Android invocation runtime
      to: AppFunctionManager.executeAppFunction
      via: the existing sole production dispatch route, reached only after an issued-target recheck
      pattern: "executeAppFunction"
    - from: AndroidSdkAbiTest
      to: release AAR classes.jar
      via: archive-wide class enumeration and declaration-level allowlist classification
      pattern: "classes.jar"
---

<objective>
Close the remaining RUN-04 artifact blocker: make the actual release AAR export only the documented host facade and make a complete-surface ABI test reject any reintroduced Android invocation-control seam.

Purpose: Plan 19-04 hid stable implementation names, but R8-repackaged public classes remained callable. Bytecode accessibility, not naming or Kotlin-source visibility, is the consumer boundary.
Output: A release-private Android implementation, test-only deterministic access where needed, and an archive-wide positive-allowlist ABI regression gate.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@.planning/PROJECT.md
@.planning/ROADMAP.md
@.planning/STATE.md
@.planning/REQUIREMENTS.md
@.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md
@.planning/phases/19-exact-invocation-reliability/19-RESEARCH.md
@.planning/phases/19-exact-invocation-reliability/19-VALIDATION.md
@.planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md
@.planning/phases/19-exact-invocation-reliability/19-04-SUMMARY.md
</context>

<tasks>

<task type="tracer" tdd="true">
  <name>Task 1: Deliver one release-private confirmed invocation through the documented facade</name>
  <read_first>
    - agent-sdk-android/build.gradle.kts — release AAR assembly and test-task ordering
    - agent-sdk-android/proguard-rules.pro — current facade keep rule and accessibility policy
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt — public factories and internal injection seams
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt — sole dispatch/cancellation/terminal path
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt — issued raw-metadata authority
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt — end-to-end exact-target behavior
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt — cancellation and no-replay behavior
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt — deterministic platform fixture controls
  </read_first>
  <files>agent-sdk-android/build.gradle.kts, agent-sdk-android/proguard-rules.pro, agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt, agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt, agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt</files>
  <behavior>
    - A client constructed by either documented AppFunctionSdk.create overload completes the existing issued-target confirmation path without a consumer-supplied Android dependency, raw metadata, callback, cancellation signal, executor, scheduler, clock, or discovery fixture.
    - The confirmed call still performs D-05/D-07/D-08/D-15 exact proof immediately before the D-01 sole Android dispatch; D-02/D-04 retain one consumed call and one terminal winner.
    - A cancelled host wait follows D-03/D-09/D-10/D-16: it propagates cancellation to Android, records the internal correlated terminal result, and presents CancellationException to the cancelled caller; D-12 observer failures remain fail-open.
  </behavior>
  <action>Start RED by adapting the focused tests to prove the same production behavior through the public host workflow plus test-source-only access to the private implementation, rather than compiling against a release-visible injection API. Refactor AppFunctionSdk, AndroidInvocationBridge, and CapabilityRegistry so raw metadata witnesses, Android request/callback objects, cancellation signals, timing/executor controls, and test discovery controls have private JVM access in production bytecode. Relocate deterministic hooks to test source; a test may use narrowly scoped reflective access to a private seam when required to drive race ordering, but that helper must never be packaged in main or expose a new host entry point. Set release shrinker rules to retain exactly the two documented AppFunctionSdk.create overloads and their required portable result types, while preventing optimizer access widening of implementation code. Do not use obfuscation as the boundary and do not use source-only JVM hiding annotations. Preserve D-01 through D-17, especially D-14: tests must continue to demonstrate the existing Phase 19 effects without granting an SDK consumer invocation-control authority.</action>
  <verify>
    <automated>./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'</automated>
  </verify>
  <acceptance_criteria>
    - Both documented create overloads still return AppFunctionSdkClient from the minified release artifact.
    - Focused exactness, no-retry, cancellation, terminal-observation, and diagnostics-observer tests pass using the refactored test fixture.
    - The release policy contains no rule that permits implementation access widening.
    - Per D-01 through D-17 and RUN-04, production invocation controls are private in JVM bytecode and test controls exist only under test source.
  </acceptance_criteria>
  <done>The real public construction-to-dispatch path is preserved while implementation authority is inaccessible to release-AAR consumers, satisfying the behavioral side of RUN-04.</done>
</task>

<task type="auto" tdd="true">
  <name>Task 2: Make the ABI gate certify the complete exported JVM surface</name>
  <read_first>
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt — current AAR extraction, javap invocation, and incomplete package filtering
    - agent-sdk-android/proguard-rules.pro — documented facade signatures that the test must allow positively
    - .planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md — concrete a.* and b.* leaks and the required RUN-04 repair
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt — portable client return contract
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt — documented diagnostics configuration type used by the factory
  </read_first>
  <files>agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt</files>
  <behavior>
    - The test enumerates every class entry in the rebuilt release classes.jar, including repackaged short-name classes, and reads every public/protected constructor, field, nested type, and method declaration.
    - The only permitted release-visible facade is AppFunctionSdk with its exact documented create(Context) and create(Context, DiagnosticsConfiguration) declarations, their AppFunctionSdkClient result, and required safe Java/Kotlin object mechanics.
    - Any additional exported declaration, or any declaration referencing Android App Function metadata/request/callback/cancellation or coroutine/execution-control types, fails with the binary class and declaration in the diagnostic.
  </behavior>
  <action>Replace the class-name filtering approach with a complete classes.jar exported-surface model. After rebuilding the ordinary release AAR, enumerate every class file, inspect each with javap, retain a structured record of every public/protected declaration, and classify records using a positive allowlist for the documented facade rather than a package-prefix assumption. Define the permitted factory signatures exactly, including their Context, DiagnosticsConfiguration, and AppFunctionSdkClient contract, and explicitly account for any compiler-required facade member discovered by the release artifact. Treat all other exported application declarations as a failure even if their parameter types look portable, then separately classify forbidden Android metadata, platform request, callback, CancellationSignal, and coroutine/executor/scheduler/clock controls to give an actionable reason. The test must identify repackaged class names and member signatures in its assertion output, preserve read-only archive extraction and cleanup, and run against the same R8-minified AAR consumers receive. This implements the missing complete-surface proof from VERIFICATION.md and RUN-04 without reliance on obfuscation or @JvmSynthetic.</action>
  <verify>
    <automated>./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'</automated>
  </verify>
  <acceptance_criteria>
    - The test has no package-prefix exclusion between archive enumeration and declaration analysis.
    - Deliberately adding a release-visible declaration with an Android invocation-control signature makes the focused ABI test fail and name its owner.
    - The rebuilt normal release AAR passes only with the exact documented facade and safe dependency signatures.
    - RUN-04 evidence derives from all exported JVM declarations, including R8-repackaged classes.
  </acceptance_criteria>
  <done>The ABI gate prevents the original a.* and b.* class of regression and any future public/protected Android invocation-control seam in the actual release artifact.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| SDK consumer → minified release AAR | Consumer code may call every JVM-public/protected member; names and Kotlin visibility are not access control. |
| test source → production bytecode | Deterministic fakes may prove behavior but must not ship as callable Android authority. |
| ABI test → release classes.jar | The gate must measure the full artifact an SDK consumer receives, not a selected source package. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|----------|----------|-----------|----------|-------------|-----------------|
| T-19-12 | Elevation of privilege | AppFunctionSdk and invocation implementation bytecode | high | mitigate | Task 1 constrains implementation classes and members to JVM-private access and retains only documented factory construction. |
| T-19-13 | Tampering | R8/ProGuard release policy | high | mitigate | Task 1 removes access-widening policy and checks the minified production AAR. |
| T-19-14 | Information disclosure | release classes.jar signatures | high | mitigate | Task 2 inventories every exported declaration and rejects Android metadata, transport, callback, cancellation, and execution controls. |
| T-19-15 | Repudiation | AndroidSdkAbiTest | medium | mitigate | Task 2 records the owning binary name and declaration for each prohibited export. |
| T-19-SC | Tampering | package installs | low | accept | This gap closure installs no package. |
</threat_model>

<verification>
Run the focused behavior and full exported-surface commands for both tasks, then run the complete Phase 19 regression gate: `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest`. Reinspect the generated release classes.jar through AndroidSdkAbiTest; do not represent the still-deferred API-36+ privileged runtime window as artifact evidence.
</verification>

<success_criteria>
RUN-04 is closed only when the ordinary minified release AAR exposes the documented AppFunctionSdk host facade and safe dependency signatures, exposes no public/protected Android invocation-control seam anywhere in classes.jar, and retains the already-verified exact, one-shot, cancellation, and deterministic-terminal behavior.
</success_criteria>

<source_audit>

| Source | ID | Feature/requirement | Plan | Status | Notes |
|--------|----|---------------------|------|--------|-------|
| GOAL | — | Exact, at-most-once confirmed invocation with no Android implementation leak | 19-05 Task 1 | COVERED | Refactor keeps the established production path while changing its accessibility. |
| REQ | RUN-04 | Platform permissions, metadata witnesses, callbacks, and transport stay behind private testable seams | 19-05 Tasks 1–2 | COVERED | Task 1 changes bytecode accessibility; Task 2 scans the entire actual release artifact. |
| RESEARCH | responsibility map | Exact proof and physical dispatch/cancellation remain Android-internal; terminal behavior stays internal | 19-05 Task 1 | COVERED | The refactor preserves tier ownership and relocates deterministic controls to test source. |
| RESEARCH | release evidence | Artifact proof must inspect the shipped AAR and retain the API-36+ runtime status honestly | 19-05 Task 2 | COVERED | The artifact gate uses rebuilt classes.jar; deferred live proof is not changed. |
| CONTEXT | D-01–D-04, D-16 | Cancellation, terminal winner, outcome semantics, and consumed prepared call | 19-05 Task 1 | COVERED | Behavior block and action preserve the existing host contract. |
| CONTEXT | D-05–D-08, D-15, D-17 | Exact issued-target proof and closed stale behavior | 19-05 Task 1 | COVERED | Test refactor retains exactness proof before sole dispatch. |
| CONTEXT | D-09–D-12 | No retry, correlation, recovery guidance, and fail-open diagnostics | 19-05 Task 1 | COVERED | Focused tests remain required after visibility changes. |
| CONTEXT | D-13–D-14 | Deterministic local test seams; defer API-36+ proof; no public controls | 19-05 Tasks 1–2 | COVERED | Test-only controls and complete release check enforce the locked boundary. |
</source_audit>

<output>
Create `.planning/phases/19-exact-invocation-reliability/19-05-SUMMARY.md` when done.

Artifacts this phase produces:
- A minified release AAR whose complete exported JVM surface is limited to the documented AppFunctionSdk facade.
- JVM-private Android invocation implementation and test-source-only deterministic controls.
- An archive-wide AndroidSdkAbiTest regression gate that reports every leaked owner/declaration.
</output>
