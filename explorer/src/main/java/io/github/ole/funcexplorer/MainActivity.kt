package io.github.ole.funcexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.funcexplorer.history.SdkDiagnosticHistoryScreen
import io.github.ole.funcexplorer.history.SdkDiagnosticHistoryViewModel
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import io.github.ole.funcexplorer.workflow.ExplorerWorkflowScreen
import io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModel
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private lateinit var client: AppFunctionSdkClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        client = ExplorerSdkComposition.create(applicationContext)
        setContent {
            ExplorerTheme {
                val workflow: ExplorerWorkflowViewModel = viewModel(factory = ExplorerWorkflowFactory(client))
                val history: SdkDiagnosticHistoryViewModel = viewModel(factory = ExplorerHistoryFactory(client))
                var showingHistory by remember { mutableStateOf(false) }
                if (showingHistory) {
                    SdkDiagnosticHistoryScreen(history, onPackageEntry = { showingHistory = false })
                } else {
                    ExplorerWorkflowScreen(workflow, onOpenHistory = {
                        showingHistory = true
                        history.refresh()
                    })
                }
            }
        }
    }

    override fun onDestroy() {
        lifecycleScope.launch { client.close() }
        super.onDestroy()
    }
}

private class ExplorerHistoryFactory(
    private val client: AppFunctionSdkClient,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(SdkDiagnosticHistoryViewModel::class.java))
        return SdkDiagnosticHistoryViewModel(client) as T
    }
}

private class ExplorerWorkflowFactory(
    private val client: AppFunctionSdkClient,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ExplorerWorkflowViewModel::class.java))
        return ExplorerWorkflowViewModel(client) as T
    }
}
