package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import org.junit.Assert.*
import org.junit.Test

class Y700LandscapeLayoutTest {
    private fun Rect.overlaps(other: Rect) = x < other.right && right > other.x && y < other.bottom && bottom > other.y

    @Test fun `Y700 screens retain 4 by 3 and controls never cover screens`() {
        for (density in listOf(1f, 2f, 2.55f, 3.25f)) {
            for ((width, height) in listOf(3040 to 1904, 1520 to 952, 960 to 600, 960 to 1904)) {
                for (insets in listOf(Insets.Zero, Insets(52, 24, 8, 48), Insets(8, 24, 52, 48))) {
                    for (gap in listOf(0, 8, 48)) {
                        val components = Y700LandscapeLayout.build(width, height, insets, density, gap).components!!
                        val safe = Rect(insets.left, insets.top, width - insets.left - insets.right, height - insets.top - insets.bottom)
                        assertTrue(components.all { safe.contains(it.rect) && it.rect.width > 0 && it.rect.height > 0 })
                        assertEquals(components.size, components.map { it.component }.distinct().size)
                        val screens = components.filter { it.isScreen() }
                        assertEquals(2, screens.size)
                        screens.forEach { assertEquals(it.rect.width * 3, it.rect.height * 4) }
                        assertEquals(screens[0].rect.width, screens[1].rect.width)
                        assertTrue(screens[0].rect.bottom <= screens[1].rect.y)
                        for (i in components.indices) for (j in i + 1 until components.size) {
                            assertFalse("${components[i].component} overlaps ${components[j].component} at $width x $height / $density", components[i].rect.overlaps(components[j].rect))
                        }
                    }
                }
            }
        }
    }

    @Test fun `primary controls have comfortable touch targets at native resolution`() {
        val components = Y700LandscapeLayout.build(3040, 1904, Insets.Zero, 2.55f).components!!
        components.filterNot { it.isScreen() }.forEach { assertTrue(it.rect.width / 2.55f >= 47f) }
        assertTrue(components.first { it.component == LayoutComponent.DPAD }.rect.width / 2.55f >= 140f)
    }

    @Test fun `transient empty window does not produce invalid components`() {
        assertTrue(Y700LandscapeLayout.build(0, 0, Insets.Zero, 2f).components!!.isEmpty())
    }
}
