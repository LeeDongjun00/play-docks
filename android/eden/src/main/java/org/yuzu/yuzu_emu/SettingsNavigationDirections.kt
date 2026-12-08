package org.yuzu.yuzu_emu

import android.os.Bundle
import android.os.Parcelable
import androidx.navigation.NavDirections
import java.io.Serializable
import java.lang.UnsupportedOperationException
import kotlin.Int
import kotlin.Suppress
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.model.Game

public class SettingsNavigationDirections private constructor() {
  private data class ActionGlobalSettingsFragment(
    public val menuTag: Settings.MenuTag,
    public val game: Game?,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_global_settingsFragment

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          result.putParcelable("menuTag", this.menuTag as Parcelable)
        } else if (Serializable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          result.putSerializable("menuTag", this.menuTag as Serializable)
        } else {
          throw UnsupportedOperationException(Settings.MenuTag::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable?)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable?)
        } else {
          throw UnsupportedOperationException(Game::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        return result
      }
  }

  private data class ActionSettingsFragmentToFreedrenoSettingsFragment(
    public val game: Game? = null,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_settingsFragment_to_freedrenoSettingsFragment

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable?)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable?)
        }
        return result
      }
  }

  public companion object {
    public fun actionGlobalSettingsFragment(menuTag: Settings.MenuTag, game: Game?): NavDirections =
        ActionGlobalSettingsFragment(menuTag, game)

    public fun actionSettingsFragmentToFreedrenoSettingsFragment(game: Game? = null): NavDirections
        = ActionSettingsFragmentToFreedrenoSettingsFragment(game)
  }
}
