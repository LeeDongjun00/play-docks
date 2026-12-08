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

public class EmulationNavigationDirections private constructor() {
  private data class ActionGlobalSettingsActivity(
    public val game: Game?,
    public val menuTag: Settings.MenuTag,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_global_settingsActivity

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable?)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable?)
        } else {
          throw UnsupportedOperationException(Game::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (Parcelable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          result.putParcelable("menuTag", this.menuTag as Parcelable)
        } else if (Serializable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          result.putSerializable("menuTag", this.menuTag as Serializable)
        } else {
          throw UnsupportedOperationException(Settings.MenuTag::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        return result
      }
  }

  public companion object {
    public fun actionGlobalSettingsActivity(game: Game?, menuTag: Settings.MenuTag): NavDirections =
        ActionGlobalSettingsActivity(game, menuTag)
  }
}
