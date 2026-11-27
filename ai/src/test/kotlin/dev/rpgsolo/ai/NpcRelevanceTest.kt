package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ChangeRelation
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.2.2 (escrito, não executado; roda na validação final). */
class NpcRelevanceTest {
    private fun sessao(vararg npcs: String): CampaignSession {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "t", 1L, EngineConfig()))
        s.executeAll(
            listOf(CreateEntity(Entity("heroi", "Ayla", EntityKind.PLAYER))) +
                npcs.map { CreateEntity(Entity(it, it.replaceFirstChar(Char::uppercase), EntityKind.NPC)) },
        )
        return s
    }

    @Test
    fun nuncaOrdenaPorOrdemAlfabeticaQuandoHaSinal() {
        val s = sessao("ana", "bruno", "zeca")
        val ids = NpcRelevance.top(s.state, "heroi", signals = NpcSignals(placeNpcIds = setOf("zeca")))
        assertEquals(listOf("zeca"), ids)
    }

    @Test
    fun citadoGanhaDeQuemSoEstaNoLocal() {
        val s = sessao("ana", "bruno")
        val r = NpcRelevance.rank(s.state, "heroi", "falo com Bruno", NpcSignals(placeNpcIds = setOf("ana")))
        assertEquals("bruno", r.first().id)
        assertTrue(r.first().reasons.contains("citado"))
    }

    @Test
    fun papelSoContaParaQuemEstaNoLocal() {
        val s = sessao("ana", "bruno")
        val sig = NpcSignals(placeNpcIds = setOf("ana"), roles = mapOf("ana" to setOf("governante"), "bruno" to setOf("governante")))
        val r = NpcRelevance.rank(s.state, "heroi", signals = sig)
        assertEquals(NpcRelevance.AT_PLACE + NpcRelevance.ROLE_TOP, r.first { it.id == "ana" }.score)
        assertEquals(0, r.first { it.id == "bruno" }.score)
    }

    @Test
    fun relacaoForteEEventoAtivoSomam() {
        val s = sessao("ana", "bruno")
        s.execute(ChangeRelation("ana", "heroi", 40, "ajudou o herói"))
        val r = NpcRelevance.rank(s.state, "heroi", signals = NpcSignals(eventNpcIds = setOf("bruno")))
        assertEquals(NpcRelevance.STRONG_RELATION, r.first { it.id == "ana" }.score)
        assertEquals(NpcRelevance.ACTIVE_EVENT, r.first { it.id == "bruno" }.score)
    }

    @Test
    fun semSinalNinguemEntraEEmpateDesfazPorId() {
        val s = sessao("bruno", "ana")
        assertTrue(NpcRelevance.top(s.state, "heroi").isEmpty())
        assertEquals(listOf("ana", "bruno"), NpcRelevance.rank(s.state, "heroi").map { it.id })
    }

    @Test
    fun acentoENomeNaoQuebramACitacao() {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "t", 1L, EngineConfig()))
        s.executeAll(
            listOf(CreateEntity(Entity("heroi", "Ayla", EntityKind.PLAYER)), CreateEntity(Entity("jose", "José", EntityKind.NPC))),
        )
        assertEquals(listOf("jose"), NpcRelevance.top(s.state, "heroi", "converso com jose"))
    }
}
