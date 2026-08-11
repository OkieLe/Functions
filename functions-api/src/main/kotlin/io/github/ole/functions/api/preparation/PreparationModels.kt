package io.github.ole.functions.api.preparation

import io.github.ole.functions.api.invocation.InvocationOutcome

/** An invocation prepared by an SDK issuer after arguments have been validated. */
interface PreparedInvocation {
    val confirmation: ConfirmationSnapshot

    suspend fun invoke(): InvocationOutcome
}
