# Future Explorer adoption guide for SDK v2.4

This is a public-only fit assessment, not an Explorer migration plan or an SDK dependency for the Explorer module. Each row is checked by the non-privileged, artifact-only host fixture; it does not assert privileged platform dispatch or authorize production integration.

## Assessed public flows

| Flow | Disposition | Checked public fixture scenario | Future host responsibility |
| --- | --- | --- | --- |
| Catalog | directly supported | [`PublicHostFlowTest#catalogDiscoveryScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Discover with the configured client and render closed discovery outcomes or issued descriptors. |
| Confirmation | deferred/out of scope | No artifact-only public workflow is executable. | Requires a publicly discoverable descriptor from an authorized provider runtime before a fixture can prove `Discovered → choose → prepare → immutable confirmation → invoke` with closed outcomes. |
| Invocation | deferred/out of scope | No artifact-only public workflow is executable. | Requires a publicly discoverable descriptor from an authorized provider runtime before a fixture can prove exactly one prepared invocation after explicit approval and its closed outcome. |
| Diagnostics | directly supported | [`PublicHostFlowTest#diagnosticsConfigurationScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Configure the same client explicitly; payload capture remains opt-in and bounded. |
| History | host adaptation required | [`PublicHostFlowTest#historyQueryScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Own filters, pagination presentation, and rendering of fixed-redacted public diagnostic records. |

## Verified staged public workflow

Use the supported `AppFunctionSdk.create(...)` factory to obtain one configured `AppFunctionSdkClient`. The verified host workflow is ordered: discover a package; choose an issued descriptor from that `DiscoverySession`; prepare portable arguments through the issued `ChosenFunction`; present the immutable `ConfirmationSnapshot`; invoke exactly that `PreparedInvocation` after explicit approval; then query diagnostics on the same configured client. This is the sole supported host route; the client has no direct selection, validation, or invocation method bag.

The host owns selection, editable inputs, UI state, and presentation. `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are SDK-issued in-memory authority: never construct, serialize, persist, reconstruct, or substitute them. After client or process recreation, start a fresh discovery flow and obtain a new choice and preparation.

## Invocation safety and diagnostics boundaries

One explicit approval consumes one prepared invocation. Do not retry, replay, batch, or substitute a target after any outcome, including `UncertainAfterDispatch`. An edit after confirmation requires re-preparing from the still-issued choice and rendering a new confirmation.

Diagnostics configuration and bounded history remain on the same configured client used for discovery. The SDK records observational, fixed-redacted envelopes by default; payload capture is an explicit bounded host policy. The public history API does not grant replay, deletion, retention, or privileged platform authority.

## Deferred scope

Production Explorer migration and an Explorer-module dependency are deferred to **Phase 25**. This guide does not migrate Explorer. Privileged-AOSP evidence remains **unrun**, **non-blocking**, and **unassigned** until an authorized privileged AOSP product image plus privileged host integration environment is available. This guide records five assessed public flows: Catalog, Diagnostics, and History have artifact-only fixture evidence; Confirmation and Invocation are deliberately deferred until the stated public-descriptor prerequisite exists. Android-private helpers remain unsupported implementation details, never an Explorer contract.
