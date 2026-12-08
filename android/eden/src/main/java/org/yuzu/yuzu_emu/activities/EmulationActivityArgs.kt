package org.yuzu.yuzu_emu.activities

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

public data class EmulationActivityArgs(
  public val game: Game? = null,
  public val custom: Boolean = false,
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
    return result
  }

  public companion object {
    @JvmStatic
    @Suppress("DEPRECATION")
    public fun fromBundle(bundle: Bundle): EmulationActivityArgs {
      bundle.setClassLoader(EmulationActivityArgs::class.java.classLoader)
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
      return EmulationActivityArgs(__game, __custom)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle): EmulationActivityArgs {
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
      return EmulationActivityArgs(__game, __custom)
    }
  }
}
