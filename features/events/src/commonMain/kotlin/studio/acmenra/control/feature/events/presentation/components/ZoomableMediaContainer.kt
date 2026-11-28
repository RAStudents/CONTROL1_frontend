package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

internal fun computeFittedPanBounds(
    containerWidth: Float,
    containerHeight: Float,
    contentAspectRatio: Float?,
    scale: Float,
): Pair<Float, Float> {
    if (scale <= 1f || containerWidth <= 0f || containerHeight <= 0f) return 0f to 0f
    val containerAspect = containerWidth / containerHeight
    val aspect = contentAspectRatio?.takeIf { it.isFinite() && it > 0f } ?: containerAspect
    val fittedWidth: Float
    val fittedHeight: Float
    if (aspect > containerAspect) {
        fittedWidth = containerWidth
        fittedHeight = containerWidth / aspect
    } else {
        fittedHeight = containerHeight
        fittedWidth = containerHeight * aspect
    }
    return (
        ((fittedWidth * scale - containerWidth) / 2f).coerceAtLeast(0f) to
            ((fittedHeight * scale - containerHeight) / 2f).coerceAtLeast(0f)
    )
}

@Composable
internal fun ZoomableMediaContainer(
    zoomEnabled: Boolean,
    contentAspectRatio: Float?,
    resetKey: Any?,
    modifier: Modifier = Modifier,
    minScale: Float = 1f,
    maxScale: Float = 5f,
    content: @Composable BoxScope.() -> Unit,
) {
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(zoomEnabled) {
        if (!zoomEnabled) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    fun clamp(
        candidate: Offset,
        candidateScale: Float,
    ): Offset {
        val (maxX, maxY) =
            computeFittedPanBounds(
                containerWidth = containerSize.width.toFloat(),
                containerHeight = containerSize.height.toFloat(),
                contentAspectRatio = contentAspectRatio,
                scale = candidateScale,
            )
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    Box(
        modifier =
            modifier.fillMaxSize().onSizeChanged { containerSize = it }.then(
                if (!zoomEnabled) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(resetKey, contentAspectRatio) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(minScale, maxScale)
                                scale = nextScale
                                offset = if (nextScale > 1f) clamp(offset + pan, nextScale) else Offset.Zero
                            }
                        }.pointerInput(resetKey) {
                            detectTapGestures(onDoubleTap = {
                                if (scale > 1.1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                    offset = Offset.Zero
                                }
                            })
                        }.pointerInput(resetKey, contentAspectRatio) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Scroll) {
                                        val delta =
                                            event.changes
                                                .firstOrNull()
                                                ?.scrollDelta
                                                ?.y ?: 0f
                                        if (delta != 0f) {
                                            val factor = if (delta < 0f) 1.15f else 1f / 1.15f
                                            val nextScale = (scale * factor).coerceIn(minScale, maxScale)
                                            scale = nextScale
                                            offset = clamp(offset, nextScale)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            }
                        }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
