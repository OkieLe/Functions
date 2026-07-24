package io.github.ole.funcexplorer.platform

import android.content.Context
import android.content.pm.PackageManager

/**
 * Resolves non-authoritative display identity for an installed application.
 *
 * Package names remain the stable identity. A missing, filtered, or invalid application label
 * therefore falls back to the package name without exposing PackageManager failure details.
 */
interface ApplicationIdentityGateway {
    fun applicationLabel(packageName: String): String
}

class PackageManagerApplicationIdentityGateway(context: Context) : ApplicationIdentityGateway {
    private val packageManager = context.applicationContext.packageManager

    override fun applicationLabel(packageName: String): String = try {
        val applicationInfo = packageManager.getApplicationInfo(
            packageName,
            PackageManager.ApplicationInfoFlags.of(0),
        )
        packageManager.getApplicationLabel(applicationInfo)
            .toString()
            .takeIf(String::isNotBlank)
            ?: packageName
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    } catch (_: SecurityException) {
        packageName
    } catch (_: RuntimeException) {
        packageName
    }
}
