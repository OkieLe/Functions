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
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import io.github.ole.funcexplorer.workflow.ExplorerWorkflowScreen
import io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var client: AppFunctionSdkClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        client = ExplorerSdkComposition.create(applicationContext)
        setContent {
            ExplorerTheme {
                val workflow: ExplorerWorkflowViewModel = viewModel(factory = ExplorerWorkflowFactory(client))
                ExplorerWorkflowScreen(workflow)
            }
        }
    }

    override fun onDestroy() {
        lifecycleScope.launch { client.close() }
        super.onDestroy()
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
