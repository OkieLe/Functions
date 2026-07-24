package io.github.ole.funcexplorer.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class DeviceIdentity(
    val packageName: String,
    val apiLevel: Int,
    val buildFingerprint: String,
    val permissionName: String,
    val permissionGranted: Boolean? = null,
    val visibleServicePackages: Set<String> = emptySet(),
    val fixtureVisibility: FixtureVisibility? = null,
)

enum class FixtureVisibility {
    VISIBLE,
    NOT_FOUND_OR_FILTERED,
}

interface AndroidIdentityGateway {
    fun identity(): DeviceIdentity

    fun hasExecutionPermission(): Boolean

    fun visibleAppFunctionServicePackages(): Set<String>

    fun canQueryPackage(packageName: String): FixtureVisibility
}

class PackageManagerAndroidIdentityGateway(context: Context) : AndroidIdentityGateway {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    override fun identity(): DeviceIdentity = DeviceIdentity(
        packageName = appContext.packageName,
        apiLevel = Build.VERSION.SDK_INT,
        buildFingerprint = Build.FINGERPRINT,
        permissionName = Manifest.permission.EXECUTE_APP_FUNCTIONS,
    )

    override fun hasExecutionPermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.EXECUTE_APP_FUNCTIONS) ==
            PackageManager.PERMISSION_GRANTED

    override fun visibleAppFunctionServicePackages(): Set<String> =
        packageManager.queryIntentServices(
            Intent(APP_FUNCTION_SERVICE_ACTION),
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
        ).mapNotNullTo(sortedSetOf()) { it.serviceInfo?.packageName }

    override fun canQueryPackage(packageName: String): FixtureVisibility = try {
        if (packageManager.canPackageQuery(appContext.packageName, packageName)) {
            FixtureVisibility.VISIBLE
        } else {
            FixtureVisibility.NOT_FOUND_OR_FILTERED
        }
    } catch (_: PackageManager.NameNotFoundException) {
        // Android cannot distinguish absent from filtered here; do not overclaim either state.
        FixtureVisibility.NOT_FOUND_OR_FILTERED
    }

    private companion object {
        const val APP_FUNCTION_SERVICE_ACTION = "android.app.appfunctions.AppFunctionService"
    }
}
