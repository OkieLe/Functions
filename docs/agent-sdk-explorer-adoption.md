# Future Explorer adoption guide for SDK v2.3

This is a public-only fit assessment, not an Explorer migration plan or an SDK dependency for the Explorer module. Each row is checked by the non-privileged, artifact-only host fixture; it does not assert privileged platform dispatch or authorize production integration.

## Assessed public flows

| Flow | Disposition | Checked public fixture scenario | Future host responsibility |
| --- | --- | --- | --- |
| Catalog | directly supported | [`PublicHostFlowTest#catalogDiscoveryScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Discover with the configured client and render closed discovery outcomes or issued descriptors. |
| Confirmation | host adaptation required | [`PublicHostFlowTest#confirmationChooseAndPrepareScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Present the host-owned confirmation UI from immutable prepared data after an explicit descriptor choice. |
| Invocation | directly supported | [`PublicHostFlowTest#invocationOneShotScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Invoke one prepared call only after explicit approval and render the closed outcome. |
| Diagnostics | directly supported | [`PublicHostFlowTest#diagnosticsConfigurationScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Configure the same client explicitly; payload capture remains opt-in and bounded. |
| History | host adaptation required | [`PublicHostFlowTest#historyQueryScenario`](../agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt) | Own filters, pagination presentation, and rendering of fixed-redacted public diagnostic records. |

## Staged public workflow

Use the supported `AppFunctionSdk.create(...)` factory to obtain an `AppFunctionSdkClient`. Discovery issues a `DiscoverySession`; a person chooses an exact descriptor through that session; the issued `ChosenFunction` prepares current arguments; then the host renders the immutable confirmation before explicit approval calls `PreparedInvocation.invoke()`.

The host owns selection, editable inputs, UI state, and presentation. `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are SDK-issued in-memory authority: never construct, serialize, persist, reconstruct, or substitute them. After client or process recreation, start a fresh discovery flow and obtain a new choice and preparation.

## Invocation safety and diagnostics boundaries

One explicit approval consumes one prepared invocation. Do not retry, replay, batch, or substitute a target after any outcome, including `UncertainAfterDispatch`. An edit after confirmation requires re-preparing from the still-issued choice and rendering a new confirmation.

Diagnostics configuration and bounded history remain on the same configured client used for discovery. The SDK records observational, fixed-redacted envelopes by default; payload capture is an explicit bounded host policy. The public history API does not grant replay, deletion, retention, or privileged platform authority.

## Deferred scope

Production Explorer migration, an Explorer-module dependency, a compatibility adapter, and privileged AOSP host integration are all deferred. This guide records only the five checked public fixture flows so future owners can assess fit without treating the assessment as a migration commitment.
