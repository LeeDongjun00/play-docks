package org.yuzu.yuzu_emu.fragments

import android.os.Bundle
import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavArgs
import java.io.Serializable
import java.lang.IllegalArgumentException
import java.lang.UnsupportedOperationException
import kotlin.Boolean
import kotlin.Suppress
import kotlin.jvm.JvmStatic
import org.yuzu.yuzu_emu.model.Game

public data class EmulationFragmentArgs(
  public val game: Game? = null,
  public val custom: Boolean = false,
  public val overlayGamelessEditMode: Boolean = false,
) : NavArgs {
  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toBundle(): Bundle {
    val result = Bundle()
    if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
      result.putParcelable("game", this.game as Parcelable?)
    } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
      result.putSerializable("game", this.game as Serializable?)
    }
    result.putBoolean("custom", this.custom)
    result.putBoolean("overlayGamelessEditMode", this.overlayGamelessEditMode)
    return result
  }

  @Suppress("CAST_NEVER_SUCCEEDS")
  public fun toSavedStateHandle(): SavedStateHandle {
    val result = SavedStateHandle()
    if (Parcelable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Parcelable?)
    } else if (Serializable::class.java.isAssignableFrom(Game::class.java)) {
      result.set("game", this.game as Serializable?)
    }
    result.set("custom", this.custom)
    result.set("overlayGamelessEditMode", this.overlayGamelessEditMode)
    return result
  }

  public companion object {
    @JvmStatic
    @Suppress("DEPRECATION")
    public fun fromBundle(bundle: Bundle): EmulationFragmentArgs {
      bundle.setClassLoader(EmulationFragmentArgs::class.java.classLoader)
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
      val __custom : Boolean
      if (bundle.containsKey("custom")) {
        __custom = bundle.getBoolean("custom")
      } else {
        __custom = false
      }
      val __overlayGamelessEditMode : Boolean
      if (bundle.containsKey("overlayGamelessEditMode")) {
        __overlayGamelessEditMode = bundle.getBoolean("overlayGamelessEditMode")
      } else {
        __overlayGamelessEditMode = false
      }
      return EmulationFragmentArgs(__game, __custom, __overlayGamelessEditMode)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle): EmulationFragmentArgs {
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
      val __custom : Boolean?
      if (savedStateHandle.contains("custom")) {
        __custom = savedStateHandle["custom"]
        if (__custom == null) {
          throw IllegalArgumentException("Argument \"custom\" of type boolean does not support null values")
        }
      } else {
        __custom = false
      }
      val __overlayGamelessEditMode : Boolean?
      if (savedStateHandle.contains("overlayGamelessEditMode")) {
        __overlayGamelessEditMode = savedStateHandle["overlayGamelessEditMode"]
        if (__overlayGamelessEditMode == null) {
          throw IllegalArgumentException("Argument \"overlayGamelessEditMode\" of type boolean does not support null values")
        }
      } else {
        __overlayGamelessEditMode = false
      }
      return EmulationFragmentArgs(__game, __custom, __overlayGamelessEditMode)
    }
  }
}
