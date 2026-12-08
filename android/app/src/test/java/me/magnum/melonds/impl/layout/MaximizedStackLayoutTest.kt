package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class MaximizedStackLayoutTest {
    private fun build(width: Int, height: Int, insets: Insets = Insets.Zero, density: Float = 2.5f) =
        Y700LandscapeLayout.build(width, height, insets, density, 0, 0, maximizeScreens = true).components!!

    @Test fun `native Y700 default has identical centered 1268 by 951 screens with no gap`() {
        val screens = build(3040, 1904).filter { it.isScreen() }
        assertEquals(Rect(886, 1, 1268, 951), screens[0].rect)
        assertEquals(Rect(886, 952, 1268, 951), screens[1].rect)
    }

    @Test fun `screen pair is centered maximal and exactly 4 by 3 for every safe area`() {
        for ((width, height) in listOf(3040 to 1904, 3040 to 1824, 1520 to 952, 960 to 600, 960 to 1904)) {
            for (insets in listOf(Insets.Zero, Insets(48, 17, 8, 63), Insets(8, 17, 48, 63))) {
                val screens = build(width, height, insets).filter { it.isScreen() }
                val top = screens[0].rect
                val bottom = screens[1].rect
                val safeWidth = width - insets.left - insets.right
                val safeHeight = height - insets.top - insets.bottom
                assertEquals(top.width, bottom.width)
                assertEquals(top.height, bottom.height)
                assertEquals(top.width * 3, top.height * 4)
                assertEquals(top.x, bottom.x)
                assertEquals(top.bottom, bottom.y)
                assertTrue(abs((top.x - insets.left) - (width - insets.right - top.right)) <= 1)
                assertTrue(abs((top.y - insets.top) - (height - insets.bottom - bottom.bottom)) <= 1)
                val nextScale = top.width / 4 + 1
                assertTrue(nextScale * 4 > safeWidth || nextScale * 6 > safeHeight)
            }
        }
    }

    @Test fun `controls remain beside the maximized screens on landscape tablet windows`() {
        for (density in listOf(1f, 2.5f, 3.25f)) {
            for ((width, height) in listOf(3040 to 1904, 1520 to 952, 960 to 600)) {
                val components = build(width, height, density = density)
                val screens = components.filter { it.isScreen() }
                val controls = components.filterNot { it.isScreen() }
                assertTrue(controls.any { it.component == LayoutComponent.DPAD })
                assertTrue(controls.any { it.component == LayoutComponent.BUTTONS })
                assertTrue(components.all { Rect(0, 0, width, height).contains(it.rect) })
                for (control in controls) for (screen in screens) {
                    assertTrue(control.rect.right <= screen.rect.x || control.rect.x >= screen.rect.right)
                }
            }
        }
    }

    @Test fun `screen size and position do not vary with Android display density`() {
        val reference = build(3040, 1904).filter { it.isScreen() }
        for (density in listOf(1f, 1.5f, 2f, 3.25f, 4f)) {
            assertEquals(reference, build(3040, 1904, density = density).filter { it.isScreen() })
        }
    }

    @Test fun `home and pause have separate touch targets above the left controls`() {
        for ((width, height) in listOf(3040 to 1904, 1520 to 952, 960 to 600)) {
            for (density in listOf(1f, 2.5f, 3.25f)) {
                val components = build(width, height, density = density)
                val home = components.single { it.component == LayoutComponent.BUTTON_RETURN_TO_MAIN }.rect
                val pause = components.single { it.component == LayoutComponent.BUTTON_PAUSE }.rect
                val shoulder = components.single { it.component == LayoutComponent.BUTTON_L }.rect
                assertTrue(home.right < pause.x)
                assertEquals(home.y, pause.y)
                assertEquals(home.width, pause.width)
                assertTrue(home.bottom <= shoulder.y)
                if (width == 3040 && density == 2.5f) assertTrue(home.width >= 120)
            }
        }
    }
}
