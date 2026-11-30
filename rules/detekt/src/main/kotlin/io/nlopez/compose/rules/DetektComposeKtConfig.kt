// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules

import dev.detekt.api.Config
import dev.detekt.api.valueOrNull
import io.nlopez.compose.core.ComposeKtConfig

/**
 * Manages the configuration for detekt rules. Results will be memoized, as config shouldn't be changing during the
 * lifetime of a rule.
 */
internal class DetektComposeKtConfig(private val config: Config) : ComposeKtConfig {
    private val cache = mutableMapOf<String, Any?>()

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> valueOrPut(key: String, value: () -> T?): T? = cache.getOrPut(key) { value() } as? T

    override fun getInt(key: String, default: Int): Int = valueOrPut(key) { config.valueOrNull<Int>(key) } ?: default

    override fun getString(key: String, default: String?): String? =
        valueOrPut(key) { config.valueOrNull<String>(key) } ?: default

    @Suppress("UNCHECKED_CAST")
    override fun getList(key: String, default: List<String>): List<String> =
        valueOrPut(key) {
            try {
                // Try to get as a list first (detekt 2.0 native list support)
                config.valueOrNull<List<String>>(key)
            } catch (e: ClassCastException) {
                // Fall back to string parsing for backward compatibility
                getCommaSeparatedList(key)
            } catch (e: IllegalArgumentException) {
                // Since detekt 2.0.0-alpha.7, YamlConfig reports a type mismatch as an IllegalArgumentException
                getCommaSeparatedList(key)
            } ?: default
        } ?: default

    private fun getCommaSeparatedList(key: String): List<String>? =
        config.valueOrNull<String>(key)?.split(',', ';')?.map { it.trim() }?.filter { it.isNotEmpty() }

    override fun getSet(key: String, default: Set<String>): Set<String> =
        valueOrPut(key) { getList(key, default.toList()).toSet() } ?: default

    override fun getBoolean(key: String, default: Boolean): Boolean =
        valueOrPut(key) { config.valueOrNull<Boolean>(key) } ?: default
}
