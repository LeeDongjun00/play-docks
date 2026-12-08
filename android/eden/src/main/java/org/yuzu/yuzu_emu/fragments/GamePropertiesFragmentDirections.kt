package org.yuzu.yuzu_emu.fragments

import android.os.Bundle
import android.os.Parcelable
import androidx.navigation.NavDirections
import java.io.Serializable
import java.lang.UnsupportedOperationException
import kotlin.Boolean
import kotlin.Int
import kotlin.Suppress
import org.yuzu.yuzu_emu.HomeNavigationDirections
import org.yuzu.yuzu_emu.R
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.features.settings.ui.SettingsSubscreen
import org.yuzu.yuzu_emu.model.Game

public class GamePropertiesFragmentDirections private constructor() {
  private data class ActionPerGamePropertiesFragmentToGameInfoFragment(
    public val game: Game,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_perGamePropertiesFragment_to_gameInfoFragment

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

  private data class ActionPerGamePropertiesFragmentToAddonsFragment(
    public val game: Game,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_perGamePropertiesFragment_to_addonsFragment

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

  private data class ActionPerGamePropertiesFragmentToDriverManagerFragment(
    public val game: Game? = null,
  ) : NavDirections {
    public override val actionId: Int =
        R.id.action_perGamePropertiesFragment_to_driverManagerFragment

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

  private data class ActionPerGamePropertiesFragmentToFreedrenoSettingsFragment(
    public val game: Game? = null,
  ) : NavDirections {
    public override val actionId: Int =
        R.id.action_perGamePropertiesFragment_to_freedrenoSettingsFragment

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
    public fun actionPerGamePropertiesFragmentToGameInfoFragment(game: Game): NavDirections =
        ActionPerGamePropertiesFragmentToGameInfoFragment(game)

    public fun actionPerGamePropertiesFragmentToAddonsFragment(game: Game): NavDirections =
        ActionPerGamePropertiesFragmentToAddonsFragment(game)

    public fun actionPerGamePropertiesFragmentToDriverManagerFragment(game: Game? = null):
        NavDirections = ActionPerGamePropertiesFragmentToDriverManagerFragment(game)

    public fun actionPerGamePropertiesFragmentToFreedrenoSettingsFragment(game: Game? = null):
        NavDirections = ActionPerGamePropertiesFragmentToFreedrenoSettingsFragment(game)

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
