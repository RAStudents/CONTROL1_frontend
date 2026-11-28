package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import coil3.compose.SubcomposeAsyncImage
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.webext.installPixelsFromArrayBuffer
import org.jetbrains.skiko.ExperimentalSkikoApi
import org.khronos.webgl.ArrayBuffer
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_desc
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_error
import studio.acmenra.control.core.ui.generated.resources.ic_broken_image
import studio.acmenra.control.core.ui.theme.AmberDimens
import kotlin.math.max
import kotlin.math.roundToInt

// --- JavaScript Interop Functions (Detached Offscreen Video & Canvas, ZERO DOM overlay) ---

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(url) => {
    var video = document.createElement('video');
    video.crossOrigin = 'anonymous';
    video.setAttribute('crossorigin', 'anonymous');
    video.referrerPolicy = 'no-referrer';
    video.setAttribute('referrerpolicy', 'no-referrer');
    video.playsInline = true;
    video.controls = false;
    video.preload = 'auto';
    video.src = url;
    return video;
}""",
)
private external fun jsCreateOffscreenVideo(url: String): JsAny

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
    var canvas = document.createElement('canvas');
    return canvas;
}""",
)
private external fun jsCreateOffscreenCanvas(): JsAny

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video) => {
    try {
        var p = video.play();
        if (p && typeof p.catch === 'function') {
            p.catch(function(e) {});
        }
    } catch(e) {}
}""",
)
private external fun jsPlayVideo(video: JsAny)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video) => {
    try { video.pause(); } catch(e) {}
}""",
)
private external fun jsPauseVideo(video: JsAny)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video, seconds) => {
    try { video.currentTime = seconds; } catch(e) {}
}""",
)
private external fun jsSeekVideo(
    video: JsAny,
    seconds: Double,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(video) => video.currentTime || 0.0""")
private external fun jsGetVideoCurrentTime(video: JsAny): Double

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video) => {
    var d = video.duration;
    return (isFinite(d) && d > 0) ? d : 0.0;
}""",
)
private external fun jsGetVideoDuration(video: JsAny): Double

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(video) => !!video.paused""")
private external fun jsIsVideoPaused(video: JsAny): Boolean

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(video) => !!video.seeking""")
private external fun jsIsVideoSeeking(video: JsAny): Boolean

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(video) => video.videoWidth || 0""")
private external fun jsGetVideoWidth(video: JsAny): Int

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(video) => video.videoHeight || 0""")
private external fun jsGetVideoHeight(video: JsAny): Int

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video) => {
    try {
        video.pause();
        video.removeAttribute('src');
        video.load();
    } catch(e) {}
}""",
)
private external fun jsDisposeVideo(video: JsAny)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video, canvas, w, h) => {
    canvas.width = w;
    canvas.height = h;
    var ctx = canvas.getContext('2d', { willReadFrequently: true });
    var t0 = performance.now();
    ctx.drawImage(video, 0, 0, w, h);
    var t1 = performance.now();
    var imgData = ctx.getImageData(0, 0, w, h);
    var t2 = performance.now();
    return {
        buffer: imgData.data.buffer,
        drawMs: t1 - t0,
        getImgMs: t2 - t1
    };
}""",
)
private external fun jsCaptureFrameData(
    video: JsAny,
    canvas: JsAny,
    w: Int,
    h: Int,
): JsAny

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(res) => res.buffer""")
private external fun jsExtractBuffer(res: JsAny): ArrayBuffer

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(res) => res.drawMs""")
private external fun jsExtractDrawMs(res: JsAny): Double

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(res) => res.getImgMs""")
private external fun jsExtractGetImgMs(res: JsAny): Double

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video, callback) => {
    if (typeof video.requestVideoFrameCallback === 'function') {
        return video.requestVideoFrameCallback(function(now, metadata) {
            callback(now);
        });
    } else {
        return window.requestAnimationFrame(function(time) {
            callback(time);
        });
    }
}""",
)
private external fun jsRequestVideoFrame(
    video: JsAny,
    callback: (Double) -> Unit,
): Int

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(video, handle) => {
    if (typeof video.cancelVideoFrameCallback === 'function') {
        try { video.cancelVideoFrameCallback(handle); } catch(e) {}
    } else {
        try { window.cancelAnimationFrame(handle); } catch(e) {}
    }
}""",
)
private external fun jsCancelVideoFrame(
    video: JsAny,
    handle: Int,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(target, eventName, listener) => {
    target.addEventListener(eventName, listener);
}""",
)
private external fun jsAddEventListener(
    target: JsAny,
    eventName: String,
    listener: () -> Unit,
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(target, eventName, listener) => {
    target.removeEventListener(eventName, listener);
}""",
)
private external fun jsRemoveEventListener(
    target: JsAny,
    eventName: String,
    listener: () -> Unit,
)

// --- Controller Implementation ---

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
internal class WasmEventMediaPlayerController(
    private val videoUrl: String?,
) : EventMediaPlayerController {
    private val _state = mutableStateOf<EventMediaPlayerState>(EventMediaPlayerState.PreviewOnly)
    override val state: State<EventMediaPlayerState> = _state

    private val _currentCanvasFrame = mutableStateOf<ImageBitmap?>(null)
    override val currentCanvasFrame: State<ImageBitmap?> = _currentCanvasFrame

    private val _mediaAspectRatio = mutableStateOf<Float?>(null)
    override val mediaAspectRatio: State<Float?> = _mediaAspectRatio

    override val isNativeSurfaceBacked: Boolean = false

    private val _isFullscreen = mutableStateOf(false)
    override val isFullscreen: Boolean
        get() = _isFullscreen.value

    private val adaptiveCapController =
        AdaptiveFrameCapController(
            nowMs = { window.performance.now().toLong() },
        )

    private var scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private var videoElement: JsAny? = null
    private var canvasElement: JsAny? = null
    private var frameCallbackHandle: Int? = null

    private var opened = false
    private var wasReady = false
    private var isDisposed = false
    private var isBuffering = false
    private var wasEnded = false
    private var wantsPlayback = false
    private var pendingResumeMs = 0L

    private var seekEpoch = 0L
    private var lastStillTag: String? = null
    private var lastFrameTimestamp = 0.0

    private var viewportWidthPx = 0
    private var viewportHeightPx = 0

    // Event listeners references for cleanup
    private var onLoadedMetadataListener: (() -> Unit)? = null
    private var onLoadedDataListener: (() -> Unit)? = null
    private var onPlayingListener: (() -> Unit)? = null
    private var onPauseListener: (() -> Unit)? = null
    private var onWaitingListener: (() -> Unit)? = null
    private var onCanPlayListener: (() -> Unit)? = null
    private var onSeekingListener: (() -> Unit)? = null
    private var onSeekedListener: (() -> Unit)? = null
    private var onEndedListener: (() -> Unit)? = null
    private var onErrorListener: (() -> Unit)? = null

    fun open(autoPlay: Boolean = false) {
        if (isDisposed || opened || videoUrl.isNullOrBlank()) return
        if (scope.coroutineContext[Job]?.isActive != true) {
            scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
        }
        opened = true
        wasReady = false
        wasEnded = false
        wantsPlayback = autoPlay
        _state.value = EventMediaPlayerState.Loading

        val video = jsCreateOffscreenVideo(videoUrl)
        val canvas = jsCreateOffscreenCanvas()
        videoElement = video
        canvasElement = canvas

        setupEventListeners(video)
    }

    override fun open() {
        open(autoPlay = false)
    }

    private fun setupEventListeners(video: JsAny) {
        onLoadedMetadataListener =
            {
                if (!isDisposed) {
                    val w = jsGetVideoWidth(video)
                    val h = jsGetVideoHeight(video)
                    if (w > 0 && h > 0) {
                        _mediaAspectRatio.value = w.toFloat() / h.toFloat()
                    }
                    refreshSnapshot()
                }
            }.also { jsAddEventListener(video, "loadedmetadata", it) }

        onLoadedDataListener =
            {
                if (!isDisposed) {
                    wasReady = true
                    isBuffering = false
                    refreshSnapshot()
                    captureStillFrame()
                    if (wantsPlayback) {
                        jsPlayVideo(video)
                    }
                }
            }.also { jsAddEventListener(video, "loadeddata", it) }

        onPlayingListener =
            {
                if (!isDisposed) {
                    isBuffering = false
                    wasEnded = false
                    refreshSnapshot()
                    if (!wantsPlayback) {
                        jsPauseVideo(video)
                    } else {
                        scheduleNextFrame()
                    }
                }
            }.also { jsAddEventListener(video, "playing", it) }

        onPauseListener =
            {
                if (!isDisposed) {
                    refreshSnapshot()
                    // Do not capture still frame if pause fired while seeking is in progress
                    if (!jsIsVideoSeeking(video)) {
                        captureStillFrame()
                    }
                }
            }.also { jsAddEventListener(video, "pause", it) }

        onWaitingListener =
            {
                if (!isDisposed) {
                    isBuffering = true
                    refreshSnapshot()
                }
            }.also { jsAddEventListener(video, "waiting", it) }

        onCanPlayListener =
            {
                if (!isDisposed) {
                    isBuffering = false
                    refreshSnapshot()
                }
            }.also { jsAddEventListener(video, "canplay", it) }

        onSeekingListener =
            {
                if (!isDisposed) {
                    seekEpoch++
                    lastStillTag = null
                    refreshSnapshot()
                }
            }.also { jsAddEventListener(video, "seeking", it) }

        onSeekedListener =
            {
                if (!isDisposed) {
                    refreshSnapshot()
                    captureStillFrame()
                }
            }.also { jsAddEventListener(video, "seeked", it) }

        onEndedListener =
            {
                if (!isDisposed) {
                    wasEnded = true
                    captureStillFrame()
                    refreshSnapshot()
                }
            }.also { jsAddEventListener(video, "ended", it) }

        onErrorListener =
            {
                if (!isDisposed) {
                    val pos = (_state.value as? EventMediaPlayerState.Ready)?.positionMs ?: pendingResumeMs
                    _state.value = EventMediaPlayerState.Error(pos)
                }
            }.also { jsAddEventListener(video, "error", it) }
    }

    private fun scheduleNextFrame() {
        val video = videoElement ?: return
        if (isDisposed || jsIsVideoPaused(video)) return

        frameCallbackHandle =
            jsRequestVideoFrame(video) { now ->
                frameCallbackHandle = null
                if (!isDisposed && !jsIsVideoPaused(video)) {
                    // Throttle capture to ~30 fps (every ~30ms)
                    if (now - lastFrameTimestamp >= 30.0) {
                        lastFrameTimestamp = now
                        scope.launch {
                            captureLiveFrame()
                            refreshSnapshot()
                        }
                    }
                    scheduleNextFrame()
                }
            }
    }

    private suspend fun captureLiveFrame() {
        val video = videoElement ?: return
        val canvas = canvasElement ?: return
        val nativeW = jsGetVideoWidth(video)
        val nativeH = jsGetVideoHeight(video)
        if (nativeW <= 0 || nativeH <= 0) return

        val targetSize =
            adaptiveCapController.computeLiveFrameSize(
                nativeWidth = nativeW,
                nativeHeight = nativeH,
                viewportWidthPx = viewportWidthPx,
                viewportHeightPx = viewportHeightPx,
                isFullscreen = _isFullscreen.value,
            )
        if (targetSize.width <= 0 || targetSize.height <= 0) return

        extractFrame(video, canvas, targetSize.width, targetSize.height, isLive = true)
    }

    private fun captureStillFrame() {
        val video = videoElement ?: return
        val canvas = canvasElement ?: return
        val nativeW = jsGetVideoWidth(video)
        val nativeH = jsGetVideoHeight(video)
        if (nativeW <= 0 || nativeH <= 0) return

        val currentPos = (jsGetVideoCurrentTime(video) * 1000.0).roundToInt().toLong()
        val tag = "$seekEpoch:$currentPos:${_isFullscreen.value}"
        if (tag == lastStillTag && _currentCanvasFrame.value != null) return
        lastStillTag = tag

        val stillSize = adaptiveCapController.computePausedStillSize(nativeW, nativeH)
        if (stillSize.width <= 0 || stillSize.height <= 0) return

        scope.launch {
            extractFrame(video, canvas, stillSize.width, stillSize.height, isLive = false)
        }
    }

    @OptIn(ExperimentalSkikoApi::class)
    private suspend fun extractFrame(
        video: JsAny,
        canvas: JsAny,
        width: Int,
        height: Int,
        isLive: Boolean,
    ) {
        try {
            val res = jsCaptureFrameData(video, canvas, width, height)
            val buffer = jsExtractBuffer(res)
            val drawMs = jsExtractDrawMs(res)
            val getImgMs = jsExtractGetImgMs(res)

            val tTransferStart = window.performance.now()
            val info = ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL)
            val bitmap = Bitmap()
            bitmap.installPixelsFromArrayBuffer(info, buffer, width * 4)
            val tTransferEnd = window.performance.now()
            val wasmTransferMs = tTransferEnd - tTransferStart

            val tSkiaStart = window.performance.now()
            val skiaImage = Image.makeFromBitmap(bitmap)
            val composeBitmap = skiaImage.toComposeImageBitmap()
            val tSkiaEnd = window.performance.now()
            val skiaImageMs = tSkiaEnd - tSkiaStart

            val totalFrameMs = drawMs + getImgMs + wasmTransferMs + skiaImageMs
            val metrics =
                FramePipelineMetrics(
                    drawImageMs = drawMs,
                    getImageDataMs = getImgMs,
                    wasmTransferMs = wasmTransferMs,
                    skiaImageMs = skiaImageMs,
                    totalFrameMs = totalFrameMs,
                )

            if (isLive) {
                adaptiveCapController.recordFrameMetrics(metrics, _isFullscreen.value)
            }
            _currentCanvasFrame.value = composeBitmap
        } catch (_: Throwable) {
            // Frame capture error ignored (e.g. video not ready)
        }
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
                wantsPlayback = true
                wasEnded = false
                lastStillTag = null
                val video = videoElement
                if (video != null && wasReady) {
                    jsPlayVideo(video)
                }
                refreshSnapshot()
            }
        }
    }

    override fun pause() {
        if (isDisposed) return
        wantsPlayback = false
        val video = videoElement
        if (video != null) {
            jsPauseVideo(video)
        }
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
        val video = videoElement ?: return

        seekEpoch++
        lastStillTag = null
        jsSeekVideo(video, targetMs / 1000.0)
        wasEnded = targetMs >= current.durationMs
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
        dispose()
        isDisposed = false
        open(autoPlay = true)
    }

    override fun setFullscreen(isFullscreen: Boolean) {
        if (isDisposed || _isFullscreen.value == isFullscreen) return
        _isFullscreen.value = isFullscreen
        // Invalidate still tag on fullscreen transition to capture higher quality if paused
        if (!wantsPlayback) {
            lastStillTag = null
            captureStillFrame()
        }
    }

    override fun setViewportSizePx(
        widthPx: Int,
        heightPx: Int,
    ) {
        viewportWidthPx = widthPx
        viewportHeightPx = heightPx
    }

    fun refreshSnapshot() {
        if (isDisposed) return
        val video = videoElement ?: return

        val currentSec = jsGetVideoCurrentTime(video)
        val durationSec = jsGetVideoDuration(video)
        val currentMs = (currentSec * 1000.0).roundToInt().toLong()
        val durationMs = (durationSec * 1000.0).roundToInt().toLong()

        val isPaused = jsIsVideoPaused(video)
        val isPlaying = !isPaused && !isBuffering && !wasEnded

        if (!wasReady) {
            _state.value = EventMediaPlayerState.Loading
            return
        }

        val knownDuration = durationMs > 0L
        val position = if (knownDuration) currentMs.coerceIn(0L, durationMs) else currentMs
        val ended = wasEnded || (knownDuration && position >= durationMs && isPaused)

        _state.value =
            EventMediaPlayerState.Ready(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                positionMs = if (ended && knownDuration) durationMs else position,
                durationMs = durationMs,
                isEnded = ended,
            )

        if (pendingResumeMs > 0L && knownDuration && wasReady) {
            val resume = pendingResumeMs.coerceIn(0L, durationMs)
            pendingResumeMs = 0L
            jsSeekVideo(video, resume / 1000.0)
        }

        if (!wantsPlayback && !isPaused) {
            jsPauseVideo(video)
        } else if (wantsPlayback && isPaused && wasReady && !ended) {
            jsPlayVideo(video)
        }
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        scope.cancel()

        val video = videoElement
        if (video != null) {
            frameCallbackHandle?.let { jsCancelVideoFrame(video, it) }
            frameCallbackHandle = null

            onLoadedMetadataListener?.let { jsRemoveEventListener(video, "loadedmetadata", it) }
            onLoadedDataListener?.let { jsRemoveEventListener(video, "loadeddata", it) }
            onPlayingListener?.let { jsRemoveEventListener(video, "playing", it) }
            onPauseListener?.let { jsRemoveEventListener(video, "pause", it) }
            onWaitingListener?.let { jsRemoveEventListener(video, "waiting", it) }
            onCanPlayListener?.let { jsRemoveEventListener(video, "canplay", it) }
            onSeekingListener?.let { jsRemoveEventListener(video, "seeking", it) }
            onSeekedListener?.let { jsRemoveEventListener(video, "seeked", it) }
            onEndedListener?.let { jsRemoveEventListener(video, "ended", it) }
            onErrorListener?.let { jsRemoveEventListener(video, "error", it) }

            jsDisposeVideo(video)
            videoElement = null
        }
        canvasElement = null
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
        val controller =
            remember {
                WasmEventMediaPlayerController(videoUrl)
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
    val frame = controller.currentCanvasFrame.value
    val state = controller.state.value
    val isShowingVideoFrame = frame != null && state !is EventMediaPlayerState.PreviewOnly

    Box(
        modifier =
            modifier
                .background(Color.Black)
                .onSizeChanged { size ->
                    controller.setViewportSizePx(size.width, size.height)
                },
        contentAlignment = Alignment.Center,
    ) {
        if (isShowingVideoFrame) {
            Image(
                bitmap = frame,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (!previewUrl.isNullOrBlank()) {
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
