package me.magnum.melonds.ui.emulator.input.componentbuilder

import android.content.Context
import android.view.View
import me.magnum.melonds.R
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.ui.common.LayoutComponentViewBuilder
import me.magnum.melonds.ui.emulator.input.view.ToggleableImageView

class ToggleableSingleButtonLayoutComponentViewBuilder(private val layoutComponent: LayoutComponent) : LayoutComponentViewBuilder() {

    override fun build(context: Context): View {
        return ToggleableImageView(context).apply {
            val drawables = getToggleableImageViewDrawables()
            enabledDrawable = drawables.first
            disabledDrawable = drawables.second
            usePhysicalButtonStyle = true
            buttonLabel = when (layoutComponent) {
                LayoutComponent.BUTTON_FAST_FORWARD_2X -> "2×"
                LayoutComponent.BUTTON_FAST_FORWARD_3X -> "3×"
                LayoutComponent.BUTTON_FAST_FORWARD_4X -> "4×"
                LayoutComponent.BUTTON_FAST_FORWARD_5X -> "5×"
                else -> null
            }
            setToggleState(layoutComponent == LayoutComponent.BUTTON_MICROPHONE_TOGGLE || layoutComponent == LayoutComponent.BUTTON_TOGGLE_SOFT_INPUT)
            contentDescription = context.getString(me.magnum.melonds.utils.getLayoutComponentName(layoutComponent))
        }
    }

    override fun getAspectRatio() = 1f

    private fun getToggleableImageViewDrawables(): Pair<Int?, Int?> {
        return when (layoutComponent) {
            LayoutComponent.BUTTON_FAST_FORWARD_TOGGLE -> R.drawable.y700_button_fast_forward to R.drawable.y700_button_fast_forward_disabled
            LayoutComponent.BUTTON_MICROPHONE_TOGGLE -> R.drawable.y700_button_microphone to R.drawable.y700_button_microphone_disabled
            LayoutComponent.BUTTON_TOGGLE_SOFT_INPUT -> R.drawable.y700_button_touch to R.drawable.y700_button_touch_disabled
            else -> null to null
        }
    }
}
