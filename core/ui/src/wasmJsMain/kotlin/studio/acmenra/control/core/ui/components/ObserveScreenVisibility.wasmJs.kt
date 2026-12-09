@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package studio.acmenra.control.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LifecycleResumeEffect

@JsFun("() => (typeof document !== 'undefined' ? document.visibilityState === 'visible' : true)")
private external fun isDocumentVisible(): Boolean

@JsFun(
    """
    (callback) => {
        if (typeof document === 'undefined') return () => {};
        const handler = () => callback(document.visibilityState === 'visible');
        document.addEventListener('visibilitychange', handler);
        return () => document.removeEventListener('visibilitychange', handler);
    }
    """,
)
private external fun addVisibilityListener(callback: (Boolean) -> Unit): () -> Unit

@Composable
actual fun ObserveScreenVisibility(onVisibilityChanged: (Boolean) -> Unit) {
    LifecycleResumeEffect(Unit) {
        onVisibilityChanged(isDocumentVisible())
        onPauseOrDispose {
            onVisibilityChanged(false)
        }
    }
    DisposableEffect(Unit) {
        val unregister = addVisibilityListener(onVisibilityChanged)
        onDispose {
            unregister()
        }
    }
}
