// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.ktlint

import com.pinterest.ktlint.cli.ruleset.core.api.RuleSetProviderV3
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import com.pinterest.ktlint.rule.engine.core.api.RuleSetId

class ComposeRuleSetProvider :
    RuleSetProviderV3(
        customRuleSetId,
    ) {

    override fun getRuleProviders(): Set<RuleProvider> =
        setOf(
            RuleProvider { ComposableAnnotationNamingCheck() },
            RuleProvider { ComposableNestingDepthCheck() },
            RuleProvider { CompositionLocalAllowlistCheck() },
            RuleProvider { CompositionLocalNamingCheck() },
            RuleProvider { ComputedStateNeverEqualPolicyCheck() },
            RuleProvider { ContentEmitterReturningValuesCheck() },
            RuleProvider { ContentSlotReusedCheck() },
            RuleProvider { ContentTrailingLambdaCheck() },
            RuleProvider { DefaultsVisibilityCheck() },
            RuleProvider { LambdaParameterEventTrailingCheck() },
            RuleProvider { LambdaParameterInRestartableEffectCheck() },
            RuleProvider { Material2Check() },
            RuleProvider { ModifierClickableOrderCheck() },
            RuleProvider { ModifierComposedCheck() },
            RuleProvider { ModifierMissingCheck() },
            RuleProvider { ModifierNamingCheck() },
            RuleProvider { ModifierNotUsedAtRootCheck() },
            RuleProvider { ModifierReusedCheck() },
            RuleProvider { ModifierShouldBeForwardedToEveryBranchCheck() },
            RuleProvider { ModifierWithoutDefaultCheck() },
            RuleProvider { MultipleContentEmittersCheck() },
            RuleProvider { MutableParametersCheck() },
            RuleProvider { MutableStateAutoboxingCheck() },
            RuleProvider { MutableStateParameterCheck() },
            RuleProvider { StateParameterCheck() },
            RuleProvider { NamingCheck() },
            RuleProvider { ParameterNamingCheck() },
            RuleProvider { ParameterOrderCheck() },
            RuleProvider { PreviewAnnotationNamingCheck() },
            RuleProvider { PreviewNamingCheck() },
            RuleProvider { PreviewPublicCheck() },
            RuleProvider { RememberContentMissingCheck() },
            RuleProvider { RememberStateMissingCheck() },
            RuleProvider { UnstableCollectionsCheck() },
            RuleProvider { ViewModelForwardingCheck() },
            RuleProvider { ViewModelInjectionCheck() },
        )

    private companion object {
        val customRuleSetId = RuleSetId("compose")
    }
}
