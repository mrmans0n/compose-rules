// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.rules

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Location
import dev.detekt.api.Rule
import dev.detekt.api.modifiedText
import io.nlopez.compose.core.ComposeKtVisitor
import io.nlopez.compose.core.Emitter
import io.nlopez.compose.core.util.isComposable
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.Path
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtPsiFactory

abstract class DetektRule(
    config: Config = Config.empty,
    description: String,
    url: URI = URI("https://mrmans0n.github.io/compose-rules/"),
) : Rule(config, description, url), ComposeKtVisitor {

    private val composeConfig: DetektComposeKtConfig by lazy { DetektComposeKtConfig(config) }

    private var analysedFilePath: Path? = null

    private val emitter: Emitter = Emitter { element, message, autoCorrect ->
        // Use Entity.atName() for named declarations to report at the name identifier location
        val entity =
            when (element) {
                is KtNamedDeclaration -> Entity.atName(element)
                is PsiElement -> Entity.from(element)
            }.atAnalysedFilePath()

        val finding =
            Finding(
                entity = entity,
                message = message,
                references = emptyList(),
                suppressReasons = emptyList(),
            )

        report(finding)

        if (this@DetektRule.autoCorrect) autoCorrect?.invoke()
    }

    override fun visit(root: KtFile) {
        if (!autoCorrect) {
            visitTree(root)
            return
        }
        // detekt 2 doesn't support editing the analysed file, so fixes are applied to a copy and handed back to
        // detekt through modifiedText, like detekt's ktlint wrapper does.
        val originalText = root.modifiedText ?: root.text
        val copy = KtPsiFactory(root.project).createPhysicalFile(root.name, originalText)
        analysedFilePath = Path(root.virtualFilePath)
        try {
            visitTree(copy)
        } finally {
            analysedFilePath = null
        }
        if (copy.text != originalText) {
            root.modifiedText = copy.text
        }
    }

    private fun visitTree(file: KtFile) {
        super.visit(file)
        visitFile(file, emitter, composeConfig)
    }

    private fun Entity.atAnalysedFilePath(): Entity {
        val path = analysedFilePath ?: return this
        return Entity(
            signature = signature,
            location =
                Location(
                    source = location.source,
                    endSource = location.endSource,
                    text = location.text,
                    path = path,
                ),
            ktElement = ktElement,
        )
    }

    override fun visitClass(klass: KtClass) {
        super<Rule>.visitClass(klass)
        visitClass(klass, emitter, composeConfig)
    }

    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super<Rule>.visitClassOrObject(classOrObject)
        visitClassOrObject(classOrObject, emitter, composeConfig)
    }

    override fun visitKtElement(element: KtElement) {
        super.visitKtElement(element)
        when (element) {
            is KtFunction -> {
                visitFunction(element, emitter, composeConfig)
                if (element.isComposable) {
                    visitComposable(element, emitter, composeConfig)
                }
            }
        }
    }
}
