// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.ktlint

import io.github.ktlint.core.test.KtLintAssertThat.Companion.assertThatRule
import io.github.ktlint.core.test.LintViolation
import io.nlopez.compose.rules.ComputedStateNeverEqualPolicy
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Test

class ComputedStateNeverEqualPolicyCheckTest {

    private val ruleAssertThat = assertThatRule { ComputedStateNeverEqualPolicyCheck() }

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
        ruleAssertThat(code)
            .hasLintViolationsWithoutAutoCorrect(
                LintViolation(3, 40, ComputedStateNeverEqualPolicy.NeverEqualPolicyInComputedState),
                LintViolation(4, 49, ComputedStateNeverEqualPolicy.NeverEqualPolicyInComputedState),
                LintViolation(5, 72, ComputedStateNeverEqualPolicy.NeverEqualPolicyInComputedState),
                LintViolation(8, 30, ComputedStateNeverEqualPolicy.NeverEqualPolicyInComputedState),
            )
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
        ruleAssertThat(code).hasNoLintViolations()
    }
}
