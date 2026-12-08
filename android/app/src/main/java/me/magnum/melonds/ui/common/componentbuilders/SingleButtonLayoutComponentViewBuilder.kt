package me.magnum.melonds.ui.common.componentbuilders

import android.content.Context
import android.view.View
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources
import me.magnum.melonds.R
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.ui.common.LayoutComponentViewBuilder
import me.magnum.melonds.ui.common.Y700ControlDrawable

class SingleButtonLayoutComponentViewBuilder(private val layoutComponent: LayoutComponent) : LayoutComponentViewBuilder() {
    override fun build(context: Context): View {
        if (layoutComponent == LayoutComponent.BUTTON_CHEAT_MENU) {
            return ImageView(context).apply {
                setImageResource(R.drawable.button_cheat_pokeball)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = context.getString(R.string.input_cheat_menu)
            }
        }
        val (label, shape) = when (layoutComponent) {
            LayoutComponent.BUTTON_FAST_FORWARD_2X -> "2×" to Y700ControlDrawable.Shape.ROUND
            LayoutComponent.BUTTON_FAST_FORWARD_3X -> "3×" to Y700ControlDrawable.Shape.ROUND
            LayoutComponent.BUTTON_FAST_FORWARD_4X -> "4×" to Y700ControlDrawable.Shape.ROUND
            LayoutComponent.BUTTON_FAST_FORWARD_5X -> "5×" to Y700ControlDrawable.Shape.ROUND
            LayoutComponent.BUTTON_L -> "L" to Y700ControlDrawable.Shape.SHOULDER
            LayoutComponent.BUTTON_R -> "R" to Y700ControlDrawable.Shape.SHOULDER
            LayoutComponent.BUTTON_START -> context.getString(R.string.input_start) to Y700ControlDrawable.Shape.PILL
            LayoutComponent.BUTTON_SELECT -> context.getString(R.string.input_select) to Y700ControlDrawable.Shape.PILL
            else -> null to Y700ControlDrawable.Shape.ROUND
        }
        return ImageView(context).apply {
            val icon = if (label == null) AppCompatResources.getDrawable(context, getInputDrawable())?.mutate() else null
            setImageDrawable(Y700ControlDrawable(icon, label, shape))
            contentDescription = context.getString(me.magnum.melonds.utils.getLayoutComponentName(layoutComponent))
        }
    }

    override fun getAspectRatio() = 1f

    private fun getInputDrawable(): Int {
        return when (layoutComponent) {
            LayoutComponent.BUTTON_L -> R.drawable.button_l
            LayoutComponent.BUTTON_R -> R.drawable.button_r
            LayoutComponent.BUTTON_START -> R.drawable.button_start
            LayoutComponent.BUTTON_SELECT -> R.drawable.button_select
            LayoutComponent.BUTTON_HINGE -> R.drawable.y700_button_toggle_lid
            LayoutComponent.BUTTON_PAUSE -> R.drawable.y700_button_pause
            LayoutComponent.BUTTON_FAST_FORWARD_TOGGLE -> R.drawable.y700_button_fast_forward
            LayoutComponent.BUTTON_TOGGLE_SOFT_INPUT -> R.drawable.y700_button_touch
            LayoutComponent.BUTTON_RESET -> R.drawable.y700_button_reset
            LayoutComponent.BUTTON_SWAP_SCREENS -> R.drawable.y700_button_swap_screens
            LayoutComponent.BUTTON_QUICK_SAVE -> R.drawable.y700_button_quick_save
            LayoutComponent.BUTTON_QUICK_LOAD -> R.drawable.y700_button_quick_load
            LayoutComponent.BUTTON_REWIND -> R.drawable.y700_button_rewind
            LayoutComponent.BUTTON_RETURN_TO_MAIN -> R.drawable.button_return_to_main
            LayoutComponent.BUTTON_MICROPHONE_TOGGLE -> R.drawable.y700_button_microphone
            else -> -1
        }
    }
}
