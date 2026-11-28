package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun EventMediaPlayer(
    videoUrl: String?,
    previewUrl: String?,
    modifier: Modifier = Modifier,
    selectedEventId: String? = null,
    isDetailSurfaceVisible: Boolean = true,
    onDownloadClick: (() -> Unit)? = null,
) {
    val controller =
        rememberEventMediaPlayerController(
            selectedEventId = selectedEventId,
            videoUrl = videoUrl,
            isDetailSurfaceVisible = isDetailSurfaceVisible,
        )
    EventVideoSurface(
        controller = controller,
        modifier = modifier,
        previewUrl = previewUrl,
    )
}
