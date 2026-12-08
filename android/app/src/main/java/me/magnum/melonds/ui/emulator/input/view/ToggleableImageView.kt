package me.magnum.melonds.ui.emulator.input.view

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.content.res.AppCompatResources
import me.magnum.melonds.ui.common.Y700ControlDrawable

class ToggleableImageView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {

    var enabledDrawable: Int? = null
    var disabledDrawable: Int? = null
    var usePhysicalButtonStyle = false
    var buttonLabel: String? = null

    fun setToggleState(enabled: Boolean) {
        val drawable = if (enabled) enabledDrawable else disabledDrawable
        if (buttonLabel != null) {
            setImageDrawable(Y700ControlDrawable(label = buttonLabel, active = enabled))
        } else if (drawable != null) {
            if (usePhysicalButtonStyle) {
                val icon = AppCompatResources.getDrawable(context, drawable)?.mutate()
                setImageDrawable(Y700ControlDrawable(icon = icon, active = enabled))
            } else {
                setImageResource(drawable)
            }
        }
    }
}
