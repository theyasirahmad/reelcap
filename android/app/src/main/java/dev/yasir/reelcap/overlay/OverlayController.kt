package dev.yasir.reelcap.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dev.yasir.reelcap.ui.theme.ReelcapTheme

/**
 * Shows the block screens as a TYPE_ACCESSIBILITY_OVERLAY window owned by the
 * accessibility service. This needs no SYSTEM_ALERT_WINDOW permission and
 * no foreground service. The overlay is removed only by its own buttons, so
 * switching apps underneath can't bypass it.
 */
class OverlayController(private val service: AccessibilityService) {

    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var view: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var model by mutableStateOf<BlockModel?>(null)

    var actions: BlockActions = BlockActions.NONE

    val isShowing: Boolean get() = view != null
    val current: BlockModel? get() = model

    fun show(newModel: BlockModel) {
        model = newModel
        if (view != null) return

        val owner = OverlayLifecycleOwner().also { it.start() }
        val composeView = ComposeView(service).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                ReelcapTheme {
                    model?.let { BlockScreen(model = it, actions = actions) }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER }

        runCatching { windowManager.addView(composeView, params) }
            .onSuccess {
                view = composeView
                lifecycleOwner = owner
            }
            .onFailure { owner.stop() }
    }

    fun hide() {
        val v = view ?: return
        runCatching { windowManager.removeViewImmediate(v) }
        lifecycleOwner?.stop()
        view = null
        lifecycleOwner = null
        model = null
    }
}

/** Minimal lifecycle so Compose can run outside an Activity. */
private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    fun start() {
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
