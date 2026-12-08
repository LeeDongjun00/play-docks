package me.magnum.melonds.impl.dtos.layout

import com.google.gson.annotations.SerializedName
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.model.layout.LayoutPreset
import me.magnum.melonds.utils.enumValueOfIgnoreCase
import java.util.UUID

data class LayoutConfigurationDto(
    @SerializedName("id")
    val id: String?,
    @SerializedName("name")
    val name: String?,
    @SerializedName("type")
    val type: String,
    @SerializedName("orientation")
    val orientation: String,
    @SerializedName("useCustomOpacity")
    val useCustomOpacity: Boolean,
    @SerializedName("opacity")
    val opacity: Int,
    @SerializedName("layoutVariants")
    val layoutVariants: List<LayoutEntryDto>,
    @SerializedName("preset")
    val preset: String? = null,
    @SerializedName("screenGapDp")
    val screenGapDp: Int? = null,
    @SerializedName("outerMarginDp")
    val outerMarginDp: Int? = null,
) {

    companion object {
        fun fromModel(layoutConfiguration: LayoutConfiguration): LayoutConfigurationDto {
            return LayoutConfigurationDto(
                layoutConfiguration.id?.toString(),
                layoutConfiguration.name,
                layoutConfiguration.type.name,
                layoutConfiguration.orientation.name,
                layoutConfiguration.useCustomOpacity,
                layoutConfiguration.opacity,
                layoutConfiguration.layoutVariants.map {
                    LayoutEntryDto(UILayoutVariantDto.fromModel(it.key), UILayoutDto.fromModel(it.value))
                },
                layoutConfiguration.preset.name,
                layoutConfiguration.screenGapDp,
                layoutConfiguration.outerMarginDp,
            )
        }
    }

    fun toModel(): LayoutConfiguration {
        return LayoutConfiguration(
            id?.let { UUID.fromString(it) },
            name,
            enumValueOfIgnoreCase(type),
            enumValueOfIgnoreCase(orientation),
            useCustomOpacity,
            opacity,
            layoutVariants.associate {
                it.variant.toModel() to it.layout.toModel()
            },
            LayoutPreset.entries.firstOrNull { it.name.equals(preset, ignoreCase = true) }
                ?: if (preset.equals("TABLET_LANDSCAPE", ignoreCase = true)) LayoutPreset.Y700_LANDSCAPE else LayoutPreset.DEFAULT,
            (screenGapDp ?: 8).coerceIn(0, 48),
            (outerMarginDp ?: 12).coerceIn(0, 48),
        )
    }

    data class LayoutEntryDto(
        @SerializedName("variant")
        val variant: UILayoutVariantDto,
        @SerializedName("layout")
        val layout: UILayoutDto,
    )
}
