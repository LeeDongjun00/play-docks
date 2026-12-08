package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.PositionedLayoutComponent
import me.magnum.melonds.domain.model.layout.ScreenLayout
import kotlin.math.min
import kotlin.math.roundToInt

/** Layout coordinates are physical pixels; control sizes use the current display density. */
object Y700LandscapeLayout {
    fun build(
        width: Int,
        height: Int,
        insets: Insets,
        density: Float,
        screenGapDp: Int = 8,
        outerMarginDp: Int = 12,
        maximizeScreens: Boolean = false,
    ): ScreenLayout {
        require(density.isFinite() && density > 0f)
        val safeWidth = width - insets.left - insets.right
        val safeHeight = height - insets.top - insets.bottom
        if (safeWidth < 16 || safeHeight < 16) return ScreenLayout(emptyList())

        fun dp(value: Int) = (value * density).roundToInt()
        val margin = dp(outerMarginDp.coerceIn(0, 48))
            .coerceIn(0, min((safeWidth - 16) / 2, (safeHeight - 16) / 2))
        val left = insets.left + margin
        val top = insets.top + margin
        val availableWidth = safeWidth - margin * 2
        val availableHeight = safeHeight - margin * 2
        val gap = dp(screenGapDp.coerceIn(0, 48)).coerceIn(0, availableHeight - 6)

        // One shared integer scale makes both screens identical and exactly 4:3.
        val widthLimit = if (maximizeScreens) availableWidth else availableWidth * 52 / 100
        val scale = min(widthLimit / 4, (availableHeight - gap) / 6).coerceAtLeast(1)
        val screenWidth = scale * 4
        val screenHeight = scale * 3
        val screenX = left + (availableWidth - screenWidth) / 2
        val screenY = top + (availableHeight - screenHeight * 2 - gap) / 2
        val railWidth = (availableWidth - screenWidth) / 2
        if (maximizeScreens && railWidth < dp(48)) {
            // A very narrow window can have no room beside the maximized screens.
            return ScreenLayout(listOf(
                PositionedLayoutComponent(Rect(screenX, screenY, screenWidth, screenHeight), LayoutComponent.TOP_SCREEN),
                PositionedLayoutComponent(Rect(screenX, screenY + screenHeight + gap, screenWidth, screenHeight), LayoutComponent.BOTTOM_SCREEN),
            ))
        }
        val leftCenter = left + railWidth / 2
        val rightCenter = left + availableWidth - railWidth / 2
        val padding = min(dp(8), railWidth / 12)
        val large = min(dp(144), min(railWidth - padding * 2, availableHeight / 3)).coerceAtLeast(1)
        val small = min(dp(48), min((railWidth - padding * 3) / 2, availableHeight / 10)).coerceAtLeast(1)
        val shoulder = min(dp(68), min(railWidth - padding * 2, availableHeight / 8)).coerceAtLeast(1)
        val utilityY = top + availableHeight * 72 / 100
        val mainY = top + availableHeight / 2 - large / 2
        val shoulderY = top + availableHeight / 5 - shoulder / 2

        return ScreenLayout(buildList {
            fun add(component: LayoutComponent, x: Int, y: Int, size: Int) {
                add(PositionedLayoutComponent(Rect(x, y, size, size), component))
            }
            add(PositionedLayoutComponent(Rect(screenX, screenY, screenWidth, screenHeight), LayoutComponent.TOP_SCREEN))
            add(PositionedLayoutComponent(Rect(screenX, screenY + screenHeight + gap, screenWidth, screenHeight), LayoutComponent.BOTTOM_SCREEN))
            add(LayoutComponent.DPAD, leftCenter - large / 2, mainY, large)
            add(LayoutComponent.BUTTONS, rightCenter - large / 2, mainY, large)
            add(LayoutComponent.BUTTON_L, leftCenter - shoulder / 2, shoulderY, shoulder)
            add(LayoutComponent.BUTTON_R, rightCenter - shoulder / 2, shoulderY, shoulder)
            if (maximizeScreens) {
                add(LayoutComponent.BUTTON_RETURN_TO_MAIN, leftCenter - small - padding / 2, top, small)
                add(LayoutComponent.BUTTON_PAUSE, leftCenter + padding / 2, top, small)
            } else {
                add(LayoutComponent.BUTTON_PAUSE, leftCenter - small / 2, top, small)
            }
            add(LayoutComponent.BUTTON_SWAP_SCREENS, rightCenter - small / 2, top, small)
            add(LayoutComponent.BUTTON_QUICK_SAVE, leftCenter - small - padding / 2, utilityY, small)
            add(LayoutComponent.BUTTON_QUICK_LOAD, leftCenter + padding / 2, utilityY, small)
            add(LayoutComponent.BUTTON_MICROPHONE_TOGGLE, rightCenter - small - padding / 2, utilityY, small)
            add(LayoutComponent.BUTTON_FAST_FORWARD_TOGGLE, rightCenter + padding / 2, utilityY, small)
            add(LayoutComponent.BUTTON_SELECT, leftCenter - small / 2, top + availableHeight - small, small)
            add(LayoutComponent.BUTTON_START, rightCenter - small / 2, top + availableHeight - small, small)
        })
    }
}
