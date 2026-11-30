// Copyright 2026 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules.detekt

import dev.detekt.api.Config
import dev.detekt.api.SourceLocation
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Test

class ComputedStateWriteCheckTest {

    private val rule = ComputedStateWriteCheck(Config.empty)

    @Language("kotlin")
    private val stateFactories =
        codeWithFakeCompose(
            """
    fun <T> mutableStateOf(value: T): MutableState<T> = TODO()
    fun mutableIntStateOf(value: Int): MutableIntState = TODO()
    fun <T> derivedStateOf(calculation: () -> T): State<T> = TODO()
    fun <T> computedStateOf(calculation: () -> T): State<T> = TODO()
    """,
        )

    @Test
    fun `reports direct state writes in the calculation`() {
        @Language("kotlin")
        val code =
            codeWithFakeCompose(
                """
            class Holder {
                var clicks by mutableStateOf(0)
            }

            @Composable
            fun Example(holder: Holder) {
                val state = remember { mutableStateOf(0) }
                val intState = remember { mutableIntStateOf(0) }
                var delegated by remember { mutableStateOf(0) }
                val computed = remember {
                    computedStateOf {
                        state.value = 1
                        intState.intValue += 1
                        delegated = 2
                        delegated++
                        holder.clicks = 3
                        listOf(1).forEach { state.value = it }
                        state.value > 0
                    }
                }
            }
            """,
            )

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings)
            .hasStartSourceLocations(
                SourceLocation(15, 21),
                SourceLocation(16, 21),
                SourceLocation(17, 21),
                SourceLocation(18, 21),
                SourceLocation(19, 21),
                SourceLocation(20, 41),
            )
        for (finding in findings) {
            assertThat(finding).hasMessage(ComputedStateWriteCheck.ComputedStateWrite)
        }
    }

    @Test
    fun `does not report reads, non-state writes, deferred writes, or writes in derivedStateOf`() {
        @Language("kotlin")
        val code =
            codeWithFakeCompose(
                """
            class Plain {
                var value = 0
            }

            @Composable
            fun Example(plain: Plain) {
                val state = remember { mutableStateOf(0) }
                var delegated by remember { mutableStateOf(0) }
                val computed = remember {
                    computedStateOf {
                        var local = 0
                        local = state.value + delegated
                        plain.value = local
                        val later = { state.value = 1 }
                        local > 0
                    }
                }
                val derived = remember {
                    derivedStateOf {
                        state.value = 1
                        delegated > 0
                    }
                }
            }
            """,
            )

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).isEmpty()
    }

    @Test
    fun `reports writes through an implicit receiver and in calls using an import alias`() {
        @Language("kotlin")
        val code =
            """
            package com.example.other

            import com.example.compose.fake.computedStateOf as computed
            import com.example.compose.fake.mutableIntStateOf
            import com.example.compose.fake.mutableStateOf

            fun example() {
                val state = mutableStateOf(0)
                val intState = mutableIntStateOf(0)
                computed {
                    state.run { value = 1 }
                    with(intState) { intValue++ }
                    state.value
                }
            }
            """
                .trimIndent()

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).hasStartSourceLocations(SourceLocation(11, 21), SourceLocation(12, 26))
    }

    @Test
    fun `does not report writes in the accessors of an object created by the calculation`() {
        @Language("kotlin")
        val code =
            codeWithFakeCompose(
                """
            interface Counter {
                var count: Int
            }

            fun example() {
                val state = mutableStateOf(0)
                computedStateOf {
                    object : Counter {
                        override var count: Int
                            get() = state.value
                            set(value) {
                                state.value = value
                            }
                    }
                }
            }
            """,
            )

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).isEmpty()
    }

    @Test
    fun `reports writes in a calculation passed as an anonymous function`() {
        @Language("kotlin")
        val code =
            codeWithFakeCompose(
                """
            fun example() {
                val state = mutableStateOf(0)
                computedStateOf(calculation = fun(): Int {
                    state.value = 1
                    return state.value
                })
            }
            """,
            )

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).hasStartSourceLocations(SourceLocation(7, 17))
    }

    @Test
    fun `does not report in-place operators or writes in a local class that is only declared`() {
        @Language("kotlin")
        val code =
            codeWithFakeCompose(
                """
            fun example() {
                val state = mutableStateOf(0)
                val listState: State<MutableList<Int>> = mutableStateOf(mutableListOf())
                val list by listState
                computedStateOf {
                    listState.value += 1
                    list += 2
                    class Later {
                        init {
                            state.value++
                        }
                    }
                    ::Later
                }
            }
            """,
            )

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).isEmpty()
    }

    @Test
    fun `does not report on a computedStateOf that is not the compose one`() {
        @Language("kotlin")
        val code =
            """
            package com.example.other

            import com.example.compose.fake.mutableStateOf

            fun <T> computedStateOf(calculation: () -> T): T = calculation()

            fun example() {
                val state = mutableStateOf(0)
                computedStateOf {
                    state.value = 1
                    state.value
                }
            }
            """
                .trimIndent()

        val findings = rule.lintWithAnalysisApi(code, stateFactories)

        assertThat(findings).isEmpty()
    }
}
