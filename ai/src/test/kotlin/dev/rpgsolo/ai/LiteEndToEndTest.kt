package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CheckSpec
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Submódulo 3.4.1 do roadmap do motor local: jogada completa com o Narrador-Lite e um [ScriptedProvider]
 * (classificador por regras → motor rola → contexto → Lite → conversão → lote atômico → registro).
 * (Escrito; execução na validação final.)
 */
class LiteEndToEndTest {
    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    CreateEntity(Entity("orc", "Orc", EntityKind.NPC, resources = mapOf("pv" to Resource(6, 6)))),
                ),
            )
        }

    private fun opt(
        id: String,
        description: String,
        sides: Int = 20,
    ) = CheckOption(id, description, CheckSpec(description, 1, sides, 0, 10))

    private val options =
        listOf(opt("ataque", "Ataque (usa Destreza)"), opt("forca", "Teste de força (usa Poder)"), opt("sorte", "Teste de sorte"))
    private val ctx = LiteContext(playerId = "hero")

    private val lite =
        """{"narracao":"Você se esgueira pela sombra e o orc nem vira o rosto. O que você faz?",
        "intencoes":[{"tipo":"record_fact","key":"orc_vigia","value":"o orc vigia a ponte"}]}"""

    private fun loopWith(scripted: ScriptedProvider) = GameLoop(LiteProposalProvider(scripted, { ctx }, null, litePrompt = true))

    @Test
    fun `jogada completa com regras, motor e Narrador-Lite faz uma chamada de LLM`() {
        val s = session()
        val scripted = ScriptedProvider(listOf(lite))
        val hybrid = HybridIntentClassifier(options, IntentClassifier(ScriptedProvider(emptyList())))
        val text = "Ataco o orc pelas costas"
        val check = hybrid.asCheckFor()(text)
        assertNotNull(check)
        assertEquals("Ataque (usa Destreza)", check!!.label)

        val r = loopWith(scripted).play(s, PlayInput("hero", text, check, healthResource = "pv")) as PlayResult.Played

        assertEquals(1, scripted.requests.size) // só a narração; o classificador não chamou nada
        assertEquals(0, hybrid.stats().llmCalls)
        assertTrue(r.record.narrative.startsWith("Você se esgueira"))
        assertNotNull(r.record.check) // o motor rolou; a IA não escolheu número
        assertEquals("o orc vigia a ponte", s.state.facts["orc_vigia"])
    }

    @Test
    fun `o pedido enviado ao modelo usa o prompt Lite, JSON e saida limitada`() {
        val s = session()
        val scripted = ScriptedProvider(listOf(lite))
        loopWith(scripted).play(s, PlayInput("hero", "olho ao redor", null, healthResource = "pv"))
        val req = scripted.requests.single()
        assertEquals(MasterPromptLite.SYSTEM, req.messages.first { it.role == Role.SYSTEM }.content)
        assertFalse(req.messages.any { it.content.contains("regra 18") })
        assertTrue(req.jsonMode)
        assertTrue(req.maxTokens <= LiteProposalProvider.LITE_MAX_OUTPUT_TOKENS)
        assertTrue(req.messages.last().content.contains("olho ao redor"))
    }

    @Test
    fun `acao sem teste narra e grava a intencao permitida`() {
        val s = session()
        val before = s.mark()
        val r =
            loopWith(
                ScriptedProvider(listOf(lite)),
            ).play(s, PlayInput("hero", "Pergunto ao vigia o que ele viu", null, healthResource = "pv"))
        r as PlayResult.Played
        assertNull(r.record.check)
        assertTrue(s.mark() > before)
    }

    @Test
    fun `intencao so do motor nao muda o estado e a narracao segue`() {
        val s = session()
        val dano =
            """{"narracao":"A lâmina corta fundo.","intencoes":[{"tipo":"damage","entityId":"orc","resource":"pv","amount":5}]}"""
        val r = loopWith(ScriptedProvider(listOf(dano))).play(s, PlayInput("hero", "Ataco o orc", null, healthResource = "pv"))
        r as PlayResult.Played
        assertEquals("A lâmina corta fundo.", r.record.narrative)
        assertEquals(6, s.state.entities.getValue("orc").resources.getValue("pv").current) // dano é só do motor
    }

    @Test
    fun `esquema Lite invalido falha a jogada e desfaz ate a rolagem`() {
        val s = session()
        val before = s.mark()
        val spec = options[0].spec
        val r = loopWith(ScriptedProvider(listOf("sem json"))).play(s, PlayInput("hero", "Ataco o orc", spec, healthResource = "pv"))
        assertTrue(r is PlayResult.Failed)
        assertEquals(before, s.mark())
    }

    @Test
    fun `NarratorRouter cai no TemplateNarrator quando o Lite falha`() {
        val s = session()
        val scripted = ScriptedProvider(listOf("sem json"))
        val runner = TurnRunner(LiteProposalProvider(scripted, { ctx }, null, litePrompt = true))
        val router =
            NarratorRouter(
                ApiNarrator(runner, null, name = "lite", available = { true }, kind = NarratorKind.LOCAL),
                TemplateNarrator(),
            )
        val r = GameLoop(scripted, narrator = router).play(s, PlayInput("hero", "olho ao redor", null, healthResource = "pv"))
        r as PlayResult.Played
        assertTrue(r.record.narrative.isNotBlank())
        assertEquals(1, scripted.requests.size)
    }
}
