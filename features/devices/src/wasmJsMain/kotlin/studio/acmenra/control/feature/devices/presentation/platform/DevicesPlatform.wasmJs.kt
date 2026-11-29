@file:OptIn(ExperimentalWasmJsInterop::class)

package studio.acmenra.control.feature.devices.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.js.ExperimentalWasmJsInterop

@JsFun(
    """
    (text, onSuccess, onError) => {
        if (!navigator || !navigator.clipboard || !navigator.clipboard.writeText) {
            onError();
            return;
        }
        navigator.clipboard.writeText(text).then(() => onSuccess()).catch(() => onError());
    }
    """,
)
private external fun writeToBrowserClipboard(
    text: String,
    onSuccess: () -> Unit,
    onError: () -> Unit,
)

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
actual fun rememberClipboardCopier(): suspend (String) -> Boolean =
    remember {
        { text ->
            suspendCancellableCoroutine { continuation ->
                writeToBrowserClipboard(
                    text = text,
                    onSuccess = {
                        if (continuation.isActive) continuation.resume(true)
                    },
                    onError = {
                        if (continuation.isActive) continuation.resume(false)
                    },
                )
            }
        }
    }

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
