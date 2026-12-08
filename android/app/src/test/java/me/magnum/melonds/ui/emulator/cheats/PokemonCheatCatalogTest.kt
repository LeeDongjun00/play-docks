package me.magnum.melonds.ui.emulator.cheats

import com.google.gson.Gson
import me.magnum.melonds.domain.model.RomInfo
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

class PokemonCheatCatalogTest {
    private val gson = Gson()
    private val assets = File("src/main/assets")
    private val index = assets.resolve("cheats/pokemon/index.json").reader().use { gson.fromJson(it, PokemonCheatIndex::class.java) }
    private fun catalog(game: PokemonCheatGame) = GZIPInputStream(assets.resolve(game.asset).inputStream()).reader().use { gson.fromJson(it, QuickCheatCatalog::class.java) }
    private fun info(game: PokemonCheatGame) = RomInfo(game.gameCode, game.checksum.toUInt(16), "test", game.title)

    @Test fun `all source titles remain indexed including aliases and Korean mainline and spinoffs`() {
        assertEquals(314, index.games.size)
        assertEquals(319, index.games.sumOf { 1 + it.aliases.size })
        assertEquals(314, index.games.map { it.key }.distinct().size)
        assertEquals(24, index.games.map { it.family }.distinct().size)
        assertEquals(14, index.games.count { it.region == "한글판" })
        val korean = index.games.filter { it.region == "한글판" }.map { it.gameCode }.toSet()
        assertTrue(korean.containsAll(listOf("ADAK", "APAK", "CPUK", "IPKK", "IPGK", "IRBK", "IRAK", "IREK", "IRDK", "APHK", "YFTK", "YFYK")))
        assertTrue(index.games.any { it.family.contains("레인저") })
        assertTrue(index.games.any { it.family.contains("노부나가") })
    }

    @Test fun `matching requires both game code and checksum while title search includes aliases`() {
        index.games.forEach { game ->
            val rom = info(game)
            assertEquals(game, index.match(rom))
            assertNull(index.match(rom.copy(headerChecksum = 0u)))
            assertNull(index.match(rom.copy(gameCode = "NONE")))
            assertTrue(game.matches(game.key.lowercase()))
            game.aliases.forEach { assertTrue(game.matches(it)) }
        }
        val silver = index.games.first { it.key == "IPGK-9DF0F2A8" }
        assertFalse(silver.supports(info(silver).copy(gameCode = "IPKK")))
    }

    @Test fun `every compressed catalog is intact and every executable program is complete`() {
        var count = 0
        var blocked = 0
        index.games.forEach { game ->
            val bytes = assets.resolve(game.asset).readBytes()
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            assertEquals(game.key, game.sha256, hash)
            val data = catalog(game)
            assertTrue(game.key, data.supports(info(game)))
            assertEquals(game.key, game.count, data.entries.size)
            assertEquals(game.key, game.count, data.entries.map { it.id }.distinct().size)
            assertEquals(game.groupCount, data.entries.map { it.groupKey }.distinct().size)
            assertEquals(game.blocked, data.entries.count { it.issue != null })
            data.entries.forEach { entry ->
                if (entry.issue == null) assertTrue("${game.key}/${entry.id}", QuickCheatProgram.words(entry.code).isNotEmpty())
                else blocked++
                assertTrue(entry.group.any { it in '가'..'힣' })
            }
            count += data.entries.size
        }
        assertEquals(328831, count)
        assertEquals(197, blocked)
    }

    @Test fun `non SoulSilver selectors use exact source bytes and reject blocked programs`() {
        index.games.filterNot { it.key == "IPGK-9DF0F2A8" }.forEach { game ->
            val data = catalog(game)
            assertFalse(data.hasSoulSilverForms)
            val recipes = QuickCheatRecipes(data)
            recipes.configured.forEach { recipe ->
                assertTrue(recipe.id.startsWith("choose:"))
                val field = recipe.fields.single()
                listOf(field.choices.first(), field.choices.last()).distinct().forEach { choice ->
                    val selection = QuickCheatSelection(recipe.id, mapOf("variant" to choice.value))
                    val entry = recipes.selectedEntry(selection)!!
                    assertEquals(entry.code, recipes.code(selection))
                    assertNull(entry.issue)
                }
            }
            data.entries.filter { it.issue != null }.forEach { entry ->
                assertThrows(IllegalArgumentException::class.java) { recipes.code(QuickCheatSelection(entry.id)) }
            }
            // No other game can access the Korean SoulSilver hard-coded forms.
            assertThrows(IllegalStateException::class.java) { recipes.code(QuickCheatSelection("money")) }
        }
    }

    @Test fun `source exclusive groups replace prior choices across raw and selector views`() {
        val game = index.games.first { it.gameCode == "IPKK" }
        val recipes = QuickCheatRecipes(catalog(game))
        val entries = recipes.catalog.entries.groupBy { it.groupKey }.values.first { it.size > 1 && it.first().exclusive && it.all { e -> e.issue == null } }
        val selector = recipes.configured.first { recipes.selectedEntry(QuickCheatSelection(it.id))?.groupKey == entries.first().groupKey }
        val current = recipes.withEnabled(listOf(QuickCheatSelection(entries[0].id)), QuickCheatSelection(selector.id, mapOf("variant" to 1)))
        assertEquals(1, current.size)
        val restored = gson.fromJson(gson.toJson(current[0]), QuickCheatSelection::class.java)
        assertEquals(entries[1].code, recipes.code(restored))
    }

    @Test fun `Korean SoulSilver saved IDs and configured forms remain byte compatible`() {
        val data = catalog(index.games.first { it.key == "IPGK-9DF0F2A8" })
        val previous = assets.resolve("cheats/soulsilver_ko.json").reader().use { gson.fromJson(it, QuickCheatCatalog::class.java) }
        assertEquals(previous.entries, data.entries)
        assertEquals(QuickCheatRecipes(previous).configured, QuickCheatRecipes(data).configured)
        assertEquals(QuickCheatRecipes(previous).code(QuickCheatSelection("pokemon", mapOf("pokemon" to 493, "level" to 77))),
            QuickCheatRecipes(data).code(QuickCheatSelection("pokemon", mapOf("pokemon" to 493, "level" to 77))))
    }
}
