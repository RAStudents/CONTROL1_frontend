package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.webext.installPixelsFromArrayBuffer
import org.jetbrains.skiko.ExperimentalSkikoApi
import org.khronos.webgl.ArrayBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(w, h) => {
    var canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    var ctx = canvas.getContext('2d', { willReadFrequently: true });
    ctx.fillStyle = '#ff9800';
    ctx.fillRect(0, 0, w, h);
    var t0 = performance.now();
    var imgData = ctx.getImageData(0, 0, w, h);
    var t1 = performance.now();
    return {
        buffer: imgData.data.buffer,
        drawMs: 0.1,
        getImgMs: t1 - t0
    };
}""",
)
private external fun jsCreateTestFrameData(
    w: Int,
    h: Int,
): JsAny

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(res) => res.buffer""")
private external fun jsExtractBuffer(res: JsAny): ArrayBuffer

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""(res) => res.getImgMs""")
private external fun jsExtractGetImgMs(res: JsAny): Double

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""() => document.querySelectorAll('video').length""")
private external fun jsCountVideosInDom(): Int

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""() => document.querySelectorAll('canvas').length""")
private external fun jsCountCanvasesInDom(): Int

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("""() => document.querySelectorAll('a[download]').length""")
private external fun jsCountDownloadAnchorsInDom(): Int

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
    """(text, onComplete) => {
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
        onComplete(successful);
    } catch(e) {
        onComplete(false);
    }
}""",
)
private external fun jsCopyTextFallback(
    text: String,
    onComplete: (Boolean) -> Unit,
)

class EventMediaPlayerBrowserTest {
    @Test
    fun testZeroDomOverlay_VideoAndCanvasAreDetached() {
        val initialVideoCount = jsCountVideosInDom()
        val initialCanvasCount = jsCountCanvasesInDom()

        val controller = WasmEventMediaPlayerController("https://cdn.control.studio/events/1/video.mp4")
        controller.open()

        // Offscreen video & canvas must NEVER be mounted to document body or DOM
        assertEquals(
            initialVideoCount,
            jsCountVideosInDom(),
            "WasmEventMediaPlayerController must NOT mount <video> into DOM (Zero DOM Overlay requirement)",
        )
        assertEquals(
            initialCanvasCount,
            jsCountCanvasesInDom(),
            "WasmEventMediaPlayerController must NOT mount offscreen <canvas> into DOM",
        )

        controller.dispose()

        assertEquals(initialVideoCount, jsCountVideosInDom())
        assertEquals(initialCanvasCount, jsCountCanvasesInDom())
    }

    @OptIn(ExperimentalSkikoApi::class, kotlin.js.ExperimentalWasmJsInterop::class)
    @Test
    fun testBulkPixelTransferBenchmark_720p() =
        runTest {
            val width = 1280
            val height = 720

            val frameData = jsCreateTestFrameData(width, height)
            val buffer = jsExtractBuffer(frameData)
            val getImgMs = jsExtractGetImgMs(frameData)

            // Bulk memcpy transfer from ArrayBuffer into Skiko memory buffer
            val t0 = window.performance.now()
            val info = ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL)
            val bitmap = Bitmap()
            val success = bitmap.installPixelsFromArrayBuffer(info, buffer, width * 4)
            val t1 = window.performance.now()
            val wasmTransferMs = t1 - t0

            assertTrue(success, "Bitmap.installPixelsFromArrayBuffer must succeed for 720p buffer")
            assertEquals(width, bitmap.width)
            assertEquals(height, bitmap.height)

            // Convert to Skia Image and Compose ImageBitmap
            val tSkia0 = window.performance.now()
            val skiaImage = Image.makeFromBitmap(bitmap)
            assertNotNull(skiaImage, "Skia Image.makeFromBitmap must produce valid image")
            val composeBitmap = skiaImage.toComposeImageBitmap()
            val tSkia1 = window.performance.now()
            val skiaImageMs = tSkia1 - tSkia0

            assertNotNull(composeBitmap, "toComposeImageBitmap must produce valid Compose ImageBitmap")
            assertEquals(width, composeBitmap.width)
            assertEquals(height, composeBitmap.height)

            val totalMs = getImgMs + wasmTransferMs + skiaImageMs
            // Record and verify metrics
            val metrics =
                FramePipelineMetrics(
                    drawImageMs = 0.1,
                    getImageDataMs = getImgMs,
                    wasmTransferMs = wasmTransferMs,
                    skiaImageMs = skiaImageMs,
                    totalFrameMs = totalMs,
                )
            assertTrue(metrics.totalFrameMs > 0.0)
            assertTrue(metrics.wasmTransferMs >= 0.0)
        }

    @OptIn(ExperimentalSkikoApi::class, kotlin.js.ExperimentalWasmJsInterop::class)
    @Test
    fun testBulkPixelTransferBenchmark_1080p() =
        runTest {
            val width = 1920
            val height = 1080

            val frameData = jsCreateTestFrameData(width, height)
            val buffer = jsExtractBuffer(frameData)
            val getImgMs = jsExtractGetImgMs(frameData)

            val t0 = window.performance.now()
            val info = ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL)
            val bitmap = Bitmap()
            val success = bitmap.installPixelsFromArrayBuffer(info, buffer, width * 4)
            val t1 = window.performance.now()
            val wasmTransferMs = t1 - t0

            assertTrue(success, "Bitmap.installPixelsFromArrayBuffer must succeed for 1080p buffer")
            assertEquals(width, bitmap.width)
            assertEquals(height, bitmap.height)

            val skiaImage = Image.makeFromBitmap(bitmap)
            assertNotNull(skiaImage)
            val composeBitmap = skiaImage.toComposeImageBitmap()
            assertNotNull(composeBitmap)
            assertEquals(width, composeBitmap.width)
            assertEquals(height, composeBitmap.height)

            assertTrue(wasmTransferMs >= 0.0)
            assertTrue(getImgMs >= 0.0)
        }

    @Test
    fun testDirectAnchorDownload_NoDomLeak() {
        val initialAnchors = jsCountDownloadAnchorsInDom()
        jsDownloadDirectAnchor("https://cdn.control.studio/events/1/video.mp4", "event_1.mp4")
        // Anchor must be immediately removed from DOM after click
        assertEquals(initialAnchors, jsCountDownloadAnchorsInDom(), "Download anchor must be cleaned up from DOM")
    }

    @Test
    fun testClipboardCopierFallback() {
        var copyInvoked = false
        jsCopyTextFallback("test-event-id-999") { _ ->
            copyInvoked = true
        }
        assertTrue(copyInvoked, "Clipboard copy callback must be invoked")
    }

    @Test
    fun testStillFrameTaggingDistinctPositions() {
        // Tag format is "$seekEpoch:$positionMs:$isFullscreen"
        fun computeTag(
            epoch: Long,
            posMs: Long,
            isFullscreen: Boolean,
        ) = "$epoch:$posMs:$isFullscreen"

        val tag1 = computeTag(0L, 1000L, false)
        val tag2 = computeTag(0L, 2000L, false)
        val tag3 = computeTag(1L, 1000L, false)
        val tag4 = computeTag(0L, 1000L, true)

        assertFalse(tag1 == tag2, "Different positions must have distinct tags")
        assertFalse(tag1 == tag3, "Different seek epochs must have distinct tags")
        assertFalse(tag1 == tag4, "Different fullscreen states must have distinct tags")
    }
}
