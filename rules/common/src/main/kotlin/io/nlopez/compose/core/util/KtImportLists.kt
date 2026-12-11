// Copyright 2023 Nacho Lopez
// SPDX-License-Identifier: Apache-2.0
package io.nlopez.compose.core.util

import com.intellij.psi.impl.source.tree.CompositeElement
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.impl.source.tree.PsiWhiteSpaceImpl
import org.jetbrains.kotlin.KtNodeTypes
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtImportList
import org.jetbrains.kotlin.psi.psiUtil.children

fun KtImportList.sort() {
    val sortedImports =
        node
            .children()
            .filter { it.elementType == KtNodeTypes.IMPORT_DIRECTIVE }
            .sortedBy { it.text }
            .distinctBy { it.text }
    node.removeRange(node.firstChildNode, node.lastChildNode.treeNext)
    sortedImports.forEachIndexed { index, astNode ->
        if (index > 0) {
            node.addChild(PsiWhiteSpaceImpl("\n"), null)
        }
        node.addChild(astNode, null)
    }
}

fun KtImportList.addImports(vararg imports: String) {
    imports.forEach { import ->
        val newImport =
            CompositeElement(KtNodeTypes.IMPORT_DIRECTIVE).apply {
                rawAddChildren(LeafPsiElement(KtTokens.IMPORT_KEYWORD, "import"))
                rawAddChildren(LeafPsiElement(KtTokens.WHITE_SPACE, " "))
                import.split('.').forEachIndexed { index, s ->
                    if (index != 0) {
                        rawAddChildren(LeafPsiElement(KtTokens.DOT, "."))
                    }
                    rawAddChildren(LeafPsiElement(KtTokens.IDENTIFIER, s))
                }
            }
        node.addChild(newImport, null)
    }
    sort()
}
