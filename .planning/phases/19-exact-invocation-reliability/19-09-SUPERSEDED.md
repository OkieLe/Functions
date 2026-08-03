---
phase: 19-exact-invocation-reliability
plan: "09"
status: superseded
superseded_by: [19-10, 19-11]
depends_on: [19-07]
files_modified:
  - agent-sdk-android/build.gradle.kts
  - agent-sdk-android/proguard-rules.pro
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
autonomous: true
gap_closure: true
requirements: [RUN-01, RUN-02, RUN-03, RUN-04]
must_haves:
  truths:
    - "A rebuilt ordinary release AAR exposes precisely the two documented AppFunctionSdk.create overloads as its application-facing public/protected surface."
    - "The archive-wide gate inspects every class and every public/protected declaration with a positive allowlist, reporting the binary owner and declaration for a violation."
    - "No public/protected release declaration exposes Android metadata, raw request, cancellation, OutcomeReceiver, coroutine execution, diagnostics, or transport-control authority."
    - "Full Phase 19 local and artifact verification passes while the API-36+ privileged runtime window stays explicitly unrun."
  artifacts:
    - path: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
      provides: authoritative full release-AAR exported-surface positive-allowlist gate
    - path: agent-sdk-android/proguard-rules.pro
      provides: release retention rules compatible with Java physical access control
  key_links:
    - from: AndroidSdkAbiTest
      to: agent-sdk-android-release.aar/classes.jar
      via: rebuilt archive enumeration plus declaration-level positive allowlist
      pattern: "classes.jar"
---

<objective>
Make the release-AAR ABI gate authoritative for the completed Java boundary and run the full Phase 19 verification matrix.

Purpose: RUN-04 closes only on the ordinary rebuilt consumer artifact, never through package filtering, obfuscation names, Kotlin source visibility, or source-only annotations.
Output: Positive-allowlist AAR scan, release configuration compatible with Java access control, and complete local/artifact verification evidence.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@.planning/ROADMAP.md
@.planning/REQUIREMENTS.md
@.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md
@.planning/phases/19-exact-invocation-reliability/19-VALIDATION.md
@.planning/phases/19-exact-invocation-reliability/19-VERIFICATION.md
@.planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md
@.planning/phases/19-exact-invocation-reliability/19-07-SUMMARY.md
@agent-sdk-android/build.gradle.kts
@agent-sdk-android/proguard-rules.pro
@agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
</context>

<tasks>

<task type="tracer" tdd="true">
  <name>Task 1: Certify one rebuilt AAR through an archive-wide positive allowlist</name>
  <files>agent-sdk-android/build.gradle.kts, agent-sdk-android/proguard-rules.pro, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt</files>
  <behavior>
    - The gate rebuilds the normal minified release AAR, enumerates every classes.jar class including short R8 names, and examines each public/protected class, constructor, field, nested type, and method.
    - The permitted application declarations are exactly AppFunctionSdk.create(Context): AppFunctionSdkClient and AppFunctionSdk.create(Context, DiagnosticsConfiguration): AppFunctionSdkClient, plus compiler-required object mechanics recorded from that artifact.
    - Adding any public/protected application declaration, or a signature carrying Android metadata, request, cancellation, OutcomeReceiver, coroutine execution, diagnostics implementation, or transport control, fails and names the owning binary declaration.
  </behavior>
  <action>Start by making the archive gate fail against a deliberate test-only compiled fixture or controlled declaration, then implement an archive-wide declaration model with no class-name exclusion between ZIP enumeration and analysis. Build the normal release AAR, extract classes.jar read-only, inspect class modifiers and every public/protected declaration with javap or an equivalent JDK bytecode reader, and apply a positive allowlist rooted in the exact two facade factory signatures. Treat every additional application declaration as a failure; additionally label prohibited authority-bearing signatures so diagnostics remain actionable. Keep R8 enabled only as normal consumer packaging and retain factory signatures without access-widening rules; Java package/private and private nesting remain the access-control proof. Assert cleanup of temporary extraction and preserve the gate's ability to report obfuscated owners.</action>
  <verify>
    <automated>./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'</automated>
  </verify>
  <done>The ordinary rebuilt release AAR passes only when every public/protected application declaration belongs to the exact documented factory facade and no invocation-control authority is bytecode-accessible.</done>
</task>

<task type="auto" tdd="true">
  <name>Task 2: Run the complete Phase 19 behavioral and artifact regression matrix</name>
  <files>agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt</files>
  <behavior>
    - Full API, host-fixture, Android unit, Java-boundary, and rebuilt-AAR checks pass together after the Java migration.
    - The reliability matrix's API-36+ privileged App Functions row remains explicitly unrun rather than being inferred from local or artifact checks.
  </behavior>
  <action>Add a regression assertion that connects the source-level Java boundary checks to the rebuilt archive gate's exact facade contract, then run the complete command from 19-VALIDATION.md. Rerun the focused stale/no-substitute, no-replay, cancellation/terminal-winner, diagnostics fail-open, discovery/conversion, public host-fixture, and ABI suites as part of the final Phase 19 evidence. Preserve D-13's evidence classification: local and artifact success must not change the privileged API-36+ runtime row. Report any environment-only inability to run a required Gradle command as an execution blocker rather than certifying RUN-04.
  </action>
  <verify>
    <automated>./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest</automated>
  </verify>
  <done>RUN-01 through RUN-04 are locally and artifact-proven by the full Phase 19 matrix, while the separately deferred privileged runtime proof remains honestly unrun.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| SDK consumer → rebuilt release AAR | A consumer can call every exported JVM declaration, including obfuscated classes. |
| ABI verifier → archive | The verifier must make its decision from the artifact, not package names or source visibility. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|-----------|----------|-----------|----------|-------------|-----------------|
| T-19-24 | Elevation of privilege | exported AAR declaration | high | mitigate | Task 1 permits only the two exact factories and rejects all other public/protected application exports. |
| T-19-25 | Tampering | R8/release configuration | high | mitigate | Task 1 verifies the normal minified artifact without access-widening rules. |
| T-19-26 | Repudiation | release ABI evidence | medium | mitigate | Task 1 reports the binary owner and declaration; Task 2 runs the full matrix. |
| T-19-SC | Tampering | package installs | low | accept | No package installation occurs. |
</threat_model>

<verification>
Run the full validation command in Task 2, inspect the rebuilt release AAR with the positive-allowlist test, and retain the privileged API-36+ evidence as unrun.
</verification>

<success_criteria>
Strict RUN-04 is proven only by a fully rebuilt release AAR whose entire exported JVM surface is the two documented host factories, with all Phase 19 behavior still passing its complete automated matrix.
</success_criteria>

<source_audit>

| Source | ID | Feature/requirement | Plan | Status | Notes |
|--------|----|---------------------|------|--------|-------|
| GOAL | — | Exact, at-most-once confirmed invocation without Android implementation leakage | 19-06, 19-07, 19-09 | COVERED | Diagnostics, the atomic Java runtime, and final artifact proof form one executable path. |
| REQ | RUN-01 | Immediate exact target revalidation with no substitute | 19-07, 19-09 | COVERED | The atomic runtime preserves stale proof; the final matrix reruns it. |
| REQ | RUN-02 | At-most-one dispatch and explicit uncertainty | 19-07, 19-09 | COVERED | One Java dispatch transition and no-replay coverage are retained. |
| REQ | RUN-03 | Cancellation propagation and one terminal result | 19-07, 19-09 | COVERED | Java signal/terminal runtime and full regression retain the contract. |
| REQ | RUN-04 | Private Android/platform transport seams | 19-06, 19-07, 19-09 | COVERED | Java access boundary precedes the archive-wide exact-facade allowlist. |
| RESEARCH | physical boundary finding | Kotlin visibility and R8 cannot establish JVM access control | 19-06, 19-07, 19-09 | COVERED | Java package/private implementation is the selected boundary. |
| RESEARCH | runtime evidence | API-36+ privileged proof remains distinct | 19-07, 19-09 | COVERED | D-13 evidence classification is retained. |
| CONTEXT | D-01, D-02, D-03, D-04, D-16 | Cancellation, terminal winner, consumption | 19-07, 19-09 | COVERED | Atomic Java invocation behavior and regression matrix cite the decisions. |
| CONTEXT | D-05, D-06, D-07, D-08, D-15, D-17 | Exact stale proof | 19-07, 19-09 | COVERED | Atomic runtime preserves issued-target-only proof. |
| CONTEXT | D-09, D-10, D-11, D-12 | Uncertainty, correlation, recovery, fail-open diagnostics | 19-06, 19-07, 19-09 | COVERED | Persistence and terminal behavior remain connected. |
| CONTEXT | D-13, D-14 | Honest evidence and internal/test-only controls | 19-06, 19-07, 19-09 | COVERED | Test adapters remain test-only and the artifact gate is authoritative. |
</source_audit>

<output>
Create `.planning/phases/19-exact-invocation-reliability/19-09-SUMMARY.md` when done.
</output>
