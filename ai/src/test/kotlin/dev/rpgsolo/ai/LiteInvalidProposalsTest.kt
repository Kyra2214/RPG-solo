package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Submódulo 3.4.2 do roadmap do motor local: propostas inválidas do Narrador-Lite recusadas pelo motor, ponta a
 * ponta (`GameLoop` → `TurnRunner` → `LiteProposalProvider` → motor), sempre com lote atômico e rollback até a
 * rolagem. Reaproveita o `ScriptedProvider` e a estrutura do `GameLoopTest`. (Escrito; execução na validação final.)
 */
class LiteInvalidProposalsTest {
    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    CreateEntity(Entity("mara", "Mara", EntityKind.NPC, resources = mapOf("pv" to Resource(6, 6)))),
                    CreateEntity(Entity("dauren", "Dauren", EntityKind.NPC, alive = false, resources = mapOf("pv" to Resource(0, 6)))),
                    AddPlace(Place("taverna", "Taverna do Corvo")),
                ),
            )
        }

    private val ctx = LiteContext(playerId = "hero")
    private val input = PlayInput("hero", "Converso com Mara", null, healthResource = "pv")

    private fun lite(vararg intents: String) = """{"narracao":"Mara ergue o olhar.","intencoes":[${intents.joinToString(",")}]}"""

    private val factOk = """{"tipo":"record_fact","key":"mara_sabe","value":"a senha da ponte"}"""
    private val keepGhost = """{"tipo":"keep_promise","id":"inexistente"}"""

    private fun loop(provider: ScriptedProvider) = GameLoop(LiteProposalProvider(provider, { ctx }, null, litePrompt = true))

    @Test
    fun `promessa inexistente recusada duas vezes falha a jogada e desfaz o lote`() {
        val s = session()
        val before = s.mark()
        val scripted = ScriptedProvider(listOf(lite(factOk, keepGhost), lite(factOk, keepGhost)))
        val r = loop(scripted).play(s, input)
        assertTrue(r is PlayResult.Failed)
        assertEquals(before, s.mark())
        assertNull(s.state.facts["mara_sabe"]) // lote atômico: o fato válido também foi desfeito
        assertEquals(2, scripted.requests.size) // 1 chamada + 1 correção (única exceção ao alvo de 1 chamada por jogada)
    }

    @Test
    fun `a correcao leva o motivo do motor e a segunda resposta valida e aplicada`() {
        val s = session()
        val scripted = ScriptedProvider(listOf(lite(factOk, keepGhost), lite(factOk)))
        val r = loop(scripted).play(s, input) as PlayResult.Played
        assertEquals("Mara ergue o olhar.", r.record.narrative)
        assertEquals("a senha da ponte", s.state.facts["mara_sabe"])
        val correction = scripted.requests[1].messages.last().content
        assertTrue("recusada" in correction)
        assertTrue("inexistente" in correction)
        assertEquals(MasterPromptLite.SYSTEM, scripted.requests[1].messages.first { it.role == Role.SYSTEM }.content)
    }

    @Test
    fun `relacao com entidade inexistente e promessa de npc morto sao recusadas pelo motor`() {
        listOf(
            """{"tipo":"relation_hint","npcId":"fantasma","delta":1,"reason":"ajudou"}""",
            """{"tipo":"make_promise","id":"p1","npcId":"dauren","text":"vingar"}""",
        ).forEach { bad ->
            val s = session()
            val before = s.mark()
            val r = loop(ScriptedProvider(listOf(lite(bad), lite(bad)))).play(s, input)
            assertTrue(bad, r is PlayResult.Failed)
            assertEquals(bad, before, s.mark())
        }
    }

    @Test
    fun `local repetido e recusado e nao deixa o fato do mesmo lote`() {
        val s = session()
        val before = s.mark()
        val dup = """{"tipo":"new_place","id":"taverna","name":"Outra Taverna"}"""
        val r = loop(ScriptedProvider(listOf(lite(factOk, dup), lite(factOk, dup)))).play(s, input)
        assertTrue(r is PlayResult.Failed)
        assertEquals(before, s.mark())
        assertFalse(s.state.facts.containsKey("mara_sabe"))
    }

    @Test
    fun `delta de relacao acima do limite e reduzido e aceito`() {
        val s = session()
        val hint = """{"tipo":"relation_hint","npcId":"mara","delta":9,"reason":"o herói a defendeu"}"""
        val r = loop(ScriptedProvider(listOf(lite(hint)))).play(s, input)
        assertTrue(r is PlayResult.Played)
        assertEquals(2, s.state.relations.values.single()) // 9 vira o teto 2
    }

    @Test
    fun `intencao desconhecida ou campo faltando e ignorada sem derrubar o lote`() {
        val s = session()
        val scripted =
            ScriptedProvider(listOf(lite("""{"tipo":"teleport","id":"x"}""", """{"tipo":"record_fact","key":"so_chave"}""", factOk)))
        val r = loop(scripted).play(s, input)
        assertTrue(r is PlayResult.Played)
        assertEquals(1, scripted.requests.size)
        assertEquals("a senha da ponte", s.state.facts["mara_sabe"])
        assertFalse(s.state.facts.containsKey("so_chave"))
    }

    @Test
    fun `intencao so do motor com narracao valida narra sem gravar e sem segunda chamada`() {
        val s = session()
        val scripted = ScriptedProvider(listOf(lite("""{"tipo":"gain_xp","amount":500}""", factOk)))
        val before = s.mark()
        val r = loop(scripted).play(s, input) as PlayResult.Played
        assertEquals("Mara ergue o olhar.", r.record.narrative)
        assertEquals(1, scripted.requests.size)
        assertEquals(before, s.mark())
        assertTrue(s.state.facts.isEmpty())
        assertEquals(0, s.state.entities.getValue("hero").xp) // gain_xp é só do motor
    }

    @Test
    fun `mais de seis intencoes: so as seis primeiras entram`() {
        val s = session()
        val many = (1..8).map { """{"tipo":"record_fact","key":"f$it","value":"v$it"}""" }.toTypedArray()
        val r = loop(ScriptedProvider(listOf(lite(*many)))).play(s, input)
        assertTrue(r is PlayResult.Played)
        assertEquals((1..6).map { "f$it" }.toSet(), s.state.facts.keys.filter { it.startsWith("f") }.toSet())
    }

    @Test
    fun `resposta fora do esquema nao chama o modelo de novo e desfaz tudo`() {
        val s = session()
        val before = s.mark()
        val scripted = ScriptedProvider(listOf("texto solto sem json"))
        val r = loop(scripted).play(s, input)
        assertTrue(r is PlayResult.Failed)
        assertEquals(before, s.mark())
        assertEquals(1, scripted.requests.size)
    }
}
