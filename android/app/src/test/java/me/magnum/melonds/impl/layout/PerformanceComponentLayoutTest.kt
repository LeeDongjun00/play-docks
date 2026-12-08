package me.magnum.melonds.impl.layout

import com.google.gson.Gson
import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.*
import me.magnum.melonds.domain.model.ui.Orientation
import me.magnum.melonds.impl.dtos.layout.LayoutConfigurationDto
import org.junit.Assert.*
import org.junit.Test

class PerformanceComponentLayoutTest {
    private val display = LayoutDisplay(0, LayoutDisplay.Type.BUILT_IN, 3040, 1904)
    private val variant = UILayoutVariant(Point(3040, 1904), Insets.Zero, Orientation.LANDSCAPE, emptyList(), LayoutDisplayPair(display, null))

    @Test fun `moved resized translucent performance component survives save reload and game adaptation`() {
        val initial = Y700LandscapeLayout.build(3040, 1904, Insets.Zero, 2.5f, 0, 0, true)
        val info = PositionedLayoutComponent(Rect(100, 350, 720, 300), LayoutComponent.PERFORMANCE_INFO, .65f, true)
        val edited = LayoutConfiguration.centeredDefault("default").copy(
            layoutVariants = mapOf(variant to UILayout(initial.copy(components = initial.components!! + info), ScreenLayout())),
        )
        val gson = Gson()
        val restored = gson.fromJson(gson.toJson(LayoutConfigurationDto.fromModel(edited)), LayoutConfigurationDto::class.java).toModel()
        assertEquals(edited, restored)
        val exact = restored.layoutVariants.getValue(variant).mainScreenLayout.components!!.single { it.component == LayoutComponent.PERFORMANCE_INFO }
        assertEquals(info, exact)
        val game = variant.copy(uiSize = Point(1520, 952))
        val scaled = SavedLayoutVariantMatcher.findSingleDisplayLayout(restored.layoutVariants, game)!!.mainScreenLayout.components!!
            .single { it.component == LayoutComponent.PERFORMANCE_INFO }
        assertEquals(Rect(50, 175, 360, 150), scaled.rect)
        assertEquals(.65f, scaled.alpha)
        assertTrue(scaled.onTop)
    }

    @Test fun `existing saved layouts and fresh presets never acquire forced performance info`() {
        for (maximize in listOf(false, true)) {
            val generated = Y700LandscapeLayout.build(3040, 1904, Insets.Zero, 2.5f, 0, 0, maximize)
            val existing = LayoutConfiguration.newCustom().copy(
                layoutVariants = mapOf(variant to UILayout(generated, ScreenLayout())),
            )
            val gson = Gson()
            val restored = gson.fromJson(gson.toJson(LayoutConfigurationDto.fromModel(existing)), LayoutConfigurationDto::class.java).toModel()
            assertEquals(existing, restored)
            assertFalse(restored.layoutVariants.getValue(variant).mainScreenLayout.components!!.any { it.component == LayoutComponent.PERFORMANCE_INFO })
        }
    }
}
