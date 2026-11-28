package studio.acmenra.control.feature.events.presentation.components

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.ImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import io.ktor.client.HttpClient
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
internal actual fun rememberExternalMediaImageLoader(): ImageLoader {
    val context = LocalContext.current
    val externalClient = koinInject<HttpClient>(named("external"))
    return remember(context, externalClient) {
        ImageLoader
            .Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(externalClient))
            }.build()
    }
}

@Composable
internal actual fun rememberClipboardCopier(): (text: String, onResult: (Boolean) -> Unit) -> Unit {
    val context = LocalContext.current
    val clipboardManager =
        remember(context) {
            context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        }
    return remember(clipboardManager) {
        { text, onResult ->
            if (clipboardManager != null) {
                try {
                    val clip = ClipData.newPlainText("Event ID", text)
                    clipboardManager.setPrimaryClip(clip)
                    onResult(true)
                } catch (_: Throwable) {
                    onResult(false)
                }
            } else {
                onResult(false)
            }
        }
    }
}

@Composable
internal actual fun rememberEventMediaDownloader(
    onDownloadStarted: () -> Unit,
    onDownloadCompleted: () -> Unit,
    onDownloadFailed: () -> Unit,
): (url: String, fileName: String, isVideo: Boolean) -> Unit {
    val context = LocalContext.current
    val downloadManager =
        remember(context) {
            context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        }
    val currentStarted by rememberUpdatedState(onDownloadStarted)
    val currentCompleted by rememberUpdatedState(onDownloadCompleted)
    val currentFailed by rememberUpdatedState(onDownloadFailed)

    val activeDownloads = remember { mutableMapOf<Long, String>() }

    DisposableEffect(context, downloadManager) {
        if (downloadManager == null) return@DisposableEffect onDispose {}

        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    recvContext: Context?,
                    intent: Intent?,
                ) {
                    if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                    val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                    if (id == -1L || !activeDownloads.containsKey(id)) return
                    activeDownloads.remove(id)

                    val query = DownloadManager.Query().setFilterById(id)
                    var status = -1
                    try {
                        downloadManager.query(query)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                                if (statusIndex >= 0) {
                                    status = cursor.getInt(statusIndex)
                                }
                            }
                        }
                    } catch (_: Throwable) {
                    }

                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        currentCompleted()
                    } else {
                        currentFailed()
                    }
                }
            }

        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
            activeDownloads.clear()
        }
    }

    return remember(downloadManager) {
        { url, fileName, isVideo ->
            if (downloadManager == null || !MediaUrlValidator.isValidMediaUrl(url)) {
                currentFailed()
            } else {
                try {
                    val request =
                        DownloadManager
                            .Request(Uri.parse(url))
                            .setTitle(fileName)
                            .setDescription(if (isVideo) "Downloading video" else "Downloading photo")
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                            .setAllowedOverMetered(true)
                            .setAllowedOverRoaming(true)

                    val downloadId = downloadManager.enqueue(request)
                    activeDownloads[downloadId] = fileName
                    currentStarted()
                } catch (_: Throwable) {
                    currentFailed()
                }
            }
        }
    }
}

@Composable
internal actual fun rememberPlatformFullscreenRequester(): PlatformFullscreenRequester =
    remember {
        object : PlatformFullscreenRequester {
            override fun enterFullscreen(onFailed: () -> Unit) = Unit

            override fun exitFullscreen() = Unit
        }
    }

@Composable
internal actual fun PlatformFullscreenSyncEffect(
    isFullscreen: Boolean,
    preferLandscape: Boolean,
    onExitRequestedBySystem: () -> Unit,
) {
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() } ?: return
    val window = activity.window
    val insetsController = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }

    // Preserve exact initial visibility and orientation, keyed by activity to prevent overwriting
    val initialOrientation = remember(activity) { activity.requestedOrientation }
    val initialSystemBarsVisible =
        remember(activity) {
            val insets = ViewCompat.getRootWindowInsets(window.decorView)
            insets?.isVisible(WindowInsetsCompat.Type.systemBars()) ?: true
        }

    DisposableEffect(activity, isFullscreen, preferLandscape) {
        if (isFullscreen) {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (preferLandscape) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        } else {
            if (initialSystemBarsVisible) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
            activity.requestedOrientation = initialOrientation
        }

        onDispose {
            if (initialSystemBarsVisible) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
            activity.requestedOrientation = initialOrientation
        }
    }
}
