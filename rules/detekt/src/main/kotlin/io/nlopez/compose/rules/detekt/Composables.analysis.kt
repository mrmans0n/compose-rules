// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.detekt

import io.nlopez.compose.core.util.isComposable as hasComposableAnnotationText
import org.jetbrains.kotlin.analysis.api.annotations.KaAnnotated
import org.jetbrains.kotlin.analysis.api.expressions.expectedType
import org.jetbrains.kotlin.analysis.api.expressions.functionType
import org.jetbrains.kotlin.analysis.api.session.analyze
import org.jetbrains.kotlin.analysis.api.symbols.markers.KaAnnotatedSymbol
import org.jetbrains.kotlin.analysis.api.symbols.symbol
import org.jetbrains.kotlin.analysis.api.types.KaFunctionType
import org.jetbrains.kotlin.analysis.api.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.psi.KtAnnotatedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtPropertyAccessor
import org.jetbrains.kotlin.psi.KtTypeReference

internal fun KtElement.isInsideComposableScope(): Boolean {
    var current = parent
    while (current != null) {
        when (current) {
            is KtNamedFunction -> return current.isComposable()
            is KtPropertyAccessor -> return current.isComposable()
            is KtLambdaExpression -> if (current.isComposable()) return true
        }
        current = current.parent
    }
    return false
}

internal fun KtNamedFunction.isComposable(): Boolean =
    hasComposableAnnotationText ||
        runCatching {
                analyze(this) {
                    this@isComposable.symbol.hasComposableAnnotation()
                }
            }
            .getOrDefault(false)

internal fun KtPropertyAccessor.isComposable(): Boolean =
    hasComposableAnnotationText ||
        runCatching {
                analyze(this) {
                    this@isComposable.symbol.hasComposableAnnotation()
                }
            }
            .getOrDefault(false)

internal fun KtLambdaExpression.isComposable(): Boolean =
    (parent as? KtAnnotatedExpression)?.hasComposableAnnotationText == true ||
        runCatching {
                analyze(this) {
                    functionLiteral.functionType.hasComposableAnnotation() ||
                        this@isComposable.expectedType?.hasComposableAnnotation() == true
                }
            }
            .getOrDefault(false)

internal fun KtLambdaExpression.hasFunctionTypeReceiver(): Boolean = runCatching {
    analyze(this) {
        (functionLiteral.functionType as? KaFunctionType)?.hasReceiver == true ||
            (this@hasFunctionTypeReceiver.expectedType as? KaFunctionType)?.hasReceiver == true
    }
}
    .getOrDefault(false)

internal fun KtNamedFunction.isReadOnlyComposable(): Boolean = runCatching {
    analyze(this) {
        this@isReadOnlyComposable.symbol.hasReadOnlyComposableAnnotation()
    }
}
    .getOrDefault(false)

internal fun KtPropertyAccessor.isReadOnlyComposable(): Boolean = runCatching {
    analyze(this) {
        this@isReadOnlyComposable.symbol.hasReadOnlyComposableAnnotation()
    }
}
    .getOrDefault(false)

internal fun KtParameter.hasComposableType(): Boolean = typeReference?.hasComposableType() == true

internal fun KtTypeReference.hasComposableType(): Boolean =
    text.contains("@Composable") ||
        runCatching {
                analyze(this) {
                    type.hasComposableAnnotation()
                }
            }
            .getOrDefault(false)

internal fun KaAnnotatedSymbol.hasComposableAnnotation(): Boolean = annotations.any {
    it.classId == ClassId.topLevel(ComposeFqNames.Composable)
}

internal fun KaAnnotated.hasComposableAnnotation(): Boolean = annotations.any {
    it.classId == ClassId.topLevel(ComposeFqNames.Composable)
}

internal fun KaAnnotatedSymbol.hasReadOnlyComposableAnnotation(): Boolean = annotations.any {
    it.classId == ClassId.topLevel(ComposeFqNames.ReadOnlyComposable)
}
