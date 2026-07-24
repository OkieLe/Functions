package io.github.ole.funcexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ole.funcexplorer.platform.AndroidXAppFunctionGateway
import io.github.ole.funcexplorer.platform.PackageManagerAndroidIdentityGateway
import io.github.ole.funcexplorer.platform.ReadinessRepository
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import io.github.ole.funcexplorer.readiness.ReadinessScreen
import io.github.ole.funcexplorer.readiness.ReadinessViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val readinessViewModel: ReadinessViewModel = viewModel(
                factory = ReadinessViewModelFactory(this),
            )
            ExplorerTheme {
                ReadinessScreen(viewModel = readinessViewModel)
            }
        }
    }
}

private class ReadinessViewModelFactory(
    activity: ComponentActivity,
) : ViewModelProvider.Factory {
    private val appFunctionGateway =
        AndroidXAppFunctionGateway(activity.applicationContext)
    private val repository = ReadinessRepository(
        identityGateway = PackageManagerAndroidIdentityGateway(activity.applicationContext),
        appFunctionGateway = appFunctionGateway,
    )

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ReadinessViewModel::class.java))
        return ReadinessViewModel(
            repository = repository,
            smokeDispatcher = appFunctionGateway,
        ) as T
    }
}
