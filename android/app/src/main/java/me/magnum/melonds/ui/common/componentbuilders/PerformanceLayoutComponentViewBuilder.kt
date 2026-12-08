package me.magnum.melonds.ui.common.componentbuilders

import android.content.Context
import android.view.View
import me.magnum.melonds.R
import me.magnum.melonds.ui.common.LayoutComponentViewBuilder
import me.magnum.melonds.ui.common.PerformanceInfoView

class PerformanceLayoutComponentViewBuilder(private val preview: Boolean = false) : LayoutComponentViewBuilder() {
    override fun build(context: Context): View = PerformanceInfoView(context).apply {
        if (preview) setText(context.getString(R.string.performance_component_preview))
    }

    override fun getAspectRatio() = 2.5f
}
