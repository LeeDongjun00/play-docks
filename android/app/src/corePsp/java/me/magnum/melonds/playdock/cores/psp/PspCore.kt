package me.magnum.melonds.playdock.cores.psp

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import me.magnum.melonds.playdock.EmulatorCore
import me.magnum.melonds.playdock.GameFiles
import me.magnum.melonds.playdock.LibraryGame
import me.magnum.melonds.playdock.RomHeader
import me.magnum.melonds.playdock.SystemType
import org.ppsspp.ppsspp.PpssppActivity
import java.io.DataInputStream
import javax.inject.Inject

internal class PspCore @Inject constructor() : EmulatorCore {
    override val systems = setOf(SystemType.PSP)
    override val processSuffix = "ppsspp"

    override suspend fun launch(context: Context, game: LibraryGame) = Intent(context, PpssppActivity::class.java)
    override fun layouts(context: Context, system: SystemType) =
        Intent(context, PpssppActivity::class.java).putExtra(PpssppActivity.ARGS_EXTRA_KEY, "--touchlayout")

    override fun hasArtwork(game: LibraryGame) = RomHeader.extension(game.name) == "pbp"

    override fun readArtwork(context: Context, game: LibraryGame): Bitmap? =
        GameFiles.open(context, game.uri).use { readPbpIcon(DataInputStream(it)) }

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

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PspCoreModule {
    @Binds @IntoSet
    abstract fun bind(core: PspCore): EmulatorCore
}
