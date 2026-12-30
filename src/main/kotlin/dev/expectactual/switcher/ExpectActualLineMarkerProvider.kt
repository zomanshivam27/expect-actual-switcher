package dev.expectactual.switcher

import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.LineMarkerProviderDescriptor
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.util.IconLoader
import com.intellij.psi.PsiElement
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import javax.swing.Icon

/**
 * Marks top-level `actual` declarations.
 *
 * Only modifiers are checked here, so highlighting stays cheap. Counterparts are resolved on click.
 */
class ExpectActualLineMarkerProvider : LineMarkerProviderDescriptor() {

    override fun getName(): String = "Expect/actual switcher"

    override fun getIcon(): Icon = SWITCH_ICON

    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? {
        // Markers must be attached to leaf elements, so match the name rather than the declaration.
        if (element.node?.elementType != KtTokens.IDENTIFIER) return null
        val declaration = element.parent as? KtNamedDeclaration ?: return null
        if (declaration.nameIdentifier != element || !declaration.isSwitchable()) return null

        val tooltip = "Switch to another platform's actual of '${declaration.name}'"
        return LineMarkerInfo(
            element,
            element.textRange,
            SWITCH_ICON,
            { tooltip },
            { event, identifier ->
                (identifier.parent as? KtNamedDeclaration)?.let { CounterpartNavigator.navigate(event, it) }
            },
            GutterIconRenderer.Alignment.RIGHT,
            { tooltip },
        )
    }

    private companion object {
        val SWITCH_ICON: Icon =
            IconLoader.getIcon("/icons/switchActual.svg", ExpectActualLineMarkerProvider::class.java)
    }
}
