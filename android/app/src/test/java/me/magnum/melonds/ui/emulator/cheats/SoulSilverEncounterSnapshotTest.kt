package me.magnum.melonds.ui.emulator.cheats

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SoulSilverEncounterSnapshotTest {
    private fun data(species: Long = 249, level: Long = 50) = longArrayOf(2, 1, 0x02200000) + LongArray(40) { species } + LongArray(12) { level }

    @Test fun `readback requires exact native schema and a bounded aligned RAM pointer`() {
        assertNotNull(SoulSilverEncounterSnapshot.fromNative(data()))
        assertNull(SoulSilverEncounterSnapshot.fromNative(null))
        assertNull(SoulSilverEncounterSnapshot.fromNative(data().copyOf(54)))
        for ((index, value) in listOf(0 to 1L, 1 to 0L, 2 to 0L, 2 to 0x04000130L, 2 to 0x02FFFFFFL, 2 to 0x02200001L, 3 to 65536L, 43 to 256L)) {
            assertNull(SoulSilverEncounterSnapshot.fromNative(data().also { it[index] = value }))
        }
    }

    @Test fun `unloaded and non grass tables are rejected but empty sound replacement slots are permitted`() {
        assertTrue(SoulSilverEncounterSnapshot.fromNative(data())!!.isGrassTableReady)
        assertFalse(SoulSilverEncounterSnapshot.fromNative(data(species = 0))!!.isGrassTableReady)
        assertFalse(SoulSilverEncounterSnapshot.fromNative(data(level = 0))!!.isGrassTableReady)
        assertFalse(SoulSilverEncounterSnapshot.fromNative(data(level = 101))!!.isGrassTableReady)
        val zeroSounds = data().also { for (i in 39..42) it[i] = 0 }
        assertTrue(SoulSilverEncounterSnapshot.fromNative(zeroSounds)!!.isGrassTableReady)
    }

    @Test fun `success requires all forty species and all twelve levels to match the request`() {
        val before = SoulSilverEncounterSnapshot.fromNative(data(species = 19, level = 3))!!
        val request = SoulSilverEncounterRequest(249, 50)
        SoulSilverEncounterSnapshot.fromNative(data())!!.verifyApplied(before, request)
        for (index in listOf(3, 38, 42, 43, 54)) {
            val bad = SoulSilverEncounterSnapshot.fromNative(data().also { it[index] = 1 })!!
            assertThrows(IllegalStateException::class.java) { bad.verifyApplied(before, request) }
        }
    }

    @Test fun `moving field data cannot be reported as a successful application`() {
        val before = SoulSilverEncounterSnapshot.fromNative(data())!!
        val after = SoulSilverEncounterSnapshot.fromNative(data().also { it[2] += 4 })!!
        assertThrows(IllegalStateException::class.java) { after.verifyApplied(before, SoulSilverEncounterRequest(249, 50)) }
    }

    @Test fun `both quick selection and source aliases use readback only for the exact Korean SoulSilver`() {
        val catalog = File("src/main/assets/cheats/soulsilver_ko.json").reader().use { Gson().fromJson(it, QuickCheatCatalog::class.java) }
        val recipes = QuickCheatRecipes(catalog)
        assertEquals(SoulSilverEncounterRequest(150, 75), recipes.encounterRequest(QuickCheatSelection("pokemon", mapOf("pokemon" to 150, "level" to 75))))
        val source = catalog.entries.first { it.name.contains("Wild Pokemon and Level Modifier") }
        assertEquals(SoulSilverEncounterRequest(249, 50), recipes.encounterRequest(QuickCheatSelection(source.id)))
        assertNull(recipes.encounterRequest(QuickCheatSelection("money")))
        assertNull(QuickCheatRecipes(catalog.copy(gameCode = "IPGE")).encounterRequest(QuickCheatSelection("pokemon")))
        assertNull(QuickCheatRecipes(catalog.copy(checksum = "00000000")).encounterRequest(QuickCheatSelection("pokemon")))
    }

    @Test fun `invalid requested Pokemon or levels cannot pass verification`() {
        for ((pokemon, level) in listOf(0 to 50, 494 to 50, 249 to 0, 249 to 101)) {
            assertThrows(IllegalArgumentException::class.java) { SoulSilverEncounterRequest(pokemon, level) }
        }
    }

    @Test fun `dynamic binding validates addresses and exports real generated programs for the native regression harness`() {
        val gson = Gson()
        val catalog = File("src/main/assets/cheats/soulsilver_ko.json").reader().use { gson.fromJson(it, QuickCheatCatalog::class.java) }
        val recipes = QuickCheatRecipes(catalog)
        val programs = listOf(0x02180920L, 0x02330920L).flatMap { table ->
            listOf(1, 249, 493).flatMap { pokemon -> listOf(1, 50, 100).map { level ->
                val selection = QuickCheatSelection("pokemon", mapOf("pokemon" to pokemon, "level" to level))
                val code = recipes.encounterCode(selection, table)
                assertTrue(code.contains("D3000000 ${table.toString(16).uppercase().padStart(8, '0')}"))
                assertFalse(code.contains("00032A48"))
                assertFalse(code.contains("0000DCF4"))
                QuickCheatProgram.words(code)
                mapOf("table" to table, "pokemon" to pokemon, "level" to level, "code" to code, "legacyCode" to recipes.code(selection))
            } }
        }
        for (address in listOf(0L, 0x04000130L, 0x02000001L, 0x02FFFFFFL)) {
            assertThrows(IllegalArgumentException::class.java) { recipes.encounterCode(QuickCheatSelection("pokemon"), address) }
        }
        assertThrows(IllegalStateException::class.java) { recipes.encounterCode(QuickCheatSelection("money"), 0x02180920) }
        val source = catalog.entries.first { it.name.contains("Wild Pokemon and Level Modifier") }
        assertEquals(recipes.encounterCode(QuickCheatSelection("pokemon"), 0x02180920), recipes.encounterCode(QuickCheatSelection(source.id), 0x02180920))
        val fixture = File("build/test-artifacts/soulsilver-encounters.json")
        fixture.parentFile.mkdirs()
        fixture.writeText(gson.toJson(programs))
    }

    @Test fun `resolver failures have distinct messages and are never parsed as successful tables`() {
        for (status in listOf(0L, 2L, 3L)) {
            val failed = data().also { it[1] = status }
            assertNull(SoulSilverEncounterSnapshot.fromNative(failed))
            assertNotNull(SoulSilverEncounterSnapshot.failureReason(failed))
        }
        assertNull(SoulSilverEncounterSnapshot.failureReason(data()))
        assertNull(SoulSilverEncounterSnapshot.failureReason(longArrayOf()))
    }
}
