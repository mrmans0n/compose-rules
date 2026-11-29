// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.detekt

import dev.detekt.api.Config
import io.nlopez.compose.core.ComposeKtVisitor
import io.nlopez.compose.rules.ComputedStateNeverEqualPolicy
import io.nlopez.compose.rules.DetektRule
import java.net.URI

class ComputedStateNeverEqualPolicyCheck(config: Config) :
    DetektRule(
        config = config,
        description = "neverEqualPolicy should not be used with computedStateOf",
        url = URI("https://mrmans0n.github.io/compose-rules/rules/#do-not-use-neverequalpolicy-with-computedstateof"),
    ),
    ComposeKtVisitor by ComputedStateNeverEqualPolicy()
