package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.ScreenLayout
import me.magnum.melonds.domain.model.layout.UILayout
import me.magnum.melonds.domain.model.layout.UILayoutVariant
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Matches the editor's saved canvas to the runtime window, including older saved layouts. */
internal object SavedLayoutVariantMatcher {
    fun findSingleDisplayLayout(saved: Map<UILayoutVariant, UILayout>, target: UILayoutVariant): UILayout? {
        if (target.displays.secondaryScreenDisplay != null) return null
        val targetBounds = safeBounds(target) ?: return null
        val match = saved.entries.asSequence().filter { (source, _) ->
            source.orientation == target.orientation && source.folds == target.folds &&
                source.displays.secondaryScreenDisplay == null &&
                source.displays.mainScreenDisplay.id == target.displays.mainScreenDisplay.id &&
                source.displays.mainScreenDisplay.type == target.displays.mainScreenDisplay.type &&
                safeBounds(source) != null
        }.minWithOrNull(
            compareBy<Map.Entry<UILayoutVariant, UILayout>> { if (it.key.uiSize == target.uiSize) 0 else 1 }
                .thenBy {
                    val bounds = safeBounds(it.key)!!
                    abs(bounds.width.toDouble() / targetBounds.width - 1) +
                        abs(bounds.height.toDouble() / targetBounds.height - 1)
                }
                .thenBy {
                    val insets = it.key.uiInsets
                    abs(insets.left - target.uiInsets.left) + abs(insets.top - target.uiInsets.top) +
                        abs(insets.right - target.uiInsets.right) + abs(insets.bottom - target.uiInsets.bottom)
                },
        ) ?: return null

        val sourceBounds = safeBounds(match.key)!!
        if (sourceBounds == targetBounds) return match.value
        val scale = min(targetBounds.width.toDouble() / sourceBounds.width, targetBounds.height.toDouble() / sourceBounds.height)
        val offsetX = targetBounds.x + (targetBounds.width - sourceBounds.width * scale) / 2
        val offsetY = targetBounds.y + (targetBounds.height - sourceBounds.height * scale) / 2

        fun adapt(layout: ScreenLayout): ScreenLayout = layout.copy(components = layout.components?.map { component ->
            val rect = component.rect
            val left = ((rect.x - sourceBounds.x) * scale + offsetX).roundToInt()
            val top = ((rect.y - sourceBounds.y) * scale + offsetY).roundToInt()
            val right = ((rect.right - sourceBounds.x) * scale + offsetX).roundToInt()
            val bottom = ((rect.bottom - sourceBounds.y) * scale + offsetY).roundToInt()
            component.copy(rect = Rect(left, top, (right - left).coerceAtLeast(if (rect.width > 0) 1 else 0),
                (bottom - top).coerceAtLeast(if (rect.height > 0) 1 else 0)))
        })

        // Only the main display changes. Backgrounds and manually hidden/null components are preserved.
        return match.value.copy(mainScreenLayout = adapt(match.value.mainScreenLayout))
    }

    private fun safeBounds(variant: UILayoutVariant): Rect? {
        val insets = variant.uiInsets
        val width = variant.uiSize.x - insets.left - insets.right
        val height = variant.uiSize.y - insets.top - insets.bottom
        if (width <= 0 || height <= 0) return null
        return Rect(insets.left, insets.top, width, height)
    }
}
