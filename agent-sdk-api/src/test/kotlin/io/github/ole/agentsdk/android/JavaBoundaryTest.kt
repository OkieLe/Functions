package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import java.lang.reflect.Modifier
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Reflection stays in test source: it verifies bytecode visibility without publishing hooks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JavaBoundaryTest {
    @Test fun facadeExposesOnlyTheTwoDocumentedCreateFactories() {
        val factories = AppFunctionSdk::class.java.methods.filter { method ->
            method.name == "create" && Modifier.isStatic(method.modifiers)
        }
        assertTrue(factories.all { it.returnType.name == "io.github.ole.agentsdk.api.AppFunctionSdkClient" })
        assertTrue(factories.map { it.parameterTypes.toList() }.toSet().size == 2)
        assertTrue(factories.size == 2)
    }

    @Test fun roomDiagnosticStoreNeverCrossesTheSupportedFacadeBoundary() {
        val store = Class.forName("io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore")
        assertTrue(AppFunctionSdk::class.java.methods.none { method ->
            method.returnType == store || method.parameterTypes.any { it == store }
        })
    }

    @Test fun diagnosticsRemainReachableThroughSupportedClientOnly() = runBlocking {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration())
        assertTrue(client.diagnosticHistory().records.isEmpty())
    }
}
