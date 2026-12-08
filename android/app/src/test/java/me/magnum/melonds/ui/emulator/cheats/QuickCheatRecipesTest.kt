package me.magnum.melonds.ui.emulator.cheats

import com.google.gson.Gson
import me.magnum.melonds.domain.model.RomInfo
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class QuickCheatRecipesTest {
    private val catalog = File("src/main/assets/cheats/soulsilver_ko.json").reader().use { Gson().fromJson(it, QuickCheatCatalog::class.java) }
    private val recipes = QuickCheatRecipes(catalog)

    @Test fun `only the exact Korean SoulSilver revision is supported`() {
        val info = RomInfo("IPGK", 0x9DF0F2A8u, "POKEMON SS", "SoulSilver")
        assertTrue(catalog.supports(info))
        assertFalse(catalog.supports(info.copy(gameCode = "IPGE")))
        assertFalse(catalog.supports(info.copy(gameCode = "IPKK")))
        assertFalse(catalog.supports(info.copy(headerChecksum = 1u)))
    }

    @Test fun `all source programs and configured defaults are complete AR programs`() {
        assertEquals(592, catalog.entries.size)
        assertEquals(48, catalog.entries.map { it.groupKey }.distinct().size)
        assertEquals(493, catalog.pokemon.size)
        assertEquals(467, catalog.moves.size)
        assertEquals(592, catalog.entries.map { it.id }.distinct().size)
        catalog.entries.forEach { assertTrue(it.name, QuickCheatProgram.words(it.code).isNotEmpty()) }
        recipes.configured.forEach { assertTrue(it.name, QuickCheatProgram.words(recipes.code(QuickCheatSelection(it.id))).isNotEmpty()) }
    }

    @Test fun `Pokemon selectors write encounter species and level without overwriting balls`() {
        for (id in 1..493) {
            val code = recipes.code(QuickCheatSelection("pokemon", mapOf("pokemon" to id, "level" to 100)))
            assertTrue(code.contains("D5000000 ${id.toString(16).uppercase().padStart(8, '0')}"))
            assertTrue(code.contains("D5000000 00000064"))
            assertTrue(code.contains("D7000000 00032A48"))
            assertFalse(code.contains("0000DCF4"))
            assertFalse(code.contains("94000130"))
        }
    }

    @Test fun `invalid levels and species cannot generate native programs`() {
        for (values in listOf(mapOf("pokemon" to 0), mapOf("pokemon" to 494), mapOf("level" to 0), mapOf("level" to 101))) {
            assertThrows(IllegalArgumentException::class.java) { recipes.code(QuickCheatSelection("pokemon", values)) }
        }
    }

    @Test fun `item and money inputs preserve item IDs and respect limits`() {
        assertTrue(recipes.code(QuickCheatSelection("candy", mapOf("amount" to 999))).contains("0000DB54 03E70032"))
        assertTrue(recipes.code(QuickCheatSelection("masterball", mapOf("amount" to 1))).contains("0000DCF4 00010001"))
        assertTrue(recipes.code(QuickCheatSelection("money", mapOf("amount" to 999999))).contains("0000D068 000F423F"))
        assertThrows(IllegalArgumentException::class.java) { recipes.code(QuickCheatSelection("candy", mapOf("amount" to 1000))) }
    }

    @Test fun `EV allocation preserves the expected byte order and legal total`() {
        val code = recipes.code(QuickCheatSelection("ev", mapOf("hp" to 4, "attack" to 252, "defense" to 0, "speed" to 252, "spAttack" to 0, "spDefense" to 0)))
        assertTrue(code.contains("FC00FC04 46C046C0"))
        assertThrows(IllegalArgumentException::class.java) { recipes.code(QuickCheatSelection("ev", mapOf("hp" to 252))) }
    }

    @Test fun `exclusive choices and marking families replace conflicts but retain unrelated cheats`() {
        val money = catalog.entries.first { it.groupKey == "Currency Codes" }
        val start = listOf(QuickCheatSelection("nature", mapOf("variant" to 0)), QuickCheatSelection(money.id))
        val nature = recipes.withEnabled(start, QuickCheatSelection("nature", mapOf("variant" to 3)))
        assertEquals(2, nature.size)
        assertEquals(3, nature.first { it.id == "nature" }.values["variant"])
        val marked = recipes.withEnabled(nature + QuickCheatSelection("marking"), QuickCheatSelection("ability"))
        assertFalse(marked.any { it.id == "marking" })
        assertTrue(marked.any { it.id == money.id })
    }

    @Test fun `triggers decode enabled and disabled wall commands and ignore E payload`() {
        val wall = catalog.entries.first { it.name.contains("Walk Through Walls") }
        assertEquals(listOf((1 shl 8) or 2, (1 shl 9) or 2), QuickCheatProgram.triggers(wall.code).map { it.value })
        assertEquals(listOf(0), QuickCheatProgram.triggers("E2000000 00000008\n94000130 FFFB0000").map { it.value })
        assertThrows(IllegalArgumentException::class.java) { QuickCheatProgram.words("E2000000 00000010\n00000000 00000000") }
    }

    @Test fun `saved selections retain selected Pokemon and numeric inputs`() {
        val selection = QuickCheatSelection("pokemon", mapOf("pokemon" to 493, "level" to 77))
        val gson = Gson()
        assertEquals(selection, gson.fromJson(gson.toJson(selection), QuickCheatSelection::class.java))
    }

    @Test fun `raw encounter and TM templates also expose form fields instead of requiring ball counts`() {
        val encounter = catalog.entries.first { it.name.contains("Wild Pokemon and Level Modifier") }
        val recipe = recipes.recipe(encounter.id)
        assertEquals(listOf("pokemon", "level"), recipe.fields.map { it.id })
        assertFalse(recipe.persistent)
        val code = recipes.code(QuickCheatSelection(encounter.id, mapOf("pokemon" to 493, "level" to 77)))
        assertTrue(code.contains("D5000000 000001ED"))
        assertTrue(code.contains("D5000000 0000004D"))
        assertFalse(code.contains("0000DCF4"))
        val tm = catalog.entries.first { it.name.contains("TM17 Move Modifier") }
        assertEquals("12100798 00000055", recipes.code(QuickCheatSelection(tm.id, mapOf("move" to 85))))
    }
}
