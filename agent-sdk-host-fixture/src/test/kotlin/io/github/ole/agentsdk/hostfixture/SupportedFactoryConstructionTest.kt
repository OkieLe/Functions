package io.github.ole.agentsdk.hostfixture

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupportedFactoryConstructionTest {
    @Test
    fun constructsPortableClientThroughConfiguredPublicFactory() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val client = AppFunctionSdk.create(context, DiagnosticsConfiguration())

        assertTrue(AppFunctionClient::class.java.isInstance(client))
    }
}
