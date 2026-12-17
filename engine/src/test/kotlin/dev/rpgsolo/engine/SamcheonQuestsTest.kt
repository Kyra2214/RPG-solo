package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SamcheonQuestsTest {
    private fun quest(
        id: String = "mission.murim-1",
        placeId: String = "city.seonggeom",
        condition: String = "nivel>=1;nivel<=6",
        effects: String = "xp=60;pedra_espiritual=2;reputacao:forca.justos:+2;conhecimento=tecnica-seonggeom-basico",
        repeatable: String = "nao",
        liveEvent: String = "-",
        hook: String = "principal",
    ) = WorldSideQuest(
        id,
        "habilidade",
        placeId,
        "O balde e a circulação",
        condition,
        "Subir a montanha circulando qi",
        "Subir sem derramar",
        effects,
        repeatable,
        liveEvent,
        "patriarca-de-seita",
        "pateo-de-treino",
        "Volta ao balde.",
        "Ryu Cheong-un oferece a prova.",
        hook,
    )

    private fun catalog(
        principals: List<WorldSideQuest> = listOf(quest()),
        generated: List<WorldSideQuest> = emptyList(),
        secondaries: List<WorldSideQuest> = emptyList(),
    ) = SamcheonCatalog(
        places = listOf(SamcheonPlace("city.seonggeom", "Seonggeom", "Murim", "forca.justos", "Cidade da Espada")),
        clocks = listOf(SamcheonClock("clock.divida-de-sangue", "A dívida acorda", "Pagar ou cobrar")),
        secondaries = secondaries,
        principals = principals,
        generated = generated,
    )

    private fun state(
        facts: Map<String, String> = mapOf("mundo.id" to SamcheonQuests.WORLD_ID),
        clocks: Map<String, Clock> = emptyMap(),
        level: Int = 1,
        day: Int = 0,
    ) = GameState(
        entities = mapOf("pj1" to Entity("pj1", "Discípulo", EntityKind.PLAYER, level = level)),
        facts = facts,
        clocks = clocks,
        places = mapOf("city.seonggeom" to Place("city.seonggeom", "Seonggeom")),
        knownPlaces = setOf("city.seonggeom"),
        currentPlaceId = "city.seonggeom",
        day = day,
    )

    @Test
    fun ofertaPrincipalNoLugarComPreRequisito() {
        val offer = SamcheonQuests.offer(catalog(), state(), "pj1", emptyList(), 7L)
        assertNotNull(offer)
        assertEquals("mission.murim-1", offer!!.quest.id)
        assertEquals(SamcheonQuestKind.PRINCIPAL, offer.kind)
        assertTrue(SamcheonQuests.masterInstruction(offer).contains("samcheonQuestId"))
        assertNull(SamcheonQuests.offer(catalog(), state(level = 20), "pj1", emptyList(), 7L))
    }

    @Test
    fun geradaSoComRelogioAtivo() {
        val generated =
            quest(
                id = "mission.gerada-divida-de-sangue-1",
                condition = "nivel>=1;nivel<=30;evento:clock.divida-de-sangue",
                liveEvent = "clock.divida-de-sangue",
                hook = "evento-vivo",
            )
        val cat = catalog(principals = emptyList(), generated = listOf(generated))
        assertNull(SamcheonQuests.offer(cat, state(), "pj1", emptyList(), 7L))
        val active = state(clocks = mapOf("clock.divida-de-sangue" to Clock("clock.divida-de-sangue", "Dívida", 6, filled = 1)))
        assertEquals(SamcheonQuestKind.GERADA, SamcheonQuests.offer(cat, active, "pj1", emptyList(), 7L)?.kind)
    }

    @Test
    fun recusadaNaoReofereceEAtivaBloqueia() {
        val refused = state(facts = mapOf("mundo.id" to SamcheonQuests.WORLD_ID, "samcheon.recusada.mission.murim-1" to "0"))
        assertNull(SamcheonQuests.offer(catalog(), refused, "pj1", emptyList(), 7L))
        val active = listOf(Quest("samcheon:mission.murim-1", "O balde", status = QuestStatus.ACTIVE))
        assertNull(SamcheonQuests.offer(catalog(), state(), "pj1", active, 7L))
    }

    @Test
    fun conclusaoPagaPedraFaceETecnicaSemXpDuplicado() {
        val commands = SamcheonQuests.completionCommands(quest(), state(), "pj1")
        assertTrue(commands.any { it == AddItem("pj1", "pedra-espiritual", 2) })
        assertTrue(commands.any { it is LearnKnowledge })
        assertTrue(commands.any { it == RecordFact("samcheon.reputacao.forca.justos", "2") })
        assertFalse(commands.any { it is GainXp })
        assertTrue(SamcheonQuests.rewardSummary(quest().effects).contains("pedra"))
    }

    @Test
    fun trocaDeLadoInverteFace() {
        val commands = SamcheonQuests.sideSwitchCommands(quest(), state(), "forca.culto-demonico", "forca.justos")
        assertTrue(commands.any { it == RecordFact("samcheon.lado.mission.murim-1", "forca.culto-demonico") })
        assertTrue(commands.any { it == RecordFact("samcheon.reputacao.forca.culto-demonico", "2") })
        assertTrue(commands.any { it == RecordFact("samcheon.reputacao.forca.justos", "-2") })
    }
}
