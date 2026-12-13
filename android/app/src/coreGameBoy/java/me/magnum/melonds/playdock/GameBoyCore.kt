package me.magnum.melonds.playdock

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.io.File
import javax.inject.Inject

internal class GameBoyCore @Inject constructor() : EmulatorCore {
    override val systems = setOf(SystemType.GB, SystemType.GBC, SystemType.GBA)
    override val supportsSaveImport = true

    override fun layouts(context: Context, system: SystemType) =
        Intent(context, GameBoyLayoutActivity::class.java).putExtra("type", system.name)

    override suspend fun launch(context: Context, game: LibraryGame) = Intent(context, GameBoyActivity::class.java).apply {
        putExtra("name", game.name)
        putExtra("type", requireNotNull(game.type).name)
        putExtra("entry", game.entry)
    }

    override fun importSave(context: Context, game: LibraryGame, source: Uri) {
        val files = GameBoyFiles.open(context, game.uri, game.entry, requireNotNull(game.type))
        try {
            GameFiles.copyNewSave(context, source, files.save(), 512 * 1024)
        } finally {
            files.rom.delete()
        }
    }

    override fun importBios(context: Context, source: Uri) {
        val bytes = GameFiles.readBounded(context, source, 16 * 1024)
        require(bytes.size == 16 * 1024) { "GBA BIOS는 16 KiB 파일이어야 합니다." }
        GameFiles.write(File(context.filesDir, "cores/mgba/bios/gba_bios.bin"), bytes)
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class GameBoyCoreModule {
    @Binds @IntoSet
    abstract fun bind(core: GameBoyCore): EmulatorCore
}
