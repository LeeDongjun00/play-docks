package me.magnum.melonds.playdock

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal class GameArtwork(context: Context, private val cores: CoreRegistry) {
    private data class CachedIcon(val bitmap: Bitmap?)

    private val appContext = context.applicationContext
    private val dispatcher = Dispatchers.IO.limitedParallelism(2)
    private val cache = object : LruCache<String, CachedIcon>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CachedIcon) = (value.bitmap?.allocationByteCount ?: 0) + 512
    }

    fun supports(game: LibraryGame) = cores[game.type]?.hasArtwork(game) == true

    suspend fun load(game: LibraryGame): Bitmap? {
        cache.get(game.id)?.let { return it.bitmap }
        return try {
            val bitmap = withContext(dispatcher) { cores[game.type]?.readArtwork(appContext, game) }
            cache.put(game.id, CachedIcon(bitmap))
            bitmap
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
