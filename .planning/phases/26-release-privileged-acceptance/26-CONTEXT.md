# Phase 26: Release & Privileged Acceptance - Context

**Gathered:** 2026-08-06
**Status:** Ready for planning

<domain>
## Phase Boundary

Prove the migrated Explorer through its final public release-consumer boundary and an authorized Android 16+/AOSP acceptance journey. The privileged Explorer remains a generic reusable AOSP product component; the final journey uses one explicitly installed, shipped Functions Todo provider and demonstrates package entry, discovery, immutable review, exactly one `searchTodos` dispatch, visible Todo correlation, and reopened SDK history.

</domain>

<decisions>
## Implementation Decisions

### Release artifact consumer
- **D-01:** REL-01 remains mandatory, but no new standalone release-consumer module is required. Extend the existing isolated staged API JAR/AAR fixture with a deterministic, provider-neutral test-local fake that exercises the migrated public SDK workflow; it must not use source or internal SDK dependencies. This permitted artifact-consumer test is not evidence of privileged Android runtime behavior, which remains exclusively AOSP-02. — **Reversibility:** costly — adding a separate consumer later would duplicate artifact staging and consumer-contract maintenance.

### Generic AOSP product integration
- **D-02:** Keep AOSP integration assets generic and reusable: no named device/product, checkout-specific path, or broad package visibility. Maintain a package-owned product fragment, `Android.bp`, privileged-permission allowlist, and scoped App Function service visibility for Explorer.
- **D-03:** Explorer is installed as `/product/priv-app` and is the only component granted `android.permission.EXECUTE_APP_FUNCTIONS`; retain its scoped App Function visibility. The bundled smoke provider remains a supporting `/product` platform-preflight component only. — **Reversibility:** costly — changing the restricted permission or product placement alters the privileged authorization contract.
- **D-04:** Generated APKs stay untracked. Validate their relationship to release outputs when available and retain SHA-256 provenance in acceptance evidence; do not version generated APKs in Git.

### Real Todo fixture and one-call acceptance
- **D-05:** The final acceptance journey must use the exact shipped Todo package `io.github.ole.todo` and its declared App Function service. The Todo app is manually installed after boot as an explicit, recorded preflight; it is not embedded in the generic Explorer product fragment. The preflight verifies the exact package and metadata. — **Reversibility:** costly — moving the fixture into the product bundle changes the reusable integration boundary and product contents.
- **D-06:** Accept the existing Todo data state without mandatory APK provenance capture or reset. The acceptance procedure must instead require a documented, unique fixture phrase and visually confirm the matching Todo before dispatch.
- **D-07:** Invoke exactly one `searchTodos` call in Explorer. The returned result must contain exactly one Todo for the fixture phrase, including opaque stable ID, expected description, due date, and completion state, and the Todo UI must visibly show that same row.
- **D-08:** Review evidence must show the exact Todo package, `searchTodos` function ID, fixture phrase, immutable SDK approval snapshot, one authorized dispatch, returned match count, and matching stable-ID correlation. No automatic retry or replay is permitted. — **Reversibility:** one-way — weakening the one-dispatch review record would contradict the published staged-workflow safety contract.

### Evidence, privacy, and blocked runs
- **D-09:** A passing authorized run requires both a machine-validated installed report and a human review-evidence file. The machine report records branch revision, source commit, lunch target, fingerprint, interactive user, App Functions service evidence, Explorer/provider placement and UIDs, permission state, metadata polling bounds, and APK/bundle-file hashes.
- **D-10:** Reopened SDK history must show the same terminal correlation ID, `io.github.ole.todo`, exact `searchTodos` function ID, success outcome, and diagnostic code/message. Fixture phrase and Todo stable ID belong only in human/Todo UI evidence, never in persisted SDK diagnostics. The machine report records the human evidence path and SHA-256 hash rather than copying its payloads.
- **D-11:** Missing/unavailable reopened history or a missing matching correlation ID fails the acceptance run. Local artifact tests, bundle validators, smoke-provider preflight, and ordinary API-36 emulator runs are supporting evidence only; none clears AOSP-02.
- **D-12:** If an authorized Android 16+/AOSP environment is unavailable, Phase 26 is blocked rather than complete. Preserve a structured blocked record with failed preflight stage/message, available target observations, source commit/artifact hashes, invoked command, and concrete rerun prerequisite. Preserve that record and create a separate identity-bound passing report when a later authorized run succeeds.

### the agent's Discretion
- The planner may choose the exact fixture phrase format, machine-report schema/file name, script command names, Gradle fixture test seam, and the narrowest source/test refactor required to replace obsolete smoke-only acceptance assumptions.
- The planner may retain smoke-provider checks only where they diagnose generic platform preflight; they must never be presented as final Todo acceptance or a fallback pass.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Scope and predecessor constraints
- `.planning/ROADMAP.md` — Phase 26 goal, REL-01/AOSP-01/AOSP-02 requirements, success criteria, and Phase 25 dependency.
- `.planning/REQUIREMENTS.md` — exact definitions of REL-01, AOSP-01, and AOSP-02 plus explicit deferred boundaries.
- `.planning/PROJECT.md` — Android 16+, privileged authorization, package-scoped discovery, no-autonomy, and generic-AOSP constraints.
- `.planning/STATE.md` — Phase 26 blocker: authorized AOSP environment must yield image, permission, visibility, and artifact evidence.
- `.planning/phases/25-public-sdk-explorer-migration/25-CONTEXT.md` — public-SDK-only Explorer boundary and retired direct transport/history constraints.

### Public workflow and diagnostics
- `docs/sdk-release-evidence.md` — existing release-evidence matrix and its separation of local/Robolectric evidence from privileged runtime proof.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` — supported public staged host workflow API.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` — fixed-redacted diagnostic record, correlation ID, and history-query contract.
- `explorer/src/main/java/io/github/ole/funcexplorer/ExplorerSdkComposition.kt` — Explorer's sole public SDK composition seam.
- `explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowScreen.kt` — package entry, immutable review, terminal correlation, and history navigation UI.
- `explorer/src/main/java/io/github/ole/funcexplorer/history/SdkDiagnosticHistoryScreen.kt` — visible SDK-owned history fields and privacy boundary.

### AOSP and installed verification seams
- `aosp/packages/apps/funcexplorer/Android.bp` — current privileged Explorer and supporting smoke-provider product modules.
- `aosp/packages/apps/funcexplorer/funcexplorer-product.mk` — generic product package list.
- `aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml` — restricted Explorer permission allowlist.
- `scripts/validate-phase6-aosp-bundle.sh` — existing reusable-bundle validation, including no tracked generated APKs and scoped policy checks.
- `scripts/verify-installed-phase6.sh` — existing installed preflight/report seam to evolve from smoke-only proof to real Todo acceptance.
- `app/src/main/AndroidManifest.xml` — shipped Todo package/service metadata.
- `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` — Todo App Function IDs, including `searchTodos`.
- `scripts/verify-installed-phase5.sh` — established Todo installed-verification and deterministic function-ID evidence patterns.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- The isolated SDK host fixture already stages generated API-JAR/minified-AAR artifacts and provides the release-consumer contract seam.
- The deterministic test-local fake is an authorized REL-01 test artifact: strict source and build guards keep it provider-neutral, artifact-only, and unable to claim Android runtime authority; AOSP-02 retains the installed privileged-runtime proof.
- Explorer already renders exact package entry, metadata-derived forms, immutable review, terminal correlation, and SDK-owned history.
- The existing AOSP bundle validator and installed verifier already validate generic product layout, restricted permission, metadata indexing, report identity, and human-review evidence.
- The Todo provider already exposes package `io.github.ole.todo` and `searchTodos` through a standard App Function service; its UI displays persisted Todo rows.

### Established Patterns
- Public hosts use discovery → selection → preparation → immutable confirmation → one approved invocation → SDK history; Explorer must not regain direct platform or persistence ownership.
- SDK history persists only fixed-redacted terminal diagnostics; human evidence, not SDK storage, carries fixture values and Todo stable IDs.
- Generated staged APKs are intentionally ignored by Git and validated by hashes/output comparison.

### Integration Points
- AOSP product files and `scripts/validate-phase6-aosp-bundle.sh` must retain generic Explorer authorization while clearly separating smoke preflight from final Todo proof.
- `scripts/verify-installed-phase6.sh` is the installed-report seam that must preflight the exact Todo fixture, drive/review the real Explorer journey, and fail closed on missing matching history.
- Explorer workflow and history screens provide the visible evidence required by the human review transcript.

</code_context>

<specifics>
## Specific Ideas

- The final human journey is explicit and linear: Todo fixture confirmed → Explorer package entry → discovery → `searchTodos` arguments → immutable review → one approval → terminal result/correlation → Todo UI correlation → relaunched Explorer SDK history.
- Keep supporting smoke checks as clearly labeled preflight diagnostics, never as a substitute for the real Todo journey.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 26's release and privileged-acceptance scope.

</deferred>

---

*Phase: 26-release-privileged-acceptance*
*Context gathered: 2026-08-06*
