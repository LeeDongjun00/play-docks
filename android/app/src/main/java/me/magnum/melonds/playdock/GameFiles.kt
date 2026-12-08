package me.magnum.melonds.playdock

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile

internal enum class SystemType(val title: String, val core: String, val gameBoy: Boolean = false) {
    GB("Game Boy", "mGBA", true),
    GBC("Game Boy Color", "mGBA", true),
    GBA("Game Boy Advance", "mGBA", true),
    DS("Nintendo DS", "melonDS"),
    PSP("PSP", "PPSSPP"),
    SWITCH("Nintendo Switch", "Eden"),
}

internal object RomHeader {
    const val MAX_GAME_BOY_BYTES = 32 * 1024 * 1024
    const val HEADER_BYTES = 0x8050
    private val gbLogoStart = byteArrayOf(0xCE.toByte(), 0xED.toByte(), 0x66, 0x66, 0xCC.toByte(), 0x0D)
    private val gbaLogoStart = byteArrayOf(0x24, 0xFF.toByte(), 0xAE.toByte(), 0x51, 0x69, 0x9A.toByte())
    private val extensions = setOf("gb", "gbc", "gba", "nds", "dsi", "ids", "iso", "cso", "chd", "pbp",
        "nsp", "xci", "nro", "zip")

    fun extension(name: String) = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    fun candidate(name: String) = extension(name) in extensions

    private fun match(bytes: ByteArray, offset: Int, signature: ByteArray) =
        offset + signature.size <= bytes.size && signature.indices.all { bytes[offset + it] == signature[it] }

    private fun text(bytes: ByteArray, offset: Int, signature: String) =
        match(bytes, offset, signature.toByteArray(Charsets.US_ASCII))

    fun identify(bytes: ByteArray, name: String): SystemType? {
        val ext = extension(name)
        if (bytes.size >= 0x150 && match(bytes, 0x104, gbLogoStart)) {
            var checksum = 0
            for (index in 0x134..0x14C) checksum -= (bytes[index].toInt() and 255) + 1
            if (checksum.toByte() == bytes[0x14D]) {
                return if ((bytes[0x143].toInt() and 0x80) != 0) SystemType.GBC else SystemType.GB
            }
        }
        if (bytes.size >= 0xC0 && bytes[0xB2] == 0x96.toByte() && match(bytes, 4, gbaLogoStart)) {
            var checksum = -0x19
            for (index in 0xA0..0xBC) checksum -= bytes[index].toInt() and 255
            if (checksum.toByte() == bytes[0xBD]) return SystemType.GBA
        }
        if (bytes.size >= 0x160 && match(bytes, 0xC0, gbaLogoStart)) {
            var crc = 0xFFFF
            for (index in 0 until 0x15E) {
                crc = crc xor (bytes[index].toInt() and 255)
                repeat(8) { crc = (crc ushr 1) xor (if ((crc and 1) != 0) 0xA001 else 0) }
            }
            if (crc and 255 == (bytes[0x15E].toInt() and 255) &&
                crc ushr 8 == (bytes[0x15F].toInt() and 255)) return SystemType.DS
        }
        if (ext == "nsp" && text(bytes, 0, "PFS0") ||
            ext == "xci" && text(bytes, 0x100, "HEAD") ||
            ext == "nro" && text(bytes, 0x10, "NRO0")) return SystemType.SWITCH
        if (ext == "pbp" && text(bytes, 0, "\u0000PBP") ||
            ext == "cso" && text(bytes, 0, "CISO") ||
            ext == "iso" && text(bytes, 0x8001, "CD001") && text(bytes, 0x8008, "PSP GAME")) {
            return SystemType.PSP
        }
        return null
    }

    // CHD and ISO may belong to multiple platforms. The user chooses before the PSP loader validates them.
    fun pspChoice(bytes: ByteArray, name: String): Boolean =
        extension(name) == "chd" && text(bytes, 0, "MComprHD") ||
            extension(name) == "iso" && text(bytes, 0x8001, "CD001")

    fun read(input: InputStream): ByteArray {
        val header = ByteArray(HEADER_BYTES)
        var length = 0
        while (length < header.size) {
            val count = input.read(header, length, header.size - length)
            if (count <= 0) break
            length += count
        }
        return header.copyOf(length)
    }
}

internal data class GameBoyFiles(val rom: File, val directory: File) {
    fun save() = File(directory, "battery.sav")
    fun state(slot: Int) = File(directory, "mgba-0.10.5-slot-$slot.state")
}

internal object GameFiles {
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

    fun isManagedDs(context: Context, uri: Uri): Boolean =
        context.getSharedPreferences("playdock", Context.MODE_PRIVATE).getBoolean("managed-ds:$uri", false)

    fun markManagedDs(context: Context, uri: Uri) {
        context.getSharedPreferences("playdock", Context.MODE_PRIVATE).edit()
            .putBoolean("managed-ds:$uri", true).apply()
    }

    fun dsDirectory(context: Context, uri: Uri, states: Boolean): File {
        val key = MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray()).hex()
        val parent = File(context.filesDir, "cores/melonds/$key")
        return File(parent, if (states) "states" else "saves").apply { mkdirs() }
    }

    fun open(context: Context, uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw IOException("파일을 열 수 없습니다.")

    fun usableName(context: Context, uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()

    fun <T> withZip(context: Context, uri: Uri, read: (ZipFile) -> T): T {
        val archive = File.createTempFile("playdock-", ".zip", context.cacheDir)
        try {
            open(context, uri).use { input ->
                archive.outputStream().use { output -> transfer(input, output, 128 * 1024 * 1024) }
            }
            return ZipFile(archive).use(read)
        } finally {
            archive.delete()
        }
    }

    fun gameBoy(context: Context, uri: Uri, entryName: String?, type: SystemType): GameBoyFiles {
        val digest = MessageDigest.getInstance("SHA-256")
        val temp = File.createTempFile("playdock-", "." + type.name.lowercase(Locale.ROOT), context.cacheDir)
        try {
            if (entryName == null) {
                open(context, uri).use { raw ->
                    temp.outputStream().use { out -> transfer(raw, out, RomHeader.MAX_GAME_BOY_BYTES, digest) }
                }
            } else {
                withZip(context, uri) { zip ->
                    val entry = zip.getEntry(entryName)
                    if (entry == null || entry.isDirectory) throw IOException("압축 항목이 사라졌습니다.")
                    zip.getInputStream(entry).use { data ->
                        temp.outputStream().use { out -> transfer(data, out, RomHeader.MAX_GAME_BOY_BYTES, digest) }
                    }
                }
            }
            if (temp.inputStream().use { RomHeader.identify(RomHeader.read(it), temp.name) } != type) {
                throw IOException("등록한 기종과 ROM 헤더가 일치하지 않습니다.")
            }
            val hash = digest.digest().hex()
            return GameBoyFiles(temp, File(context.filesDir, "cores/mgba/" + type.name + "/" + hash))
        } catch (error: Exception) {
            temp.delete()
            throw error
        }
    }

    fun transfer(input: InputStream, output: java.io.OutputStream, limit: Int, digest: MessageDigest? = null) {
        val buffer = ByteArray(32 * 1024)
        var remaining = limit
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count > remaining) throw IOException("지원하는 최대 파일 크기를 초과했습니다.")
            output.write(buffer, 0, count)
            digest?.update(buffer, 0, count)
            remaining -= count
        }
    }

    fun write(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(bytes)
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            atomic.failWrite(stream)
            throw error
        }
    }
}
