package dev.expectactual.switcher

import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.components.service
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.pom.Navigatable
import com.intellij.psi.SmartPointerManager
import com.intellij.ui.dsl.listCellRenderer.textListCellRenderer
import com.intellij.ui.awt.RelativePoint
import com.intellij.util.concurrency.AppExecutorUtil
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import java.awt.event.MouseEvent
import java.util.concurrent.Callable

/** Handles a gutter click: jumps directly to a single counterpart, or offers a chooser for several. */
internal object CounterpartNavigator {

    fun navigate(event: MouseEvent, declaration: KtNamedDeclaration) {
        val project = declaration.project
        val name = declaration.name.orEmpty()
        val location = RelativePoint(event)
        val origin = SmartPointerManager.createPointer<KtDeclaration>(declaration)

        ReadAction.nonBlocking(Callable { origin.element?.let(::findCounterparts).orEmpty() })
            .inSmartMode(project)
            .expireWith(project.service<SwitcherScope>())
            .finishOnUiThread(ModalityState.defaultModalityState()) { show(it, name, location) }
            .submit(AppExecutorUtil.getAppExecutorService())
    }

    private fun show(counterparts: List<Counterpart>, name: String, location: RelativePoint) {
        val factory = JBPopupFactory.getInstance()
        when (counterparts.size) {
            0 -> factory.createMessage("No other implementations of '$name' found").show(location)
            1 -> open(counterparts.single())
            else -> factory.createPopupChooserBuilder(counterparts)
                .setTitle("Switch '$name' to")
                .setRenderer(textListCellRenderer("") { it.label() })
                .setNamerForFiltering { it.label() }
                .setItemChosenCallback(::open)
                .createPopup()
                .show(location)
        }
    }

    private fun open(counterpart: Counterpart) {
        (counterpart.pointer.element as? Navigatable)?.navigate(true)
    }

    private fun Counterpart.label(): String =
        "$sourceSet  –  $fileName"
}
