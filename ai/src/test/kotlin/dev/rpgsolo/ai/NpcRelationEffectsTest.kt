package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ChangeRelation
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.MoveToPlace
import dev.rpgsolo.engine.NpcDossier
import dev.rpgsolo.engine.NpcKnowledgeReference
import dev.rpgsolo.engine.NpcKnowledgeVisibility
import dev.rpgsolo.engine.NpcSocialInteractionRecord
import dev.rpgsolo.engine.NpcStructuredIdentity
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.RecordFact
import dev.rpgsolo.engine.RecordNpcSocialInteraction
import dev.rpgsolo.engine.SetNpcDossier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcRelationEffectsTest {
    private val key = "hero-profession:hero:ferreiro"
    private val profile = PerfilPersonagem.montar(oficios = listOf(PerfilItem("ferreiro", "Ferreiro")))

    private fun state(relation: Int = 0): GameState =
        GameState(
            entities =
                mapOf(
                    "hero" to Entity("hero", "Herói", EntityKind.PLAYER),
                    "smith" to Entity("smith", "Ferreiro", EntityKind.NPC),
                ),
            places = mapOf("forge" to Place("forge", "Ferraria")),
            currentPlaceId = "forge",
            facts = mapOf(key to "O herói trabalha como ferreiro."),
            npcDossiers =
                mapOf(
                    "smith" to
                        NpcDossier(
                            "smith",
                            structuredIdentity = NpcStructuredIdentity(professionId = "ferreiro"),
                            knowledge = listOf(NpcKnowledgeReference(key, NpcKnowledgeVisibility.PUBLIC, "forge")),
                            presentPlaceId = "forge",
                        ),
                ),
            relations = mapOf("smith\u0000hero" to relation),
        )

    @Test
    fun saudacaoProfissionalGeraMudancaDirecionalERegistroAtomico() {
        val plan = NpcRelationEffects.plan(state(), "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-1")
        assertEquals(2, plan?.delta)
        assertTrue(plan?.commands?.first() is ChangeRelation)
        assertTrue(plan?.commands?.last() is RecordNpcSocialInteraction)
        val relation = plan!!.commands.first() as ChangeRelation
        assertEquals("smith", relation.fromId)
        assertEquals("hero", relation.toId)
        assertEquals(2, relation.delta)
    }

    @Test
    fun ajudaEOfensaUsamValoresDaTabelaERespeitamRelacaoExistente() {
        val help =
            NpcRelationEffects.plan(
                state(relation = -45),
                "hero",
                "smith",
                profile,
                NpcSocialInteraction.PROFESSIONAL_HELP,
                "help-1",
            )
        assertEquals(1, help?.delta)
        val insult =
            NpcRelationEffects.plan(
                state(relation = 40),
                "hero",
                "smith",
                profile,
                NpcSocialInteraction.PROFESSIONAL_INSULT,
                "insult-1",
            )
        assertEquals(-5, insult?.delta)
        val capped =
            NpcRelationEffects.plan(
                state(relation = 99),
                "hero",
                "smith",
                profile,
                NpcSocialInteraction.PROFESSIONAL_GREETING,
                "greet-2",
            )
        assertEquals(1, capped?.delta)
    }

    @Test
    fun aplicacaoGravaRelacaoEChaveIdempotenteNoMesmoLote() {
        val session = CampaignSession.create(InMemoryEventStore(), CampaignRecord("campaign", "Teste", 1L, EngineConfig()))
        session.executeAll(
            listOf(
                CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER)),
                CreateEntity(Entity("smith", "Ferreiro", EntityKind.NPC)),
                AddPlace(Place("forge", "Ferraria")),
                DiscoverPlace("forge"),
                MoveToPlace("forge"),
                RecordFact(key, "O herói trabalha como ferreiro."),
                SetNpcDossier(
                    NpcDossier(
                        "smith",
                        structuredIdentity = NpcStructuredIdentity(professionId = "ferreiro"),
                        knowledge = listOf(NpcKnowledgeReference(key, NpcKnowledgeVisibility.PUBLIC, "forge")),
                        presentPlaceId = "forge",
                    ),
                ),
            ),
        )
        val plan =
            NpcRelationEffects.plan(
                session.state,
                "hero",
                "smith",
                profile,
                NpcSocialInteraction.PROFESSIONAL_GREETING,
                "greet-once",
            )!!
        assertTrue(session.executeAll(plan.commands) is dev.rpgsolo.engine.ExecResult.Accepted)
        assertEquals(2, session.state.relations["smith\\u0000hero"])
        assertEquals(1, session.state.npcSocialInteractions.size)
        assertNull(
            NpcRelationEffects.plan(session.state, "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-once"),
        )
    }

    @Test
    fun interacaoSemRegraPresencaConhecimentoOuJaResolvidaNaoGeraEfeito() {
        assertNull(
            NpcRelationEffects.plan(state(), "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-1", emptyList()),
        )
        val absent = state().copy(npcDossiers = emptyMap())
        assertNull(NpcRelationEffects.plan(absent, "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-2"))
        val noKnowledge = state().copy(npcDossiers = mapOf("smith" to state().npcDossiers.getValue("smith").copy(knowledge = emptyList())))
        assertNull(NpcRelationEffects.plan(noKnowledge, "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-3"))
        val record =
            NpcSocialInteractionRecord("npc-social:5:smith:4:hero:greet-4", "smith", "hero", "greet-4", "PROFESSIONAL_GREETING", "forge")
        val repeated = state().copy(npcSocialInteractions = mapOf(record.key to record))
        assertNull(NpcRelationEffects.plan(repeated, "hero", "smith", profile, NpcSocialInteraction.PROFESSIONAL_GREETING, "greet-4"))
    }
}
