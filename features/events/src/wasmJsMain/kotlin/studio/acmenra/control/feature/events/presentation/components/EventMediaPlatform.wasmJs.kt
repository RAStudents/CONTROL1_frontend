package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import io.ktor.client.HttpClient
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

// --- JavaScript Interop Functions ---

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(text, onSuccess, onError) => {
    if (navigator && navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
        navigator.clipboard.writeText(text).then(function() {
            onSuccess();
        }).catch(function(e) {
            onError();
        });
    } else {
        try {
            var textarea = document.createElement('textarea');
            textarea.value = text;
            textarea.style.position = 'fixed';
            textarea.style.left = '-9999px';
            textarea.style.top = '-9999px';
            document.body.appendChild(textarea);
            textarea.focus();
            textarea.select();
            var successful = document.execCommand('copy');
            document.body.removeChild(textarea);
            if (successful) {
                onSuccess();
            } else {
                onError();
            }
        } catch(e) {
            onError();
        }
    }
}""",
)
private external fun jsCopyTextToClipboard(
    text: String,
    onSuccess: () -> Unit,
    onError: () -> Unit,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(url, fileName) => {
    try {
        var a = document.createElement('a');
        a.href = url;
        a.download = fileName;
        a.target = '_blank';
        a.rel = 'noopener noreferrer';
        a.referrerPolicy = 'no-referrer';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
    } catch(e) {}
}""",
)
private external fun jsDownloadDirectAnchor(
    url: String,
    fileName: String,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(url, fileName, onStarted, onCompleted, onFailed) => {
    try {
        onStarted();
        var maxBytes = 15 * 1024 * 1024;
        var controller = new AbortController();
        fetch(url, {
            method: 'GET',
            mode: 'cors',
            credentials: 'omit',
            referrerPolicy: 'no-referrer',
            signal: controller.signal
        }).then(function(response) {
            if (!response.ok) {
                onFailed();
                return;
            }
            var contentLength = response.headers.get('content-length');
            if (contentLength && parseInt(contentLength, 10) > maxBytes) {
                controller.abort();
                onFailed();
                return;
            }
            var reader = response.body.getReader();
            var chunks = [];
            var totalBytes = 0;
            function readNext() {
                reader.read().then(function(result) {
                    if (result.done) {
                        try {
                            var contentType = response.headers.get('content-type') || 'image/jpeg';
                            var blob = new Blob(chunks, { type: contentType });
                            var blobUrl = URL.createObjectURL(blob);
                            var a = document.createElement('a');
                            a.href = blobUrl;
                            a.download = fileName;
                            a.rel = 'noopener noreferrer';
                            a.referrerPolicy = 'no-referrer';
                            document.body.appendChild(a);
                            a.click();
                            document.body.removeChild(a);
                            setTimeout(function() {
                                URL.revokeObjectURL(blobUrl);
                            }, 5000);
                            onCompleted();
                        } catch(e) {
                            onFailed();
                        }
                        return;
                    }
                    totalBytes += result.value.byteLength;
                    if (totalBytes > maxBytes) {
                        try {
                            controller.abort();
                            reader.cancel();
                        } catch(e) {}
                        onFailed();
                        return;
                    }
                    chunks.push(result.value);
                    readNext();
                }).catch(function(err) {
                    onFailed();
                });
            }
            readNext();
        }).catch(function(err) {
            onFailed();
        });
    } catch(e) {
        onFailed();
    }
}""",
)
private external fun jsDownloadImageViaFetch(
    url: String,
    fileName: String,
    onStarted: () -> Unit,
    onCompleted: () -> Unit,
    onFailed: () -> Unit,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(onFailed) => {
    try {
        var el = document.documentElement;
        if (el && typeof el.requestFullscreen === 'function') {
            var p = el.requestFullscreen();
            if (p && typeof p.catch === 'function') {
                p.catch(function(e) {
                    onFailed();
                });
            }
        } else {
            onFailed();
        }
    } catch(e) {
        onFailed();
    }
}""",
)
private external fun jsRequestBrowserFullscreen(onFailed: () -> Unit)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
    try {
        if (document.fullscreenElement && typeof document.exitFullscreen === 'function') {
            var p = document.exitFullscreen();
            if (p && typeof p.catch === 'function') {
                p.catch(function(e) {});
            }
        }
    } catch(e) {}
}""",
)
private external fun jsExitBrowserFullscreen()

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""() => !!document.fullscreenElement""")
private external fun jsIsBrowserFullscreen(): Boolean

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(listener) => {
    document.addEventListener('fullscreenchange', listener);
}""",
)
private external fun jsAddFullscreenChangeListener(listener: () -> Unit)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(listener) => {
    document.removeEventListener('fullscreenchange', listener);
}""",
)
private external fun jsRemoveFullscreenChangeListener(listener: () -> Unit)

// --- Composable Implementations ---

@Composable
internal actual fun rememberExternalMediaImageLoader(): ImageLoader {
    val externalClient = koinInject<HttpClient>(named("external"))
    return remember(externalClient) {
        ImageLoader
            .Builder(PlatformContext.INSTANCE)
            .components {
                add(KtorNetworkFetcherFactory(externalClient))
            }.build()
    }
}

@Composable
internal actual fun rememberClipboardCopier(): (text: String, onResult: (Boolean) -> Unit) -> Unit =
    remember {
        { text, onResult ->
            jsCopyTextToClipboard(
                text = text,
                onSuccess = { onResult(true) },
                onError = { onResult(false) },
            )
        }
    }

@Composable
internal actual fun rememberEventMediaDownloader(
    onDownloadStarted: () -> Unit,
    onDownloadCompleted: () -> Unit,
    onDownloadFailed: () -> Unit,
): (url: String, fileName: String, isVideo: Boolean) -> Unit {
    val currentStarted by rememberUpdatedState(onDownloadStarted)
    val currentCompleted by rememberUpdatedState(onDownloadCompleted)
    val currentFailed by rememberUpdatedState(onDownloadFailed)

    return remember {
        { url, fileName, isVideo ->
            if (!MediaUrlValidator.isValidMediaUrl(url)) {
                currentFailed()
            } else if (isVideo) {
                jsDownloadDirectAnchor(url, fileName)
                currentStarted()
            } else {
                jsDownloadImageViaFetch(
                    url = url,
                    fileName = fileName,
                    onStarted = currentStarted,
                    onCompleted = currentCompleted,
                    onFailed = currentFailed,
                )
            }
        }
    }
}

@Composable
internal actual fun rememberPlatformFullscreenRequester(): PlatformFullscreenRequester =
    remember {
        object : PlatformFullscreenRequester {
            override fun enterFullscreen(onFailed: () -> Unit) {
                jsRequestBrowserFullscreen(onFailed)
            }

            override fun exitFullscreen() {
                jsExitBrowserFullscreen()
            }
        }
    }

@Composable
internal actual fun PlatformFullscreenSyncEffect(
    isFullscreen: Boolean,
    preferLandscape: Boolean,
    onExitRequestedBySystem: () -> Unit,
) {
    val currentExitRequested by rememberUpdatedState(onExitRequestedBySystem)

    DisposableEffect(isFullscreen) {
        val listener: () -> Unit = {
            if (isFullscreen && !jsIsBrowserFullscreen()) {
                currentExitRequested()
            }
        }
        jsAddFullscreenChangeListener(listener)
        onDispose {
            jsRemoveFullscreenChangeListener(listener)
        }
    }
}
