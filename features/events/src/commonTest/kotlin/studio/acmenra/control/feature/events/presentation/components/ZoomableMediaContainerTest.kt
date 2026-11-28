package studio.acmenra.control.feature.events.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ZoomableMediaContainerTest {
    @Test
    fun testBoundsAtScaleOneOrBelowIsZero() {
        val (maxX1, maxY1) =
            computeFittedPanBounds(
                containerWidth = 1000f,
                containerHeight = 500f,
                contentAspectRatio = 2f,
                scale = 1.0f,
            )
        assertEquals(0f, maxX1)
        assertEquals(0f, maxY1)

        val (maxXBelow, maxYBelow) =
            computeFittedPanBounds(
                containerWidth = 1000f,
                containerHeight = 500f,
                contentAspectRatio = 2f,
                scale = 0.8f,
            )
        assertEquals(0f, maxXBelow)
        assertEquals(0f, maxYBelow)
    }

    @Test
    fun testLandscapeContentInLandscapeContainer() {
        // Container: 1000 x 500 (aspect 2.0)
        // Content: aspect 2.0 -> fittedWidth = 1000, fittedHeight = 500
        // Scale 2.0 -> scaledWidth = 2000, scaledHeight = 1000
        // Max pan: maxX = (2000 - 1000) / 2 = 500, maxY = (1000 - 500) / 2 = 250
        val (maxX, maxY) =
            computeFittedPanBounds(
                containerWidth = 1000f,
                containerHeight = 500f,
                contentAspectRatio = 2.0f,
                scale = 2.0f,
            )
        assertEquals(500f, maxX)
        assertEquals(250f, maxY)
    }

    @Test
    fun testLandscapeContentInPortraitContainer() {
        // Container: 500 x 1000 (aspect 0.5)
        // Content: aspect 2.0 (wider than container)
        // fittedWidth = 500, fittedHeight = 250 (centered vertically)
        // Scale 2.0 -> scaledWidth = 1000, scaledHeight = 500
        // scaledHeight (500) <= containerHeight (1000), so vertical pan is 0
        // horizontal pan maxX = (1000 - 500) / 2 = 250
        val (maxX, maxY) =
            computeFittedPanBounds(
                containerWidth = 500f,
                containerHeight = 1000f,
                contentAspectRatio = 2.0f,
                scale = 2.0f,
            )
        assertEquals(250f, maxX)
        assertEquals(0f, maxY)
    }

    @Test
    fun testScaleFiveClampedBounds() {
        val (maxX, maxY) =
            computeFittedPanBounds(
                containerWidth = 800f,
                containerHeight = 600f,
                contentAspectRatio = 4f / 3f,
                scale = 5.0f,
            )
        // 800 * 5 = 4000; (4000 - 800) / 2 = 1600
        assertEquals(1600f, maxX)
        // 600 * 5 = 3000; (3000 - 600) / 2 = 1200
        assertEquals(1200f, maxY)
    }

    @Test
    fun testNonFiniteOrNullAspectRatioFallback() {
        val (maxX, maxY) =
            computeFittedPanBounds(
                containerWidth = 1000f,
                containerHeight = 500f,
                contentAspectRatio = null,
                scale = 2.0f,
            )
        // Falls back to container aspect (2.0)
        assertEquals(500f, maxX)
        assertEquals(250f, maxY)

        val (maxXNan, maxYNan) =
            computeFittedPanBounds(
                containerWidth = 1000f,
                containerHeight = 500f,
                contentAspectRatio = Float.NaN,
                scale = 2.0f,
            )
        assertEquals(500f, maxXNan)
        assertEquals(250f, maxYNan)
    }
}
