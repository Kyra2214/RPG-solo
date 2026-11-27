package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 5.4.1 (escrito, não executado): a gramática do Narrador-Lite aceita só o esquema `{narracao, intencoes}`. */
class LiteGrammarTest {
    private val g = Gbnf.parse(LiteGrammar.GBNF)
    private val ctx = LiteContext(playerId = "player", npcBaseStats = mapOf("poder" to 1, "agilidade" to 1))

    private fun resposta(vararg intencoes: String) = """{"narracao":"A chuva cai.","intencoes":[${intencoes.joinToString(",")}]}"""

    /** Intenção de exemplo montada a partir dos campos declarados em [LiteIntent], com o tipo de valor de cada campo. */
    private fun exemplo(i: LiteIntent): String {
        val campos =
            i.fields.joinToString(",") { f ->
                val v =
                    when (f) {
                        "id", "npcId" -> "\"mara-2\""
                        "delta" -> "1"
                        "objectives" -> "[\"falar com o ferreiro\",\"voltar\"]"
                        else -> "\"texto de $f\""
                    }
                "\"$f\":$v"
            }
        return """{"tipo":"${i.wire}",$campos}"""
    }

    @Test
    fun `a gramatica esta bem formada e tem so as regras esperadas`() {
        assertTrue(g.problems().isEmpty())
        LiteIntent.ALLOWED.forEach { assertTrue(g.ruleNames.contains("i-" + it.wire.replace('_', '-'))) }
    }

    @Test
    fun `aceita lista vazia e cada intencao permitida`() {
        assertTrue(g.matches(resposta()))
        LiteIntent.ALLOWED.forEach { i -> assertTrue("deveria aceitar ${i.wire}", g.matches(resposta(exemplo(i)))) }
    }

    @Test
    fun `aceita varias intencoes ate o limite do adaptador e recusa a seguinte`() {
        val uma = exemplo(LiteIntent.KEEP_PROMISE)
        assertTrue(g.matches(resposta(*Array(LocalProposalAdapter.MAX_INTENTS) { uma })))
        assertFalse(g.matches(resposta(*Array(LocalProposalAdapter.MAX_INTENTS + 1) { uma })))
    }

    @Test
    fun `os exemplos aceitos pela gramatica sao convertidos pelo adaptador sem pular nada`() {
        // Pedidos (new_npc, offer_quest) só valem sozinhos; as demais intenções podem vir juntas.
        val comuns = LiteIntent.ALLOWED.filter { it.target != "request_npc" && it.target != "request_quest" }
        val r = LocalProposalAdapter.adapt(resposta(*comuns.map(::exemplo).toTypedArray()), ctx)
        assertTrue(r is LiteResult.Ok)
        assertTrue((r as LiteResult.Ok).skipped.isEmpty())
        listOf(LiteIntent.NEW_NPC, LiteIntent.OFFER_QUEST).forEach { i ->
            val solo = LocalProposalAdapter.adapt(resposta(exemplo(i)), ctx)
            assertTrue("o adaptador deveria converter ${i.wire}", solo is LiteResult.Ok && (solo as LiteResult.Ok).skipped.isEmpty())
        }
    }

    @Test
    fun `intencoes so do motor e tipos desconhecidos nao podem ser escritos`() {
        LiteIntent.ENGINE_ONLY.forEach { tipo ->
            assertFalse("não deveria aceitar $tipo", g.matches(resposta("""{"tipo":"$tipo","amount":5}""")))
        }
        assertFalse(g.matches(resposta("""{"tipo":"teleport"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"Note_Memory","id":"a","text":"b"}""")))
    }

    @Test
    fun `campos fora da ordem faltando ou sobrando sao recusados`() {
        assertFalse(g.matches(resposta("""{"tipo":"record_fact","value":"v","key":"k"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"record_fact","key":"k"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"record_fact","key":"k","value":"v","extra":"x"}""")))
        assertFalse(g.matches(resposta("""{"key":"k","value":"v","tipo":"record_fact"}""")))
    }

    @Test
    fun `ids em slug minusculo`() {
        assertTrue(g.matches(resposta("""{"tipo":"keep_promise","id":"p1"}""")))
        assertTrue(g.matches(resposta("""{"tipo":"keep_promise","id":"taverna-do-corvo"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"keep_promise","id":"Taverna do Corvo"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"keep_promise","id":""}""")))
        assertFalse(g.matches(resposta("""{"tipo":"keep_promise","id":"-x"}""")))
    }

    @Test
    fun `delta e inteiro dentro do limite`() {
        fun rel(d: String) = resposta("""{"tipo":"relation_hint","npcId":"mara","delta":$d,"reason":"ajuda"}""")
        listOf("-2", "-1", "0", "1", "2").forEach { assertTrue("delta $it", g.matches(rel(it))) }
        listOf("3", "-3", "10", "1.5", "\"1\"", "+1", "-0x", "").forEach { assertFalse("delta $it", g.matches(rel(it))) }
    }

    @Test
    fun `narracao obrigatoria nao vazia e com escapes validos`() {
        assertFalse(g.matches("""{"narracao":"","intencoes":[]}"""))
        assertFalse(g.matches("""{"intencoes":[]}"""))
        assertFalse(g.matches("""{"narracao":"x"}"""))
        assertFalse(g.matches("""{"intencoes":[],"narracao":"x"}"""))
        assertTrue(g.matches("""{"narracao":"Ele disse: \"vá\" e saiu.\nFim.","intencoes":[]}"""))
        assertFalse(g.matches("{\"narracao\":\"linha\nquebrada\",\"intencoes\":[]}"))
        assertFalse(g.matches("""{"narracao":"barra \q","intencoes":[]}"""))
    }

    @Test
    fun `texto fora do json e cercas de markdown sao recusados`() {
        val ok = resposta()
        assertTrue(g.matches(ok))
        assertFalse(g.matches("Claro! $ok"))
        assertFalse(g.matches("```json\n$ok\n```"))
        assertFalse(g.matches("$ok\nObrigado."))
    }

    @Test
    fun `objectives e lista de textos nao vazios`() {
        assertTrue(g.matches(resposta("""{"tipo":"offer_quest","title":"Achar o anel","objectives":[]}""")))
        assertFalse(g.matches(resposta("""{"tipo":"offer_quest","title":"Achar o anel","objectives":"um"}""")))
        assertFalse(g.matches(resposta("""{"tipo":"offer_quest","title":"Achar o anel","objectives":[""]}""")))
    }

    @Test
    fun `espacos limitados a um caractere entre simbolos`() {
        assertTrue(g.matches("""{ "narracao": "x", "intencoes": [ ] }"""))
        assertFalse(g.matches("""{  "narracao":"x","intencoes":[]}"""))
    }

    @Test
    fun `build com uma intencao e limite 1`() {
        val x = Gbnf.parse(LiteGrammar.build(listOf(LiteIntent.KEEP_PROMISE), maxIntents = 1))
        assertTrue(x.problems().isEmpty())
        val um = """{"tipo":"keep_promise","id":"p1"}"""
        assertTrue(x.matches(resposta(um)))
        assertFalse(x.matches(resposta(um, um)))
        assertFalse(x.matches(resposta(exemplo(LiteIntent.RECORD_FACT))))
    }

    @Test
    fun `o pedido do narrador lite carrega a gramatica`() {
        val provider = LiteProposalProvider(delegate = ScriptedProvider(listOf("{}")), litePrompt = true)
        val adaptado = provider.adapt(AiRequest(listOf(AiMessage(Role.SYSTEM, "s"), AiMessage(Role.USER, "u")), maxTokens = 2000))
        assertEquals(LiteGrammar.GBNF, adaptado.grammar)
        assertTrue(adaptado.jsonMode)
        assertNotNull(adaptado.grammar)
        // Sem litePrompt o pedido segue como veio.
        assertEquals(null, AiRequest(emptyList()).grammar)
    }
}
