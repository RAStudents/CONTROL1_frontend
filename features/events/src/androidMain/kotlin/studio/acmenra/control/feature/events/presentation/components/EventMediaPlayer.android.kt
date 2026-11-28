package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil3.compose.SubcomposeAsyncImage
import io.github.kdroidfilter.composemediaplayer.CacheConfig
import io.github.kdroidfilter.composemediaplayer.InitialPlayerState
import io.github.kdroidfilter.composemediaplayer.SurfaceType
import io.github.kdroidfilter.composemediaplayer.VideoPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerSurface
import io.github.kdroidfilter.composemediaplayer.rememberVideoPlayerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_desc
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_error
import studio.acmenra.control.core.ui.generated.resources.ic_broken_image
import studio.acmenra.control.core.ui.theme.AmberDimens
import kotlin.math.max

internal class ComposeMediaPlayerController(
    private val playerState: VideoPlayerState,
    private val videoUrl: String?,
) : EventMediaPlayerController {
    /** Android-only surface handle; never exposed from commonMain. */
    internal val surfaceState: VideoPlayerState
        get() = playerState

    private val _state = mutableStateOf<EventMediaPlayerState>(EventMediaPlayerState.PreviewOnly)
    override val state: State<EventMediaPlayerState> = _state
    private val _currentCanvasFrame = mutableStateOf<ImageBitmap?>(null)
    override val currentCanvasFrame: State<ImageBitmap?> = _currentCanvasFrame
    private val _mediaAspectRatio = mutableStateOf<Float?>(null)
    override val mediaAspectRatio: State<Float?> = _mediaAspectRatio
    override val isNativeSurfaceBacked: Boolean = true

    private var opened = false
    private var wasReady = false
    private var isDisposed = false
    private var wasEnded = false
    private var wantsPlayback = false
    private var pendingResumeMs = 0L

    override val isFullscreen: Boolean
        get() = playerState.isFullscreen

    val isOpened: Boolean
        get() = opened

    init {
        playerState.loop = false
        playerState.onPlaybackEnded = {
            wasEnded = true
            refreshSnapshot()
        }
    }

    fun open(autoPlay: Boolean = false) {
        if (isDisposed || opened || videoUrl.isNullOrBlank()) return
        opened = true
        wasReady = false
        wasEnded = false
        wantsPlayback = autoPlay
        _state.value = EventMediaPlayerState.Loading
        playerState.loop = false
        playerState.openUri(videoUrl, if (autoPlay) InitialPlayerState.PLAY else InitialPlayerState.PAUSE)
    }

    override fun open() {
        open(autoPlay = false)
    }

    override fun play() {
        if (isDisposed || videoUrl.isNullOrBlank()) return
        when (_state.value) {
            is EventMediaPlayerState.PreviewOnly -> open(autoPlay = true)
            is EventMediaPlayerState.Error -> {
                wantsPlayback = true
                retry()
            }
            else -> {
                if (wasEnded) wasEnded = false
                wantsPlayback = true
                if (wasReady) playerState.play()
                refreshSnapshot()
            }
        }
    }

    override fun pause() {
        if (isDisposed) return
        wantsPlayback = false
        playerState.pause()
        refreshSnapshot()
    }

    override fun togglePlayPause() {
        when (val value = _state.value) {
            is EventMediaPlayerState.Ready -> if (value.isPlaying) pause() else play()
            is EventMediaPlayerState.Loading -> pause()
            else -> play()
        }
    }

    override fun seekTo(positionMs: Long) {
        val current = _state.value as? EventMediaPlayerState.Ready ?: return
        if (current.durationMs <= 0L) return
        val targetMs = positionMs.coerceIn(0L, current.durationMs)
        val sliderValue = ComposeMediaPlayerTimeMapper.millisToSliderValue(targetMs, current.durationMs)
        playerState.seekTo(sliderValue)
        wasEnded = current.durationMs > 0L && targetMs >= current.durationMs
        refreshSnapshot()
    }

    override fun seekBy(deltaMs: Long) {
        val current = _state.value as? EventMediaPlayerState.Ready ?: return
        seekTo((current.positionMs + deltaMs).coerceIn(0L, max(0L, current.durationMs)))
    }

    override fun retry() {
        if (isDisposed || videoUrl.isNullOrBlank()) return
        val resumeMs = (_state.value as? EventMediaPlayerState.Error)?.resumePositionMs ?: 0L
        pendingResumeMs = resumeMs
        opened = false
        wasReady = false
        wasEnded = false
        playerState.clearError()
        open(autoPlay = true)
    }

    override fun setFullscreen(isFullscreen: Boolean) {
        if (isDisposed || playerState.isFullscreen == isFullscreen) return
        playerState.toggleFullscreen()
    }

    override fun setViewportSizePx(
        widthPx: Int,
        heightPx: Int,
    ) = Unit

    fun refreshSnapshot() {
        if (isDisposed) return
        val error = playerState.error
        if (error != null) {
            val oldPosition = (_state.value as? EventMediaPlayerState.Ready)?.positionMs ?: pendingResumeMs
            _state.value = EventMediaPlayerState.Error(oldPosition)
            return
        }

        val currentMs = ComposeMediaPlayerTimeMapper.currentTimeToMillis(playerState.currentTime)
        val durationMs = ComposeMediaPlayerTimeMapper.durationToMillis(playerState.duration)
        val metadata = playerState.metadata
        val width = metadata.width ?: 0
        val height = metadata.height ?: 0
        if (width > 0 && height > 0) {
            _mediaAspectRatio.value = width.toFloat() / height.toFloat()
        }

        if (playerState.isLoading && !wasReady) {
            _state.value = EventMediaPlayerState.Loading
            return
        }

        if (opened) wasReady = true
        if (!wasReady) return

        val knownDuration = durationMs > 0L
        val position = if (knownDuration) currentMs.coerceIn(0L, durationMs) else currentMs
        val ended = wasEnded || (knownDuration && position >= durationMs && !playerState.isPlaying)
        _state.value =
            EventMediaPlayerState.Ready(
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isLoading,
                positionMs = if (ended && knownDuration) durationMs else position,
                durationMs = durationMs,
                isEnded = ended,
            )

        if (pendingResumeMs > 0L && knownDuration && !playerState.isLoading) {
            val resume = pendingResumeMs.coerceIn(0L, durationMs)
            pendingResumeMs = 0L
            playerState.seekTo(ComposeMediaPlayerTimeMapper.millisToSliderValue(resume, durationMs))
        }

        if (!playerState.isLoading && !wantsPlayback && playerState.isPlaying) {
            playerState.pause()
        } else if (!playerState.isLoading && wantsPlayback && wasReady && !playerState.isPlaying) {
            playerState.play()
        }
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        playerState.onPlaybackEnded = null
        playerState.pause()
        playerState.stop()
        _currentCanvasFrame.value = null
        _state.value = EventMediaPlayerState.PreviewOnly
    }
}

@Composable
internal actual fun rememberEventMediaPlayerController(
    selectedEventId: String?,
    videoUrl: String?,
    isDetailSurfaceVisible: Boolean,
): EventMediaPlayerController =
    key(selectedEventId, videoUrl) {
        val playerState =
            rememberVideoPlayerState(
                cacheConfig = CacheConfig(enabled = true, maxCacheSizeBytes = 128L * 1024L * 1024L),
            )
        val controller =
            remember(playerState) {
                ComposeMediaPlayerController(playerState, videoUrl)
            }

        LaunchedEffect(controller) {
            while (isActive) {
                if (controller.isOpened) {
                    controller.refreshSnapshot()
                    delay(if (playerState.isPlaying) 100L else 250L)
                } else {
                    delay(500L)
                }
            }
        }

        LaunchedEffect(controller, isDetailSurfaceVisible) {
            if (!isDetailSurfaceVisible) controller.pause()
        }

        DisposableEffect(controller) {
            onDispose { controller.dispose() }
        }
        controller
    }

@Composable
internal actual fun EventVideoSurface(
    controller: EventMediaPlayerController,
    modifier: Modifier,
    previewUrl: String?,
    overlay: @Composable () -> Unit,
) {
    val nativeController = controller as? ComposeMediaPlayerController
    if (nativeController == null) {
        Box(modifier) { overlay() }
        return
    }

    val state = controller.state.value
    val isPreview = state is EventMediaPlayerState.PreviewOnly

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        if (!isPreview) {
            VideoPlayerSurface(
                playerState = nativeController.surfaceState,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                surfaceType = SurfaceType.TextureView,
                overlay = overlay,
            )
        } else {
            if (!previewUrl.isNullOrBlank()) {
                val imageLoader = rememberExternalMediaImageLoader()
                SubcomposeAsyncImage(
                    model = previewUrl,
                    imageLoader = imageLoader,
                    contentDescription = stringResource(Res.string.events_media_preview_desc),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(AmberDimens.ListIcon),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_broken_image),
                                contentDescription = stringResource(Res.string.events_media_preview_error),
                                modifier = Modifier.size(AmberDimens.ListIconCircle),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                )
            }
            overlay()
        }
    }
}
