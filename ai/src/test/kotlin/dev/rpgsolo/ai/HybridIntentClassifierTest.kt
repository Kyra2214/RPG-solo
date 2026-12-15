package dev.rpgsolo.ai

import dev.rpgsolo.engine.CheckSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 3.3.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class HybridIntentClassifierTest {
    private fun opt(
        id: String,
        description: String,
    ) = CheckOption(id, description, CheckSpec(label = description, diceCount = 1, diceSides = 100, modifier = 0, difficulty = 0))

    private val options =
        listOf(
            opt("ataque", "Ataque (usa Destreza)"),
            opt("forca", "Teste de força (usa Poder)"),
            opt("destreza", "Teste de destreza (usa Destreza)"),
            opt("sorte", "Teste de sorte"),
        )

    /** Provedor que conta chamadas e devolve a resposta fixa (ou falha). */
    private class CountingProvider(private val reply: String?, private val error: AiError? = null) : AiProvider {
        override val name: String = "contador"
        var calls = 0
        var lastUser = ""

        override fun complete(request: AiRequest): AiResponse {
            calls++
            lastUser = request.messages.last().content
            error?.let { throw it }
            return AiResponse(reply.orEmpty())
        }
    }

    @Test
    fun `regras resolvem sem chamar o modelo`() {
        val p = CountingProvider("""{"check":"sorte"}""")
        val h = HybridIntentClassifier(options, IntentClassifier(p))
        assertTrue(h.classify("Ataco o goblin") is Intent.Test)
        assertEquals(Intent.NoCheck, h.classify("Pergunto o caminho ao viajante"))
        assertEquals(Intent.NoCheck, h.classify("ver ficha"))
        assertEquals(0, p.calls)
        assertEquals(HybridIntentClassifier.Stats(3, 3, 0, 0, 0), h.stats())
        assertEquals(0, h.stats().llmCalls)
    }

    @Test
    fun `ambiguo chama o modelo so com os candidatos`() {
        val p = CountingProvider("""{"check":"forca"}""")
        val h = HybridIntentClassifier(options, IntentClassifier(p))
        val r = h.classify("Arrombo a fechadura da cela")
        assertEquals("forca", (r as Intent.Test).option.id)
        assertEquals(1, p.calls)
        assertTrue("sorte" !in p.lastUser)
        assertEquals(1, h.stats().byLlm)
    }

    @Test
    fun `sem pista algum o modelo recebe todas as opcoes`() {
        val p = CountingProvider("""{"check":null}""")
        val h = HybridIntentClassifier(options, IntentClassifier(p))
        assertEquals(Intent.NoCheck, h.classify("A lua reflete no lago"))
        assertEquals(1, p.calls)
        assertTrue(options.all { "- ${it.id}:" in p.lastUser })
    }

    @Test
    fun `modelo desligado ou ausente deixa o ambiguo sem teste`() {
        val p = CountingProvider("""{"check":"sorte"}""")
        val off = HybridIntentClassifier(options, IntentClassifier(p), llmEnabled = { false })
        assertEquals(Intent.NoCheck, off.classify("A lua reflete no lago"))
        val none = HybridIntentClassifier(options, null)
        assertEquals(Intent.NoCheck, none.classify("A lua reflete no lago"))
        assertEquals(0, p.calls)
        assertEquals(1, off.stats().unresolved)
        assertEquals(1, none.stats().unresolved)
    }

    @Test
    fun `falha do modelo vira aviso e a acao segue sem teste`() {
        val p = CountingProvider(null, AiError.NoInternet("sem rede"))
        val h = HybridIntentClassifier(options, IntentClassifier(p))
        val warnings = mutableListOf<String>()
        val check = h.asCheckFor { warnings += it }
        assertNull(check("A lua reflete no lago"))
        assertEquals(1, warnings.size)
        assertEquals(1, h.stats().llmFailed)
        assertEquals(1, h.stats().llmCalls)
    }

    @Test
    fun `asCheckFor devolve a spec escolhida pelas regras ou pelo modelo`() {
        val p = CountingProvider("""{"check":"sorte"}""")
        val check = HybridIntentClassifier(options, IntentClassifier(p)).asCheckFor()
        assertEquals(options[0].spec, check("Ataco o orc"))
        assertEquals(options[3].spec, check("A lua reflete no lago"))
    }
}
