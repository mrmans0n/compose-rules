// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.detekt

import dev.detekt.api.Config
import dev.detekt.api.SourceLocation
import dev.detekt.api.modifiedText
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileContentForTest
import io.nlopez.compose.rules.PreviewNaming
import org.assertj.core.api.Assertions.assertThat
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Test

class PreviewNamingCheckTest {

    private val rule = PreviewNamingCheck(Config.empty)

    @Test
    fun `fails (suffix)`() {
        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun A() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors)
            .hasStartSourceLocations(
                SourceLocation(3, 5),
            )
        for (error in errors) {
            assertThat(error).hasMessage(PreviewNaming.PreviewDoesNotEndWithPreview)
        }
    }

    @Test
    fun `fails (prefix)`() {
        val rule = PreviewNamingCheck(TestConfig("previewNamingStrategy" to "prefix"))

        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun A() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors)
            .hasStartSourceLocations(
                SourceLocation(3, 5),
            )
        for (error in errors) {
            assertThat(error).hasMessage(PreviewNaming.PreviewDoesNotStartWithPreview)
        }
    }

    @Test
    fun `fails (anywhere)`() {
        val rule = PreviewNamingCheck(TestConfig("previewNamingStrategy" to "anywhere"))

        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun A() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors)
            .hasStartSourceLocations(
                SourceLocation(3, 5),
            )
        for (error in errors) {
            assertThat(error).hasMessage(PreviewNaming.PreviewDoesNotContainPreview)
        }
    }

    @Test
    fun `autocorrects by renaming the function`() {
        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun A() { }
            """
                .trimIndent()

        val file = compileContentForTest(code)
        PreviewNamingCheck(TestConfig("autoCorrect" to true)).lint(file)

        assertThat(file.modifiedText)
            .isEqualTo(
                """
                @Preview
                @Composable
                fun APreview() { }
                """
                    .trimIndent(),
            )
    }

    @Test
    fun `autocorrect keeps the backticks of an escaped name`() {
        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun `Hello world`() { }
            """
                .trimIndent()

        val file = compileContentForTest(code)
        PreviewNamingCheck(TestConfig("autoCorrect" to true)).lint(file)

        assertThat(file.modifiedText)
            .isEqualTo(
                """
                @Preview
                @Composable
                fun `Hello worldPreview`() { }
                """
                    .trimIndent(),
            )
    }

    @Test
    fun `passes (suffix)`() {
        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun APreview() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors).isEmpty()
    }

    @Test
    fun `passes (prefix)`() {
        val rule = PreviewNamingCheck(TestConfig("previewNamingStrategy" to "prefix"))

        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun PreviewA() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors).isEmpty()
    }

    @Test
    fun `passes (anywhere)`() {
        val rule = PreviewNamingCheck(TestConfig("previewNamingStrategy" to "anywhere"))

        @Language("kotlin")
        val code =
            """
            @Preview
            @Composable
            fun BananaPreviewPotato() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors).isEmpty()
    }

    @Test
    fun `passes for preview wrapper backed previews`() {
        @Language("kotlin")
        val code =
            """
            @Preview
            @PreviewWrapper(CustomThemeWrapper::class)
            @Composable
            fun SomeFeatureListEmpty() { }

            @Preview
            @PreviewWrapperProvider(CustomThemeWrapper::class)
            @Composable
            fun SomeFeatureListLoaded() { }
            """
                .trimIndent()
        val errors = rule.lint(code)
        assertThat(errors).isEmpty()
    }
}
