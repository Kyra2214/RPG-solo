package dev.rpgsolo.ui

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.NpcDossier
import dev.rpgsolo.engine.NpcStructuredIdentity
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.SetNpcDossier
import dev.rpgsolo.world.CenaInstanciavel
import dev.rpgsolo.world.LocalCena
import dev.rpgsolo.world.NpcCena
import org.junit.Assert.assertEquals
import org.junit.Test

class NpcPresenceInstantiationTest {
    @Test
    fun snapshotLimpaPresencaDeNpcDoMundoQueMorreuOuSaiuDaCidade() {
        val session = CampaignSession.create(InMemoryEventStore(), CampaignRecord("campaign-2", "Teste", 2L, EngineConfig()))
        session.execute(CreateEntity(Entity("npc.guarda", "Guarda", EntityKind.NPC)))
        session.execute(AddPlace(Place("vila", "Vila")))
        session.execute(SetNpcDossier(NpcDossier("npc.guarda", presentPlaceId = "vila")))
        val scene =
            CenaInstanciavel(
                "vila",
                LocalCena("vila", "Vila", "Cidade"),
                emptyList(),
                emptyList(),
                npcIdsConhecidosNoMundo = setOf("npc.guarda"),
                npcIdsVivosNaCidade = emptySet(),
            )
        assertEquals(null, InstanciacaoCampanha.instanciar(session, scene))
        assertEquals(null, session.state.npcDossiers.getValue("npc.guarda").presentPlaceId)
    }

    @Test
    fun cidadeMarcaPresencaSemSobrescreverIdentidadeOuDossieExistente() {
        val session = CampaignSession.create(InMemoryEventStore(), CampaignRecord("campaign", "Teste", 1L, EngineConfig()))
        session.execute(CreateEntity(Entity("npc.ferreiro", "Ferreiro", EntityKind.NPC)))
        session.execute(
            SetNpcDossier(
                NpcDossier(
                    "npc.ferreiro",
                    personality = "reservado",
                    structuredIdentity = NpcStructuredIdentity(professionId = "ferreiro"),
                ),
            ),
        )
        val scene =
            CenaInstanciavel(
                "vila",
                LocalCena("vila", "Vila", "Cidade"),
                listOf(NpcCena("npc.ferreiro", "Ferreiro", "Oficial da ferraria")),
                emptyList(),
            )
        assertEquals(null, InstanciacaoCampanha.instanciar(session, scene))
        val stored = session.state.npcDossiers.getValue("npc.ferreiro")
        assertEquals("vila", stored.presentPlaceId)
        assertEquals("reservado", stored.personality)
        assertEquals("ferreiro", stored.structuredIdentity.professionId)
    }
}
