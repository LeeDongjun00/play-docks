package org.yuzu.yuzu_emu.fragments

import androidx.navigation.NavDirections
import kotlin.Boolean
import org.yuzu.yuzu_emu.HomeNavigationDirections
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.features.settings.ui.SettingsSubscreen
import org.yuzu.yuzu_emu.model.Game

public class HomeSettingsFragmentDirections private constructor() {
  public companion object {
    public fun actionGamesFragmentToHomeSettingsFragment(): NavDirections =
        HomeNavigationDirections.actionGamesFragmentToHomeSettingsFragment()

    public fun actionGlobalEmulationActivity(game: Game? = null, custom: Boolean = false):
        NavDirections = HomeNavigationDirections.actionGlobalEmulationActivity(game, custom)

    public fun actionGlobalSettingsActivity(game: Game?, menuTag: Settings.MenuTag): NavDirections =
        HomeNavigationDirections.actionGlobalSettingsActivity(game, menuTag)

    public fun actionGlobalSettingsSubscreenActivity(destination: SettingsSubscreen, game: Game? =
        null): NavDirections =
        HomeNavigationDirections.actionGlobalSettingsSubscreenActivity(destination, game)

    public fun actionGlobalPerGamePropertiesFragment(game: Game): NavDirections =
        HomeNavigationDirections.actionGlobalPerGamePropertiesFragment(game)
  }
}
