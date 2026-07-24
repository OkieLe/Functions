package io.github.ole.funcexplorer.smokeprovider

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmokeProviderContractTest {
    private val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val inventory = `$BaseExplorerSmokeAppFunctionService_AppFunctionInventory`()

    @Test
    fun `generated inventory contains exactly one global zero argument deterministic function`() {
        assertEquals(setOf(SmokeContract.FUNCTION_ID), inventory.functionIdToMetadataMap.keys)

        val metadata = inventory.functionIdToMetadataMap.getValue(SmokeContract.FUNCTION_ID)
        assertTrue(metadata.isEnabledByDefault)
        assertNull("The fixture must be a global function, not a built-in schema function", metadata.schema)
        assertTrue(metadata.parameters.isEmpty())
        assertEquals(SmokeContract.FUNCTION_DESCRIPTION, metadata.description)
        assertEquals(SmokeContract.RESULT_DESCRIPTION, metadata.response.description)

        val resultType = metadata.response.valueType as AppFunctionStringTypeMetadata
        assertFalse(resultType.isNullable)
        assertNull(resultType.enumValues)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `generated service is exported only through the protected app function contract`() {
        val component = ComponentName(application, ExplorerSmokeAppFunctionService::class.java)
        val serviceInfo = application.packageManager.getServiceInfo(component, 0)

        assertTrue(serviceInfo.exported)
        assertEquals(BIND_PERMISSION, serviceInfo.permission)
        assertTrue(
            AppFunctionService::class.java.isAssignableFrom(
                ExplorerSmokeAppFunctionService::class.java,
            ),
        )

        val providers = application.packageManager.queryIntentServices(
            Intent(APP_FUNCTION_ACTION).setPackage(application.packageName),
            PackageManager.MATCH_ALL,
        )
        assertEquals(1, providers.size)
        assertEquals(component.className, providers.single().serviceInfo.name)
        assertEquals(BIND_PERMISSION, providers.single().serviceInfo.permission)
    }

    @Test
    fun `function always returns the immutable bounded marker`() {
        val service = Robolectric.buildService(ExplorerSmokeAppFunctionService::class.java)
            .create()
            .get()

        assertEquals(SmokeContract.EXPECTED_RESULT, service.proveCrossPackageExecution())
        assertEquals(SmokeContract.EXPECTED_RESULT, service.proveCrossPackageExecution())
        assertTrue(SmokeContract.EXPECTED_RESULT.length <= SmokeContract.MAX_RESULT_LENGTH)
    }

    @Test
    fun `fixture source and dependency graph remain independent and harmless`() {
        val workingDir = File(System.getProperty("user.dir"))
        val moduleDir = workingDir
            .takeIf { it.name == MODULE_NAME }
            ?: workingDir.resolve(MODULE_NAME)
        assertTrue("Could not locate $MODULE_NAME from ${workingDir.path}", moduleDir.isDirectory)
        val buildFile = moduleDir.resolve("build.gradle.kts").readText()
        val sourceDir = moduleDir.resolve("src/main")
        val productionSources = sourceDir.walkTopDown()
            .filter(File::isFile)
            .filter { it.extension in setOf("kt", "java", "xml") }
            .associateWith(File::readText)

        assertFalse(buildFile.contains("project("))
        assertFalse(buildFile.contains(":app"))
        assertFalse(buildFile.contains(":explorer"))
        productionSources.forEach { (file, source) ->
            assertFalse("${file.path} couples to Functions Todo", source.contains("io.github.ole.todo"))
            FORBIDDEN_SOURCE_MARKERS.forEach { marker ->
                assertFalse("${file.path} contains forbidden fixture behavior: $marker", source.contains(marker))
            }
        }
    }

    @Test
    fun `packaged metadata contains only the frozen function contract`() {
        val xml = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("assets/explorer_smoke_app_functions.xml"),
        ).bufferedReader().use { it.readText() }

        assertEquals(1, "<appfunction>".toRegex().findAll(xml).count())
        assertTrue(xml.contains("<functionId>${SmokeContract.FUNCTION_ID}</functionId>"))
        assertTrue(xml.contains("<enabledByDefault>true</enabledByDefault>"))
        assertFalse(xml.contains("<parameters>"))
        assertTrue(xml.contains("<description>${SmokeContract.FUNCTION_DESCRIPTION}</description>"))
        assertTrue(xml.contains("<description>${SmokeContract.RESULT_DESCRIPTION}</description>"))
    }

    private companion object {
        const val BIND_PERMISSION = "android.permission.BIND_APP_FUNCTION_SERVICE"
        const val APP_FUNCTION_ACTION = "android.app.appfunctions.AppFunctionService"
        const val MODULE_NAME = "explorer-smoke-provider"

        val FORBIDDEN_SOURCE_MARKERS = listOf(
            "android.util.Log",
            "java.io.",
            "java.net.",
            "android.content.SharedPreferences",
            "androidx.room",
            "checkSelfPermission",
            "requestPermissions",
        )
    }
}
