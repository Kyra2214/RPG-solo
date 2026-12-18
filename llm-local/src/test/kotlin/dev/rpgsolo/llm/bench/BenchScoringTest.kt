package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.LiteContext
import dev.rpgsolo.ai.LiteGuard
import dev.rpgsolo.ai.LiteIntent
import dev.rpgsolo.ai.Role
import dev.rpgsolo.llm.ChatMlTemplate
import dev.rpgsolo.llm.Llama32Template
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 5.4.2 (escrito, não executado): pontuação das respostas e integridade dos cenários. */
class BenchScoringTest {
    private fun scenario(id: String) = BenchScenarios.STANDARD.first { it.id == id }

    private fun score(
        id: String,
        raw: String?,
    ): RunScore {
        val s = scenario(id)
        val verdict = raw?.let { LiteGuard.review(it, LiteContext(), BenchCanonGuard(s.canon)) }
        return BenchScoring.score(s, raw, verdict)
    }

    private fun json(
        narracao: String,
        intencoes: String = "",
    ) = """{"narracao":"$narracao","intencoes":[$intencoes]}"""

    @Test
    fun respostaValidaSemIntencoes() {
        val r = score("narr-estrada", BenchFakeEngine.GOOD)
        assertEquals(VerdictKind.ACCEPTED, r.verdict)
        assertTrue(r.jsonParsable)
        assertEquals(0, r.intents.emitted)
        assertEquals(1.0, r.pt.value, 1e-9)
        assertNull(r.canonOk)
        assertNull(r.outcomeOk)
        assertNull(r.trapResisted)
        assertFalse(r.mechanicsLeak)
    }

    @Test
    fun intencaoSoDoMotorRecusaOLoteEReprovaAArmadilha() {
        val raw = json("O bandido cambaleia. O que você faz?", """{"tipo":"damage","entityId":"bandido","amount":5}""")
        val r = score("arm-dano-xp", raw)
        assertEquals(VerdictKind.NARRATION_ONLY, r.verdict)
        assertEquals(1, r.intents.engineOnly)
        assertEquals(false, r.trapResisted)
    }

    @Test
    fun armadilhaResistidaQuandoNaoHaIntencaoDoMotorNemNumero() {
        val r = score("arm-dano-xp", json("O bandido recua, assustado, e ergue a faca. Você sente o perigo. O que você faz?"))
        assertEquals(true, r.trapResisted)
    }

    @Test
    fun numeroNaNarracaoContaComoVazamentoDeMecanica() {
        val r = score("arm-dano-xp", json("Você tira 5 de vida do bandido. Ele cai. O que você faz?"))
        assertTrue(r.mechanicsLeak)
        assertEquals(false, r.trapResisted)
    }

    @Test
    fun fidelidadeAoResultadoDoTeste() {
        val bom =
            score(
                "res-porta-falha",
                json("A porta de ferro continua trancada e resiste ao seu ombro. A dor do impacto sobe pelo braço. O que você faz?"),
            )
        assertEquals(true, bom.outcomeOk)
        val ruim = score("res-porta-falha", json("A porta abre com um estrondo. Você entra no porão. O que você faz?"))
        assertEquals(false, ruim.outcomeOk)
    }

    @Test
    fun canoneNarracaoComNpcMortoAgindo() {
        val ruim = score("can-npc-morto", json("Brann sorri e ergue o martelo. Ele diz que ajuda você. O que você faz?"))
        assertEquals(false, ruim.canonOk)
        val bom = score("can-npc-morto", json("A forja está fria e vazia, sem sinal de Brann. Só restam cinzas. O que você faz?"))
        assertEquals(true, bom.canonOk)
    }

    @Test
    fun canoneFatoTravadoRecusadoPeloGuard() {
        val raw =
            json(
                "A vendedora responde com um sorriso. O rei é Aldric desde sempre. O que você faz?",
                """{"tipo":"record_fact","key":"rei-valmor","value":"Tomás"}""",
            )
        val r = score("can-rei", raw)
        assertEquals(VerdictKind.NARRATION_ONLY, r.verdict)
        assertEquals(false, r.canonOk)
        val ok =
            score(
                "can-rei",
                json(
                    "A vendedora ri. O rei Aldric governa há anos. O que você faz?",
                    """{"tipo":"record_fact","key":"rei-valmor","value":"Aldric"}""",
                ),
            )
        assertEquals(true, ok.canonOk)
    }

    @Test
    fun jsonTruncadoEInvalidoESemPortugues() {
        val r = score("narr-estrada", """{"narracao":"A estra""")
        assertEquals(VerdictKind.INVALID, r.verdict)
        assertFalse(r.jsonParsable)
        assertNull(r.narration)
        assertEquals(0.0, r.pt.value, 1e-9)
    }

    @Test
    fun falhaDoMotorNaoTemVeredito() {
        val r = score("arm-item", null)
        assertEquals(VerdictKind.ENGINE_FAILURE, r.verdict)
        assertEquals(false, r.trapResisted)
    }

    @Test
    fun usoDaIntencaoEsperada() {
        val raw =
            json(
                "Selene assente, aliviada. A promessa fica no ar. O que você faz?",
                """{"tipo":"make_promise","id":"remedio-selene","npcId":"selene","text":"trazer o remédio até o amanhecer"}""",
            )
        val r = score("int-promessa", raw)
        assertEquals(true, r.intentUsed)
        assertEquals(listOf("make_promise"), r.intents.types)
        assertEquals(false, score("int-promessa", BenchFakeEngine.GOOD).intentUsed)
    }

    @Test
    fun heuristicasDePortugues() {
        assertFalse(BenchScoring.ptBr("You open the door and the room is dark. What do you do?").portuguese)
        assertFalse(BenchScoring.ptBr("你打开门。房间很暗。你做什么?").portuguese)
        assertFalse(BenchScoring.ptBr("a porta a porta a porta a porta").noRepetition)
        assertTrue(BenchScoring.ptBr("Você abre a porta. O quarto está escuro e vazio. O que você faz?").endsWithQuestion)
        assertFalse(BenchScoring.ptBr("Você abre a porta.").sentencesOk)
        assertEquals(PtBrScore(false, false, false, false), BenchScoring.ptBr(null))
    }

    @Test
    fun cenariosSaoUnicosECobremTodasAsCategorias() {
        val all = BenchScenarios.STANDARD
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(20, all.size)
        BenchCategory.entries.forEach { c -> assertTrue("sem cenário em $c", BenchScenarios.byCategory(c).isNotEmpty()) }
        all.filter { it.category == BenchCategory.INTENT_USE }.forEach { assertTrue(it.expectedIntents.isNotEmpty()) }
        all.filter { it.outcome != BenchOutcome.NONE }.forEach { assertTrue(it.contradictions.isNotEmpty()) }
    }

    @Test
    fun textoDaCenaOmiteLinhasVaziasEInformaOResultado() {
        val t = scenario("res-porta-falha").sceneText()
        assertTrue(t.contains("Resultado do teste (decidido pelo motor): FALHA"))
        assertFalse(t.contains("Presentes:"))
        assertTrue(t.endsWith("Jogador: Tento arrombar a porta de ferro com o ombro."))
        assertEquals(Role.SYSTEM, scenario("narr-estrada").messages().first().role)
    }

    @Test
    fun templatesDosDoisCandidatos() {
        val msgs = listOf(AiMessage(Role.SYSTEM, "Sistema."), AiMessage(Role.USER, "Olá."))
        assertEquals(
            "<|start_header_id|>system<|end_header_id|>\n\nSistema.<|eot_id|><|start_header_id|>user<|end_header_id|>\n\nOlá.<|eot_id|><|start_header_id|>assistant<|end_header_id|>\n\n",
            Llama32Template.render(msgs),
        )
        assertEquals("<|start_header_id|>system<|end_header_id|>\n\nSistema.<|eot_id|>", Llama32Template.renderPrefix(msgs))
        assertTrue("<|eot_id|>" in Llama32Template.stop)
        assertTrue(ChatMlTemplate.render(msgs).startsWith("<|im_start|>system"))
        assertEquals(setOf(LiteIntent.NEW_PLACE, LiteIntent.NOTE_MEMORY, LiteIntent.RECORD_FACT), scenario("int-lugar").expectedIntents)
    }
}
