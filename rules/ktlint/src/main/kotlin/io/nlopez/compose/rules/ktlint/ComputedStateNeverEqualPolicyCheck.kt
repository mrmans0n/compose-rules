// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.ktlint

import io.nlopez.compose.core.ComposeKtVisitor
import io.nlopez.compose.rules.ComputedStateNeverEqualPolicy
import io.nlopez.compose.rules.KtlintRule

class ComputedStateNeverEqualPolicyCheck :
    KtlintRule("compose:computed-state-never-equal-policy-check"), ComposeKtVisitor by ComputedStateNeverEqualPolicy()
