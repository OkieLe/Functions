---
phase: 19-exact-invocation-reliability
plan: "07"
status: superseded
superseded_by: [19-10, 19-11]
depends_on: [19-06]
files_modified:
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaAndroidRuntime.java
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidArgumentEncoderTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
autonomous: true
gap_closure: true
requirements: [RUN-01, RUN-02, RUN-03, RUN-04]
must_haves:
  truths:
    - "Both documented AppFunctionSdk.create overloads remain the only application-owned public construction entry points, and their clients expose only portable SDK values."
    - "An SDK-issued prepared call is consumed once, rechecked only against its original target, dispatched at most once, and never rediscovered, replayed, or substituted."
    - "Host cancellation reaches the platform call immediately; callback, cancellation, timeout, decoding, and synchronous-fault races record one terminal result while a cancelled awaiter receives CancellationException."
    - "Android metadata, raw requests, cancellation signals, callbacks, result decoding, issued witnesses, discovery controls, and race controls are owned by package-private/private Java or test source."
  artifacts:
    - path: agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaAndroidRuntime.java
      provides: package-private discovery, issued-witness, exact-proof, conversion, invocation, cancellation, callback, terminal-arbitration, decoding, and diagnostic-observation runtime
    - path: agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
      provides: facade containing only the two documented factory overloads and package-local Java delegation
    - path: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
      provides: reflection-only proof that implementation authority is not consumer-callable
  key_links:
    - from: AppFunctionSdk.create(Context, DiagnosticsConfiguration)
      to: JavaAndroidRuntime
      via: same-package package-private Java construction returning AppFunctionSdkClient
      pattern: "JavaAndroidRuntime"
    - from: JavaAndroidRuntime prepared call
      to: AppFunctionManager.executeAppFunction
      via: one private production dispatch transition using the issued raw witness
      pattern: "executeAppFunction"
    - from: cancelled host continuation
      to: bridge-owned CancellationSignal and terminal observer
      via: idempotent cancellation listener plus first-terminal arbiter
      pattern: "CancellationSignal"
---

<objective>
Atomically move the complete Android discovery-to-terminal-invocation graph into one Java package-private runtime while retaining every Phase 19 exactness, one-shot, cancellation, and diagnostic behavior.

Purpose: RUN-04 cannot be established while discovery authority and the remaining invocation runtime are split across Kotlin implementation classes. This plan completes the physical access-control migration as one executable unit; Plan 19-09 then treats the rebuilt AAR as the final strict authority.
Output: One package-private Java runtime, a two-factory Kotlin facade, test-only deterministic controls, and behavioral/boundary regression coverage.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@.planning/ROADMAP.md
@.planning/REQUIREMENTS.md
@.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md
@.planning/phases/19-exact-invocation-reliability/19-RESEARCH.md
@.planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md
@.planning/phases/19-exact-invocation-reliability/19-VALIDATION.md
@.planning/phases/19-exact-invocation-reliability/19-06-SUMMARY.md
@agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
@agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
@agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
</context>

<tasks>

<task type="tracer" tdd="true">
  <name>Task 1: Run one confirmed issued call end-to-end through the Java package-private runtime</name>
  <reversibility rating="costly">D-01, D-02, D-03, D-04, D-05, D-06, D-07, D-08, D-09, D-10, D-11, D-12, D-15, D-16, and D-17 define the non-negotiable host behavior preserved by this atomic migration.</reversibility>
  <files>agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt, agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaAndroidRuntime.java, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt</files>
  <behavior>
    - Both documented factory overloads return AppFunctionSdkClient; discovery, SDK-issued selection, preparation, immediate recheck, and one execution use only portable host values at their public boundary.
    - Disappearance, duplicate or malformed fresh evidence, package/function/schema/enabled-state/scope mismatch, or unavailable exact proof returns StaleSelection, makes zero requests, and cannot choose a replacement target.
    - A prepared call is consumed before recheck; confirmed evidence uses its original issued raw witness for one platform request; platform success/error callbacks, timeout, decode failure, synchronous execution fault, and cancellation cannot make another request.
    - Cancellation calls the bridge-owned signal immediately. The cancelled awaiter observes CancellationException, while the first terminal record is retained internally and every post-dispatch terminal result has one diagnostic correlation ID.
  </behavior>
  <action>Begin with the end-to-end public-flow and deterministic race tests, then replace the Kotlin main implementation graph with one package-private Java top-level runtime and private nested helpers. It must own Android manager discovery, raw AppFunctionMetadata identity/witness storage, canonical normalization and argument conversion, API-37 enabled-state evidence, exact-proof classification, prepared-call consumption, request construction, the sole execution site, CancellationSignal, OutcomeReceiver, coroutine bridge, terminal arbiter, result decoding, and fail-open terminal observation. Preserve D-01 immediate signal propagation; D-02 first-terminal-wins; D-03 and D-16 caller-cancellation versus recorded-terminal semantics; D-04 one-shot consumption; D-05, D-06, D-07, D-08, D-15, and D-17 exact issued-target proof with stale/no-substitute mapping and stable-field-only fallback; D-09 no replay; D-10 correlation; D-11 recovery guidance; and D-12 observer isolation. Reduce AppFunctionSdk.kt to exactly the two documented factories plus package-local delegation. Do not leave any Kotlin main-source discovery gateway, executor, callback, raw witness, or transport-bearing helper as migration authority.</action>
  <verify>
    <automated>./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidDiscoveryClientTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'</automated>
  </verify>
  <done>One confirmed portable host flow traverses the Java-enforced runtime end to end: it rechecks only the issued target, dispatches once at most, handles cancellation/terminal races deterministically, and retains no consumer-callable Android invocation authority.</done>
</task>

<task type="auto" tdd="true">
  <name>Task 2: Retain conversion semantics and confine deterministic controls to test source</name>
  <files>agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaAndroidRuntime.java, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidArgumentEncoderTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt</files>
  <behavior>
    - Existing valid and invalid portable argument cases keep their encoded request data or closed conversion diagnostic, and metadata normalization retains deterministic schemas and unsupported-shape handling.
    - Deterministic clocks, executors, discovery gateways, raw callbacks, cancellation controls, and reflection adapters are available only from test source; tests access package-private Java implementation by reflection where required.
    - Java and Kotlin consumer fixtures can call the two documented factories, while reflection finds no public/protected application implementation owner that accepts raw metadata, request, cancellation, callback, coroutine-control, or diagnostics transport values.
  </behavior>
  <action>Port the established encoder and metadata-normalizer behavior into private Java runtime helpers, preserving null, recursive-reference, array/object, unsupported-value, ordering, and portable diagnostic semantics. Apply D-14 by moving every deterministic platform/race control and any reflection adapter to test source; production Java methods must not receive test controls from consumers. Extend reflection-only and Java-consumer-fixture tests to exercise the facade without exposing internal types. Keep diagnostics behavior from 19-06 connected to the Java terminal observer, retaining D-10 correlation and D-12 fail-open observation. The archive-wide AAR scan is deliberately not a substitute in this task; it remains the final strict RUN-04 authority in Plan 19-09.</action>
  <verify>
    <automated>./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidArgumentEncoderTest' --tests 'io.github.ole.agentsdk.android.AndroidMetadataNormalizerTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest' --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'</automated>
  </verify>
  <done>Portable conversion and metadata behavior remain regression-proven, tests own all deterministic transport controls, and source-level reflection verifies the Java physical boundary before artifact certification.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| portable host facade → Java Android runtime | Portable selection and invocation cross to private Android authority. |
| fresh platform evidence → issued prepared call | Evidence can prove only the original issued identity, never select a replacement. |
| host cancellation → Android platform call | An untrusted timing event crosses to one non-idempotent platform request and terminal record. |
| test source → runtime | Deterministic controls may drive tests but must not ship as consumer authority. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|-----------|----------|-----------|----------|-------------|-----------------|
| T-19-18 | Elevation of privilege | metadata, issued witness, request, callback, and cancellation runtime | high | mitigate | Tasks 1–2 place all Android authority in package-private/private Java and test controls in test source. |
| T-19-19 | Tampering | exact fresh-proof and dispatch transition | high | mitigate | Task 1 preserves issued-witness-only recheck, stale rejection, one-shot consumption, and one execution transition. |
| T-19-20 | Repudiation | terminal result diagnostics | medium | mitigate | Tasks 1–2 preserve first-terminal arbitration, correlation IDs, and fail-open observation. |
| T-19-SC | Tampering | package installs | low | accept | No package installation occurs. |
</threat_model>

<verification>
Run the focused discovery, exactness, no-replay, cancellation, conversion, metadata, Java-boundary, and diagnostics suites. Per D-13, retain the API-36+ privileged-runtime row as explicitly unrun; Plan 19-09 rebuilds and scans the full consumer AAR as RUN-04's final strict authority.
</verification>

<success_criteria>
The complete discovery-to-terminal invocation runtime is physically inaccessible to JVM consumers except through the two documented factories, while all exactness, at-most-once, cancellation, correlation, and fail-open diagnostic behavior remains proven locally.
</success_criteria>

<output>
Create `.planning/phases/19-exact-invocation-reliability/19-07-SUMMARY.md` when done.
</output>
