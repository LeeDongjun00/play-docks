package me.magnum.melonds.playdock.cores.nds

import android.content.Context
import me.magnum.melonds.playdock.GameFiles
import me.magnum.melonds.playdock.LibraryGame
import java.io.File
import java.io.IOException
import java.security.MessageDigest

internal object NdsSaveBinding {
    @Synchronized
    fun bind(context: Context, game: LibraryGame) {
        val uri = game.uri
        val digest = MessageDigest.getInstance("SHA-256")
        GameFiles.open(context, uri).use { stream ->
            val buffer = ByteArray(128 * 1024)
            var count = stream.read(buffer)
            if (count < 0) throw IOException("ROM 파일이 비어 있습니다.")
            while (count >= 0) {
                digest.update(buffer, 0, count)
                count = stream.read(buffer)
            }
        }
        val contentKey = digest.digest().joinToString("") { "%02x".format(it) }
        val prefs = context.getSharedPreferences("playdock", Context.MODE_PRIVATE)
        val legacy = GameFiles.legacyDsKey(uri)
        val legacyOwner = prefs.getString("ds-legacy-owner:$legacy", null)
        val hasLegacy = File(context.filesDir, "cores/melonds/$legacy").isDirectory
        val shared = prefs.getString("ds-content:$contentKey", null)
        val root = if (hasLegacy && (legacyOwner == null || legacyOwner == contentKey)) legacy
                   else shared ?: "rom-$contentKey"
        if (prefs.getString("ds-root:$uri", null) == root && shared != null) return

        val edit = prefs.edit().putString("ds-root:$uri", root).putBoolean("managed-ds:$uri", true)
        if (shared == null) edit.putString("ds-content:$contentKey", root)
        if (root == legacy) edit.putString("ds-legacy-owner:$legacy", contentKey)
        if (!prefs.contains("ds-slot-name:$root")) {
            val name = game.name.ifBlank { GameFiles.usableName(context, uri) }
            edit.putString("ds-slot-name:$root", name.substringBeforeLast('.').ifBlank { "game" })
            edit.putString("ds-screens:$root", if (root == legacy) uri.hashCode().toString() else root)
        }
        if (!edit.commit()) throw IOException("DS 저장 위치를 기록할 수 없습니다.")
    }
}
