// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
@file:OptIn(KaExperimentalApi::class)

package io.nlopez.compose.rules.detekt

import org.jetbrains.kotlin.analysis.api.KaExperimentalApi
import org.jetbrains.kotlin.analysis.api.components.resolveToCall
import org.jetbrains.kotlin.analysis.api.resolution.KaVariableAccessCall
import org.jetbrains.kotlin.analysis.api.resolution.resolveSuccessfulSymbol
import org.jetbrains.kotlin.analysis.api.resolution.successfulFunctionCallOrNull
import org.jetbrains.kotlin.analysis.api.resolution.symbol
import org.jetbrains.kotlin.analysis.api.session.analyze
import org.jetbrains.kotlin.analysis.api.symbols.KaSymbolOrigin
import org.jetbrains.kotlin.analysis.api.symbols.sourcePsiSafe
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtSimpleNameExpression

internal fun KtExpression.isSameResolvedValueAs(other: KtExpression): Boolean = runCatching {
    analyze(this) {
        val resolver =
            object {
                fun KtExpression.resolvedValueKey(): ResolvedValueKey? {
                    val symbol =
                        when (this) {
                            is KtSimpleNameExpression -> resolveSuccessfulSymbol()

                            is KtQualifiedExpression ->
                                (selectorExpression as? KtSimpleNameExpression)?.resolveSuccessfulSymbol()

                            else -> (resolveToCall() as? KaVariableAccessCall)?.signature?.symbol
                        } ?: return null
                    val symbolKey = symbol.sourcePsiSafe<KtElement>() ?: symbol

                    val receiverKey =
                        when (this) {
                            is KtQualifiedExpression -> receiverExpression.resolvedReceiverKey() ?: return null
                            else -> null
                        }
                    return ResolvedValueKey(symbolKey, receiverKey)
                }

                private fun KtExpression.resolvedReceiverKey(): Any? =
                    when (this) {
                        is KtSimpleNameExpression -> {
                            val symbol = resolveSuccessfulSymbol() ?: return null
                            symbol.sourcePsiSafe<KtElement>() ?: symbol
                        }

                        is KtQualifiedExpression -> resolvedValueKey()

                        else -> null
                    }
            }

        with(resolver) {
            val left = this@isSameResolvedValueAs.resolvedValueKey()
            val right = other.resolvedValueKey()
            left != null && right != null && left == right
        }
    }
}
    .getOrDefault(false)

/**
 * Whether the operator is built in, like `&&` or `?:`, or calls a non-composable library function or a generated
 * member, like the `equals` of a data class.
 */
internal fun KtBinaryExpression.isBuiltInOrLibraryOperator(): Boolean = runCatching {
    analyze(this) {
        val symbol =
            this@isBuiltInOrLibraryOperator.resolveToCall()?.successfulFunctionCallOrNull()?.symbol
                ?: return@analyze true
        !symbol.hasComposableAnnotation() &&
            (isDeclaredInLibrary(symbol) || symbol.origin == KaSymbolOrigin.SOURCE_MEMBER_GENERATED)
    }
}
    .getOrDefault(false)

private data class ResolvedValueKey(val symbolKey: Any, val receiverKey: Any?)
