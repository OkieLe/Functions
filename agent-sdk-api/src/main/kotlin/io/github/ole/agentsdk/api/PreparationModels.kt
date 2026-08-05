package io.github.ole.agentsdk.api

/** An invocation prepared by an SDK issuer after arguments have been validated. */
interface PreparedInvocation {
    val confirmation: ConfirmationSnapshot

    suspend fun invoke(): InvocationOutcome
}
