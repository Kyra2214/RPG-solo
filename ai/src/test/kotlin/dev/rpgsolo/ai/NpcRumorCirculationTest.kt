package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.LearnKnowledge
import dev.rpgsolo.engine.MoveToPlace
import dev.rpgsolo.engine.NpcDossier
import dev.rpgsolo.engine.NpcKnowledgeReference
import dev.rpgsolo.engine.NpcKnowledgeVisibility
import dev.rpgsolo.engine.NpcStructuredIdentity
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.RecordFact
import dev.rpgsolo.engine.SetNpcDossier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcRumorCirculationTest {
    private val factKey = "rumor:ferro-chegou"

    private fun session(): CampaignSession {
        val session = CampaignSession.create(InMemoryEventStore(), CampaignRecord("campaign-rumor", "Teste", 1L, EngineConfig()))
        session.executeAll(
            listOf(
                CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER)),
                CreateEntity(Entity("smith", "Ferreiro", EntityKind.NPC)),
                AddPlace(Place("forge", "Ferraria")),
                DiscoverPlace("forge"),
                MoveToPlace("forge"),
                RecordFact(factKey, "Uma carga de ferro chegou à ferraria."),
                SetNpcDossier(
                    NpcDossier(
                        "smith",
                        structuredIdentity = NpcStructuredIdentity(professionId = "ferreiro"),
                        knowledge = listOf(NpcKnowledgeReference(factKey, NpcKnowledgeVisibility.PUBLIC, "forge", "ferreiro")),
                        presentPlaceId = "forge",
                    ),
                ),
            ),
        )
        return session
    }

    @Test
    fun compartilharEnsinaRumorComoNaoConfirmadoERegistraUmaUnicaVez() {
        val session = session()
        val plan = NpcRumorCirculation.plan(session.state, "smith", "hero")!!
        assertEquals(factKey, plan.candidate.factKey)
        assertTrue(plan.commands.first() is LearnKnowledge)
        val learning = plan.commands.first() as LearnKnowledge
        assertTrue(learning.believed)
        assertEquals("${NpcRumorCirculation.SOURCE_PREFIX}smith", learning.source)
        assertTrue(session.executeAll(plan.commands) is dev.rpgsolo.engine.ExecResult.Accepted)
        assertTrue(session.state.knowledge.getValue(factKey).believed)
        assertEquals(1, session.state.npcSocialInteractions.size)
        assertEquals(NpcRumorCirculation.INTERACTION_KIND, session.state.npcSocialInteractions.values.single().kind)
        assertEquals("Uma carga de ferro chegou à ferraria.", session.state.facts.getValue(factKey))
        assertNull(NpcRumorCirculation.plan(session.state, "smith", "hero"))
    }

    @Test
    fun fatoJaConhecidoOuNpcAusenteNaoPodeSerRecompartilhado() {
        val session = session()
        session.execute(LearnKnowledge(factKey, "Uma carga de ferro chegou à ferraria.", "outro-npc", believed = true))
        assertNull(NpcRumorCirculation.plan(session.state, "smith", "hero"))
        val absent = session.state.copy(npcDossiers = emptyMap())
        assertNull(NpcRumorCirculation.plan(absent, "smith", "hero"))
    }
}
