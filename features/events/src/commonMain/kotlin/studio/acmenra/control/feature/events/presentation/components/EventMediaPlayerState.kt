package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
sealed interface EventMediaPlayerState {
    data object PreviewOnly : EventMediaPlayerState

    data object Loading : EventMediaPlayerState

    data class Ready(
        val isPlaying: Boolean,
        val isBuffering: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val isEnded: Boolean,
    ) : EventMediaPlayerState {
        val progressFraction: Float
            get() =
                if (durationMs > 0L) {
                    (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
    }

    data class Error(
        val resumePositionMs: Long = 0L,
    ) : EventMediaPlayerState
}

@Immutable
data class FramePipelineMetrics(
    val drawImageMs: Double,
    val getImageDataMs: Double,
    val wasmTransferMs: Double,
    val skiaImageMs: Double,
    val totalFrameMs: Double,
)

internal object VideoFrameSizing {
    const val STILL_MAX_WIDTH = 3840
    const val STILL_MAX_HEIGHT = 2160

    fun computeTargetFrameSize(
        nativeWidth: Int,
        nativeHeight: Int,
        maxWidth: Int,
        maxHeight: Int,
    ): IntSize {
        if (nativeWidth <= 0 || nativeHeight <= 0 || maxWidth <= 0 || maxHeight <= 0) {
            return IntSize.Zero
        }
        val scale =
            min(
                1.0,
                min(maxWidth.toDouble() / nativeWidth, maxHeight.toDouble() / nativeHeight),
            )
        return IntSize(
            width = (nativeWidth * scale).roundToInt().coerceAtLeast(1),
            height = (nativeHeight * scale).roundToInt().coerceAtLeast(1),
        )
    }
}

internal class AdaptiveFrameCapController(
    private val nowMs: () -> Long,
) {
    enum class Tier(
        val maxWidth: Int,
        val maxHeight: Int,
    ) {
        SD_480(854, 480),
        HD_720(1280, 720),
        FHD_1080(1920, 1080),
    }

    private data class ModeState(
        var tier: Tier,
        val maxTier: Tier,
        var emaMs: Double = 0.0,
        var slowFrames: Int = 0,
        var fastFrames: Int = 0,
        var lastChangeMs: Long = 0L,
    )

    private val inline = ModeState(Tier.HD_720, Tier.HD_720)
    private val fullscreen = ModeState(Tier.FHD_1080, Tier.FHD_1080)
    var lastMetrics: FramePipelineMetrics? = null
        private set

    fun reset() {
        val now = nowMs()
        listOf(inline, fullscreen).forEach { state ->
            state.tier = state.maxTier
            state.emaMs = 0.0
            state.slowFrames = 0
            state.fastFrames = 0
            state.lastChangeMs = now
        }
        lastMetrics = null
    }

    fun currentTier(isFullscreen: Boolean): Tier = if (isFullscreen) fullscreen.tier else inline.tier

    fun recordFrameMetrics(
        metrics: FramePipelineMetrics,
        isFullscreen: Boolean,
    ) {
        lastMetrics = metrics
        val state = if (isFullscreen) fullscreen else inline
        val sample = metrics.totalFrameMs.takeIf { it.isFinite() && it >= 0.0 } ?: return
        state.emaMs = if (state.emaMs == 0.0) sample else state.emaMs * 0.8 + sample * 0.2

        val downThreshold = if (isFullscreen) 12.0 else 14.0
        val upThreshold = if (isFullscreen) 5.5 else 6.5

        when {
            state.emaMs > downThreshold -> {
                state.slowFrames++
                state.fastFrames = 0
                if (state.slowFrames >= DOWNGRADE_FRAMES) {
                    state.tier = stepDown(state.tier)
                    state.emaMs = 0.0
                    state.lastChangeMs = nowMs()
                    state.slowFrames = 0
                }
            }
            state.emaMs < upThreshold && state.tier.ordinal < state.maxTier.ordinal -> {
                state.fastFrames++
                state.slowFrames = 0
                if (state.fastFrames >= UPGRADE_FRAMES && nowMs() - state.lastChangeMs >= UPGRADE_COOLDOWN_MS) {
                    state.tier = stepUp(state.tier, state.maxTier)
                    state.emaMs = 0.0
                    state.lastChangeMs = nowMs()
                    state.fastFrames = 0
                }
            }
            else -> {
                state.slowFrames = 0
                state.fastFrames = 0
            }
        }
    }

    fun computeLiveFrameSize(
        nativeWidth: Int,
        nativeHeight: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        isFullscreen: Boolean,
    ): IntSize {
        val tier = currentTier(isFullscreen)
        val maxWidth = if (viewportWidthPx > 0) min(viewportWidthPx, tier.maxWidth) else tier.maxWidth
        val maxHeight = if (viewportHeightPx > 0) min(viewportHeightPx, tier.maxHeight) else tier.maxHeight
        return VideoFrameSizing.computeTargetFrameSize(nativeWidth, nativeHeight, maxWidth, maxHeight)
    }

    fun computePausedStillSize(
        nativeWidth: Int,
        nativeHeight: Int,
    ): IntSize =
        VideoFrameSizing.computeTargetFrameSize(
            nativeWidth = nativeWidth,
            nativeHeight = nativeHeight,
            maxWidth = VideoFrameSizing.STILL_MAX_WIDTH,
            maxHeight = VideoFrameSizing.STILL_MAX_HEIGHT,
        )

    private fun stepDown(tier: Tier): Tier =
        when (tier) {
            Tier.FHD_1080 -> Tier.HD_720
            Tier.HD_720 -> Tier.SD_480
            Tier.SD_480 -> Tier.SD_480
        }

    private fun stepUp(
        tier: Tier,
        maxTier: Tier,
    ): Tier {
        val candidate =
            when (tier) {
                Tier.SD_480 -> Tier.HD_720
                Tier.HD_720 -> Tier.FHD_1080
                Tier.FHD_1080 -> Tier.FHD_1080
            }
        return if (candidate.ordinal <= maxTier.ordinal) candidate else maxTier
    }

    companion object {
        const val DOWNGRADE_FRAMES = 5
        const val UPGRADE_FRAMES = 45
        const val UPGRADE_COOLDOWN_MS = 3_000L
    }
}

@Stable
interface EventMediaPlayerController {
    val state: State<EventMediaPlayerState>
    val currentCanvasFrame: State<ImageBitmap?>
    val mediaAspectRatio: State<Float?>
    val isNativeSurfaceBacked: Boolean
    val isFullscreen: Boolean

    fun open()

    fun play()

    fun pause()

    fun togglePlayPause()

    fun seekTo(positionMs: Long)

    fun seekBy(deltaMs: Long)

    fun retry()

    fun setFullscreen(isFullscreen: Boolean)

    fun setViewportSizePx(
        widthPx: Int,
        heightPx: Int,
    )
}
