package dev.rpgsolo.ai

import dev.rpgsolo.engine.FactRecorded
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.Promise
import dev.rpgsolo.engine.PromiseKept
import dev.rpgsolo.engine.PromiseMade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.4.1 (escrito, não executado): índices por NPC, lugar e promessa sobre o diário de cenas. */
class CampaignIndexTest {
    private fun cena(
        evento: Int,
        local: String?,
        vararg npcs: String,
        acao: String = "a$evento",
    ) = SceneEntry(evento, 0, local, npcs.toList(), acao, "n$evento", "LOCAL")

    private val cenas =
        listOf(
            cena(2, "vila", "ana", "bruno"),
            cena(4, "taverna", "ana"),
            cena(7, "vila", "bruno", "bruno"),
            cena(9, null),
            cena(12, "taverna", "ana", "caio"),
        )

    private val estado =
        GameState(
            promises =
                mapOf(
                    "p1" to Promise("p1", "ana", "guardar o mapa", kept = true),
                    "p2" to Promise("p2", "bruno", "pagar a dívida"),
                    "p3" to Promise("p3", "ana", "voltar ao amanhecer"),
                ),
        )

    @Test
    fun indiceVazioNaoQuebra() {
        val i = CampaignIndex.EMPTY
        assertEquals(0, i.sceneCount)
        assertTrue(i.scenesOfNpc("ana").isEmpty())
        assertNull(i.lastSeen("ana"))
        assertNull(i.promise("p1"))
    }

    @Test
    fun indicePorNpcGuardaCenasEmOrdemSemRepetirNpcNaMesmaCena() {
        val i = CampaignIndex.build(cenas, estado)
        assertEquals(listOf(2, 4, 12), i.scenesOfNpc("ana").map { it.eventIndex })
        assertEquals(listOf(2, 7), i.scenesOfNpc("bruno").map { it.eventIndex })
        assertEquals(listOf(4, 12), i.scenesOfNpc("ana", limit = 2).map { it.eventIndex })
        assertEquals(12, i.lastSeen("ana")?.eventIndex)
        assertNull(i.lastSeen("zeca"))
        assertEquals(listOf("ana", "bruno", "caio"), i.npcIds())
    }

    @Test
    fun indicePorLugarIgnoraCenaSemLocal() {
        val i = CampaignIndex.build(cenas, estado)
        assertEquals(listOf(2, 7), i.scenesAt("vila").map { it.eventIndex })
        assertEquals(12, i.lastAt("taverna")?.eventIndex)
        assertEquals(listOf("taverna", "vila"), i.placeIds())
        assertEquals(listOf("ana", "bruno"), i.npcsAt("vila").let { l -> l.sortedBy { it } })
        assertEquals("bruno", i.npcsAt("vila").first())
    }

    @Test
    fun lugaresDoNpcPorFrequenciaEInterseccao() {
        val i = CampaignIndex.build(cenas, estado)
        assertEquals(listOf("taverna", "vila"), i.placesOf("ana"))
        assertEquals(listOf(4, 12), i.scenesOfNpcAt("ana", "taverna").map { it.eventIndex })
        assertTrue(i.scenesOfNpcAt("caio", "vila").isEmpty())
    }

    @Test
    fun marcasDoLogViramPromessasComCena() {
        val log =
            listOf(
                FactRecorded("x", "y"),
                PromiseMade("p1", "ana", "guardar o mapa"),
                FactRecorded("z", "w"),
                PromiseMade("p2", "bruno", "pagar a dívida"),
                PromiseKept("p1"),
            )
        val marcas = CampaignIndex.promiseMarks(log)
        assertEquals(
            listOf(PromiseMark("p1", 2, false), PromiseMark("p2", 4, false), PromiseMark("p1", 5, true)),
            marcas,
        )
        val i = CampaignIndex.build(cenas, estado, marcas)
        // evento 2 cabe na cena de evento 2 (posição 0); evento 5 cabe na cena de evento 7 (posição 2).
        assertEquals(0, i.promise("p1")?.madeScene)
        assertEquals(2, i.promise("p1")?.keptScene)
        assertEquals(1, i.promise("p2")?.madeScene)
        assertNull(i.promise("p2")?.keptScene)
        assertEquals(cenas[0], i.sceneOfPromise("p1"))
    }

    @Test
    fun promessaSemMarcaEntraSemCenaEAbertasFiltramPorNpc() {
        val i = CampaignIndex.build(cenas, estado)
        assertNull(i.promise("p3")?.madeScene)
        assertNull(i.sceneOfPromise("p3"))
        assertEquals(listOf("p2", "p3"), i.openPromises().map { it.id })
        assertEquals(listOf("p3"), i.openPromises("ana").map { it.id })
        assertEquals(listOf("p1", "p3"), i.promises("ana").map { it.id })
    }
}
