package me.magnum.melonds.ui.emulator.cheats

data class SoulSilverEncounterRequest(val pokemon: Int, val level: Int) {
    init { require(pokemon in 1..493 && level in 1..100) }
}

/** Read-only witness of the active linked Korean SoulSilver field table. */
data class SoulSilverEncounterSnapshot(
    val base: Long,
    val species: List<Int>,
    val levels: List<Int>,
) {
    val isGrassTableReady get() = species.size == 40 && levels.size == 12 && species.take(36).all { it in 1..493 } && levels.all { it in 1..100 }

    fun verifyApplied(before: SoulSilverEncounterSnapshot, request: SoulSilverEncounterRequest) {
        check(base == before.base) { "적용 중 필드 데이터가 바뀌었습니다. 풀숲에서 메뉴를 다시 열어 적용하세요." }
        check(species.size == 40 && levels.size == 12 && species.all { it == request.pokemon } && levels.all { it == request.level }) {
            "출현표에 선택값이 기록되지 않았습니다. 다른 출현 치트를 끄고 풀숲에서 다시 적용하세요."
        }
    }

    companion object {
        fun fromNative(data: LongArray?): SoulSilverEncounterSnapshot? {
            if (data == null || data.size != 55 || data[0] != 2L || data[1] != 1L) return null
            val base = data[2]
            if (base !in 0x02000000L..(0x02FFFFFFL - 0xC4) || base % 4 != 0L) return null
            if (data.slice(3..42).any { it !in 0L..65535L } || data.slice(43..54).any { it !in 0L..255L }) return null
            return SoulSilverEncounterSnapshot(base, data.slice(3..42).map { it.toInt() }, data.slice(43..54).map { it.toInt() })
        }

        fun failureReason(data: LongArray?): String? {
            if (data == null || data.size != 55 || data[0] != 2L) return null
            return when (data[1]) {
                0L -> "현재 실행 중인 필드와 연결된 출현표를 찾지 못했습니다. 게임 내 메뉴·대화를 닫고 필드에서 다시 시도하세요."
                2L -> "출현표 후보가 둘 이상이라 적용을 중지했습니다. 맵을 이동한 뒤 풀숲에서 다시 시도하세요."
                3L -> "현재 맵의 일반 풀숲 출현 데이터가 비어 있거나 다른 치트로 바뀌어 있습니다. 다른 출현 치트를 끄고 풀숲이 있는 맵에서 시도하세요."
                else -> null
            }
        }
    }
}
