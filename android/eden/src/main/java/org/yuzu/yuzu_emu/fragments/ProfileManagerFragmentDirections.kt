package org.yuzu.yuzu_emu.fragments

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import kotlin.Boolean
import org.yuzu.yuzu_emu.R
import org.yuzu.yuzu_emu.SettingsSubscreenNavigationDirections
import org.yuzu.yuzu_emu.features.settings.ui.SettingsSubscreen
import org.yuzu.yuzu_emu.model.Game

public class ProfileManagerFragmentDirections private constructor() {
  public companion object {
    public fun actionProfileManagerFragmentToNewUserDialog(): NavDirections =
        ActionOnlyNavDirections(R.id.action_profileManagerFragment_to_newUserDialog)

    public fun actionGlobalEmulationActivity(game: Game? = null, custom: Boolean = false):
        NavDirections = SettingsSubscreenNavigationDirections.actionGlobalEmulationActivity(game,
        custom)

    public fun actionGlobalSettingsSubscreenActivity(destination: SettingsSubscreen, game: Game? =
        null): NavDirections =
        SettingsSubscreenNavigationDirections.actionGlobalSettingsSubscreenActivity(destination,
        game)
  }
}
