package io.github.ole.agentsdk.api.preparation

import io.github.ole.agentsdk.api.invocation.InvocationOutcome

/** An invocation prepared by an SDK issuer after arguments have been validated. */
interface PreparedInvocation {
    val confirmation: ConfirmationSnapshot

    suspend fun invoke(): InvocationOutcome
}
