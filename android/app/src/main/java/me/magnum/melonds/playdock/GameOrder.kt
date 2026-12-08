package me.magnum.melonds.playdock

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException

internal class GameOrder(private val preferences: SharedPreferences) {
    fun sort(system: SystemType, games: List<LibraryGame>): List<LibraryGame> {
        val ranks = read(system).withIndex().associate { (index, id) -> id to index }
        if (ranks.isEmpty()) return games
        return games.sortedBy { ranks[it.id] ?: Int.MAX_VALUE }
    }

    fun save(system: SystemType, games: List<LibraryGame>, reordered: List<String>) {
        val saved = read(system)
        val baseline = (saved + games.map { it.id }).distinct()
        val updated = replaceVisibleOrder(baseline, reordered)
        if (updated != saved) preferences.edit().putString(key(system), JSONArray(updated).toString()).apply()
    }

    private fun read(system: SystemType): List<String> {
        val raw = preferences.getString(key(system), null) ?: return emptyList()
        return try {
            val data = JSONArray(raw)
            List(data.length()) { data.getString(it) }.distinct()
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private fun key(system: SystemType) = "game-order:${system.name}"
}

internal fun replaceVisibleOrder(existing: List<String>, reordered: List<String>): List<String> {
    val present = existing.toHashSet()
    val visibleOrder = reordered.distinct().filter(present::contains)
    val visibleIds = visibleOrder.toHashSet()
    val replacements = visibleOrder.iterator()
    return existing.map { if (it in visibleIds) replacements.next() else it }
}
