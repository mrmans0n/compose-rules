// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
@file:OptIn(KaExperimentalApi::class)

package io.nlopez.compose.rules.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.RequiresAnalysisApi
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import java.net.URI
import org.jetbrains.kotlin.analysis.api.KaExperimentalApi
import org.jetbrains.kotlin.analysis.api.resolution.resolveSuccessfulSymbol
import org.jetbrains.kotlin.analysis.api.session.analyze
import org.jetbrains.kotlin.analysis.api.symbols.KaPropertySymbol
import org.jetbrains.kotlin.analysis.api.symbols.KaVariableSymbol
import org.jetbrains.kotlin.analysis.api.symbols.allOverriddenSymbols
import org.jetbrains.kotlin.analysis.api.symbols.sourcePsiSafe
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtPropertyAccessor
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtSimpleNameExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtUnaryExpression

/** Reports writes to Compose state inside of a `computedStateOf` calculation, which throw at runtime. */
class ComputedStateWriteCheck(config: Config) :
    Rule(
        config,
        "The calculation of computedStateOf is read-only and must not write to state.",
        URI("https://mrmans0n.github.io/compose-rules/rules/#do-not-write-to-state-in-computedstateof"),
    ),
    RequiresAnalysisApi {

    override val ruleName: RuleName = RuleName("ComputedStateWrite")

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (!expression.isResolvedCallToAnyOf(setOf(ComposeFqNames.ComputedStateOf))) return
        // The calculation is the only function parameter, so an anonymous function argument can only be that
        val calculation =
            expression.lambdaArgumentMappedTo("calculation")?.bodyExpression
                ?: expression.valueArguments.firstNotNullOfOrNull { argument ->
                    (argument.getArgumentExpression()?.unwrapArgumentExpression() as? KtNamedFunction)?.bodyExpression
                }
                ?: return

        // ponytail: only direct writes (assignments, ++/--) are found. Writes hidden behind function calls
        // (e.g. SnapshotStateList.add, a helper that writes) are missed; follow calls if that proves necessary.
        calculation.accept(
            object : KtTreeVisitorVoid() {
                override fun visitBinaryExpression(expression: KtBinaryExpression) {
                    val token = expression.operationToken
                    // Compound assignments on a val (e.g. `+=` on a state holding a MutableList) resolve to operators
                    // like plusAssign, which change the value in place instead of writing to the state.
                    val isWrite = token == KtTokens.EQ || (token in KtTokens.ALL_ASSIGNMENTS && expression.left.isVar())
                    if (isWrite && expression.left.isComposeState()) {
                        report(Finding(Entity.from(expression), ComputedStateWrite))
                    }
                    super.visitBinaryExpression(expression)
                }

                override fun visitUnaryExpression(expression: KtUnaryExpression) {
                    if (expression.operationToken in IncrementTokens && expression.baseExpression.isComposeState()) {
                        report(Finding(Entity.from(expression), ComputedStateWrite))
                    }
                    super.visitUnaryExpression(expression)
                }

                override fun visitNamedFunction(function: KtNamedFunction) {
                    // Nested function bodies are not evaluated by the calculation.
                }

                override fun visitClass(klass: KtClass) {
                    // Declaring a local class does not run its body. Object expressions are still visited.
                }

                override fun visitPropertyAccessor(accessor: KtPropertyAccessor) {
                    // Nested accessor bodies are not evaluated by the calculation.
                }

                override fun visitLambdaExpression(lambdaExpression: KtLambdaExpression) {
                    if (lambdaExpression.isEagerScopeFunctionLambda()) {
                        super.visitLambdaExpression(lambdaExpression)
                    }
                }
            },
        )
    }

    /** Whether this is `state.value` (or its primitive variants), or a property delegated to a Compose state. */
    private fun KtExpression?.isComposeState(): Boolean {
        val expression = this?.unwrapArgumentExpression() ?: return false
        if (expression is KtQualifiedExpression && expression.isComposeStateValueRead()) return true
        val name = (expression as? KtQualifiedExpression)?.selectorExpression ?: expression as? KtSimpleNameExpression
        if (name !is KtSimpleNameExpression) return false
        if (name.isImplicitReceiverStateValue()) return true
        return runCatching { analyze(name) { name.resolveSuccessfulSymbol()?.sourcePsiSafe<KtProperty>() } }
            .getOrNull()
            ?.hasComposeStateDelegate() == true
    }

    private fun KtExpression?.isVar(): Boolean {
        val expression = this?.unwrapArgumentExpression() ?: return false
        val name = (expression as? KtQualifiedExpression)?.selectorExpression ?: expression
        if (name !is KtSimpleNameExpression) return false
        return runCatching { analyze(name) { (name.resolveSuccessfulSymbol() as? KaVariableSymbol)?.isVal } }
            .getOrNull() == false
    }

    /** Whether this is the `value` of a state coming from an implicit receiver, like in `state.run { value = 1 }`. */
    private fun KtSimpleNameExpression.isImplicitReceiverStateValue(): Boolean {
        val stateFqNames = StateValueFqNames[getReferencedName()] ?: return false
        return runCatching {
                analyze(this) {
                    val property = resolveSuccessfulSymbol() as? KaPropertySymbol ?: return@analyze false
                    (sequenceOf(property) + property.allOverriddenSymbols).any {
                        it.callableId?.classId?.asSingleFqName() in stateFqNames
                    }
                }
            }
            .getOrDefault(false)
    }

    internal companion object {
        private val IncrementTokens = setOf(KtTokens.PLUSPLUS, KtTokens.MINUSMINUS)

        private val StateValueFqNames
            get() =
                mapOf(
                    "value" to setOf(ComposeFqNames.State, ComposeFqNames.MutableState),
                    "intValue" to setOf(ComposeFqNames.IntState, ComposeFqNames.MutableIntState),
                    "longValue" to setOf(ComposeFqNames.LongState, ComposeFqNames.MutableLongState),
                    "floatValue" to setOf(ComposeFqNames.FloatState, ComposeFqNames.MutableFloatState),
                    "doubleValue" to setOf(ComposeFqNames.DoubleState, ComposeFqNames.MutableDoubleState),
                )

        val ComputedStateWrite =
            """
            The calculation of computedStateOf runs in a read-only snapshot, so writing to state in it throws an IllegalStateException at runtime.

            See https://mrmans0n.github.io/compose-rules/rules/#do-not-write-to-state-in-computedstateof for more information.
            """
                .trimIndent()
    }
}
