package me.magnum.melonds.domain.model.layout

import java.util.UUID

data class LayoutConfiguration(
    val id: UUID?,
    val name: String?,
    val type: LayoutType,
    val orientation: LayoutOrientation,
    val useCustomOpacity: Boolean,
    val opacity: Int,
    val layoutVariants: Map<UILayoutVariant, UILayout>,
    val preset: LayoutPreset = LayoutPreset.DEFAULT,
    val screenGapDp: Int = 8,
    val outerMarginDp: Int = 12,
) {

    val isEditable: Boolean
        get() = type == LayoutType.CUSTOM || id == MAXIMIZED_STACK_ID

    companion object {
        val DEFAULT_ID = UUID(0, 0)
        val MAXIMIZED_STACK_ID = UUID(0, 3)

        fun centeredDefault(name: String?) = LayoutConfiguration(
            id = MAXIMIZED_STACK_ID,
            name = name,
            type = LayoutType.DEFAULT,
            orientation = LayoutOrientation.LANDSCAPE,
            useCustomOpacity = true,
            opacity = 85,
            layoutVariants = emptyMap(),
            preset = LayoutPreset.MAXIMIZED_STACK,
            screenGapDp = 0,
            outerMarginDp = 0,
        )

        fun newCustom(): LayoutConfiguration {
            return LayoutConfiguration(
                id = null,
                name = null,
                type = LayoutType.CUSTOM,
                orientation = LayoutOrientation.LANDSCAPE,
                useCustomOpacity = false,
                opacity = 50,
                layoutVariants = emptyMap(),
            )
        }
    }

    // Empty constructor to include defaults that help in migrations
    constructor() : this(null, null, LayoutType.CUSTOM, LayoutOrientation.FOLLOW_SYSTEM, false, 50, emptyMap())

    enum class LayoutType {
        DEFAULT,
        CUSTOM
    }

    enum class LayoutOrientation {
        FOLLOW_SYSTEM,
        PORTRAIT,
        LANDSCAPE
    }
}
