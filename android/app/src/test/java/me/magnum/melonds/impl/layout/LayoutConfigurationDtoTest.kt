package me.magnum.melonds.impl.layout

import com.google.gson.Gson
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.model.layout.LayoutPreset
import me.magnum.melonds.impl.dtos.layout.LayoutConfigurationDto
import org.junit.Assert.*
import org.junit.Test

class LayoutConfigurationDtoTest {
    @Test fun `legacy layouts load without preset fields`() {
        val json = """{"type":"CUSTOM","orientation":"LANDSCAPE","useCustomOpacity":false,"opacity":50,"layoutVariants":[]}"""
        val model = Gson().fromJson(json, LayoutConfigurationDto::class.java).toModel()
        assertEquals(LayoutPreset.DEFAULT, model.preset)
        assertEquals(8, model.screenGapDp)
    }
    @Test fun `Y700 layout settings survive saving and loading`() {
        val model = LayoutConfiguration.newCustom().copy(preset = LayoutPreset.Y700_LANDSCAPE, screenGapDp = 24, outerMarginDp = 20)
        val gson = Gson()
        val restored = gson.fromJson(gson.toJson(LayoutConfigurationDto.fromModel(model)), LayoutConfigurationDto::class.java).toModel()
        assertEquals(model, restored)
    }
}
