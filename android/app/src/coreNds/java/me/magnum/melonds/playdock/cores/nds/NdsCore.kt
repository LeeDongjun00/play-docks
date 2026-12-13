package me.magnum.melonds.playdock.cores.nds

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import me.magnum.melonds.MelonDSApplication
import me.magnum.melonds.playdock.EmulatorCore
import me.magnum.melonds.playdock.GameFiles
import me.magnum.melonds.playdock.LibraryGame
import me.magnum.melonds.playdock.SystemType
import me.magnum.melonds.ui.emulator.EmulatorActivity
import me.magnum.melonds.ui.layouts.LayoutListActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.magnum.melonds.ui.romlist.RomListActivity
import me.magnum.melonds.ui.settings.SettingsActivity
import me.magnum.melonds.utils.RomProcessor
import java.io.File
import javax.inject.Inject

internal class NdsCore @Inject constructor() : EmulatorCore {
    override val systems = setOf(SystemType.DS)
    override val supportsSaveImport = true

    override suspend fun launch(context: Context, game: LibraryGame): Intent {
        withContext(Dispatchers.IO) { NdsSaveBinding.bind(context, game) }
        return initializedIntent(context, EmulatorActivity::class.java).putExtra("playdock.library", true)
    }

    override fun settings(context: Context) = initializedIntent(context, SettingsActivity::class.java)
    override fun layouts(context: Context, system: SystemType) = initializedIntent(context, LayoutListActivity::class.java)
    override fun library(context: Context) = initializedIntent(context, RomListActivity::class.java)

    override fun importSave(context: Context, game: LibraryGame, source: Uri) {
        NdsSaveBinding.bind(context, game)
        val target = File(GameFiles.dsDirectory(context, game.uri, states = false), "battery.sav")
        GameFiles.copyNewSave(context, source, target, 16 * 1024 * 1024)
    }

    override fun hasArtwork(game: LibraryGame) = true

    override fun readArtwork(context: Context, game: LibraryGame) =
        GameFiles.open(context, game.uri).use(RomProcessor::getRomIcon)

    private fun initializedIntent(context: Context, activity: Class<out Activity>): Intent {
        (context.applicationContext as MelonDSApplication).initializeCore()
        return Intent(context, activity)
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NdsCoreModule {
    @Binds @IntoSet
    abstract fun bind(core: NdsCore): EmulatorCore
}
