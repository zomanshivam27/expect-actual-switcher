package dev.expectactual.switcher

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service

/** Cancels pending lookups when the project closes or the plugin is unloaded. */
@Service(Service.Level.PROJECT)
internal class SwitcherScope : Disposable {
    override fun dispose() = Unit
}
