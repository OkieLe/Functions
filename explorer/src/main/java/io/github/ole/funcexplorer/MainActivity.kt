package io.github.ole.funcexplorer

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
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
import io.github.ole.funcexplorer.invocation.InvocationReviewScreen
import io.github.ole.funcexplorer.invocation.InvocationReviewPreparation
import io.github.ole.funcexplorer.invocation.InvocationFailureCategory
import io.github.ole.funcexplorer.invocation.InvocationResultNode
import io.github.ole.funcexplorer.invocation.RecordedInvocationOutcome
import io.github.ole.funcexplorer.invocation.executeAndRecordInvocation
import io.github.ole.funcexplorer.invocation.prepareInvocationReview
import io.github.ole.funcexplorer.invocation.InvocationOutcomeScreen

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
            var catalogViewModel by remember { mutableStateOf<CatalogViewModel?>(null) }
            var route by remember { mutableStateOf<CatalogRoute>(CatalogRoute.Readiness) }
            var reviewedRequest by remember { mutableStateOf<io.github.ole.funcexplorer.invocation.ReviewedInvocation?>(null) }
            var invocationOutcome by remember { mutableStateOf<RecordedInvocationOutcome?>(null) }
            val scope = rememberCoroutineScope()
            ExplorerTheme {
                val content: @Composable () -> Unit = {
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
                            onOpenReview = {
                                when (val preparation = prepareInvocationReview(currentRoute.functionKey, formViewModel.uiState.value.validation, "")) {
                                    is InvocationReviewPreparation.Ready -> { reviewedRequest = preparation.request; route = CatalogRoute.Review }
                                    is InvocationReviewPreparation.Blocked -> Unit
                                }
                            },
                        )
                    }
                    CatalogRoute.Review -> {
                        val request = checkNotNull(reviewedRequest)
                        val detail = checkNotNull(catalogViewModel).detail(request.functionKey)
                        val function = (detail as? io.github.ole.funcexplorer.catalog.CatalogDetailLookup.Present)?.function
                        InvocationReviewScreen(
                            request = request,
                            onBack = { route = CatalogRoute.Input(request.functionKey) },
                            onConfirm = {
                                scope.launch {
                                    invocationOutcome = executeAndRecordInvocation(
                                        request = request,
                                        schema = function?.formSchema ?: FormSchema.Unsupported(UnsupportedSchema("", "Unavailable")),
                                        gateway = dependencies.appFunctionGateway,
                                        history = dependencies.historyRepository,
                                    )
                                    route = CatalogRoute.Outcome
                                }
                            },
                        )
                    }
                    CatalogRoute.Outcome -> {
                        BackHandler { route = CatalogRoute.Readiness }
                        val outcome = checkNotNull(invocationOutcome)
                        InvocationOutcomeScreen(outcome.result, outcome.failure)
                        }
                    CatalogRoute.History -> {
                        BackHandler { route = CatalogRoute.Readiness }
                        HistoryDestination(repository = dependencies.historyRepository)
                    }
                    }
                }
                if (route.isTopLevel()) {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                        ),
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = route == CatalogRoute.Readiness,
                                    onClick = { route = CatalogRoute.Readiness },
                                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                    label = { Text("Readiness") },
                                )
                                NavigationBarItem(
                                    selected = route == CatalogRoute.Catalog,
                                    onClick = {
                                        catalogViewModel = catalogViewModel ?: ViewModelProvider(
                                            this@MainActivity,
                                            catalogFactory,
                                        )[CatalogViewModel::class.java]
                                        route = CatalogRoute.Catalog
                                    },
                                    icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                                    label = { Text("Functions") },
                                )
                                NavigationBarItem(
                                    selected = route == CatalogRoute.History,
                                    onClick = { route = CatalogRoute.History },
                                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                                    label = { Text("History") },
                                )
                            }
                        },
                    ) { paddingValues ->
                        Box(Modifier.padding(paddingValues)) { content() }
                    }
                } else {
                    content()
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

    data object Review : CatalogRoute

    data object Outcome : CatalogRoute

    fun isTopLevel(): Boolean = this == Readiness || this == Catalog || this == History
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
