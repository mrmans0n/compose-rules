// Copyright 2024 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadowJar)
    alias(libs.plugins.mavenPublish)
}

// if publishing and it's not the uber jar, we want to remove the shadowRuntimeElements variant
if (!project.hasProperty("uberJar")) {
    afterEvaluate {
        val javaComponent = components["java"] as AdhocComponentWithVariants
        javaComponent.withVariantsFromConfiguration(configurations["shadowRuntimeElements"]) {
            skip()
        }
    }
}

tasks.shadowJar {
    // Relocate packages that may conflict with the ones IntelliJ IDEA provides as well.
    // See https://github.com/nbadal/ktlint-intellij-plugin/blob/main/lib/build.gradle.kts
    relocate("org.jetbrains.concurrency", "shadow.org.jetbrains.concurrency")
    relocate("org.jetbrains.kotlin.psi.KtPsiFactory", "shadow.org.jetbrains.kotlin.psi.KtPsiFactory")
    relocate("org.jetbrains.kotlin.psi.psiUtil", "shadow.org.jetbrains.kotlin.psi.psiUtil")
    relocate("org.jetbrains.org", "shadow.org.jetbrains.org")
}

// Slim jar for CLI usage: only our own classes. The CLI already provides detekt, Kotlin and their deps.
val slimJar by
    tasks.registering(com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar::class) {
        archiveClassifier = "slim"
        from(sourceSets.main.map { it.output })
        configurations = listOf(project.configurations.runtimeClasspath.get())
        dependencies { include(project(projects.rules.commonDetekt.path)) }
    }

dependencies {
    api(libs.detekt.core)
    api(projects.rules.commonDetekt)

    testImplementation(libs.detekt.test)
    testImplementation(libs.detekt.test.utils)
    testImplementation(libs.junit5)
    testImplementation(libs.junit5.params)
    testImplementation(libs.junit5.engine)
    testImplementation(libs.junit5.platform.launcher)
    testImplementation(libs.assertj)
    testImplementation(libs.reflections)
    testImplementation(libs.kaml)
    testImplementation(libs.kotlin.compiler.detekt)
}

// detekt 2 runs on JVM 17+, and its reified Config extensions are inline functions built for JVM 17.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}
