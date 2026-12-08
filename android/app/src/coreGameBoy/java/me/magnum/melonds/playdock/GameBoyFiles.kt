package me.magnum.melonds.playdock

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale

internal data class GameBoyFiles(val rom: File, val directory: File) {
    fun save() = File(directory, "battery.sav")
    fun state(slot: Int) = File(directory, "mgba-0.10.5-slot-$slot.state")

    companion object {
        fun open(context: Context, uri: Uri, entryName: String?, type: SystemType): GameBoyFiles {
            val digest = MessageDigest.getInstance("SHA-256")
            val temp = File.createTempFile("playdock-", "." + type.name.lowercase(Locale.ROOT), context.cacheDir)
            try {
                if (entryName == null) {
                    GameFiles.open(context, uri).use { raw ->
                        temp.outputStream().use { out -> GameFiles.transfer(raw, out, RomHeader.MAX_GAME_BOY_BYTES, digest) }
                    }
                } else {
                    GameFiles.withZip(context, uri) { zip ->
                        val entry = zip.getEntry(entryName)
                        if (entry == null || entry.isDirectory) throw IOException("압축 항목이 사라졌습니다.")
                        zip.getInputStream(entry).use { data ->
                            temp.outputStream().use { out -> GameFiles.transfer(data, out, RomHeader.MAX_GAME_BOY_BYTES, digest) }
                        }
                    }
                }
                if (temp.inputStream().use { RomHeader.identify(RomHeader.read(it), temp.name) } != type) {
                    throw IOException("등록한 기종과 ROM 헤더가 일치하지 않습니다.")
                }
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                return GameBoyFiles(temp, File(context.filesDir, "cores/mgba/" + type.name + "/" + hash))
            } catch (error: Exception) {
                temp.delete()
                throw error
            }
        }
    }
}
