package io.github.ole.funcexplorer.smoke

/**
 * Explorer-owned copy of the independent fixture contract.
 *
 * The modules deliberately have no Gradle dependency; provider and installed-contract tests
 * enforce parity at their boundary.
 */
object SmokeContract {
    const val PACKAGE_NAME = "io.github.ole.funcexplorer.smokeprovider"
    const val FUNCTION_ID =
        "$PACKAGE_NAME.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution"
    const val HARMLESS_BEHAVIOR =
        "Returns a constant marker without reading or changing device data."
    const val EXPECTED_RESULT = "APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1"
}

data class SmokeReview(
    val packageName: String = SmokeContract.PACKAGE_NAME,
    val functionId: String = SmokeContract.FUNCTION_ID,
    val argumentCount: Int = 0,
    val harmlessBehavior: String = SmokeContract.HARMLESS_BEHAVIOR,
    val expectedMarker: String = SmokeContract.EXPECTED_RESULT,
)
