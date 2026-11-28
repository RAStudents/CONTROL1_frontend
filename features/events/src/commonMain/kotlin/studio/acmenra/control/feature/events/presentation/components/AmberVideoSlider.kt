package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_media_timeline_desc
import studio.acmenra.control.core.ui.theme.AmberDimens

@Composable
internal fun AmberLoadingTrack(modifier: Modifier = Modifier) {
    val active = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.secondaryContainer
    val transition = rememberInfiniteTransition(label = "event-video-loading")
    val phase by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(1_200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "event-video-loading-phase",
    )
    Canvas(modifier = modifier.fillMaxWidth().height(AmberDimens.EventViewerSliderTrackHeight)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(track, size = size, cornerRadius = radius)
        val start = (phase * size.width).coerceIn(0f, size.width)
        val end = ((phase + 0.35f) * size.width).coerceIn(0f, size.width)
        if (end - start > 1f) {
            drawRoundRect(
                color = active,
                topLeft = Offset(start, 0f),
                size = Size(end - start, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AmberVideoSlider(
    progressFraction: Float,
    durationMs: Long,
    onSeekCommit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = durationMs > 0L,
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(progressFraction.coerceIn(0f, 1f)) }
    val value = if (isScrubbing) scrubFraction else progressFraction.coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.secondaryContainer
    val interaction = remember { MutableInteractionSource() }
    val description = stringResource(Res.string.events_media_timeline_desc)

    Slider(
        value = value,
        onValueChange = {
            isScrubbing = true
            scrubFraction = it.coerceIn(0f, 1f)
        },
        onValueChangeFinished = {
            if (durationMs > 0L) {
                onSeekCommit((scrubFraction * durationMs).toLong().coerceIn(0L, durationMs))
            }
            isScrubbing = false
        },
        enabled = enabled && durationMs > 0L,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        thumb = {
            Box(
                Modifier
                    .size(
                        width = AmberDimens.EventViewerSliderThumbWidth,
                        height = AmberDimens.EventViewerSliderThumbHeight,
                    ).background(primary, CircleShape),
            )
        },
        track = { sliderState ->
            val range = sliderState.valueRange
            val span = range.endInclusive - range.start
            val fraction =
                if (span > 0f) {
                    ((sliderState.value - range.start) / span).coerceIn(0f, 1f)
                } else {
                    0f
                }
            Canvas(Modifier.fillMaxWidth().height(AmberDimens.EventViewerSliderTrackHeight)) {
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)
                val halfThumb = AmberDimens.EventViewerSliderThumbWidth.toPx() / 2f
                val gap = AmberDimens.EventViewerSliderThumbGap.toPx()
                val center =
                    (size.width * fraction).coerceIn(
                        halfThumb,
                        (size.width - halfThumb).coerceAtLeast(halfThumb),
                    )
                val activeEnd = (center - halfThumb - gap).coerceAtLeast(0f)
                val inactiveStart = (center + halfThumb + gap).coerceAtMost(size.width)
                if (activeEnd > 0f) {
                    drawRoundRect(primary, Offset.Zero, Size(activeEnd, h), radius)
                }
                if (inactiveStart < size.width) {
                    drawRoundRect(
                        inactive,
                        Offset(inactiveStart, 0f),
                        Size(size.width - inactiveStart, h),
                        radius,
                    )
                }
                val dotRadius = AmberDimens.EventViewerSliderStopDotSize.toPx() / 2f
                val dotX = size.width - h / 2f
                if (dotX > inactiveStart + dotRadius * 2f) {
                    drawCircle(primary, dotRadius, Offset(dotX, h / 2f))
                }
            }
        },
    )
}
