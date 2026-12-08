package me.magnum.melonds.ui.emulator.cheats

import androidx.annotation.Keep
import me.magnum.melonds.domain.model.RomInfo

@Keep data class QuickCheatChoice(val value: Int, val label: String)
@Keep data class QuickCheatEntry(
    val id: String,
    val group: String,
    val groupKey: String,
    val exclusive: Boolean,
    val name: String,
    val description: String,
    val code: String,
    val originalName: String? = null,
    val issue: String? = null,
)
@Keep data class QuickCheatCatalog(
    val gameCode: String,
    val checksum: String,
    val sourceVersion: String,
    val source: String,
    val entries: List<QuickCheatEntry>,
    val pokemon: List<QuickCheatChoice>,
    val moves: List<QuickCheatChoice>,
    val title: String? = null,
    val originalTitle: String? = null,
) {
    fun supports(info: RomInfo) = info.gameCode == gameCode && info.headerChecksumString() == checksum
    fun group(key: String) = entries.filter { it.groupKey == key }
    val hasSoulSilverForms get() = gameCode == "IPGK" && checksum == "9DF0F2A8"
    val displayTitle get() = title ?: "$gameCode-$checksum"
}

@Keep data class QuickCheatSelection(val id: String, val values: Map<String, Int> = emptyMap())

data class QuickCheatField(
    val id: String,
    val label: String,
    val initial: Int,
    val min: Int = 0,
    val max: Int = 999,
    val choices: List<QuickCheatChoice> = emptyList(),
)

data class QuickCheatRecipe(
    val id: String,
    val name: String,
    val group: String,
    val description: String,
    val fields: List<QuickCheatField> = emptyList(),
    val persistent: Boolean = true,
)

/** Parse instructions without interpreting E-block payload words as opcodes. */
object QuickCheatProgram {
    private val whitespace = Regex("\\s+")
    private val hexWord = Regex("[0-9a-fA-F]{8}")
    fun words(code: String): IntArray {
        val parts = code.trim().split(whitespace)
        require(parts.isNotEmpty() && parts.size % 2 == 0 && parts.size <= 32768) { "치트 코드 길이가 올바르지 않습니다." }
        require(parts.all { it.matches(hexWord) }) { "치트 코드 형식이 올바르지 않습니다." }
        val words = parts.map { it.toLong(16).toInt() }.toIntArray()
        var i = 0
        while (i < words.size) {
            val a = words[i].toUInt()
            if (a shr 28 == 0xEu) {
                val bytes = words[i + 1].toUInt().toLong()
                val payloadWords = ((bytes + 7) / 8) * 2
                require(payloadWords <= words.size - i - 2) { "치트 데이터가 잘렸습니다." }
                i += payloadWords.toInt()
            }
            i += 2
        }
        return words
    }

    fun triggers(code: String): List<QuickCheatChoice> {
        val words = words(code)
        val masks = linkedSetOf<Int>()
        var i = 0
        while (i < words.size) {
            val a = words[i].toUInt()
            val b = words[i + 1].toUInt()
            if (a == 0x94000130u || a == 0x94000136u) {
                val bits = if (a == 0x94000130u) 0x3FFu else 3u
                val pressed = ((b shr 16).inv() and b.inv() and bits).toInt()
                masks.add(if (a == 0x94000136u) pressed shl 10 else pressed)
            }
            if (a shr 28 == 0xEu) i += (((b.toLong() + 7) / 8) * 2).toInt()
            i += 2
        }
        return (if (masks.isEmpty()) listOf(0) else masks.toList()).map { QuickCheatChoice(it, keyLabel(it)) }
    }

    fun keyLabel(mask: Int): String {
        val names = listOf("A", "B", "SELECT", "START", "→", "←", "↑", "↓", "R", "L", "X", "Y")
        return names.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.joinToString(" + ").ifEmpty { "버튼 조건 없음" }
    }
}

class QuickCheatRecipes(val catalog: QuickCheatCatalog) {
    // Every generated selector refers to actual source entries; no address is reused across ROMs.
    private val sourceGroups by lazy { catalog.entries.groupBy { it.groupKey } }
    private val sourceSelectors by lazy {
        sourceGroups.values.filter { group -> group.size > 1 && group.any { it.issue == null } &&
            (group.first().exclusive || Regex("Modifier|Multiplier|Nature|Marking|Weather|Season", RegexOption.IGNORE_CASE).containsMatchIn(group.first().groupKey))
        }.associateBy { "choose:${it.first().id}" }
    }
    private val entriesById by lazy { catalog.entries.associateBy { it.id } }
    private fun sourceRecipe(id: String, entries: List<QuickCheatEntry>): QuickCheatRecipe {
        val choices = entries.mapIndexedNotNull { i, entry ->
            if (entry.issue == null) QuickCheatChoice(i, entry.name) else null
        }
        return QuickCheatRecipe(id, entries.first().group, "분류별 값 선택",
            "원본 치트를 목록에서 선택합니다. 선택한 항목의 설명·버튼·상황 조건을 확인하세요.",
            listOf(QuickCheatField("variant", "종류 선택", choices.first().value, 0, entries.lastIndex, choices)))
    }

    fun selectedEntry(selection: QuickCheatSelection): QuickCheatEntry? {
        val entries = sourceSelectors[selection.id] ?: return entriesById[selection.id]
        val index = selection.values["variant"] ?: recipe(selection.id).fields.first().initial
        return entries.getOrNull(index)
    }
    private fun range(min: Int, max: Int) = (min..max).map { QuickCheatChoice(it, it.toString()) }
    private fun variant(id: String, name: String, groupKey: String, description: String = ""): QuickCheatRecipe {
        val entries = catalog.group(groupKey)
        return QuickCheatRecipe(id, name, "값 선택", description.ifEmpty { entries.first().description }, listOf(
            QuickCheatField("variant", "종류 선택", 0, 0, entries.lastIndex, entries.mapIndexed { i, e -> QuickCheatChoice(i, e.name) }),
        ))
    }

    val configured: List<QuickCheatRecipe> by lazy {
        if (!catalog.hasSoulSilverForms) sourceSelectors.map { (id, entries) -> sourceRecipe(id, entries) }
        else listOf(
            QuickCheatRecipe("pokemon", "원하는 포켓몬 출현", "포켓몬", "풀숲이 있는 필드에서 적용한 뒤 야생 포켓몬과 조우하세요. 맵을 이동하면 다시 적용하세요. 볼을 버릴 필요가 없습니다.", listOf(
                QuickCheatField("pokemon", "포켓몬", 249, 1, 493, catalog.pokemon),
                QuickCheatField("level", "레벨", 50, 1, 100, range(1, 100)),
            ), persistent = false),
            QuickCheatRecipe("money", "소지금 지정", "아이템", "현재 소지금을 선택한 금액으로 바꿉니다.", listOf(QuickCheatField("amount", "금액", 999999, 0, 999999)), false),
            QuickCheatRecipe("candy", "이상한사탕 개수 지정", "아이템", "가방 회복 포켓의 첫 항목을 이상한사탕으로 바꿉니다.", listOf(QuickCheatField("amount", "개수", 99, 1, 999)), false),
            QuickCheatRecipe("masterball", "마스터볼 개수 지정", "아이템", "가방 볼 포켓의 첫 항목을 마스터볼로 바꿉니다.", listOf(QuickCheatField("amount", "개수", 99, 1, 999)), false),
            QuickCheatRecipe("move", "기술머신17 기술 선택", "기술", "가방의 기술머신17이 가르치는 기술을 변경합니다. 원하는 포켓몬에게 사용하세요.", listOf(QuickCheatField("move", "기술", 85, 1, 467, catalog.moves)), false),
            variant("nature", "야생 포켓몬 성격 선택", "Wild Pokemon Nature Modifier Codes"),
            variant("ability", "마킹으로 특성 선택", "Ability Marking Codes", "적용 후 PC에서 대상 포켓몬의 마킹을 바꾸세요. 특성·마킹·성별 코드는 하나씩 사용하세요."),
            variant("marking", "마킹 효과 선택 · 6V·이로치·친밀도", "Pokemon Marking Codes", "적용 후 PC 포켓몬 정리에서 대상 포켓몬의 마킹을 바꾸세요."),
            QuickCheatRecipe("ev", "마킹으로 노력치 직접 지정", "능력치", "켜기 후 PC에서 대상 포켓몬의 마킹을 변경하세요. 능력별0~252, 합계510 이하입니다.", listOf(
                QuickCheatField("hp", "체력", 4, 0, 252), QuickCheatField("attack", "공격", 252, 0, 252),
                QuickCheatField("defense", "방어", 0, 0, 252), QuickCheatField("speed", "스피드", 252, 0, 252),
                QuickCheatField("spAttack", "특수공격", 0, 0, 252), QuickCheatField("spDefense", "특수방어", 0, 0, 252),
            )),
            variant("experience", "경험치 배율 선택", "Experience Multiplier Codes", "배율은 하나만 선택하세요. 학습장치와 함께 사용할 때 적용되지 않을 수 있습니다."),
            variant("evMultiplier", "노력치 획득 배율 선택", "EV Multiplier Codes"),
            QuickCheatRecipe("level", "야생 포켓몬 레벨 선택", "포켓몬", "야생 포켓몬 레벨을1~100 중에서 지정합니다.", listOf(QuickCheatField("level", "레벨", 50, 1, 100, range(1, 100)))),
            variant("hiddenPower", "잠재파워 타입 선택", "Wild Pokemon IV Modifier For Hidden Powers"),
            variant("maleNature", "박스1 첫 포켓몬 · 수컷과 성격", "Male + Nature Modifier Codes"),
            variant("femaleNature", "박스1 첫 포켓몬 · 암컷과 성격", "Female + Nature Modifier Codes"),
        )
    }

    private val variantGroups = mapOf(
        "nature" to "Wild Pokemon Nature Modifier Codes", "ability" to "Ability Marking Codes",
        "marking" to "Pokemon Marking Codes", "experience" to "Experience Multiplier Codes",
        "evMultiplier" to "EV Multiplier Codes", "level" to "Wild Pokemon Level Modifier Codes",
        "hiddenPower" to "Wild Pokemon IV Modifier For Hidden Powers", "maleNature" to "Male + Nature Modifier Codes",
        "femaleNature" to "Female + Nature Modifier Codes",
    )

    private fun parameterRecipeId(id: String): String {
        if (!catalog.hasSoulSilverForms) return id
        val entry = catalog.entries.firstOrNull { it.id == id } ?: return id
        return when {
            entry.groupKey == "Wild Pokemon Modifier Codes" && entry.name.contains("Modifier") -> "pokemon"
            entry.name.contains("TM17 Move Modifier") -> "move"
            entry.name.contains("Level Modifier Code") -> "level"
            else -> id
        }
    }

    fun recipe(id: String): QuickCheatRecipe {
        configured.firstOrNull { it.id == id }?.let { return it }
        val entry = entriesById[id] ?: error("치트 항목이 없습니다.")
        val parameterId = parameterRecipeId(id)
        if (parameterId != id) {
            val base = configured.first { it.id == parameterId }
            return base.copy(id = id, name = entry.name, group = entry.group)
        }
        return QuickCheatRecipe(entry.id, entry.name, entry.group, listOfNotNull(entry.issue, entry.description).joinToString("\n\n"))
    }

    fun defaults(id: String) = recipe(id).fields.associate { it.id to it.initial }

    fun encounterRequest(selection: QuickCheatSelection): SoulSilverEncounterRequest? {
        if (!catalog.hasSoulSilverForms || parameterRecipeId(selection.id) != "pokemon") return null
        val v = values(selection)
        return SoulSilverEncounterRequest(v.getValue("pokemon"), v.getValue("level"))
    }

    /** Bind only a validated active field address, rather than a heap-distance guess. */
    fun encounterCode(selection: QuickCheatSelection, tableAddress: Long): String {
        val request = encounterRequest(selection) ?: error("이 ROM·치트는 필드 주소 적용을 지원하지 않습니다.")
        require(tableAddress in 0x02000000L..(0x02FFFFFFL - 0xC4) && tableAddress % 4 == 0L)
        val address = tableAddress.toString(16).uppercase().padStart(8, '0')
        return """
            D3000000 $address
            D5000000 ${hex(request.pokemon)}
            C0000000 00000027
            D7000000 00000014
            D2000000 00000000
            D3000000 $address
            D5000000 ${hex(request.level)}
            C0000000 0000000B
            D8000000 00000008
            D2000000 00000000
        """.trimIndent().also { QuickCheatProgram.words(it) }
    }

    private fun values(selection: QuickCheatSelection): Map<String, Int> {
        val recipe = recipe(selection.id)
        val values = defaults(selection.id) + selection.values
        for (f in recipe.fields) {
            val v = values.getValue(f.id)
            require(v in f.min..f.max && (f.choices.isEmpty() || f.choices.any { it.value == v })) { "${f.label}: ${f.min}~${f.max} 범위에서 선택하세요." }
        }
        if (selection.id == "ev") require(recipe.fields.sumOf { values.getValue(it.id) } <= 510) { "노력치 합계는510 이하여야 합니다." }
        return values
    }

    private fun hex(value: Int, width: Int = 8) = value.toString(16).uppercase().padStart(width, '0')
    private fun write(offset: String, value: String) = "6211226C 00000000\nB211226C 00000000\n$offset $value\nD2000000 00000000"

    fun code(selection: QuickCheatSelection): String {
        val v = values(selection)
        if (!catalog.hasSoulSilverForms) {
            val entry = selectedEntry(selection) ?: error("치트 항목이 없습니다.")
            require(entry.issue == null) { entry.issue ?: "사용할 수 없는 항목입니다." }
            QuickCheatProgram.words(entry.code)
            return entry.code
        }
        val code = when (val id = parameterRecipeId(selection.id)) {
            "pokemon" -> """
                6211226C 00000000
                B211226C 00000000
                D5000000 ${hex(v.getValue("pokemon"))}
                C0000000 00000027
                D7000000 00032A48
                D2000000 00000000
                6211226C 00000000
                B211226C 00000000
                D5000000 ${hex(v.getValue("level"))}
                C0000000 0000000B
                D8000000 00032A3C
                D2000000 00000000
            """.trimIndent()
            "money" -> write("0000D068", hex(v.getValue("amount")))
            "candy" -> write("0000DB54", hex(v.getValue("amount"), 4) + "0032")
            "masterball" -> write("0000DCF4", hex(v.getValue("amount"), 4) + "0001")
            "move" -> "12100798 ${hex(v.getValue("move"))}"
            "level" -> "52247694 28038800\n122485EC 000020${hex(v.getValue("level"), 2)}\nD2000000 00000000"
            "ev" -> """
                1206F146 00004800
                0206F148 023C0B91
                1206F14C 00004700
                E23C0B90 00000018
                61384803 82B84801
                BDF8B014 0000${hex(v.getValue("spAttack"), 2)}${hex(v.getValue("spDefense"), 2)}
                ${hex(v.getValue("speed"), 2)}${hex(v.getValue("defense"), 2)}${hex(v.getValue("attack"), 2)}${hex(v.getValue("hp"), 2)} 46C046C0
            """.trimIndent()
            in variantGroups -> catalog.group(variantGroups.getValue(id))[v.getValue("variant")].code
            else -> catalog.entries.first { it.id == selection.id }.code
        }
        QuickCheatProgram.words(code)
        return code
    }

    fun conflictKey(id: String): String? {
        if (!catalog.hasSoulSilverForms) {
            val entry = sourceSelectors[id]?.first() ?: entriesById[id]
            return if (entry?.exclusive == true) entry.groupKey else null
        }
        val group = variantGroups[parameterRecipeId(id)] ?: catalog.entries.firstOrNull { it.id == id }?.groupKey
        return when {
            id == "ev" || group in listOf("Pokemon Marking Codes", "Ability Marking Codes", "Male + Nature Modifier Codes", "Female + Nature Modifier Codes") -> "pokemon-edit"
            id in variantGroups -> group
            catalog.entries.firstOrNull { it.id == id }?.exclusive == true -> group
            else -> null
        }
    }

    fun withEnabled(current: List<QuickCheatSelection>, selection: QuickCheatSelection): List<QuickCheatSelection> {
        code(selection)
        val conflict = conflictKey(selection.id)
        return current.filter { it.id != selection.id && (conflict == null || conflictKey(it.id) != conflict) } + selection
    }
}
