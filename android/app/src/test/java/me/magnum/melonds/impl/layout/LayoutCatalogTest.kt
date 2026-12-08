package me.magnum.melonds.impl.layout

import com.google.gson.Gson
import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.*
import me.magnum.melonds.domain.model.ui.Orientation
import me.magnum.melonds.impl.dtos.layout.LayoutConfigurationDto
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class LayoutCatalogTest {
    private val centered = LayoutConfiguration.centeredDefault("default")
    private val original = centered.copy(id = LayoutConfiguration.DEFAULT_ID, name = "Y700", preset = LayoutPreset.Y700_LANDSCAPE)
    private val builtIns = listOf(centered, original)
    private val custom = LayoutConfiguration.newCustom().copy(id = UUID(5, 7), name = "pokemon")
    private val variant = UILayoutVariant(
        Point(3040, 1904), Insets.Zero, Orientation.LANDSCAPE, emptyList(),
        LayoutDisplayPair(LayoutDisplay(0, LayoutDisplay.Type.BUILT_IN, 3040, 1904), null),
    )

    @Test fun `default is directly editable while other built-ins remain protected`() {
        assertTrue(centered.isEditable)
        assertTrue(custom.isEditable)
        assertFalse(original.isEditable)
        assertFalse(original.copy(id = UUID(0, 2)).isEditable)
        assertFalse(original.copy(id = null).isEditable)
    }

    @Test fun `edited default survives JSON reload with one stable row and saved coordinates`() {
        val generated = Y700LandscapeLayout.build(3040, 1904, Insets.Zero, 2.5f, 0, 0, true)
        val home = Rect(210, 100, 160, 160)
        val baseComponents = generated.components!!
        val editedComponents = baseComponents.map {
            if (it.component == LayoutComponent.BUTTON_RETURN_TO_MAIN) it.copy(rect = home, alpha = .65f) else it
        }
        val edited = centered.copy(
            opacity = 92,
            layoutVariants = mapOf(variant to UILayout(generated.copy(components = editedComponents), ScreenLayout())),
        )
        val gson = Gson()
        val encoded = gson.toJson(LayoutCatalog.toPersist(listOf(edited, original, custom)).map(LayoutConfigurationDto::fromModel))
        val reloaded = gson.fromJson(encoded, Array<LayoutConfigurationDto>::class.java).map { it.toModel() }
        val restored = LayoutCatalog.restore(builtIns, reloaded)
        assertEquals(listOf(centered.id, original.id, custom.id), restored.map { it.id })
        assertEquals(edited, restored.first())
        val runtime = SavedLayoutVariantMatcher.findSingleDisplayLayout(restored.first().layoutVariants, variant)!!
        val runtimeComponents = runtime.mainScreenLayout.components!!
        assertEquals(home, runtimeComponents.single { it.component == LayoutComponent.BUTTON_RETURN_TO_MAIN }.rect)
        assertEquals(.65f, runtimeComponents.single { it.component == LayoutComponent.BUTTON_RETURN_TO_MAIN }.alpha)
        assertEquals(baseComponents.filter { it.isScreen() }, runtimeComponents.filter { it.isScreen() })
    }

    @Test fun `old installation without a default override retains existing custom layouts`() {
        val restored = LayoutCatalog.restore(builtIns, listOf(custom))
        assertEquals(listOf(centered, original, custom), restored)
        assertEquals(LayoutPreset.MAXIMIZED_STACK, restored.first().preset)
    }

    @Test fun `saved built-in overrides never create duplicate IDs or replace protected presets`() {
        val earlier = centered.copy(opacity = 60)
        val latest = centered.copy(opacity = 90, type = LayoutConfiguration.LayoutType.CUSTOM)
        val restored = LayoutCatalog.restore(builtIns, listOf(earlier, original.copy(opacity = 1), latest, custom))
        assertEquals(1, restored.count { it.id == centered.id })
        assertEquals(90, restored.first().opacity)
        assertEquals(LayoutConfiguration.LayoutType.DEFAULT, restored.first().type)
        assertEquals(original, restored[1])
        assertEquals(listOf(restored.first(), custom), LayoutCatalog.toPersist(restored))
    }
}
