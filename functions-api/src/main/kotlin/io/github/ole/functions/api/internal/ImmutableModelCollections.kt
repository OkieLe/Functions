package io.github.ole.functions.api.internal

import java.util.Collections
import java.util.TreeMap

internal fun <T> immutableList(values: List<T>): List<T> =
    Collections.unmodifiableList(ArrayList(values))

internal fun <V> immutableSortedMap(values: Map<String, V>): Map<String, V> =
    Collections.unmodifiableMap(TreeMap(values))
