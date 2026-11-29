// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules

import io.nlopez.compose.core.ComposeKtConfig
import io.nlopez.compose.core.ComposeKtVisitor
import io.nlopez.compose.core.Emitter
import io.nlopez.compose.core.report
import io.nlopez.compose.core.util.findAllChildrenByClass
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression

class ComputedStateNeverEqualPolicy : ComposeKtVisitor {

    // computedStateOf is also valid outside of composables (e.g. state holders), so we look at the whole file
    override fun visitFile(file: KtFile, emitter: Emitter, config: ComposeKtConfig) {
        file
            .findAllChildrenByClass<KtCallExpression>()
            .filter { it.calleeExpression?.text == "computedStateOf" }
            .flatMap { it.valueArguments }
            .mapNotNull { it.getArgumentExpression() }
            .filter { it.isNeverEqualPolicyCall() }
            .forEach { emitter.report(it, NeverEqualPolicyInComputedState) }
    }

    private fun KtExpression.isNeverEqualPolicyCall(): Boolean =
        when (this) {
            is KtParenthesizedExpression -> expression?.isNeverEqualPolicyCall() == true
            is KtQualifiedExpression -> selectorExpression?.isNeverEqualPolicyCall() == true
            is KtCallExpression -> calleeExpression?.text == "neverEqualPolicy"
            else -> false
        }

    companion object {
        val NeverEqualPolicyInComputedState =
            """
            Using `neverEqualPolicy()` with `computedStateOf` defeats all the skipping behavior it provides, as every change in the states it reads will invalidate its readers.
            Use the default policy (or `referentialEqualityPolicy()`), or read the state directly instead.
            See https://mrmans0n.github.io/compose-rules/rules/#do-not-use-neverequalpolicy-with-computedstateof for more information.
            """
                .trimIndent()
    }
}
