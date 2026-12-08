package org.yuzu.yuzu_emu.fragments

import androidx.navigation.NavDirections
import kotlin.Boolean
import org.yuzu.yuzu_emu.SettingsSubscreenNavigationDirections
import org.yuzu.yuzu_emu.features.settings.ui.SettingsSubscreen
import org.yuzu.yuzu_emu.model.Game

public class CabinetLauncherDialogFragmentDirections private constructor() {
  public companion object {
    public fun actionGlobalEmulationActivity(game: Game? = null, custom: Boolean = false):
        NavDirections = SettingsSubscreenNavigationDirections.actionGlobalEmulationActivity(game,
        custom)

    public fun actionGlobalSettingsSubscreenActivity(destination: SettingsSubscreen, game: Game? =
        null): NavDirections =
        SettingsSubscreenNavigationDirections.actionGlobalSettingsSubscreenActivity(destination,
        game)
  }
}
