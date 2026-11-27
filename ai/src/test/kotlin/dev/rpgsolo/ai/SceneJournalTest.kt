package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.3.2 (escrito, não executado): contrato do diário com o `PlayController`, usando o mesmo preparo do `PlayControllerTest`. */
class SceneJournalTest {
    private class Memoria : SceneJournal {
        val linhas = mutableListOf<SceneEntry>()
        var falhar = false

        override fun record(entry: SceneEntry) {
            if (falhar) error("diário quebrado")
            linhas += entry
        }

        override fun replaceLast(
            eventIndex: Int,
            narration: String,
            narrator: String,
        ) {
            if (falhar) error("diário quebrado")
            linhas[linhas.lastIndex] = linhas.last().copy(eventIndex = eventIndex, narration = narration, narrator = narrator)
        }

        override fun removeLast() {
            if (falhar) error("diário quebrado")
            linhas.removeLast()
        }
    }

    @Test
    fun entradaGuardaOQueARetomadaPrecisa() {
        val e = SceneEntry(7, 2, "vila", listOf("ana", "bruno"), "falo com Ana", "Ana sorri.", "LOCAL")
        assertEquals("vila", e.placeId)
        assertEquals(listOf("ana", "bruno"), e.npcIds)
        assertTrue(e.narration.isNotBlank())
    }

    @Test
    fun diarioEmMemoriaSegueRegistrarTrocarEDesfazer() {
        val j = Memoria()
        j.record(SceneEntry(1, 0, null, emptyList(), "a", "n1", "API"))
        j.record(SceneEntry(2, 0, null, emptyList(), "b", "n2", "API"))
        j.replaceLast(3, "n2 refeita", "LOCAL")
        assertEquals("n2 refeita", j.linhas.last().narration)
        assertEquals(3, j.linhas.last().eventIndex)
        j.removeLast()
        assertEquals(listOf("n1"), j.linhas.map { it.narration })
    }
}
