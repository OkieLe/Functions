package io.github.ole.funcexplorer

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ole.funcexplorer.catalog.CatalogRepository
import io.github.ole.funcexplorer.catalog.CatalogScreen
import io.github.ole.funcexplorer.catalog.CatalogViewModel
import io.github.ole.funcexplorer.catalog.FunctionDetailScreen
import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.platform.AndroidXAppFunctionGateway
import io.github.ole.funcexplorer.platform.PackageManagerAndroidIdentityGateway
import io.github.ole.funcexplorer.platform.PackageManagerApplicationIdentityGateway
import io.github.ole.funcexplorer.platform.ReadinessRepository
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import io.github.ole.funcexplorer.readiness.ReadinessScreen
import io.github.ole.funcexplorer.readiness.ReadinessViewModel
import io.github.ole.funcexplorer.forms.FunctionInputScreen
import io.github.ole.funcexplorer.forms.FormViewModel
import io.github.ole.funcexplorer.forms.FormSchema
import io.github.ole.funcexplorer.forms.UnsupportedSchema
import io.github.ole.funcexplorer.history.HistoryRepository
import io.github.ole.funcexplorer.history.HistoryDestination

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dependencies = ExplorerDependencies(this)
        val readinessFactory = ReadinessViewModelFactory(dependencies)
        val catalogFactory = CatalogViewModelFactory(dependencies)
        setContent {
            val readinessViewModel: ReadinessViewModel = viewModel(
                factory = readinessFactory,
            )
            var route by remember { mutableStateOf<CatalogRoute>(CatalogRoute.Readiness) }
            var catalogViewModel by remember { mutableStateOf<CatalogViewModel?>(null) }
            ExplorerTheme {
                when (val currentRoute = route) {
                    CatalogRoute.Readiness -> ReadinessScreen(
                        viewModel = readinessViewModel,
                        onBrowseFunctions = {
                            catalogViewModel = catalogViewModel ?: ViewModelProvider(
                                this,
                                catalogFactory,
                            )[CatalogViewModel::class.java]
                            route = CatalogRoute.Catalog
                        },
                        onOpenHistory = { route = CatalogRoute.History },
                    )
                    CatalogRoute.Catalog -> {
                        BackHandler {
                            route = CatalogRoute.Readiness
                        }
                        CatalogScreen(
                            viewModel = checkNotNull(catalogViewModel),
                            onOpenDetail = { functionKey ->
                                route = CatalogRoute.Detail(functionKey)
                            },
                        )
                    }
                    is CatalogRoute.Detail -> FunctionDetailScreen(
                        detail = checkNotNull(catalogViewModel).detail(currentRoute.functionKey),
                        onBack = {
                            route = CatalogRoute.Catalog
                        },
                        onOpenForm = {
                            route = CatalogRoute.Input(currentRoute.functionKey)
                        },
                    )
                    is CatalogRoute.Input -> {
                        val detail = checkNotNull(catalogViewModel).detail(currentRoute.functionKey)
                        val function = (detail as? io.github.ole.funcexplorer.catalog.CatalogDetailLookup.Present)?.function
                        val schema = function?.formSchema
                            ?: FormSchema.Unsupported(
                                UnsupportedSchema("", "Function metadata is unavailable in the current snapshot"),
                            )
                        val formViewModel: FormViewModel = viewModel(
                            key = "form:${currentRoute.functionKey.packageName}:${currentRoute.functionKey.functionId}",
                            factory = FormViewModelFactory(schema),
                        )
                        FunctionInputScreen(
                            uiState = formViewModel.uiState.collectAsState().value,
                            onBack = { route = CatalogRoute.Detail(currentRoute.functionKey) },
                            onSetPresence = formViewModel::setPresence,
                            onSetRaw = formViewModel::setRaw,
                        )
                    }
                    CatalogRoute.History -> {
                        BackHandler { route = CatalogRoute.Readiness }
                        HistoryDestination(repository = dependencies.historyRepository)
                    }
                }
            }
        }
    }
}

private sealed interface CatalogRoute {
    data object Readiness : CatalogRoute

    data object Catalog : CatalogRoute

    data class Detail(val functionKey: FunctionKey) : CatalogRoute

    data class Input(val functionKey: FunctionKey) : CatalogRoute

    data object History : CatalogRoute
}

private class ExplorerDependencies(activity: ComponentActivity) {
    private val appContext = activity.applicationContext
    val appFunctionGateway = AndroidXAppFunctionGateway(appContext)
    val androidIdentityGateway = PackageManagerAndroidIdentityGateway(appContext)
    val readinessRepository = ReadinessRepository(
        identityGateway = androidIdentityGateway,
        appFunctionGateway = appFunctionGateway,
    )
    val catalogRepository = CatalogRepository(
        androidIdentityGateway = androidIdentityGateway,
        applicationIdentityGateway = PackageManagerApplicationIdentityGateway(appContext),
        appFunctionGateway = appFunctionGateway,
    )
    val historyRepository = HistoryRepository.open(appContext)
}

private class ReadinessViewModelFactory(
    dependencies: ExplorerDependencies,
) : ViewModelProvider.Factory {
    private val repository = dependencies.readinessRepository
    private val appFunctionGateway = dependencies.appFunctionGateway

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ReadinessViewModel::class.java))
        return ReadinessViewModel(
            repository = repository,
            smokeDispatcher = appFunctionGateway,
        ) as T
    }
}

private class CatalogViewModelFactory(
    dependencies: ExplorerDependencies,
) : ViewModelProvider.Factory {
    private val repository = dependencies.catalogRepository

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CatalogViewModel::class.java))
        return CatalogViewModel(repository = repository) as T
    }
}

private class FormViewModelFactory(
    private val schema: FormSchema,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(FormViewModel::class.java))
        return FormViewModel(schema) as T
    }
}
