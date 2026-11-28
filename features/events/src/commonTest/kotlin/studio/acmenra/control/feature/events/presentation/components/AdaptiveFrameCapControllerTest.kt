package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdaptiveFrameCapControllerTest {
    @Test
    fun testNeverUpscalesSmallerSource() {
        var currentTime = 1000L
        val controller = AdaptiveFrameCapController(nowMs = { currentTime })

        // Native 640x360 in 1920x1080 viewport
        val size =
            controller.computeLiveFrameSize(
                nativeWidth = 640,
                nativeHeight = 360,
                viewportWidthPx = 1920,
                viewportHeightPx = 1080,
                isFullscreen = false,
            )
        // Must stay 640x360, no upscaling
        assertEquals(IntSize(640, 360), size)
    }

    @Test
    fun testPausedStillSizeClampedTo4K() {
        var currentTime = 1000L
        val controller = AdaptiveFrameCapController(nowMs = { currentTime })

        // 8K source (7680x4320) clamped to 4K (3840x2160)
        val size8k = controller.computePausedStillSize(7680, 4320)
        assertEquals(IntSize(3840, 2160), size8k)

        // Native 1920x1080 source stays 1920x1080 (no upscale)
        val sizeFhd = controller.computePausedStillSize(1920, 1080)
        assertEquals(IntSize(1920, 1080), sizeFhd)
    }

    @Test
    fun testIndependentInlineAndFullscreenTiers() {
        var currentTime = 1000L
        val controller = AdaptiveFrameCapController(nowMs = { currentTime })

        // Initial tiers
        assertEquals(AdaptiveFrameCapController.Tier.HD_720, controller.currentTier(isFullscreen = false))
        assertEquals(AdaptiveFrameCapController.Tier.FHD_1080, controller.currentTier(isFullscreen = true))

        // Record 5 slow frames in inline mode (> 14ms)
        val slowMetrics =
            FramePipelineMetrics(
                drawImageMs = 5.0,
                getImageDataMs = 5.0,
                wasmTransferMs = 3.0,
                skiaImageMs = 3.0,
                totalFrameMs = 16.0,
            )
        repeat(5) {
            currentTime += 33
            controller.recordFrameMetrics(slowMetrics, isFullscreen = false)
        }

        // Inline should downshift to SD_480, while fullscreen remains FHD_1080
        assertEquals(AdaptiveFrameCapController.Tier.SD_480, controller.currentTier(isFullscreen = false))
        assertEquals(AdaptiveFrameCapController.Tier.FHD_1080, controller.currentTier(isFullscreen = true))
    }

    @Test
    fun testDownshiftAndUpshiftRecoveryWithCooldown() {
        var currentTime = 1000L
        val controller = AdaptiveFrameCapController(nowMs = { currentTime })

        // Downshift inline from HD_720 to SD_480 after 5 slow frames
        val slowMetrics =
            FramePipelineMetrics(
                drawImageMs = 5.0,
                getImageDataMs = 5.0,
                wasmTransferMs = 4.0,
                skiaImageMs = 4.0,
                totalFrameMs = 18.0,
            )
        repeat(5) {
            currentTime += 33
            controller.recordFrameMetrics(slowMetrics, isFullscreen = false)
        }
        assertEquals(AdaptiveFrameCapController.Tier.SD_480, controller.currentTier(isFullscreen = false))

        // Fast frames without cooldown elapsed: should NOT upshift yet
        val fastMetrics =
            FramePipelineMetrics(
                drawImageMs = 1.0,
                getImageDataMs = 1.0,
                wasmTransferMs = 1.0,
                skiaImageMs = 1.0,
                totalFrameMs = 4.0,
            )
        repeat(45) {
            currentTime += 33
            controller.recordFrameMetrics(fastMetrics, isFullscreen = false)
        }
        // Cooldown is 3000ms; 45 * 33 = 1485ms < 3000ms
        assertEquals(AdaptiveFrameCapController.Tier.SD_480, controller.currentTier(isFullscreen = false))

        // Advance time past cooldown (3000ms) and send fast frames
        currentTime += 3500
        repeat(45) {
            currentTime += 33
            controller.recordFrameMetrics(fastMetrics, isFullscreen = false)
        }
        // Should recover back to HD_720
        assertEquals(AdaptiveFrameCapController.Tier.HD_720, controller.currentTier(isFullscreen = false))
    }

    @Test
    fun testPreservesAspectRatio() {
        val size =
            VideoFrameSizing.computeTargetFrameSize(
                nativeWidth = 1920,
                nativeHeight = 1080,
                maxWidth = 854,
                maxHeight = 480,
            )
        // 16:9 ratio in 854x480 max -> 853x480 or 854x480
        assertTrue(size.width in 853..854)
        assertEquals(480, size.height)
    }
}
