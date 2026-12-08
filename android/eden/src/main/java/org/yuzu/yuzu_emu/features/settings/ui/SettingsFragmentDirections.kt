package org.yuzu.yuzu_emu.features.settings.ui

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import org.yuzu.yuzu_emu.R
import org.yuzu.yuzu_emu.SettingsNavigationDirections
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.model.Game

public class SettingsFragmentDirections private constructor() {
  public companion object {
    public fun actionSettingsFragmentToSettingsSearchFragment(): NavDirections =
        ActionOnlyNavDirections(R.id.action_settingsFragment_to_settingsSearchFragment)

    public fun actionGlobalSettingsFragment(menuTag: Settings.MenuTag, game: Game?): NavDirections =
        SettingsNavigationDirections.actionGlobalSettingsFragment(menuTag, game)

    public fun actionSettingsFragmentToFreedrenoSettingsFragment(game: Game? = null): NavDirections
        = SettingsNavigationDirections.actionSettingsFragmentToFreedrenoSettingsFragment(game)
  }
}
