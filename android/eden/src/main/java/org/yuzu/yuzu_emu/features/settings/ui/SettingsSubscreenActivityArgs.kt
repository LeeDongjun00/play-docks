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
import org.yuzu.yuzu_emu.model.Game

public data class SettingsSubscreenActivityArgs(
  public val destination: SettingsSubscreen,
  public val game: Game? = null,
) : NavArgs {
  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toBundle(): Bundle {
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

  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toSavedStateHandle(): SavedStateHandle {
    val result = SavedStateHandle()
    if (Parcelable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
      result.set("destination", this.destination as Parcelable)
    } else if (Serializable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
      result.set("destination", this.destination as Serializable)
    } else {
      throw UnsupportedOperationException(SettingsSubscreen::class.java.name +
          " must implement Parcelable or Serializable or must be an Enum.")
    }
    if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Parcelable?)
    } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Serializable?)
    }
    return result
  }

  public companion object {
    @JvmStatic
    @Suppress("DEPRECATION")
    public fun fromBundle(bundle: Bundle): SettingsSubscreenActivityArgs {
      bundle.setClassLoader(SettingsSubscreenActivityArgs::class.java.classLoader)
      val __destination : SettingsSubscreen?
      if (bundle.containsKey("destination")) {
        if (Parcelable::class.java.isAssignableFrom(SettingsSubscreen::class.java) ||
            Serializable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
          __destination = bundle.get("destination") as SettingsSubscreen?
        } else {
          throw UnsupportedOperationException(SettingsSubscreen::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (__destination == null) {
          throw IllegalArgumentException("Argument \"destination\" is marked as non-null but was passed a null value.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"destination\" is missing and does not have an android:defaultValue")
      }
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
        __game = null
      }
      return SettingsSubscreenActivityArgs(__destination, __game)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle):
        SettingsSubscreenActivityArgs {
      val __destination : SettingsSubscreen?
      if (savedStateHandle.contains("destination")) {
        if (Parcelable::class.java.isAssignableFrom(SettingsSubscreen::class.java) ||
            Serializable::class.java.isAssignableFrom(SettingsSubscreen::class.java)) {
          __destination = savedStateHandle.get<SettingsSubscreen?>("destination")
        } else {
          throw UnsupportedOperationException(SettingsSubscreen::class.java.name +
              " must implement Parcelable or Serializable or must be an Enum.")
        }
        if (__destination == null) {
          throw IllegalArgumentException("Argument \"destination\" is marked as non-null but was passed a null value")
        }
      } else {
        throw IllegalArgumentException("Required argument \"destination\" is missing and does not have an android:defaultValue")
      }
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
        __game = null
      }
      return SettingsSubscreenActivityArgs(__destination, __game)
    }
  }
}
