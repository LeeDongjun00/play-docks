package me.magnum.melonds.playdock.cores.eden

import android.app.Application
import android.content.Context
import android.content.Intent
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import me.magnum.melonds.playdock.EmulatorCore
import me.magnum.melonds.playdock.LibraryGame
import me.magnum.melonds.playdock.SwitchSupport
import me.magnum.melonds.playdock.SystemType
import org.yuzu.yuzu_emu.YuzuApplication
import org.yuzu.yuzu_emu.activities.EmulationActivity
import org.yuzu.yuzu_emu.ui.main.MainActivity
import javax.inject.Inject

internal class EdenCore @Inject constructor() : EmulatorCore {
    override val systems = setOf(SystemType.SWITCH)
    override val processSuffix = "eden"

    override suspend fun launch(context: Context, game: LibraryGame) =
        Intent(context, EmulationActivity::class.java).setAction(Intent.ACTION_VIEW)

    override fun settings(context: Context) = Intent(context, MainActivity::class.java)
    override fun layouts(context: Context, system: SystemType) = EmulationActivity.launchForOverlayEdit(context)
    override fun blockedReason(context: Context) = SwitchSupport.reason(context)

    override fun initializeProcess(application: Application) {
        if (blockedReason(application) == null) YuzuApplication.initialize(application)
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class EdenCoreModule {
    @Binds @IntoSet
    abstract fun bind(core: EdenCore): EmulatorCore
}
