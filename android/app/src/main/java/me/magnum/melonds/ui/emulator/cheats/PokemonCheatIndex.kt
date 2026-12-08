package me.magnum.melonds.ui.emulator.cheats

import androidx.annotation.Keep
import me.magnum.melonds.domain.model.RomInfo

@Keep data class PokemonCheatGame(
    val key: String,
    val gameCode: String,
    val checksum: String,
    val title: String,
    val originalTitle: String,
    val family: String,
    val region: String,
    val aliases: List<String>,
    val asset: String,
    val count: Int,
    val groupCount: Int,
    val blocked: Int,
    val sha256: String,
) {
    fun supports(info: RomInfo) = gameCode == info.gameCode && checksum == info.headerChecksumString()
    fun matches(query: String) = query.isBlank() ||
        (title + " " + originalTitle + " " + key + " " + aliases.joinToString(" ")).contains(query, ignoreCase = true)
}

@Keep data class PokemonCheatIndex(
    val source: String,
    val sourceVersion: String,
    val sourceSha256: String,
    val games: List<PokemonCheatGame>,
) {
    fun match(info: RomInfo): PokemonCheatGame? = games.singleOrNull { it.supports(info) }
}
