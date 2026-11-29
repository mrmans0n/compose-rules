// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.detekt

import dev.detekt.api.Config
import dev.detekt.api.SourceLocation
import dev.detekt.test.lint
import io.nlopez.compose.rules.ComputedStateNeverEqualPolicy
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Test

class ComputedStateNeverEqualPolicyCheckTest {

    private val rule = ComputedStateNeverEqualPolicyCheck(Config.empty)

    @Test
    fun `errors when neverEqualPolicy is used with computedStateOf`() {
        @Language("kotlin")
        val code =
            """
            @Composable
            fun MyComposable() {
                val a = remember { computedStateOf(neverEqualPolicy()) { "X" } }
                val b = remember { computedStateOf(policy = neverEqualPolicy()) { "X" } }
                val c = remember { computedStateOf(calculation = { "X" }, policy = (neverEqualPolicy())) }
            }
            class StateHolder {
                val d by computedStateOf(androidx.compose.runtime.neverEqualPolicy()) { "X" }
            }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors)
            .hasStartSourceLocations(
                SourceLocation(3, 40),
                SourceLocation(4, 49),
                SourceLocation(5, 72),
                SourceLocation(8, 30),
            )
        for (error in errors) {
            assertThat(error).hasMessage(ComputedStateNeverEqualPolicy.NeverEqualPolicyInComputedState)
        }
    }

    @Test
    fun `passes when computedStateOf uses other policies, or neverEqualPolicy is used elsewhere`() {
        @Language("kotlin")
        val code =
            """
            @Composable
            fun MyComposable() {
                val a = remember { computedStateOf { "X" } }
                val b = remember { computedStateOf(referentialEqualityPolicy()) { "X" } }
                val c = remember { computedStateOf(structuralEqualityPolicy()) { "X" } }
                val d = remember { mutableStateOf("X", neverEqualPolicy()) }
                val e = remember { derivedStateOf(neverEqualPolicy()) { "X" } }
            }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors).isEmpty()
    }
}
