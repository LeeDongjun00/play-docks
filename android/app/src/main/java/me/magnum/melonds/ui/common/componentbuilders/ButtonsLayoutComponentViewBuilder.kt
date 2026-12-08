package me.magnum.melonds.ui.common.componentbuilders

import android.content.Context
import android.view.View
import android.widget.ImageView
import me.magnum.melonds.R
import me.magnum.melonds.ui.common.LayoutComponentViewBuilder

class ButtonsLayoutComponentViewBuilder : LayoutComponentViewBuilder() {
    override fun build(context: Context): View {
        return ImageView(context).apply {
            setImageDrawable(me.magnum.melonds.ui.common.Y700GamepadDrawable(dpad = false))
            contentDescription = "A, B, X, Y"
        }
    }

    override fun getAspectRatio() = 1f
}
