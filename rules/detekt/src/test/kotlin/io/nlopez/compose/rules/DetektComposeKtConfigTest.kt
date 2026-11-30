// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules

import dev.detekt.core.config.YamlConfig
import dev.detekt.test.TestConfig
import org.assertj.core.api.AssertionsForInterfaceTypes.assertThat
import org.junit.jupiter.api.Test

class DetektComposeKtConfigTest {
    private val detektConfig =
        TestConfig(
            "myInt" to 10,
            "myString" to "abcd",
            "myList" to "a,b,c,a",
            "myList2" to "a , b , c,a",
            "mySet" to "a,b,c,a,b,c",
            "mySet2" to "  a, b,c ,a  , b  ,  c ",
            "myBool" to true,
        )
    private val config = DetektComposeKtConfig(detektConfig)

    @Test
    fun `returns ints from Config, and default values when unset`() {
        assertThat(config.getInt("myInt", 0)).isEqualTo(10)
        assertThat(config.getInt("myOtherInt", 0)).isEqualTo(0)
    }

    @Test
    fun `returns strings from Config, and default values when unset`() {
        assertThat(config.getString("myString", null)).isEqualTo("abcd")
        assertThat(config.getString("myOtherString", "ABCD")).isEqualTo("ABCD")
        assertThat(config.getString("myOtherStringWithNullDefault", null)).isNull()
    }

    @Test
    fun `returns lists from Config, and default values when unset`() {
        assertThat(config.getList("myList", emptyList())).containsExactly("a", "b", "c", "a")
        assertThat(config.getList("myList2", emptyList())).containsExactly("a", "b", "c", "a")
        assertThat(config.getList("myOtherList", listOf("a"))).containsExactly("a")
    }

    @Test
    fun `returns sets from Config, and default values when unset`() {
        assertThat(config.getSet("mySet", emptySet())).containsExactly("a", "b", "c")
        assertThat(config.getSet("mySet2", emptySet())).containsExactly("a", "b", "c")
        assertThat(config.getSet("myOtherSet", setOf("a"))).containsExactly("a")
    }

    @Test
    fun `returns booleans from Config, and default values when unset`() {
        assertThat(config.getBoolean("myBool", false)).isTrue()
        assertThat(config.getBoolean("myOtherBool", false)).isFalse()
    }

    @Test
    fun `returns lists from a YAML config written as comma separated strings`() {
        // Unlike TestConfig, YamlConfig reports a type mismatch as an IllegalArgumentException since detekt
        // 2.0.0-alpha.7
        val yamlConfig = DetektComposeKtConfig(YamlConfig.load("myList: a,b,c,a".reader()))
        assertThat(yamlConfig.getList("myList", emptyList())).containsExactly("a", "b", "c", "a")
    }
}
