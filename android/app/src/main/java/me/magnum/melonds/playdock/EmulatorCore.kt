package me.magnum.melonds.playdock

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import javax.inject.Inject

internal interface EmulatorCore {
    val systems: Set<SystemType>
    val processSuffix: String? get() = null
    val supportsSaveImport: Boolean get() = false

    suspend fun launch(context: Context, game: LibraryGame): Intent
    fun blockedReason(context: Context): String? = null
    fun initializeProcess(application: Application) = Unit
    fun settings(context: Context): Intent? = null
    fun layouts(context: Context, system: SystemType): Intent
    fun library(context: Context): Intent? = null
    fun importSave(context: Context, game: LibraryGame, source: Uri): Unit = error("저장 가져오기를 지원하지 않습니다.")
    fun importBios(context: Context, source: Uri): Unit = error("BIOS 가져오기를 지원하지 않습니다.")
    fun hasArtwork(game: LibraryGame): Boolean = false
    fun readArtwork(context: Context, game: LibraryGame): Bitmap? = null
}

internal class CoreRegistry @Inject constructor(cores: Set<@JvmSuppressWildcards EmulatorCore>) {
    private val bySystem = cores.flatMap { core -> core.systems.map { it to core } }.toMap()
    private val byProcess = cores.mapNotNull { core -> core.processSuffix?.let { it to core } }.toMap()

    val systems = SystemType.entries.filter(bySystem::containsKey)

    operator fun get(system: SystemType?): EmulatorCore? = system?.let(bySystem::get)

    fun initializeProcess(application: Application, suffix: String): Boolean {
        val core = byProcess[suffix] ?: return false
        core.initializeProcess(application)
        return true
    }
}
