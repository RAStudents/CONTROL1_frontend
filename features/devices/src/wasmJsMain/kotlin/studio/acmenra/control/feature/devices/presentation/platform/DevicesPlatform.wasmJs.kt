@file:OptIn(ExperimentalWasmJsInterop::class)

package studio.acmenra.control.feature.devices.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
