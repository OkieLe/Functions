package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.android.StagedAndroidClient
import io.github.ole.agentsdk.api.StagedWorkflowIssuer

/**
 * This is intentionally compiled only from the staged API JAR and Android AAR classes.jar.
 * Its two references must remain inaccessible: no API issuer survives and Android minting is private.
 */
private val removedApiIssuer = StagedWorkflowIssuer
private val privateAndroidMinter = StagedAndroidClient::class
