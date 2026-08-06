# Phase 25 Explorer Legacy Deletion Manifest

This is the exact removal contract for 25-04. Each listed legacy source and its test coverage is replaced before deletion; the replacement suites are the public SDK workflow, history, theme, and boundary suites named below.

## Retire in 25-04

| Legacy owner | Exact production files | Exact tests | Replacement coverage |
|---|---|---|---|
| Global catalog and raw metadata | `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogModels.kt`; `CatalogReducer.kt`; `CatalogRepository.kt`; `CatalogScreen.kt`; `CatalogViewModel.kt`; `FunctionDetailScreen.kt`; `MetadataNormalizer.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogReducerTest.kt`; `CatalogRepositoryTest.kt`; `CatalogScreenTest.kt`; `CatalogViewModelTest.kt`; `FunctionDetailScreenTest.kt`; `MetadataNormalizerTest.kt` | `ExplorerWorkflowViewModelTest`, `PublicMetadataFormTest`, `ExplorerPublicSdkBoundaryTest` |
| Raw argument forms | `explorer/src/main/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializer.kt`; `ArgumentDraft.kt`; `FormSchemaModels.kt`; `FormScreen.kt`; `FormValidator.kt`; `FormViewModel.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializerTest.kt`; `FormSchemaNormalizerTest.kt`; `FormScreenTest.kt`; `FormValidatorTest.kt`; `FormViewModelTest.kt` | `PublicMetadataFormTest`, `ExplorerWorkflowViewModelTest`, `ExplorerPublicSdkBoundaryTest` |
| Explorer Room history | `explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDao.kt`; `HistoryDatabase.kt`; `HistoryDestination.kt`; `HistoryEntities.kt`; `HistoryRecovery.kt`; `HistoryRepository.kt`; `HistorySanitizer.kt`; `HistoryScreen.kt`; `HistoryViewModel.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/history/HistoryDatabaseTest.kt`; `HistoryIntegrationTest.kt`; `HistoryRecoveryTest.kt`; `HistorySanitizerTest.kt`; `HistoryScreenTest.kt` | `SdkDiagnosticHistoryViewModelTest`, `ExplorerSdkDiagnosticsRecreationTest`, `ExplorerPublicSdkBoundaryTest` |
| Parallel invocation authority | `explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationIntegration.kt`; `InvocationModels.kt`; `InvocationOutcomeScreen.kt`; `InvocationResultModels.kt`; `InvocationResultNormalizer.kt`; `InvocationRevalidator.kt`; `InvocationReviewScreen.kt`; `InvocationReviewViewModel.kt`; `InvocationStateMachine.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationIntegrationTest.kt`; `InvocationNoRetryTest.kt`; `InvocationOutcomeScreenTest.kt`; `InvocationResultNormalizerTest.kt`; `InvocationRevalidatorTest.kt`; `InvocationReviewScreenTest.kt`; `InvocationReviewViewModelTest.kt`; `InvocationStateMachineTest.kt` | `ExplorerWorkflowViewModelTest`, `PublicInvocationOutcomeTest`, `ExplorerPublicSdkBoundaryTest` |
| Direct platform/readiness gateway | `explorer/src/main/java/io/github/ole/funcexplorer/platform/AndroidIdentityGateway.kt`; `AppFunctionDataResultDecoder.kt`; `AppFunctionGateway.kt`; `ApplicationIdentityGateway.kt`; `ReadinessRepository.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoderTest.kt`; `ReadinessRepositoryTest.kt` | `ExplorerWorkflowViewModelTest`, `ExplorerPublicSdkBoundaryTest` |
| Explorer readiness UI | `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessModels.kt`; `ReadinessScreen.kt`; `ReadinessViewModel.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/readiness/ReadinessScreenTest.kt`; `ReadinessViewModelTest.kt` | `ExplorerThemeTest`, `ExplorerWorkflowViewModelTest` |
| Explorer-side smoke authority | `explorer/src/main/java/io/github/ole/funcexplorer/smoke/SmokeContract.kt`; `SmokeStateMachine.kt` | `explorer/src/test/java/io/github/ole/funcexplorer/smoke/SmokeStateMachineTest.kt` | `ExplorerWorkflowViewModelTest`, `ExplorerPublicSdkBoundaryTest` |

## Retain and update

- `explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt` — retain only as the public-SDK composition root that switches between `ExplorerWorkflowScreen` and `SdkDiagnosticHistoryScreen` under `ui.ExplorerTheme`; it must not retain a legacy catalog, readiness, history, or smoke route.
- `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt` — retain only with assertions for the final public SDK dependency graph.
- `explorer/src/test/java/io/github/ole/funcexplorer/verification/IndependentTodoContractTest.kt` — retain its provider-neutral production-source assertion.
- `explorer/src/main/java/io/github/ole/funcexplorer/ui/ExplorerTheme.kt` — retained after 25-03 extraction.
- `explorer/src/main/java/io/github/ole/funcexplorer/history/SdkDiagnosticHistoryViewModel.kt` and `SdkDiagnosticHistoryScreen.kt` — retained public history presentation.

## Excluded from Phase 25 deletion

`explorer-smoke-provider/` in its entirety, including `SmokeAppFunctionService.kt`, `SmokeContract.kt`, `SmokeProviderContractTest.kt`, and its manifest/build files, is a Phase 26 acceptance asset. Phase 25 must neither delete nor modify it.
