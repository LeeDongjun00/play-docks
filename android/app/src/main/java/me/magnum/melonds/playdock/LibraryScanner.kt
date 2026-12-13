package me.magnum.melonds.playdock

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

internal data class LibraryGame(
    val uri: Uri,
    val name: String,
    val type: SystemType?,
    val entry: String? = null,
    val canChoosePsp: Boolean = false,
) {
    val id: String get() = uri.toString() + "|" + entry.orEmpty()

}

internal class LibraryScanner(
    private val context: Context,
    private val preferences: SharedPreferences,
    private val enabledSystems: Set<SystemType>,
) {
    data class Result(val games: List<LibraryGame>, val warning: String?)

    private val dispatcher = Dispatchers.IO.limitedParallelism(1)
    private val folderIndex = context.getSharedPreferences("playdock-folder-types-v1", Context.MODE_PRIVATE)

    suspend fun scan(recheckTypes: Boolean = false): Result = withContext(dispatcher) {
        val games = mutableListOf<LibraryGame>()
        val warnings = linkedSetOf<String>()
        val previous = folderIndex.all
        val retained = hashSetOf<String>()
        val changes = folderIndex.edit()
        val folders = preferences.getStringSet("folders", emptySet()).orEmpty()
        val files = preferences.getStringSet("documents", emptySet()).orEmpty()
        for (folder in folders) {
            ensureActive()
            val opened = readSafely {
                scanFolder(Uri.parse(folder)) { uri, name, size, modified ->
                    val key = uri.toString()
                    val stamp = if (size > 0 && modified > 0 && RomHeader.extension(name) != "zip")
                        "$size/$modified/$name|" else null
                    val stored = previous[key] as? String
                    val type = if (!recheckTypes && stamp != null && stored?.startsWith(stamp) == true)
                        enabledSystems.firstOrNull { it.name == stored.substringAfterLast('|') } else null
                    val found = if (type != null) listOf(LibraryGame(uri, name, type))
                        else readSafely { identify(uri, name, registered = false) }
                    val verified = found?.singleOrNull()?.type
                    if (stamp != null && verified != null &&
                        preferences.getString("platform:$uri", null) == null) {
                        retained += key
                        val value = stamp + verified.name
                        if (stored != value) changes.putString(key, value)
                    }
                    if (found == null) warnings += "폴더 내 일부 게임 파일을 읽을 수 없습니다."
                    else games.addAll(found)
                }
            }
            if (opened == null) warnings += "폴더 접근이 끊겼거나 파일 수 제한에 도달했습니다."
        }
        for (file in files) {
            ensureActive()
            val uri = Uri.parse(file)
            val found = readSafely { identify(uri, GameFiles.usableName(context, uri), registered = true) }
            if (found == null) warnings += "등록된 파일에 접근할 수 없습니다."
            else games.addAll(found)
        }
        (previous.keys - retained).forEach(changes::remove)
        changes.apply()
        Result(games.distinctBy { it.id }.sortedBy { it.name.lowercase(Locale.ROOT) },
            warnings.takeIf { it.isNotEmpty() }?.joinToString(" "))
    }

    private suspend fun scanFolder(tree: Uri, visitor: (Uri, String, Long, Long) -> Unit) {
        val scanContext = currentCoroutineContext()
        val directories = ArrayDeque<String>()
        val visited = hashSetOf<String>()
        directories.add(DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        var count = 0
        while (directories.isNotEmpty()) {
            scanContext.ensureActive()
            val folder = directories.removeFirst()
            if (!visited.add(folder)) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder)
            context.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
                val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modifiedColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    scanContext.ensureActive()
                    if (++count > 20_000) throw IOException("폴더 파일 수 제한")
                    val id = cursor.getString(0)
                    if (cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                        directories.add(id)
                    } else {
                        val name = cursor.getString(1)
                        if (RomHeader.candidate(name)) visitor(DocumentsContract.buildDocumentUriUsingTree(tree, id),
                            name, if (sizeColumn >= 0) cursor.getLong(sizeColumn) else 0L,
                            if (modifiedColumn >= 0) cursor.getLong(modifiedColumn) else 0L)
                    }
                }
            } ?: throw IOException("폴더를 열 수 없습니다.")
        }
    }

    private fun identify(uri: Uri, name: String, registered: Boolean): List<LibraryGame> {
        if (RomHeader.extension(name) == "zip") {
            if (enabledSystems.none { it.gameBoy }) return emptyList()
            return GameFiles.withZip(context, uri) { zip ->
                zip.entries().asSequence().take(128).filter { !it.isDirectory && RomHeader.candidate(it.name) }
                    .mapNotNull { entry ->
                        if (entry.size !in 1L..RomHeader.MAX_GAME_BOY_BYTES.toLong()) return@mapNotNull null
                        val type = zip.getInputStream(entry).use { RomHeader.identify(RomHeader.readForName(it, entry.name), entry.name) }
                        if (type?.gameBoy != true || type !in enabledSystems) return@mapNotNull null
                        LibraryGame(uri, entry.name.substringAfterLast('/'), type, entry.name)
                    }.toList()
            }
        }
        val header = GameFiles.open(context, uri).use { RomHeader.readForName(it, name) }
        val type = RomHeader.identify(header, name)
        if (type != null) return if (type in enabledSystems) listOf(LibraryGame(uri, name, type)) else emptyList()
        if (RomHeader.pspChoice(header, name)) {
            if (SystemType.PSP !in enabledSystems) return emptyList()
            val pspChosen = preferences.getString("platform:$uri", null) == "PSP"
            return listOf(LibraryGame(uri, name, if (pspChosen) SystemType.PSP else null, canChoosePsp = !pspChosen))
        }
        return if (registered) listOf(LibraryGame(uri, name, null)) else emptyList()
    }

    private inline fun <T> readSafely(read: () -> T): T? = try {
        read()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
