package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ConnectPlaces
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.RecordFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.2.1 (escrito, não executado; roda na validação final). */
class SceneQueryTest {
    private fun sessao(): CampaignSession {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "t", 1L, EngineConfig()))
        s.executeAll(
            listOf(
                AddPlace(Place("vila", "Vila Verde", "Uma vila junto ao rio.", secret = "SEGREDO-DA-VILA")),
                AddPlace(Place("mata", "Mata Velha", "")),
                AddPlace(Place("oculto", "Gruta Oculta", "")),
                ConnectPlaces("vila", "mata"),
                ConnectPlaces("vila", "oculto"),
                DiscoverPlace("vila"),
                DiscoverPlace("mata"),
                CreateEntity(Entity("heroi", "Ayla", EntityKind.PLAYER)),
                CreateEntity(Entity("ana", "Ana", EntityKind.NPC, concept = "ferreira desconfiada")),
                CreateEntity(Entity("bruno", "Bruno", EntityKind.NPC)),
                RecordFact("chave", "A ponte caiu na cheia"),
                RecordFact("mundo.faccao.x", "interno"),
            ),
        )
        return s
    }

    @Test
    fun trazLocalSaidasConhecidasENpcsPresentes() {
        val s = sessao()
        val p = SceneQuery.build(s.state, "heroi", listOf("ana", "bruno"))
        assertTrue(p.text.contains("Local: Vila Verde"))
        assertTrue(p.text.contains("Saídas: Mata Velha"))
        assertFalse(p.text.contains("Gruta Oculta"))
        assertTrue(p.text.contains("Ana (ana)"))
        assertEquals(listOf("ana", "bruno"), p.npcIds)
    }

    @Test
    fun nuncaVazaSegredoDoLocalNemFatoInterno() {
        val p = SceneQuery.build(sessao().state, "heroi", listOf("ana"))
        assertFalse(p.text.contains("SEGREDO-DA-VILA"))
        assertFalse(p.text.contains("interno"))
        assertTrue(p.text.contains("A ponte caiu na cheia"))
    }

    @Test
    fun respeitaOrcamentoEMarcaOQueFicouDeFora() {
        val s = sessao()
        val p = SceneQuery.build(s.state, "heroi", listOf("ana", "bruno"), lastScene = "x".repeat(400), budgetTokens = 40)
        assertTrue(p.tokens <= 40)
        assertTrue(p.text.startsWith("Local: Vila Verde"))
        assertTrue(p.omitted.isNotEmpty())
    }

    @Test
    fun pacoteCompletoFicaNoAlvoDe350Tokens() {
        val p = SceneQuery.build(sessao().state, "heroi", listOf("ana", "bruno"), lastScene = "y".repeat(500))
        assertTrue(p.tokens <= SceneQuery.TARGET_TOKENS)
    }

    @Test
    fun ignoraJogadorEIdsInexistentes() {
        val p = SceneQuery.build(sessao().state, "heroi", listOf("heroi", "fantasma", "ana"))
        assertEquals(listOf("ana"), p.npcIds)
    }
}
