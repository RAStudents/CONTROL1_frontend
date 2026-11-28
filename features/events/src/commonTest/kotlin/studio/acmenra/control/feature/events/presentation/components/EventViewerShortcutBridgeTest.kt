package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventViewerShortcutBridgeTest {
    private class FakeEventMediaPlayerController : EventMediaPlayerController {
        override val state: State<EventMediaPlayerState> = mutableStateOf(EventMediaPlayerState.PreviewOnly)
        override val currentCanvasFrame: State<ImageBitmap?> = mutableStateOf(null)
        override val mediaAspectRatio: State<Float?> = mutableStateOf(null)
        override val isNativeSurfaceBacked: Boolean = false
        override val isFullscreen: Boolean = false

        var playPauseToggleCount = 0
        var seekByDelta: Long? = null

        override fun open() = Unit

        override fun play() = Unit

        override fun pause() = Unit

        override fun togglePlayPause() {
            playPauseToggleCount++
        }

        override fun seekTo(positionMs: Long) = Unit

        override fun seekBy(deltaMs: Long) {
            seekByDelta = deltaMs
        }

        override fun retry() = Unit

        override fun setFullscreen(isFullscreen: Boolean) = Unit

        override fun setViewportSizePx(
            widthPx: Int,
            heightPx: Int,
        ) = Unit
    }

    @Test
    fun testShortcutsExecuteWhenValid() {
        val controller = FakeEventMediaPlayerController()
        var fullscreenToggled = false
        var fullscreenExited = false
        var isFullscreenState = false

        val bridge =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { isFullscreenState },
                toggleFullscreen = { fullscreenToggled = true },
                exitFullscreen = { fullscreenExited = true },
            )

        val holder = ShortcutBridgeHolder()
        holder.register(bridge)

        // Spacebar -> toggle play/pause
        val spaceResult = holder.handleKey(Key.Spacebar, isKeyDown = true, isModalOpen = false)
        assertTrue(spaceResult)
        assertEquals(1, controller.playPauseToggleCount)

        // Left Arrow -> seek -5000ms
        val leftResult = holder.handleKey(Key.DirectionLeft, isKeyDown = true, isModalOpen = false)
        assertTrue(leftResult)
        assertEquals(-5000L, controller.seekByDelta)

        // Right Arrow -> seek +5000ms
        val rightResult = holder.handleKey(Key.DirectionRight, isKeyDown = true, isModalOpen = false)
        assertTrue(rightResult)
        assertEquals(5000L, controller.seekByDelta)

        // F -> toggle fullscreen
        val fResult = holder.handleKey(Key.F, isKeyDown = true, isModalOpen = false)
        assertTrue(fResult)
        assertTrue(fullscreenToggled)

        // Escape when not in fullscreen -> returns false
        isFullscreenState = false
        val escNotFs = holder.handleKey(Key.Escape, isKeyDown = true, isModalOpen = false)
        assertFalse(escNotFs)
        assertFalse(fullscreenExited)

        // Escape when in fullscreen -> returns true and exits fullscreen
        isFullscreenState = true
        val escInFs = holder.handleKey(Key.Escape, isKeyDown = true, isModalOpen = false)
        assertTrue(escInFs)
        assertTrue(fullscreenExited)
    }

    @Test
    fun testUpAndDownArrowsNeverConsumed() {
        val controller = FakeEventMediaPlayerController()
        val bridge =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { false },
                toggleFullscreen = {},
                exitFullscreen = {},
            )
        val holder = ShortcutBridgeHolder()
        holder.register(bridge)

        // ArrowUp and ArrowDown must NOT be consumed, so list navigation keeps working
        assertFalse(holder.handleKey(Key.DirectionUp, isKeyDown = true, isModalOpen = false))
        assertFalse(holder.handleKey(Key.DirectionDown, isKeyDown = true, isModalOpen = false))
    }

    @Test
    fun testBlockedWhenTextInputFocusedOrModalOpen() {
        val controller = FakeEventMediaPlayerController()
        val bridge =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { false },
                toggleFullscreen = {},
                exitFullscreen = {},
            )
        val holder = ShortcutBridgeHolder()
        holder.register(bridge)

        // Blocked when text input focused
        holder.isTextInputFocused = true
        assertFalse(holder.handleKey(Key.Spacebar, isKeyDown = true, isModalOpen = false))
        assertEquals(0, controller.playPauseToggleCount)

        // Blocked when modal is open even if text input is not focused
        holder.isTextInputFocused = false
        assertFalse(holder.handleKey(Key.Spacebar, isKeyDown = true, isModalOpen = true))
        assertEquals(0, controller.playPauseToggleCount)
    }

    @Test
    fun testNonKeyDownIgnored() {
        val controller = FakeEventMediaPlayerController()
        val bridge =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { false },
                toggleFullscreen = {},
                exitFullscreen = {},
            )
        val holder = ShortcutBridgeHolder()
        holder.register(bridge)

        // KeyUp (isKeyDown = false) should return false
        assertFalse(holder.handleKey(Key.Spacebar, isKeyDown = false, isModalOpen = false))
        assertEquals(0, controller.playPauseToggleCount)
    }

    @Test
    fun testIdentitySafeUnregister() {
        val controller = FakeEventMediaPlayerController()
        val bridge1 =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { false },
                toggleFullscreen = {},
                exitFullscreen = {},
            )
        val bridge2 =
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = true,
                hasFullscreenMedia = true,
                isFullscreen = { false },
                toggleFullscreen = {},
                exitFullscreen = {},
            )

        val holder = ShortcutBridgeHolder()
        holder.register(bridge1)
        assertEquals(bridge1, holder.activeBridge.value)

        // bridge2 is installed next
        holder.register(bridge2)
        assertEquals(bridge2, holder.activeBridge.value)

        // outgoing bridge1 attempts to unregister: must NOT unregister bridge2!
        holder.unregister(bridge1)
        assertEquals(bridge2, holder.activeBridge.value)

        // bridge2 unregisters: now null
        holder.unregister(bridge2)
        assertNull(holder.activeBridge.value)
    }
}
