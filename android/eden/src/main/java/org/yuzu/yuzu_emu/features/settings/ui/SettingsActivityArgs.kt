package org.yuzu.yuzu_emu.features.settings.ui

import android.os.Bundle
import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavArgs
import java.io.Serializable
import java.lang.IllegalArgumentException
import java.lang.UnsupportedOperationException
import kotlin.Suppress
import kotlin.jvm.JvmStatic
import org.yuzu.yuzu_emu.features.settings.model.Settings
import org.yuzu.yuzu_emu.model.Game

public data class SettingsActivityArgs(
  public val game: Game?,
  public val menuTag: Settings.MenuTag,
) : NavArgs {
  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toBundle(): Bundle {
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

  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toSavedStateHandle(): SavedStateHandle {
    val result = SavedStateHandle()
    if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Parcelable?)
    } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Serializable?)
    } else {
      throw UnsupportedOperationException(Game::class.java.name +
          " must implement Parcelable or Serializable or must be an Enum.")
    }
    if (Parcelable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
      result.set("menuTag", this.menuTag as Parcelable)
    } else if (Serializable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
      result.set("menuTag", this.menuTag as Serializable)
    } else {
      throw UnsupportedOperationException(Settings.MenuTag::class.java.name +
          " must implement Parcelable or Serializable or must be an Enum.")
    }
    return result
  }

  public companion object {
    @JvmStatic
    @Suppress("DEPRECATION")
    public fun fromBundle(bundle: Bundle): SettingsActivityArgs {
      bundle.setClassLoader(SettingsActivityArgs::class.java.classLoader)
      val __game : Game?
      if (bundle.containsKey("game")) {
        if (Parcelable::class.java.isAssignableFrom(Game::class.java) ||
            Serializable::class.java.isAssignableFrom(Game::class.java)) {
          __game = bundle.get("game") as Game?
        } else {
          throw UnsupportedOperationException(Game::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"game\" is missing and does not have an android:defaultValue")
      }
      val __menuTag : Settings.MenuTag?
      if (bundle.containsKey("menuTag")) {
        if (Parcelable::class.java.isAssignableFrom(Settings.MenuTag::class.java) ||
            Serializable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          __menuTag = bundle.get("menuTag") as Settings.MenuTag?
        } else {
          throw UnsupportedOperationException(Settings.MenuTag::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (__menuTag == null) {
          throw IllegalArgumentException("Argument \"menuTag\" is marked as non-null but was passed a null value.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"menuTag\" is missing and does not have an android:defaultValue")
      }
      return SettingsActivityArgs(__game, __menuTag)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle): SettingsActivityArgs {
      val __game : Game?
      if (savedStateHandle.contains("game")) {
        if (Parcelable::class.java.isAssignableFrom(Game::class.java) ||
            Serializable::class.java.isAssignableFrom(Game::class.java)) {
          __game = savedStateHandle.get<Game?>("game")
        } else {
          throw UnsupportedOperationException(Game::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"game\" is missing and does not have an android:defaultValue")
      }
      val __menuTag : Settings.MenuTag?
      if (savedStateHandle.contains("menuTag")) {
        if (Parcelable::class.java.isAssignableFrom(Settings.MenuTag::class.java) ||
            Serializable::class.java.isAssignableFrom(Settings.MenuTag::class.java)) {
          __menuTag = savedStateHandle.get<Settings.MenuTag?>("menuTag")
        } else {
          throw UnsupportedOperationException(Settings.MenuTag::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (__menuTag == null) {
          throw IllegalArgumentException("Argument \"menuTag\" is marked as non-null but was passed a null value")
        }
      } else {
        throw IllegalArgumentException("Required argument \"menuTag\" is missing and does not have an android:defaultValue")
      }
      return SettingsActivityArgs(__game, __menuTag)
    }
  }
}
