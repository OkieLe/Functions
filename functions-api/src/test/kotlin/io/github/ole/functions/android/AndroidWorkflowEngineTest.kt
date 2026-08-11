package io.github.ole.functions.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import android.content.Context
import kotlin.Metadata
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Public construction checks; deterministic discovery itself is exercised only through test reflection. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidWorkflowEngineTest {
    @Test fun factoryReturnsPortableClient() { assertEquals(AppFunctionSdkClient::class.java, AppFunctionSdk.create(ApplicationProvider.getApplicationContext()).javaClass.interfaces.single()) }
    @Test fun factoryKeepsJvmStaticCreateContract() { assertEquals(Metadata::class.java, AppFunctionSdk::class.java.getAnnotation(Metadata::class.java)?.annotationClass?.java); assertEquals(AppFunctionSdkClient::class.java, AppFunctionSdk::class.java.getDeclaredMethod("create", Context::class.java).returnType) }
    @Test fun configuredFactoryStartsWithEmptySafeHistory() = runTest { val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration()); assertEquals(20, client.diagnosticHistory().limit); assertTrue(client.diagnosticHistory().records.isEmpty()) }
}
