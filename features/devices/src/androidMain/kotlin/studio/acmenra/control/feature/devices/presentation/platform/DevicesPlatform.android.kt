package studio.acmenra.control.feature.devices.presentation.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun rememberClipboardCopier(): suspend (String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            runCatching {
                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                manager?.setPrimaryClip(ClipData.newPlainText("device_id", text))
                manager != null
            }.getOrDefault(false)
        }
    }
}

@Composable
actual fun ObserveScreenVisibility(onVisibilityChanged: (Boolean) -> Unit) {
    LifecycleResumeEffect(Unit) {
        onVisibilityChanged(true)
        onPauseOrDispose {
            onVisibilityChanged(false)
        }
    }
}
