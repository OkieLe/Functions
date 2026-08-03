# Phase 18: Public Contract Reset - Research

**Researched:** 2026-08-03  
**Domain:** Kotlin/JVM public-SDK contract migration and Android-backed capability authority  
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Explicit staged host workflow
- **D-01:** Expose typed staged objects: `DiscoverySession` → `ChosenFunction` → `PreparedInvocation`; only `PreparedInvocation.invoke()` may dispatch. — **Reversibility:** one-way — this is the deliberately breaking v2.3 public contract and all host call sites/migration documentation depend on it.
- **D-02:** `ChosenFunction.prepare(arguments)` returns either a typed preparation problem or a prepared call. The host presents confirmation only after preparation succeeds. — **Reversibility:** costly — it determines host control flow and the public result algebra.
- **D-03:** A discovery session is package-scoped and immutable. Refresh creates a new session rather than mutating descriptors in place.
- **D-04:** Every call to `PreparedInvocation.invoke()` consumes that prepared call, including pre-dispatch rejection; another attempt requires new preparation. — **Reversibility:** costly — protects the one-explicit-action/one-attempt contract across host integrations.
- **D-05:** Sessions, choices, and prepared calls are in-memory authority objects and never serializable or persistable. Process recreation or client replacement requires rediscovery.
- **D-06:** A `ChosenFunction` may prepare multiple independent one-shot calls. Each prepared call retains its own confirmation snapshot.
- **D-07:** Preparation validates only against the issued immutable snapshot. The authoritative platform recheck happens once, immediately before invocation.
- **D-08:** Keep one supported Android entry point: `AppFunctionSdk.create(applicationContext, configuration)`. The returned client owns the complete staged workflow.

### Confirmation semantics
- **D-09:** The SDK returns an immutable serializable confirmation snapshot containing the exact target and canonical portable arguments. The host owns rendering and explicit human approval; edits require a new prepared call.
- **D-10:** Re-invoking a consumed prepared call returns a closed local rejection such as `PreparedCallUnavailable`; normal lifecycle misuse does not throw.

### Closed public outcomes
- **D-11:** Use closed serializable outcome families with stable machine-readable codes and bounded English diagnostic summaries. Hosts own localization and user-facing wording. — **Reversibility:** costly — public codes and serializable types become the v2.3 compatibility baseline.
- **D-12:** Outcomes distinguish recovery actions: rediscover/reselect, fix arguments, retry preparation, target unavailable, provider failure, and uncertain-after-dispatch.
- **D-13:** Keep raw provider messages, exceptions, and transport data private. Success continues to use the existing Android-free, loss-aware result envelope/value model.
- **D-14:** Post-dispatch ambiguity is `UncertainAfterDispatch` with a safe reason and diagnostic correlation ID, explicitly not a retry signal.
- **D-15:** Ordinary invalid input or unavailable state returns a stage-appropriate closed result; throws are reserved for programmer-contract violations or unrecoverable defects.
- **D-16:** Do not put individual schema-version fields on public values; maintain compatibility through stable public types/codes and the SDK release version.

### Test support and migration proof
- **D-17:** Ship a small pure-Kotlin public test-support artifact with scripted discovery, selection, preparation, invocation, and diagnostic-history results plus observable calls. It exposes no Android transport or authority internals.
- **D-18:** The v2.2-to-v2.3 guide maps every retired operation to a before/after workflow, includes a host-flow checklist, and names behavioral changes. — **Reversibility:** costly — the intentional break must remain mechanically migratable for future Explorer work.
- **D-19:** Maintain a public-only host fixture that compiles and exercises the documented workflow against the released API.

### the agent's Discretion
- Exact Kotlin naming, package layout, internal registry strategy, and migration-guide format may follow the established SDK style as long as they preserve all decisions above.

### Deferred Ideas (OUT OF SCOPE)
None — discussion stayed within Phase 18. Explorer production migration, UI adapters, automatic selection, retries, and broad schema rendering remain future work.
</user_constraints>

## Project Constraints (from AGENTS.md)

- Android production support remains Android 16+; preserve local Todo/history persistence, opaque stable Todo IDs, and calendar-date semantics. [VERIFIED: AGENTS.md]
- The integration boundary is the provider Todo app; this phase must not implement the external Agent. [VERIFIED: AGENTS.md]
- Preserve the documented Android/Gradle stack unless a planned change proves otherwise. [VERIFIED: AGENTS.md]
- Do not introduce in-memory Todo storage, activity-scoped App Functions, Java time DTOs, or main-thread storage work. These are not direct Phase 18 work but remain non-negotiable repository constraints. [VERIFIED: AGENTS.md]
- Research is being performed within the GSD plan-phase workflow; implementation must subsequently use the appropriate GSD execution workflow. [VERIFIED: AGENTS.md]

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| API-01 | One Android-free discover → choose → prepare → host-confirmed invoke workflow. | Capability pipeline, Android factory adapter, and public fixture plan below. [VERIFIED: CONTEXT.md; ROADMAP.md] |
| API-02 | Closed serializable discovery, selection, argument, availability, provider, stale, and uncertain outcomes. | Stage-local closed result algebra with stable codes and bounded messages. [VERIFIED: CONTEXT.md; REQUIREMENTS.md] |
| API-03 | Immutable function presentation snapshots, but only issued opaque handles authorize actions. | Non-serializable session/choice/prepared capabilities paired with serializable snapshots. [VERIFIED: CONTEXT.md; DiscoveryWitnessAbiTest.kt] |
| API-04 | A documented v2.2 → v2.3 breaking migration with no ambiguous shims. | One clean removal, migration matrix, public-only consumer fixture, and generated ABI baseline. [VERIFIED: CONTEXT.md; REQUIREMENTS.md] |
</phase_requirements>

## Summary

Phase 18 is an intentional public-contract break, not an Explorer migration or a rewrite of the Android invocation bridge. Replace the current bag-of-methods `AppFunctionClient` choreography (`discover`, `select`, `validateArguments`, `invoke`) with one Android-free, staged facade. `AppFunctionSdk.create(applicationContext, configuration)` should return that facade; its only path to dispatch must be `PreparedInvocation.invoke()`. [VERIFIED: AppFunctionClient.kt; AppFunctionSdk.kt; CONTEXT.md]

Keep immutable, serializable discovery/descriptive values (`PackageSnapshot`, `FunctionDescriptor`, `CallableMetadata`, `PortableValue`, and `ResultEnvelope`) as host-rendering data. Make `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` non-serializable authority objects with SDK-controlled construction. The Android module binds those objects to private raw-metadata witnesses; a host can retain or deserialize a descriptor for display but cannot forge permission to prepare or dispatch. [VERIFIED: DiscoveryModels.kt; SelectionModels.kt; AppFunctionSdk.kt; CONTEXT.md]

The existing implementation already keeps witness maps identity-bound and rechecks the exact selection before dispatch. Phase 18 should adapt those seams behind the new capability objects, consume a prepared call atomically before any dispatch attempt, and preserve the existing no-retry/uncertain-after-dispatch contract. Android documents that discovery metadata can change between search and execution, so the immutable host snapshot must not be treated as current runtime authority. [VERIFIED: AppFunctionSdk.kt; AndroidInvocationNoRetryTest.kt] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

**Primary recommendation:** Ship the clean v2.3 capability pipeline in `:agent-sdk-api`, adapt the Android client privately, add pure-Kotlin scripted test support, then freeze the deliberate baseline with fixture, migration guide, explicit API declarations, and an ABI dump/check.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Staged host workflow and closed values | API / Backend (SDK API module) | — | The public Kotlin/JVM contract must be Android-free and is the host’s sole programming model. [VERIFIED: agent-sdk-api/build.gradle.kts; ApiBoundaryTest.kt] |
| Opaque authority issuance and witness lookup | API / Backend (SDK implementation) | Android adapter | Capability instances must be minted by the client while raw metadata stays private. [VERIFIED: AppFunctionSdk.kt; CONTEXT.md] |
| Package discovery and exact-target recheck | Android adapter | Platform service | `AppFunctionManager`/package visibility are platform-specific and cannot leak through the host API. [VERIFIED: AppFunctionSdk.kt] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |
| Argument preparation and confirmation rendering data | SDK API module | Host application | SDK validates the issued immutable snapshot; the host renders and approves the immutable confirmation snapshot. [VERIFIED: ValueSchemaValidator.kt; CONTEXT.md] |
| One-shot execution | Android adapter | SDK API capability | The API object supplies the single-use state; Android remains the sole dispatch boundary. [VERIFIED: AndroidInvocationCoordinator in AppFunctionSdk.kt; CONTEXT.md] |
| Host tests without Android transport | Pure Kotlin test-support artifact | Host fixture | Scripted public behavior gives host UI tests deterministic control without exposing metadata witnesses. [VERIFIED: CONTEXT.md; ApiBoundaryTest.kt] |

## Standard Stack

### Core

| Library / tool | Version | Purpose | Why standard |
|----------------|---------|---------|--------------|
| Kotlin/JVM API module | Kotlin 2.2.10 / JDK 17 | Public staged contract, portable models, and pure test support | Existing Android-free SDK module already enforces no Android/AndroidX/product imports. [VERIFIED: gradle/libs.versions.toml; agent-sdk-api/build.gradle.kts; ApiBoundaryTest.kt] |
| `kotlinx.serialization` | 1.8.1 | Serializable snapshots and closed results | Existing API model convention; `@Serializable` generates serializers and sealed hierarchies support exhaustive host handling. [VERIFIED: gradle/libs.versions.toml; PortableValues.kt] [CITED: https://kotlinlang.org/docs/serialization-get-started.html] [CITED: https://kotlinlang.org/docs/sealed-classes.html] |
| `:agent-sdk-android` | Existing AGP 9.3 / API 36–37 setup | Supported factory, private witnesses, exact recheck, and dispatch bridge | Keeps `Context`, `AppFunctionManager`, Room, transport values, and raw exceptions out of the public API module. [VERIFIED: AppFunctionSdk.kt; agent-sdk-android/build.gradle.kts; ApiBoundaryTest.kt] |

### Supporting

| Library / tool | Version | Purpose | When to use |
|----------------|---------|---------|-------------|
| Kotlin Gradle ABI validation | Kotlin Gradle Plugin 2.2.10 | Generate/review the public ABI baseline after the intentional reset | Current toolchain exposes `dumpLegacyAbi`, `checkLegacyAbi`, and `updateLegacyAbi`; use it rather than adding an unverified third-party plugin, but verify baseline location/configuration before relying on it. [VERIFIED: Gradle task probe; gradle/libs.versions.toml] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] |
| Existing JUnit + coroutines-test | JUnit 4.13.2 / coroutines 1.10.2 | Deterministic staged workflow, consumption, outcome, and scripted-fake tests | Use in API/test-support/host-fixture tests; reserve Robolectric for Android factory/adapter tests. [VERIFIED: gradle/libs.versions.toml; agent-sdk-host-fixture/build.gradle.kts] |

### Alternatives Considered

| Instead of | Could use | Tradeoff |
|------------|-----------|----------|
| Opaque capability objects | Serializable `SelectedFunction` value as authority | Reject: current public structural selection is forgeable as a value and needs private identity witness lookup; it cannot represent prepared-call consumption. [VERIFIED: SelectionModels.kt; AppFunctionSdk.kt; CONTEXT.md] |
| Clean API removal | Deprecated v2.2 overload/default-method shims | Reject: locked decision requires no ambiguous compatibility shims; Kotlin also documents that default-argument evolution can break JVM binary compatibility. [VERIFIED: CONTEXT.md] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] |
| Pure Kotlin test-support module | Publishing Android bridge or raw metadata fake APIs | Reject: it would leak platform/authority internals and violate D-17. [VERIFIED: CONTEXT.md; ApiBoundaryTest.kt] |

**Installation:** No new runtime package is required. Use the existing KGP ABI tasks only after the planner verifies their baseline location and lifecycle wiring in this repository. [VERIFIED: Gradle task probe]

## Package Legitimacy Audit

No external package installation is recommended for Phase 18. The ABI gate should use the existing Kotlin Gradle Plugin rather than adding a third-party Gradle plugin. [VERIFIED: gradle/libs.versions.toml] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html]

## Architecture Patterns

### System Architecture Diagram

```text
Host package name
       |
       v
AppFunctionSdkClient.discover(package)
       |-- closed DiscoveryProblem ------------> host renders recovery action
       v
DiscoverySession (opaque, in-memory) --snapshot--> PackageSnapshot/FunctionDescriptor (serializable display data)
       |
       | choose(issued descriptor)
       v
ChosenFunction (opaque, in-memory)
       |
       | prepare(PortableValue.Object)
       |-- PreparationProblem -----------------> host fixes arguments / rediscover-reselect
       v
PreparedInvocation (opaque, atomic one-shot) --confirmation--> ConfirmationSnapshot (serializable exact target + canonical args)
       |
       | host explicitly confirms, then invoke()
       v
Android private adapter: witness lookup -> exact recheck -> one platform dispatch
       |-- target/stale/provider/uncertain ----> closed InvocationOutcome
       v
ResultEnvelope (portable success value) + private diagnostic correlation
```

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/
├── AppFunctionSdkClient.kt        # sole staged facade
├── CapabilityModels.kt            # non-serializable DiscoverySession/ChosenFunction/PreparedInvocation contracts
├── WorkflowOutcomes.kt            # serializable stage problems and invocation outcome codes
├── ConfirmationSnapshot.kt        # serializable exact descriptor + canonical PortableValue.Object
└── ... existing discovery/value/result models retained for display and success

agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/
├── AppFunctionSdk.kt              # only supported Android construction entry point
└── internal/
    ├── CapabilityRegistry.kt      # private session/choice/prepared witness mapping and consumption
    └── AndroidInvocationBridge.kt # existing sole transport dispatch chokepoint

agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/
└── ScriptedAppFunctionSdkClient.kt # public pure-Kotlin scripted outcomes + observable call log

docs/
└── sdk-v2.3-migration.md          # retired API matrix, before/after flow, checklist
```

### Pattern 1: Capability plus snapshot

**What:** Expose immutable serializable data for presentation, but make the object that advances the workflow an SDK-issued, non-serializable capability. A session owns the one package snapshot; choice creation verifies exact membership; a chosen function retains the descriptor and private witness; each preparation creates a separate prepared capability. [VERIFIED: CONTEXT.md; AppFunctionSdk.kt]

**When to use:** Every transition that grants authority (`choose`, `prepare`, and `invoke`). Do not use a string ID, equality-compatible descriptor, copied data class, token, or public factory as execution authority. [VERIFIED: CONTEXT.md; SelectionModels.kt]

**Implementation guidance:** Public handle types should be interfaces/classes with no public constructor, no `@Serializable`, no `Parcelable`, no `copy`, no exported token, and only the stage-appropriate operation/property. Keep implementation classes internal to the API or Android module; the Android client owns maps keyed by issued handle identity. [VERIFIED: CONTEXT.md; DiscoveryWitnessAbiTest.kt; AppFunctionSdk.kt]

### Pattern 2: Prepare before host confirmation

**What:** `ChosenFunction.prepare(arguments)` performs deterministic portable schema/preflight validation against the immutable issued snapshot and returns `Prepared` or a closed `PreparationProblem`. Only a success returns `PreparedInvocation` with a serializable `ConfirmationSnapshot`. [VERIFIED: ValueSchemaValidator.kt; PortableValues.kt; CONTEXT.md]

**When to use:** Whenever a host edits arguments or switches a function. An edit always creates a fresh prepared call; the old confirmation snapshot cannot be mutated. [VERIFIED: CONTEXT.md]

**Implementation guidance:** Reuse `ValueSchemaValidator.validate`, `AndroidArgumentEncoder.preflight`, and `PortableValue.Object` (which sorted its fields on construction). Do not repeat or delay local preflight until `invoke()`, and do not perform a fresh discovery during prepare. [VERIFIED: ValueSchemaValidator.kt; PortableValues.kt; AppFunctionSdk.kt; CONTEXT.md]

### Pattern 3: Atomic one-shot terminal gate

**What:** `PreparedInvocation.invoke()` first atomically changes its local state from available to consumed. All subsequent calls return a serializable local `PreparedCallUnavailable` outcome, even if the first attempt failed before dispatch. [VERIFIED: CONTEXT.md]

**When to use:** Exactly once per prepared capability, before reaching Android availability/recheck/dispatch code. A chosen function may still create multiple independent prepared capabilities. [VERIFIED: CONTEXT.md]

**Implementation guidance:** Hold consumption state privately in the issued capability implementation (for example, an `AtomicBoolean`); do not expose `isConsumed` as a host authorization signal. Pass the original private witness to the existing coordinator once only. [ASSUMED]

### Pattern 4: Stage-local closed outcomes and recovery mapping

**What:** Model each non-exceptional failure at its stage: discovery problem, selection problem, preparation problem, and invocation outcome. Each variant has a stable enum code and bounded English SDK diagnostic; hosts localize their own UI. Kotlin sealed interfaces make known variants exhaustive for Kotlin hosts. [VERIFIED: DiscoveryModels.kt; InvocationModels.kt; CONTEXT.md] [CITED: https://kotlinlang.org/docs/sealed-classes.html]

**When to use:** Invalid package, unknown/session-unissued descriptor, disabled or unsupported function, schema/transport preflight rejection, stale/unavailable target, provider failure, and post-dispatch ambiguity. [VERIFIED: CONTEXT.md; AppFunctionSdk.kt; InvocationModels.kt]

**Implementation guidance:** Preserve `ResultEnvelope` for success. Split current `InvocationOutcome.LocalRejection(SELECTION_UNAVAILABLE)` into the new appropriate session/choice/preparation/invocation variant, add a stable `STALE_SELECTION`/target-unavailable path, and make `UncertainAfterDispatch` carry only a safe reason and correlation ID—not raw throwable text or retry advice. [VERIFIED: InvocationModels.kt; CONTEXT.md]

### Anti-Patterns to Avoid

- **Compatibility overloads/default methods:** Do not retain old direct invocation functions or route them secretly into preparation; that contradicts D-01/D-18 and obscures whether a host confirmed. [VERIFIED: CONTEXT.md]
- **Serializable handle or exported token:** Do not let serialized values restore authorization after process recreation; rediscovery is required. [VERIFIED: CONTEXT.md]
- **Descriptor equality as authority:** A host-renderable descriptor must never mint selection/dispatch authorization; issuer identity and private witness ownership are required. [VERIFIED: SelectionModels.kt; AppFunctionSdk.kt]
- **Shared mutable confirmation:** Do not let a later argument edit change an already prepared call’s snapshot. [VERIFIED: CONTEXT.md]
- **Provider text leakage:** Do not put raw Android exception text, provider payloads, metadata witnesses, `Context`, Room data, or transport data in public outcomes. [VERIFIED: CONTEXT.md; ApiBoundaryTest.kt]
- **Automatic retry/reselect:** Uncertain-after-dispatch is terminal; stale/unavailable is a recovery instruction to rediscover/reselect, not permission to substitute a target. [VERIFIED: CONTEXT.md; AndroidInvocationNoRetryTest.kt]

## Don't Hand-Roll

| Problem | Don’t build | Use instead | Why |
|---------|-------------|-------------|-----|
| Portable schema validation | New parallel argument validator | Existing `ValueSchemaValidator` and `ArgumentPreflightResult` internals adapted behind `prepare` | It already enforces conversion limits, metadata truncation handling, structural recursion, and diagnostics. [VERIFIED: ValueSchemaValidator.kt] |
| Canonical host arguments | Ad hoc JSON string / mutable map snapshot | Existing `PortableValue.Object` | It copies into a sorted map, so a confirmation snapshot can retain an immutable canonical argument tree. [VERIFIED: PortableValues.kt] |
| Exact recheck/dispatch | A second platform execution path in capability types | Existing `AndroidInvocationCoordinator` and `AndroidInvocationBridge` | Current code centralizes exact recheck then dispatch and existing tests assert one dispatch/no replay. [VERIFIED: AppFunctionSdk.kt; AndroidInvocationNoRetryTest.kt] |
| Public serialization | Manual polymorphic serializer or raw JSON blobs | Existing `@Serializable` sealed models and Kotlin serialization plugin | Compiler-generated serializers cover serializable types; closed hierarchies support exhaustive handling. [VERIFIED: DiscoveryModels.kt; InvocationModels.kt] [CITED: https://kotlinlang.org/docs/serialization-get-started.html] |
| ABI regression detection | Fragile source/text ABI assertions alone | Kotlin API dump/check baseline plus existing focused ABI tests | Kotlin documents API dump/check as the version-controlled compatibility gate. [VERIFIED: ApiBoundaryTest.kt; AndroidSdkAbiTest.kt] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] |

**Key insight:** The new code should compose existing portable validation and Android execution seams behind opaque workflow capabilities; it should not duplicate either system.

## Runtime State Inventory

| Category | Items Found | Action Required |
|----------|-------------|-----------------|
| Stored data | None for the retired public `AppFunctionClient` method names; current Room diagnostic history stores outcome records, not SDK client/session/selection handles. [VERIFIED: DiagnosticHistoryStorage.kt; AppFunctionSdk.kt] | Code edit only. Do not migrate persisted handles because D-05 prohibits persistence. [VERIFIED: CONTEXT.md] |
| Live service config | None found in repository scope. App Functions provider configuration belongs to the Todo app and is unrelated to the Agent SDK’s public host client method names. [VERIFIED: rg codebase search; AGENTS.md] | None. |
| OS-registered state | None found. Phase 18 changes Kotlin SDK types, not application/service registration names. [VERIFIED: AppFunctionSdk.kt; settings.gradle.kts] | None. |
| Secrets/env vars | None found referencing `AppFunctionClient`, `SelectedFunction`, or v2.2 host method names. [VERIFIED: rg codebase search] | None. |
| Build artifacts / installed packages | Existing debug/release AARs and Gradle outputs embed the old binary surface when built; they are regenerated by the normal build and must not be hand-edited. [VERIFIED: AndroidSdkAbiTest.kt; agent-sdk-android/build.gradle.kts] | Rebuild release AAR and regenerate/commit the intentional v2.3 ABI baseline after source migration. [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] |

## Common Pitfalls

### Pitfall 1: Breaking only source callers but retaining a fakeable authority path

**What goes wrong:** A host can construct/copy a public selection-like value and invoke without an issuer-held witness.  
**Why it happens:** The current `SelectedFunction` is serializable structural data, while Android authority is separately kept in identity maps. [VERIFIED: SelectionModels.kt; AppFunctionSdk.kt]  
**How to avoid:** Remove it from the v2.3 host workflow; only issued non-serializable session/choice/prepared objects advance the flow.  
**Warning signs:** A public constructor, serializer, token getter, or direct `invoke(selection, args)` survives. [VERIFIED: CONTEXT.md]

### Pitfall 2: Consuming only after Android dispatch

**What goes wrong:** A pre-dispatch rejection can be retried with the same confirmation, violating D-04.  
**Why it happens:** Existing direct `invoke` has no prepared-call lifecycle. [VERIFIED: AppFunctionClient.kt; CONTEXT.md]  
**How to avoid:** Atomically consume at the first line of `PreparedInvocation.invoke()` and return a closed local result thereafter.  
**Warning signs:** Tests show `invoke()` twice on the same prepared instance reaches recheck/dispatch twice. [VERIFIED: CONTEXT.md]

### Pitfall 3: Treating snapshot preflight as authoritative runtime validation

**What goes wrong:** A changed or removed platform target is dispatched or silently replaced.  
**Why it happens:** Android says discovery metadata can change between search and execute. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]  
**How to avoid:** Prepare only against the issued immutable snapshot, then keep the exact private recheck immediately before the one dispatch.  
**Warning signs:** `prepare` runs a new discovery, `invoke` chooses another descriptor, or stale returns a provider/system generic failure. [VERIFIED: CONTEXT.md; AppFunctionSdk.kt]

### Pitfall 4: Compatibility theater in a deliberately breaking release

**What goes wrong:** Deprecated/default bridges let hosts bypass confirmation or obscure whether old/new semantics apply.  
**Why it happens:** It feels safer to preserve callers while changing workflow semantics.  
**How to avoid:** Delete the retired client choreography in one change, document the before/after map, then establish a new ABI baseline. Kotlin warns that default-parameter evolution can still break JVM binary compatibility. [VERIFIED: CONTEXT.md] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html]  
**Warning signs:** `@Deprecated` wrappers, default no-op direct invocations, or host fixture importing retired names. [VERIFIED: CONTEXT.md]

### Pitfall 5: A useful fake that leaks production authority

**What goes wrong:** Tests start depending on Android raw metadata, transport callbacks, or registry internals.  
**Why it happens:** Production and host tests have different needs.  
**How to avoid:** Test support scripts only public stage results and captures observable public calls; Android tests retain internal factories/gateways.  
**Warning signs:** Test-support imports `android.*`, `androidx.*`, `io.github.ole.agentsdk.android.internal`, Room, or raw metadata types. [VERIFIED: CONTEXT.md; ApiBoundaryTest.kt]

## Code Examples

### Public host flow (target shape)

```kotlin
// Host code — Android-free. Exact names are planner discretion.
when (val discovery = client.discover("io.github.example.provider")) {
    is DiscoveryResult.Session -> {
        val descriptor = discovery.session.snapshot.functions.single()
        when (val choice = discovery.session.choose(descriptor)) {
            is SelectionResult.Chosen -> when (val prepared = choice.function.prepare(arguments)) {
                is PreparationResult.Prepared -> {
                    renderConfirmation(prepared.invocation.confirmation)
                    if (hostReceivedHumanApproval()) {
                        when (val outcome = prepared.invocation.invoke()) {
                            is InvocationOutcome.Success -> renderResult(outcome.result)
                            else -> renderRecovery(outcome)
                        }
                    }
                }
                is PreparationResult.Problem -> renderPreparationProblem(prepared.problem)
            }
            is SelectionResult.Problem -> renderSelectionProblem(choice.problem)
        }
    }
    is DiscoveryResult.Problem -> renderDiscoveryProblem(discovery.problem)
}
```

This is the required host ordering: discovery, explicit choice, successful preparation, host-owned confirmation, one invocation attempt. The concrete declaration names are illustrative; the sequencing and ownership are locked. [VERIFIED: CONTEXT.md]

### Consumption guard (implementation shape)

```kotlin
internal class PreparedInvocationImpl(/* private issued witness, snapshot, bridge */) : PreparedInvocation {
    private val consumed = AtomicBoolean(false)

    override suspend fun invoke(): InvocationOutcome {
        if (!consumed.compareAndSet(false, true)) {
            return InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
        }
        return bridge.invokeExactlyOnce(/* original issued witness */)
    }
}
```

This illustrates the required atomic state transition; final code must use the project’s selected names and existing closed outcome conventions. [ASSUMED]

## State of the Art

| Old approach | Current approach | When changed | Impact |
|--------------|------------------|--------------|--------|
| Public `AppFunctionClient` method bag accepts snapshot/descriptor/selection values across independent calls. | Public capability pipeline makes each stage own the only valid next action. | v2.3 Phase 18 intentional break. [VERIFIED: AppFunctionClient.kt; CONTEXT.md] | Makes confirmation, issuer authority, and single-use invocation explicit. |
| `SelectedFunction` is a serializable structural selection representation. | Only serializable immutable presentation/confirmation data crosses the host boundary; authority handles remain in memory. | v2.3 Phase 18. [VERIFIED: SelectionModels.kt; CONTEXT.md] | Process/client recreation requires rediscovery and copied values cannot authorize execution. |
| Existing ABI proof uses focused source/javap tests. | Keep focused tests and add a version-controlled API dump/check baseline for the new stable surface. | v2.3 Phase 18. [VERIFIED: ApiBoundaryTest.kt; AndroidSdkAbiTest.kt] [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] | Deliberate break is accepted once; later accidental public drift fails. |

**Deprecated/outdated:** Retire the v2.2 direct `discover`/`select`/`validateArguments`/`invoke` choreography rather than deprecating it. It cannot express the locked confirmation and prepared-call lifecycle safely. [VERIFIED: AppFunctionClient.kt; CONTEXT.md]

## File-Level Integration Guidance

| File / module | Planned responsibility |
|---------------|------------------------|
| `agent-sdk-api/.../AppFunctionClient.kt` | Replace, rename, or remove the fragmented public interface in one intentional source break. Prefer a new clearly named facade such as `AppFunctionSdkClient` so old imports cannot look compatible. [ASSUMED] |
| `agent-sdk-api/.../DiscoveryModels.kt` and `SelectionModels.kt` | Retain portable descriptors/snapshots for rendering; remove public structural execution authority and add stage problem codes only where those types remain host-visible. [VERIFIED: DiscoveryModels.kt; SelectionModels.kt; CONTEXT.md] |
| New `CapabilityModels.kt` / `WorkflowOutcomes.kt` / `ConfirmationSnapshot.kt` in `:agent-sdk-api` | Add opaque non-serializable handles; serializable snapshots/problems/outcomes; bounded messages; recovery-specific codes. [VERIFIED: CONTEXT.md; InvocationModels.kt] |
| `agent-sdk-api/.../InvocationModels.kt` | Preserve Android-free `ResultEnvelope`; remodel local/availability/stale/provider/uncertain codes to match the staged flow and include safe correlation ID in ambiguity. [VERIFIED: InvocationModels.kt; CONTEXT.md] |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Change supported factories to return the new facade, adapt identity maps into private capability/witness registries, and route only prepared invocation to `AndroidInvocationCoordinator`. Preserve `create(Context, DiagnosticsConfiguration)` as the only public construction seam. [VERIFIED: AppFunctionSdk.kt; CONTEXT.md] |
| `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt`, `AndroidInvocationBridge.kt` | Reuse internally; do not publish types or expose them through test-support. [VERIFIED: AppFunctionSdk.kt; ApiBoundaryTest.kt] |
| New `:agent-sdk-test-support` module and `settings.gradle.kts` | Add pure Kotlin scripted client/factory with queued stage results and observable `discover`, `choose`, `prepare`, `invoke`, diagnostics calls; no Android dependency. [VERIFIED: CONTEXT.md; settings.gradle.kts; ApiBoundaryTest.kt] |
| `agent-sdk-host-fixture/.../PublicHostFlowTest.kt` | Rewrite to compile only against the v2.3 staged facade/test support, assert no action before host confirmation, and assert exactly one call per prepared handle. [VERIFIED: PublicHostFlowTest.kt; CONTEXT.md] |
| `agent-sdk-api/.../ApiBoundaryTest.kt`, `DiscoveryWitnessAbiTest.kt`, `agent-sdk-android/.../AndroidSdkAbiTest.kt` | Replace assertions tied to `AppFunctionClient` and `SelectedFunction` with surface/absence tests for opaque handles, Android-free API, and factory return type; retain AAR inspection. [VERIFIED: ApiBoundaryTest.kt; DiscoveryWitnessAbiTest.kt; AndroidSdkAbiTest.kt] |
| `docs/sdk-v2.3-migration.md` (new) | Document every retired v2.2 operation with an explicit after-workflow, confirmation checkpoint, closed-outcome rendering, consumed-call rule, lifecycle rule, and migration checklist. [VERIFIED: CONTEXT.md] |
| API baseline files configured by Kotlin ABI validation | Generate and commit only after review of the intentional v2.3 public surface. [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `AtomicBoolean` is the preferred implementation primitive for consuming a prepared capability. | Architecture Pattern 3 / Code Example | Low: another private synchronization primitive can meet the same atomic contract. |
| A2 | A new `AppFunctionSdkClient` name is clearer than reusing `AppFunctionClient` for the reset. | File-Level Integration Guidance | Medium: naming affects migration docs and ABI baseline, but not the locked workflow semantics. |

## Open Questions

1. **Exact Kotlin Gradle Plugin 2.2.10 ABI-validation configuration**
   - What we know: Kotlin documents binary compatibility validation and the local toolchain exposes `dumpLegacyAbi`, `checkLegacyAbi`, and `updateLegacyAbi`. [CITED: https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html] [VERIFIED: Gradle task probe]
   - What is unclear: The repository contains no checked-in source configuration or baseline file explaining those legacy task names, their baseline location, or whether `check` invokes them. [VERIFIED: rg codebase search; Gradle task probe]
   - Recommendation: Planner includes a Wave 0 configuration/verification task to run the existing tasks, locate/generated baseline, and wire `check` if necessary; do not add a third-party plugin without an authoritative compatibility check.

2. **Diagnostic-history surface placement**
   - What we know: D-17 test support must script diagnostic-history results, while Phase 20 owns durable diagnostics lifecycle. [VERIFIED: CONTEXT.md; ROADMAP.md]
   - What is unclear: Whether the new staged client keeps diagnostic configuration/history methods on the same facade in Phase 18 or moves them to a separate public diagnostics reader is a public-baseline decision.
   - Recommendation: Keep the existing portable diagnostic methods on the single returned facade for this phase unless the planner finds a locked downstream contract that requires separation; do not redesign persistence behavior here. [ASSUMED]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK | Kotlin/Gradle build | ✓ | JDK 17 configured by project toolchain. [VERIFIED: agent-sdk-api/build.gradle.kts] | — |
| Gradle wrapper | API, host fixture, and Android unit validation | ✓ | Gradle 9.5.0 wrapper invoked successfully. [VERIFIED: Gradle test run] | — |
| Android SDK/Robolectric dependencies | Android factory/adapter unit tests | ✓ | Existing test task completed successfully. [VERIFIED: Gradle test run] | — |
| Installed API 36 emulator/device | Runtime acceptance | Not probed for Phase 18; this phase’s public-contract work is covered primarily by JVM/Robolectric tests. [ASSUMED] | Defer platform runtime acceptance to Phase 19/21, which owns exact execution evidence. [VERIFIED: ROADMAP.md] |

**Missing dependencies with no fallback:** None for Phase 18’s planned API/test work. [VERIFIED: Gradle test run]

**Missing dependencies with fallback:** Installed API 36 runtime evidence is not a Phase 18 gate; use JVM/Robolectric contract tests now and retain future device validation. [VERIFIED: ROADMAP.md]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | Kotlin/JVM JUnit 4 + `kotlinx-coroutines-test`; Robolectric for Android module. [VERIFIED: build files; gradle/libs.versions.toml] |
| Config file | Gradle module build scripts; no separate test config found. [VERIFIED: rg codebase search] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test :agent-sdk-android:testDebugUnitTest` for Phase 18 scope; it passed at research time. [VERIFIED: Gradle test run] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| API-01 | Public host performs discover → choose → prepare → confirm → invoke, with no dispatch before confirmation. | Unit/fixture | `./gradlew :agent-sdk-host-fixture:test` | ❌ rewrite `PublicHostFlowTest.kt` |
| API-02 | Every stage problem/outcome serializes, has a stable code, bounded diagnostic, and can be rendered without exceptions. | API unit | `./gradlew :agent-sdk-api:test` | ❌ new workflow-outcome tests |
| API-03 | Snapshot is serializable/displayable; capabilities have no construction, serializer, token, or persistence surface; copied descriptor cannot advance a flow. | API + Android unit | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | ❌ replace witness ABI tests/add capability authority tests |
| API-04 | Documented migration flow compiles through public API only; no v2.2 shim remains; ABI baseline matches reviewed v2.3 surface. | Fixture/build/manual doc review | `./gradlew :agent-sdk-host-fixture:test :agent-sdk-api:check` | ❌ fixture rewrite, ABI task setup, migration guide |

### Sampling Rate

- **Per task commit:** `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test`
- **Per wave merge:** `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test :agent-sdk-android:testDebugUnitTest`
- **Phase gate:** Full Phase 18 scope green, plus reviewed generated ABI baseline and public migration-guide checklist.

### Wave 0 Gaps

- [ ] ABI validation configuration/baseline task — verifies the exact Kotlin 2.2.10 built-in configuration before later tasks depend on it.
- [ ] `agent-sdk-api` staged capability/outcome serialization and authority tests — covers API-01 through API-03.
- [ ] `:agent-sdk-test-support` pure Kotlin module and scripted-call tests — covers D-17.
- [ ] Rewrite `PublicHostFlowTest.kt` to be a v2.3 public-only migration fixture — covers API-01/API-04.
- [ ] Migration guide with a mechanically checkable retired-operation matrix — covers API-04.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | No | Phase 18 does not add user authentication. [VERIFIED: REQUIREMENTS.md; CONTEXT.md] |
| V3 Session Management | Yes | Treat discovery/session/choice/prepared objects as non-serializable, in-memory SDK authority; invalidate by process/client replacement and consume prepared calls once. [VERIFIED: CONTEXT.md] |
| V4 Access Control | Yes | Private issuer-held witnesses authorize exact member selection and execution; public descriptors have presentation-only authority. [VERIFIED: AppFunctionSdk.kt; CONTEXT.md] |
| V5 Input Validation | Yes | Reuse deterministic `ValueSchemaValidator` and `AndroidArgumentEncoder.preflight`; return closed preparation problems. [VERIFIED: ValueSchemaValidator.kt; AppFunctionSdk.kt] |
| V6 Cryptography | No new crypto | Retain existing SHA-256 descriptor fingerprint implementation; do not add custom token/signature cryptography. [VERIFIED: CanonicalFingerprint.kt; CONTEXT.md] |

### Known Threat Patterns for Kotlin/Android host SDK

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Forged descriptor/selection reaches execution | Elevation of Privilege | Capability handles have no public constructor/token/serializer; Android registry verifies issued identity and keeps witness private. [VERIFIED: AppFunctionSdk.kt; CONTEXT.md] |
| Replayed confirmation dispatches twice | Tampering | Atomically consume before any validation/recheck/dispatch; second call returns closed local rejection. [VERIFIED: CONTEXT.md] |
| Provider/transport data disclosed in UI-bound outcome | Information Disclosure | Expose bounded generic diagnostic plus correlation ID only; keep raw message, exception, metadata, Room, and transport private. [VERIFIED: CONTEXT.md; InvocationModels.kt] |
| Changed target executes after old discovery | Tampering | Keep immutable snapshot for display and recheck exact original target just before one dispatch; no replacement selection. [VERIFIED: AppFunctionSdk.kt] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

## Sources

### Primary (HIGH confidence)

- [Kotlin backward compatibility guidance](https://kotlinlang.org/docs/api-guidelines-backward-compatibility.html) — compatibility dimensions, API dump/check, and public API evolution hazards.
- [Android `AppFunctionManager` reference](https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager) — discovery state may be stale before execution and platform search visibility boundary.
- Repository source: `AppFunctionClient.kt`, `AppFunctionSdk.kt`, `SelectionModels.kt`, `ValueSchemaValidator.kt`, `PortableValues.kt`, and current contract tests — present SDK boundaries and behavior. [VERIFIED: codebase grep]

### Secondary (MEDIUM confidence)

- [Kotlin serialization getting started](https://kotlinlang.org/docs/serialization-get-started.html) — compiler-generated serializable model support.
- [Kotlin sealed classes and interfaces](https://kotlinlang.org/docs/sealed-classes.html) — closed hierarchy/exhaustive handling behavior.

### Tertiary (LOW confidence)

- None.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — existing modules/dependencies are directly inspected; the ABI DSL detail remains an explicit open question. [VERIFIED: build files]
- Architecture: HIGH — locked context and current identity-witness/dispatch implementation converge. [VERIFIED: CONTEXT.md; AppFunctionSdk.kt]
- Pitfalls: HIGH — grounded in locked requirements, current direct-call surface, platform staleness documentation, and no-retry tests. [VERIFIED: CONTEXT.md; AppFunctionClient.kt; AndroidInvocationNoRetryTest.kt] [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager]

**Research date:** 2026-08-03  
**Valid until:** 2026-09-02 for the stable Kotlin contract guidance; verify Android preview/platform details again before Phase 19 runtime work.
