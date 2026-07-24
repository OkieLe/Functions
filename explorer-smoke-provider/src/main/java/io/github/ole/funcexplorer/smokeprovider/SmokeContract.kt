package io.github.ole.funcexplorer.smokeprovider

object SmokeContract {
    const val PACKAGE_NAME = "io.github.ole.funcexplorer.smokeprovider"
    const val FUNCTION_NAME = "proveCrossPackageExecution"
    const val FUNCTION_ID =
        "$PACKAGE_NAME.BaseExplorerSmokeAppFunctionService#$FUNCTION_NAME"

    const val FUNCTION_DESCRIPTION =
        "Returns a constant marker without reading or changing device data."
    const val RESULT_DESCRIPTION =
        "A bounded constant marker proving that the verification-only provider executed."
    const val EXPECTED_RESULT = "APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1"
    const val MAX_RESULT_LENGTH = 64
}
