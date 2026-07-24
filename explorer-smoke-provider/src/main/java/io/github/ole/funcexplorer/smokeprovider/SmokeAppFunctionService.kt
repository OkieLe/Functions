package io.github.ole.funcexplorer.smokeprovider

import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

@AppFunctionServiceEntryPoint(
    serviceName = "ExplorerSmokeAppFunctionService",
    appFunctionXmlFileName = "explorer_smoke_app_functions",
)
abstract class BaseExplorerSmokeAppFunctionService : AppFunctionService() {
    @AppFunction
    @AppFunctionInstruction(SmokeContract.FUNCTION_DESCRIPTION)
    fun proveCrossPackageExecution():
        @AppFunctionInstruction(SmokeContract.RESULT_DESCRIPTION) String =
        SmokeContract.EXPECTED_RESULT
}
