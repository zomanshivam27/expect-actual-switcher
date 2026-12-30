package dev.expectactual.switcher

import com.intellij.openapi.module.ModuleUtilCore
import com.intellij.psi.SmartPointerManager
import com.intellij.psi.SmartPsiElementPointer
import org.jetbrains.kotlin.idea.search.ExpectActualUtils
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtFile

/** Another platform's actual that the user can switch to. */
internal data class Counterpart(
    val pointer: SmartPsiElementPointer<KtDeclaration>,
    val sourceSet: String,
    val fileName: String,
)

internal fun KtNamedDeclaration.isSwitchable(): Boolean =
    parent is KtFile && hasModifier(KtTokens.ACTUAL_KEYWORD)

/** Finds the actuals on other platforms. Slow: call in a background read action. */
internal fun findCounterparts(declaration: KtDeclaration): List<Counterpart> =
    ExpectActualUtils.withExpectedActuals(declaration)
        .filter { it != declaration && !it.hasModifier(KtTokens.EXPECT_KEYWORD) }
        .distinct()
        .map {
            Counterpart(
                pointer = SmartPointerManager.createPointer(it),
                sourceSet = sourceSetName(it),
                fileName = it.containingFile.name,
            )
        }
        .sortedWith(compareBy({ it.sourceSet }, { it.fileName }))

private fun sourceSetName(declaration: KtDeclaration): String =
    sourceSetFromPath(declaration.containingFile.virtualFile?.path.orEmpty())
        ?: ModuleUtilCore.findModuleForPsiElement(declaration)?.name?.substringAfterLast('.')
        ?: "unknown"

/** `.../src/iosMain/kotlin/Foo.kt` -> `iosMain` */
internal fun sourceSetFromPath(path: String): String? =
    SOURCE_SET.findAll(path).lastOrNull()?.groupValues?.get(1)

private val SOURCE_SET = Regex("/src/([^/]+)(?=/(?:kotlin|java)/)")
