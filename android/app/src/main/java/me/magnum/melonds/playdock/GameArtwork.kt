package me.magnum.melonds.playdock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.magnum.melonds.utils.RomProcessor
import java.io.DataInputStream
import java.io.IOException

internal object GameArtwork {
    fun supports(system: SystemType?, name: String) = system == SystemType.DS || isPbp(system, name)

    private fun read(context: Context, game: LibraryGame): Bitmap? =
        GameFiles.open(context, game.uri).use { input ->
            when {
                game.type == SystemType.DS -> RomProcessor.getRomIcon(input)
                isPbp(game.type, game.name) -> readPbpIcon(DataInputStream(input))
                else -> null
            }
        }

    class Loader(context: Context) {
        private data class CachedIcon(val bitmap: Bitmap?)

        private val appContext = context.applicationContext
        private val dispatcher = Dispatchers.IO.limitedParallelism(2)
        private val cache = object : LruCache<String, CachedIcon>(4 * 1024 * 1024) {
            override fun sizeOf(key: String, value: CachedIcon) = (value.bitmap?.allocationByteCount ?: 0) + 512
        }

        suspend fun load(game: LibraryGame): Bitmap? {
            cache.get(game.id)?.let { return it.bitmap }
            return try {
                val bitmap = withContext(dispatcher) { read(appContext, game) }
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

    private fun isPbp(system: SystemType?, name: String) =
        system == SystemType.PSP && RomHeader.extension(name) == "pbp"

    private fun readPbpIcon(input: DataInputStream): Bitmap? {
        if (input.readInt() != 0x00504250 || input.skipBytes(8) != 8) return null
        // ICON0 is bounded by the second and third offsets in the PBP header.
        val start = Integer.reverseBytes(input.readInt())
        val end = Integer.reverseBytes(input.readInt())
        if (start !in 40..(4 * 1024 * 1024) || end <= start || end - start > 512 * 1024) return null
        val skip = start - 20
        if (input.skipBytes(skip) != skip) return null
        val data = ByteArray(end - start)
        input.readFully(data)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outMimeType != "image/png" || bounds.outWidth !in 1..512 || bounds.outHeight !in 1..512) return null
        return BitmapFactory.decodeByteArray(data, 0, data.size)
    }
}
