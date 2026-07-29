package io.github.ole.agentsdk.android

import android.content.Context
import io.github.ole.agentsdk.android.internal.platformGatewayFor
import io.github.ole.agentsdk.android.internal.productionClientFor
import io.github.ole.agentsdk.api.AppFunctionClient

/** Android-only construction point. All returned values belong to agent-sdk-api. */
object AppFunctionSdk {
    fun create(context: Context): AppFunctionClient {
        val applicationContext = context.applicationContext
        return productionClientFor(platformGatewayFor(applicationContext))
    }
}
