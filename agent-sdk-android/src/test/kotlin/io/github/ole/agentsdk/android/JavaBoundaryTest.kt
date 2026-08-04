package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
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
    @Test fun roomDiagnosticStoreAndHelpersAreNeverPublicOrProtected() {
        val store = Class.forName("io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore")
        assertFalse(Modifier.isPublic(store.modifiers)); assertFalse(Modifier.isProtected(store.modifiers))
        store.declaredClasses.forEach { helper -> assertFalse(Modifier.isPublic(helper.modifiers)); assertFalse(Modifier.isProtected(helper.modifiers)) }
    }

    @Test fun diagnosticsRemainReachableThroughSupportedClientOnly() = runBlocking {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration())
        assertTrue(client.diagnosticHistory().records.isEmpty())
    }
}
