# Phase 21: Consumer Release Readiness - Context

**Gathered:** 2026-08-04
**Status:** Ready for planning

<domain>
## Phase Boundary

Prove that the redesigned v2.3 SDK can be consumed as a packaged, minified release artifact; maintain explicit compatibility and reliability evidence; and give future Explorer owners a public-API fit assessment without migrating Explorer production code.

</domain>

<decisions>
## Implementation Decisions

### Compatibility baseline
- **D-01:** Guard two release contracts separately: the Android-free `agent-sdk-api` ABI and the two supported Android `AppFunctionSdk.create` facade factories. — **Reversibility:** costly — changing either published boundary affects external host consumers and their migration path.
- **D-02:** An unintended API/ABI diff fails normal SDK release verification; baseline updates require an explicit reviewed change.
- **D-03:** An intentional compatibility-baseline update requires both a reviewed API diff and consumer migration guidance. — **Reversibility:** costly — the checked baseline and migration guidance become the public release record.
- **D-04:** Preserve focused release contract tests for stable public semantics that ABI/API snapshots cannot detect: outcome codes, one-shot invocation/no replay, and diagnostics privacy/fail-open behavior.

### Released-artifact consumer fixture
- **D-05:** Use an artifact-only standalone host fixture: it compiles against produced API JAR and minified Android AAR outputs, with no `project(...)` SDK dependency, internal API, or SDK test-support import. — **Reversibility:** costly — relaxing this boundary would no longer prove external consumer usability.
- **D-06:** Produce the release artifacts in the same verification build, then resolve only those packaged outputs from the clean consumer fixture.
- **D-07:** The fixture must compile and run a small API-36 smoke test that constructs the SDK from the minified artifact and completes a controlled public workflow.
- **D-08:** The smoke test verifies supported construction and public workflow behavior only; privileged dispatch is tracked separately in the reliability evidence matrix.

### Reliability evidence matrix
- **D-09:** Maintain a structured claim × environment matrix with `passed`, `unrun`, `not applicable`, and `blocked` statuses; every row includes a short reason plus a command or evidence artifact.
- **D-10:** Each matrix row maps a concrete release claim (such as compatibility, artifact consumption, invocation, or diagnostics/history) to each applicable environment: local JVM, Robolectric, API-36 device/emulator, and privileged AOSP.
- **D-11:** Keep the matrix as a version-controlled SDK release document, updated whenever its cited command or evidence changes.
- **D-12:** Privileged-AOSP proof remains explicitly `unrun` and non-blocking for v2.3, with its prerequisite and owner documented; it is a deferred privileged-host integration concern rather than evidence that may be omitted.

### Explorer-fit assessment
- **D-13:** Update the existing Explorer adoption guide with a flow-by-flow v2.3 public-SDK assessment backed by a compilable public-only fixture; do not add an Explorer-module integration. — **Reversibility:** costly — this guide becomes the canonical handoff for the later production migration.
- **D-14:** For catalog, confirmation, invocation, diagnostics, and history, explicitly label fit as directly supported, host adaptation required, or deferred/out of scope. Do not imply undocumented SDK workarounds.
- **D-15:** Provide one checked public-API scenario per assessed flow in the non-privileged, non-production fixture.

### the agent's Discretion
- Exact Gradle task names, artifact-resolution mechanics, compatibility-diff tooling configuration, matrix document name/layout, and test-fixture implementation may follow existing project patterns, provided the locked consumer boundary and evidence semantics hold.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone and inherited contracts
- `.planning/ROADMAP.md` §Phase 21 — fixed goal, REL-01 through REL-04, dependencies, and success criteria.
- `.planning/REQUIREMENTS.md` §Consumer Release Readiness — release-readiness acceptance scope and constraints.
- `.planning/phases/18-public-contract-reset/18-CONTEXT.md` — intentional v2.3 public API break, staged workflow, and public-only fixture decisions.
- `.planning/phases/19-exact-invocation-reliability/19-CONTEXT.md` — exact-target, cancellation, one-dispatch, no-replay, and deferred API-36+ evidence decisions.
- `.planning/phases/20-durable-diagnostics/20-CONTEXT.md` — diagnostics public boundary, privacy, fail-open behavior, and history decisions.

### Existing release and consumer evidence
- `agent-sdk-api/build.gradle.kts` — enabled Kotlin ABI validation and established API baseline configuration.
- `agent-sdk-api/api/agent-sdk-api.api` — approved v2.3 Android-free public API baseline.
- `agent-sdk-android/build.gradle.kts` — minified release AAR setup and release-artifact build dependency.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` — current supported Android facade inspection scope.
- `agent-sdk-host-fixture/build.gradle.kts` — existing consumer fixture module and authority-forgery guard pattern.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` — existing public host workflow proof to evolve into artifact-only coverage.

### Explorer adoption handoff
- `docs/agent-sdk-explorer-adoption.md` — existing future-Explorer guide that must be updated from the retired direct API to the staged v2.3 public API and disposition table.
- `docs/sdk-v2.3-migration.md` — v2.3 public workflow and migration contract that the release readiness work must preserve.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `agent-sdk-api` ABI validation and `agent-sdk-api/api/agent-sdk-api.api`: existing Android-free compatibility baseline.
- `AndroidSdkAbiTest`: release-AAR extraction and focused facade inspection pattern that already treats only two factories as supported Android ABI.
- `agent-sdk-host-fixture`: isolated consumer workflow test and negative authority-forgery compile check that can be extended into clean artifact consumption.
- `docs/agent-sdk-explorer-adoption.md`: established home for the future Explorer adoption contract.

### Established Patterns
- `agent-sdk-android` release builds are minified and explicitly retain the public factory facade; implementation bytecode is unsupported.
- Public host values are Android-free, while platform and Room details remain private.
- Exact one-dispatch/no automatic replay and observational, fail-open diagnostics are release semantics, not merely implementation details.

### Integration Points
- Gradle module wiring must produce release artifacts before the standalone host fixture resolves them.
- Compatibility checks complement the API baseline with the Android facade inspection and focused semantic contract tests.
- The adoption guide and fixture provide the future Explorer handoff without adding an Explorer SDK dependency or production migration.

</code_context>

<specifics>
## Specific Ideas

- The reliability matrix must make unrun or unavailable runtime evidence visible rather than silently treating it as coverage.
- The consumer smoke test is intentionally not privileged-dispatch proof; the matrix owns that distinction.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope. Privileged-AOSP host proof and production Explorer migration remain explicitly deferred milestone work.

</deferred>

---

*Phase: 21-consumer-release-readiness*
*Context gathered: 2026-08-04*
