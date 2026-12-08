package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.layout.LayoutConfiguration

/** Editable built-ins keep their stable identity and list position after a restart. */
object LayoutCatalog {
    fun restore(builtIns: List<LayoutConfiguration>, saved: List<LayoutConfiguration>): List<LayoutConfiguration> {
        val builtInIds = builtIns.map { it.id }.toSet()
        return builtIns.map { original ->
            if (original.isEditable) {
                saved.lastOrNull { it.id == original.id }?.copy(type = original.type) ?: original
            } else {
                original
            }
        } + saved.filter { it.id !in builtInIds }
    }

    fun toPersist(layouts: List<LayoutConfiguration>): List<LayoutConfiguration> = layouts.filter { it.isEditable }
}
