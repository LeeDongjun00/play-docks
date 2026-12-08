package org.yuzu.yuzu_emu.fragments

import androidx.navigation.NavDirections
import org.yuzu.yuzu_emu.EmulationNavigationDirections
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.model.Game

public class EmulationFragmentDirections private constructor() {
  public companion object {
    public fun actionGlobalSettingsActivity(game: Game?, menuTag: Settings.MenuTag): NavDirections =
        EmulationNavigationDirections.actionGlobalSettingsActivity(game, menuTag)
  }
}
