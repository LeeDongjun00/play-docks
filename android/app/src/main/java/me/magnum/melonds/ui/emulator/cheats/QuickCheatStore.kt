package me.magnum.melonds.ui.emulator.cheats

import android.content.Context
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.magnum.melonds.domain.model.Cheat
import me.magnum.melonds.domain.model.RomInfo
import javax.inject.Inject
import javax.inject.Singleton
import java.util.zip.GZIPInputStream

@Singleton
class QuickCheatStore @Inject constructor(@ApplicationContext context: Context) {
    private val assets = context.assets
    private val preferences = context.getSharedPreferences("soulsilver_quick_cheats_v1", Context.MODE_PRIVATE)
    private val gson = Gson()
    val index: PokemonCheatIndex by lazy {
        assets.open("cheats/pokemon/index.json").bufferedReader().use { gson.fromJson(it, PokemonCheatIndex::class.java) }
    }
    private val cache = object : LinkedHashMap<String, QuickCheatCatalog>(3, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, QuickCheatCatalog>?) = size > 2
    }

    @Synchronized fun loadGame(key: String): QuickCheatCatalog {
        cache[key]?.let { return it }
        val game = index.games.single { it.key == key }
        val catalog = GZIPInputStream(assets.open(game.asset)).bufferedReader().use { gson.fromJson(it, QuickCheatCatalog::class.java) }
        check(catalog.gameCode == game.gameCode && catalog.checksum == game.checksum && catalog.entries.size == game.count)
        cache[key] = catalog
        return catalog
    }

    fun catalogFor(info: RomInfo): QuickCheatCatalog? = index.match(info)?.let { loadGame(it.key) }

    private fun key(info: RomInfo) = "${info.gameCode}-${info.headerChecksumString()}"

    fun selections(info: RomInfo): List<QuickCheatSelection> {
        val catalog = catalogFor(info) ?: return emptyList()
        return runCatching {
            val parsed = gson.fromJson(preferences.getString(key(info), "[]"), Array<QuickCheatSelection>::class.java).toList()
            val recipes = QuickCheatRecipes(catalog)
            parsed.filter { runCatching { recipes.code(it) }.isSuccess }
        }.getOrDefault(emptyList())
    }

    suspend fun save(info: RomInfo, selections: List<QuickCheatSelection>) = withContext(Dispatchers.IO) {
        require(catalogFor(info)?.supports(info) == true)
        check(preferences.edit().putString(key(info), gson.toJson(selections)).commit()) { "치트 선택을 저장하지 못했습니다." }
    }

    suspend fun enabledCheats(info: RomInfo): List<Cheat> = withContext(Dispatchers.IO) {
        val catalog = catalogFor(info) ?: return@withContext emptyList()
        val recipes = QuickCheatRecipes(catalog)
        selections(info).map { s ->
            Cheat(null, -1, recipes.recipe(s.id).name, "몬스터볼 치트 메뉴", recipes.code(s).replace('\n', ' '), true)
        }
    }
}

data class QuickCheatMenuState(
    val loading: Boolean = true,
    val catalog: QuickCheatCatalog? = null,
    val romInfo: RomInfo? = null,
    val enabled: List<QuickCheatSelection> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val busy: Boolean = false,
    val games: List<PokemonCheatGame> = emptyList(),
    val canApply: Boolean = false,
    val resultSequence: Long = 0,
    val lastActionId: String? = null,
    val appliedSelection: QuickCheatSelection? = null,
)
