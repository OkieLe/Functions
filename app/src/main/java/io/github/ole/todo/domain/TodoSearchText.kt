package io.github.ole.todo.domain

import android.icu.text.CaseMap
import android.icu.text.Normalizer2

internal object TodoSearchText {
    private val nfc = Normalizer2.getNFCInstance()
    private val caseFolder = CaseMap.fold()

    internal fun key(value: String): String = nfc.normalize(
        caseFolder.apply(nfc.normalize(value)),
    )

    internal fun contains(description: String, query: String): Boolean =
        key(description).contains(key(query))
}
