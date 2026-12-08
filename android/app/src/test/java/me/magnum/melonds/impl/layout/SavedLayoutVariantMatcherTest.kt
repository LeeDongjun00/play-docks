package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.*
import me.magnum.melonds.domain.model.ui.Orientation
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID
import kotlin.math.abs

class SavedLayoutVariantMatcherTest {
    private val display = LayoutDisplay(0, LayoutDisplay.Type.BUILT_IN, 3040, 1904)
    private val editor = UILayoutVariant(Point(3040, 1904), Insets.Zero, Orientation.LANDSCAPE, emptyList(), LayoutDisplayPair(display, null))
    private val background = UUID(1, 2)
    private val savedLayout = UILayout(
        ScreenLayout(background, BackgroundMode.FIT_TOP, listOf(
            PositionedLayoutComponent(Rect(912, 0, 1216, 912), LayoutComponent.TOP_SCREEN, 0.7f, true),
            PositionedLayoutComponent(Rect(912, 912, 1216, 912), LayoutComponent.BOTTOM_SCREEN),
            PositionedLayoutComponent(Rect(200, 1400, 300, 300), LayoutComponent.DPAD),
        )),
        ScreenLayout(),
    )

    @Test fun `gesture inset difference reuses saved stacked layout instead of default landscape`() {
        val game = editor.copy(uiInsets = Insets(0, 0, 0, 80))
        val result = SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to savedLayout), game)!!
        val components = result.mainScreenLayout.components!!
        val top = components.first { it.component == LayoutComponent.TOP_SCREEN }.rect
        val bottom = components.first { it.component == LayoutComponent.BOTTOM_SCREEN }.rect
        assertEquals(top.x, bottom.x)
        assertEquals(top.width, bottom.width)
        assertEquals(top.bottom, bottom.y)
        assertTrue(top.x > 0)
        assertTrue(bottom.bottom <= 1824)
        assertTrue(abs(top.width.toDouble() / top.height - 4.0 / 3) < 0.003)
        assertEquals(background, result.mainScreenLayout.backgroundId)
        assertEquals(BackgroundMode.FIT_TOP, result.mainScreenLayout.backgroundMode)
        assertEquals(0.7f, components.first().alpha)
        assertTrue(components.first().onTop)
    }

    @Test fun `editor and game window height differences preserve every saved component`() {
        val game = editor.copy(uiSize = Point(3040, 1824), uiInsets = Insets(24, 0, 24, 48))
        val result = SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to savedLayout), game)!!
        val safe = Rect(24, 0, 2992, 1776)
        assertEquals(savedLayout.mainScreenLayout.components!!.map { it.component }, result.mainScreenLayout.components!!.map { it.component })
        assertTrue(result.mainScreenLayout.components.all { safe.contains(it.rect) })
        assertSame(savedLayout.secondaryScreenLayout, result.secondaryScreenLayout)
    }

    @Test fun `an exact saved canvas is unchanged`() {
        assertSame(savedLayout, SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to savedLayout), editor))
    }

    @Test fun `opposite cutout edges adapt without losing the saved layout`() {
        val left = editor.copy(uiInsets = Insets(80, 0, 0, 0))
        val right = editor.copy(uiInsets = Insets(0, 0, 80, 0))
        val result = SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(left to savedLayout), right)!!
        assertEquals(savedLayout.mainScreenLayout.components!!.first().rect.x - 80, result.mainScreenLayout.components!!.first().rect.x)
    }

    @Test fun `a portrait or secondary display layout is not reused for a landscape single display`() {
        val portrait = editor.copy(orientation = Orientation.PORTRAIT, uiSize = Point(1904, 3040))
        val dual = editor.copy(displays = LayoutDisplayPair(display, LayoutDisplay(2, LayoutDisplay.Type.EXTERNAL, 1920, 1080)))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(portrait to savedLayout, dual to savedLayout), editor))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to savedLayout), dual))
    }

    @Test fun `the closest saved size wins over the first map entry`() {
        val smaller = editor.copy(uiSize = Point(1520, 952))
        val otherLayout = savedLayout.copy(mainScreenLayout = ScreenLayout(emptyList()))
        val game = editor.copy(uiSize = Point(3040, 1872))
        val result = SavedLayoutVariantMatcher.findSingleDisplayLayout(linkedMapOf(smaller to otherLayout, editor to savedLayout), game)!!
        assertEquals(3, result.mainScreenLayout.components!!.size)
    }

    @Test fun `folded and unfolded canvases remain separate`() {
        val folded = editor.copy(folds = listOf(ScreenFold(Orientation.PORTRAIT, ScreenFold.FoldType.GAP, Rect(1500, 0, 40, 1904))))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(folded to savedLayout), editor))
    }

    @Test fun `empty or invalid windows are not used as adaptation sources`() {
        val invalid = editor.copy(uiSize = Point(0, 0))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(invalid to savedLayout), editor))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to savedLayout), invalid))
    }

    @Test fun `null and deliberately empty component lists are preserved`() {
        val game = editor.copy(uiInsets = Insets(0, 0, 0, 80))
        val defaultComponents = savedLayout.copy(mainScreenLayout = ScreenLayout())
        val noComponents = savedLayout.copy(mainScreenLayout = ScreenLayout(emptyList()))
        assertNull(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to defaultComponents), game)!!.mainScreenLayout.components)
        assertTrue(SavedLayoutVariantMatcher.findSingleDisplayLayout(mapOf(editor to noComponents), game)!!.mainScreenLayout.components!!.isEmpty())
    }
}
