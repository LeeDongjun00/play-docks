package org.yuzu.yuzu_emu

import android.os.Bundle
import android.os.Parcelable
import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import java.io.Serializable
import java.lang.UnsupportedOperationException
import kotlin.Boolean
import kotlin.Int
import kotlin.Suppress
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.features.settings.ui.SettingsSubscreen
import org.yuzu.yuzu_emu.model.Game

public class HomeNavigationDirections private constructor() {
  private data class ActionGlobalEmulationActivity(
    public val game: Game? = null,
    public val custom: Boolean = false,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_global_emulationActivity

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable?)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable?)
        }
        result.putBoolean("custom", this.custom)
        return result
      }
  }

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

  private data class ActionGlobalSettingsSubscreenActivity(
    public val destination: SettingsSubscreen,
    public val game: Game? = null,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_global_settingsSubscreenActivity

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
          result.putParcelable("destination", this.destination as Parcelable)
        } else if (Serializable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
          result.putSerializable("destination", this.destination as Serializable)
        } else {
          throw UnsupportedOperationException(SettingsSubscreen::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable?)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable?)
        }
        return result
      }
  }

  private data class ActionGlobalPerGamePropertiesFragment(
    public val game: Game,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_global_perGamePropertiesFragment

    public override val arguments: Bundle
      @Suppress("CAST_NEVER_SUCCEEDS")
      get() {
        val result = Bundle()
        if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
          result.putParcelable("game", this.game as Parcelable)
        } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
          result.putSerializable("game", this.game as Serializable)
        } else {
          throw UnsupportedOperationException(Game::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        return result
      }
  }

  public companion object {
    public fun actionGamesFragmentToHomeSettingsFragment(): NavDirections =
        ActionOnlyNavDirections(R.id.action_gamesFragment_to_homeSettingsFragment)

    public fun actionGlobalEmulationActivity(game: Game? = null, custom: Boolean = false):
        NavDirections = ActionGlobalEmulationActivity(game, custom)

    public fun actionGlobalSettingsActivity(game: Game?, menuTag: Settings.MenuTag): NavDirections =
        ActionGlobalSettingsActivity(game, menuTag)

    public fun actionGlobalSettingsSubscreenActivity(destination: SettingsSubscreen, game: Game? =
        null): NavDirections = ActionGlobalSettingsSubscreenActivity(destination, game)

    public fun actionGlobalPerGamePropertiesFragment(game: Game): NavDirections =
        ActionGlobalPerGamePropertiesFragment(game)
  }
}
