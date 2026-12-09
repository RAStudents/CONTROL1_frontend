package studio.acmenra.control.core.ui.components

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun ObserveScreenVisibility(onVisibilityChanged: (Boolean) -> Unit) {
    LifecycleResumeEffect(Unit) {
        onVisibilityChanged(true)
        onPauseOrDispose {
            onVisibilityChanged(false)
        }
    }
}
