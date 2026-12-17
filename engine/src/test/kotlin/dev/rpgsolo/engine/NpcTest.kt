package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcTest {
    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 3L, EngineConfig())).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, stats = mapOf("analise" to 2))),
                    CreateEntity(Entity("sem", "Sem perícia", EntityKind.PLAYER)),
                    CreateEntity(Entity("guarda", "Guarda", EntityKind.NPC)),
                ),
            )
        }

    private val plan =
        RevealPlan(
            "guarda",
            "analise",
            CheckSpec("analise", 1, 20, 0, 1),
            listOf("parece forte", "está ferido na perna", "esconde uma chave"),
        )

    @Test fun semAHabilidadeNadaEhRoladoNemLiberado() {
        val s = session()
        val before = s.mark()
        assertTrue(Reveal.run(s, "sem", plan) is RevealResult.NotAllowed)
        assertEquals(before, s.mark())
        assertTrue(s.state.knowledge.isEmpty())
    }

    @Test fun testeLiberaSoOsNiveisDoResultado() {
        val s = session()
        val r = Reveal.run(s, "hero", plan) as RevealResult.Revealed
        assertEquals(r.levelsReleased, s.state.knowledge.size)
        assertEquals(r.texts, plan.levels.take(r.levelsReleased))
        assertTrue(s.state.knowledge.values.all { it.source == "teste:analise" })
    }

    @Test fun repetirNaoFalhaNemDuplica() {
        val s = session()
        Reveal.run(s, "hero", plan)
        val n = s.state.knowledge.size
        assertTrue(Reveal.run(s, "hero", plan) is RevealResult.Revealed)
        assertTrue(s.state.knowledge.size >= n)
    }

    @Test fun contextoSoComSegredoQueACenaExigeOuFoiLiberado() {
        val book = DossierBook()
        book.put(
            NpcDossier(
                "guarda",
                "desconfiado",
                goals = listOf("proteger o portão"),
                secrets = listOf(Secret("s1", "vende informações"), Secret("s2", "o rei morreu", falseInfo = true)),
            ),
        )
        val sem = book.contextFor(listOf("guarda")).single()
        assertFalse("vende" in sem)
        val com = book.contextFor(listOf("guarda"), exposed = setOf("s1")).single()
        assertTrue("NÃO revelar" in com && "vende informações" in com)
        assertFalse("rei morreu" in com)
        val lib = book.contextFor(listOf("guarda"), released = setOf("s2")).single()
        assertTrue("liberado ao jogador" in lib && "[informação falsa]" in lib)
        assertTrue(book.contextFor(listOf("outro")).isEmpty())
    }

    @Test fun diarioMostraCrencaComoCrenca() {
        val s = session()
        s.execute(LearnKnowledge("a", "há um túnel", "conversa", believed = true))
        s.execute(LearnKnowledge("b", "a porta é de ferro", "pista"))
        val j = journal(s.state)
        assertTrue(j[0].contains("acreditado") && !j[1].contains("acreditado"))
    }

    @Test fun eventoAntigoDeDossieUsaDefaultsEstruturadosVazios() {
        val event = Codec.decodeEvent("""{"t":"NpcDossierStored","dossier":{"npcId":"guarda","personality":"reservado"}}""")
        val dossier = (event as NpcDossierStored).dossier
        assertEquals(NpcStructuredIdentity(), dossier.structuredIdentity)
        assertTrue(dossier.knowledge.isEmpty())
        assertEquals(null, dossier.presentPlaceId)
    }

    @Test fun identidadeEstruturadaEConhecimentoFazemRoundTrip() {
        val dossier =
            NpcDossier(
                "guarda",
                structuredIdentity = NpcStructuredIdentity("elfo", "sentinela", "guarda", originPublic = true),
                knowledge = listOf(NpcKnowledgeReference("fato:ponte", NpcKnowledgeVisibility.PUBLIC, "aldeia", "ferreiro")),
                presentPlaceId = "aldeia",
            )
        val decoded = Codec.decodeEvent(Codec.encode(NpcDossierStored(dossier))) as NpcDossierStored
        assertEquals(dossier, decoded.dossier)
        assertEquals("ferreiro", decoded.dossier.knowledge.single().rumorTopicId)
    }

    @Test fun conhecimentoNaoPodeReferenciarFatoOuLocalInexistente() {
        val s = session()
        val missingFact = NpcDossier("guarda", knowledge = listOf(NpcKnowledgeReference("inexistente")))
        assertTrue(s.execute(SetNpcDossier(missingFact)) is ExecResult.Rejected)
        s.execute(RecordFact("fato:ponte", "A ponte foi reparada."))
        val missingPlace =
            NpcDossier("guarda", knowledge = listOf(NpcKnowledgeReference("fato:ponte", placeId = "inexistente")))
        assertTrue(s.execute(SetNpcDossier(missingPlace)) is ExecResult.Rejected)
        assertTrue(s.state.npcDossiers.isEmpty())
        assertTrue(s.execute(SetNpcDossier(NpcDossier("guarda", presentPlaceId = "inexistente"))) is ExecResult.Rejected)
        s.execute(AddPlace(Place("aldeia", "Aldeia")))
        assertTrue(s.execute(SetNpcDossier(NpcDossier("guarda", presentPlaceId = "aldeia"))) is ExecResult.Accepted)
        assertEquals("aldeia", s.state.npcDossiers.getValue("guarda").presentPlaceId)
    }

    @Test
    fun interacaoSocialExigeNpcPresenteEChaveUnica() {
        val s = session()
        s.execute(AddPlace(Place("aldeia", "Aldeia")))
        s.execute(SetNpcDossier(NpcDossier("guarda", presentPlaceId = "aldeia")))
        s.execute(DiscoverPlace("aldeia"))
        s.execute(MoveToPlace("aldeia"))
        val record =
            NpcSocialInteractionRecord("npc-social:5:guarda:4:hero:ola-1", "guarda", "hero", "ola-1", "PROFESSIONAL_GREETING", "aldeia")
        assertTrue(s.execute(RecordNpcSocialInteraction(record)) is ExecResult.Accepted)
        assertTrue(s.execute(RecordNpcSocialInteraction(record)) is ExecResult.Rejected)
        assertEquals(record, s.state.npcSocialInteractions[record.key])
        val other = record.copy(key = "npc-social:5:guarda:4:hero:ola-2", interactionId = "ola-2", placeId = "outro")
        assertTrue(s.execute(RecordNpcSocialInteraction(other)) is ExecResult.Rejected)
    }

    @Test
    fun interacaoSocialPersistidaFazRoundTrip() {
        val record =
            NpcSocialInteractionRecord("npc-social:5:guarda:4:hero:ola", "guarda", "hero", "ola", "PROFESSIONAL_GREETING", "aldeia")
        val event = NpcSocialInteractionRecorded(record)
        assertEquals(event, Codec.decodeEvent(Codec.encode(event)))
        val state = GameState(npcSocialInteractions = mapOf(record.key to record))
        assertEquals(state, Codec.decodeState(Codec.encode(state)))
    }

    @Test fun conhecimentoDuplicadoOuIdentidadePublicaSemIdSaoRecusados() {
        val s = session()
        val duplicate =
            NpcDossier(
                "guarda",
                knowledge = listOf(NpcKnowledgeReference("fato:a"), NpcKnowledgeReference("fato:a", NpcKnowledgeVisibility.PUBLIC)),
            )
        assertTrue(s.execute(SetNpcDossier(duplicate)) is ExecResult.Rejected)
        val missingIdentity = NpcDossier("guarda", structuredIdentity = NpcStructuredIdentity(originPublic = true))
        assertTrue(s.execute(SetNpcDossier(missingIdentity)) is ExecResult.Rejected)
        assertTrue(s.state.npcDossiers.isEmpty())
    }
}
