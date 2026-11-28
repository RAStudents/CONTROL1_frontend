package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.ImageLoader

@Composable
internal expect fun rememberEventMediaPlayerController(
    selectedEventId: String?,
    videoUrl: String?,
    isDetailSurfaceVisible: Boolean,
): EventMediaPlayerController

@Composable
internal expect fun EventVideoSurface(
    controller: EventMediaPlayerController,
    modifier: Modifier = Modifier,
    previewUrl: String? = null,
    overlay: @Composable () -> Unit = {},
)

@Composable
internal expect fun rememberExternalMediaImageLoader(): ImageLoader

@Composable
internal expect fun rememberClipboardCopier(): (text: String, onResult: (Boolean) -> Unit) -> Unit

@Composable
internal expect fun rememberEventMediaDownloader(
    onDownloadStarted: () -> Unit,
    onDownloadCompleted: () -> Unit,
    onDownloadFailed: () -> Unit,
): (url: String, fileName: String, isVideo: Boolean) -> Unit

internal interface PlatformFullscreenRequester {
    /** Must be invoked synchronously from a user click/key event on Web. */
    fun enterFullscreen(onFailed: () -> Unit)

    fun exitFullscreen()
}

@Composable
internal expect fun rememberPlatformFullscreenRequester(): PlatformFullscreenRequester

@Composable
internal expect fun PlatformFullscreenSyncEffect(
    isFullscreen: Boolean,
    preferLandscape: Boolean,
    onExitRequestedBySystem: () -> Unit,
)
