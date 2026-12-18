package dev.rpgsolo.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** 5.1.2: lógica Kotlin do motor nativo (parada, UTF-8, fechamento) com uma ponte falsa. Escrito, não executado. */
class NativeLlamaEngineTest {
    private class FakeBridge(private val pieces: List<ByteArray>, private val tokens: Int = 7) : NativeLlamaEngine.Bridge {
        var freed = 0
        var lastGrammar: String? = null
        var lastTemp = -1f
        var delivered = 0

        override fun free(handle: Long) {
            freed++
        }

        override fun countTokens(
            handle: Long,
            text: String,
        ) = if (text == "boom") -1 else tokens

        override fun generate(
            handle: Long,
            prompt: String,
            maxTokens: Int,
            temperature: Float,
            grammar: String?,
            seed: Int,
            sink: PieceSink,
        ): IntArray {
            lastGrammar = grammar
            lastTemp = temperature
            for (p in pieces) {
                delivered++
                if (!sink.onPiece(p)) break
            }
            return intArrayOf(12, delivered)
        }
    }

    private fun b(s: String) = s.toByteArray(Charsets.UTF_8)

    @Test
    fun juntaPedacosEcontaTokens() {
        val bridge = FakeBridge(listOf(b("Olá"), b(", "), b("mundo")))
        val e = NativeLlamaEngine.withBridge(bridge, 1L)
        val got = mutableListOf<String>()
        val r =
            e.generate("p", GenParams(maxTokens = 10), {
                got += it
                true
            })
        assertEquals("Olá, mundo", r.text)
        assertEquals(listOf("Olá", ", ", "mundo"), got)
        assertEquals(12, r.promptTokens)
        assertEquals(3, r.generatedTokens)
    }

    @Test
    fun sequenciaDeParadaNaoEntraNoTextoEInterrompe() {
        val bridge = FakeBridge(listOf(b("Fim"), b("<|im"), b("_end|>"), b("lixo")))
        val e = NativeLlamaEngine.withBridge(bridge, 1L)
        val r = e.generate("p", GenParams(maxTokens = 10, stop = listOf("<|im_end|>")), { true })
        assertEquals("Fim", r.text)
        assertEquals(3, bridge.delivered)
    }

    @Test
    fun repassaGramaticaETemperatura() {
        val bridge = FakeBridge(listOf(b("{}")))
        val e = NativeLlamaEngine.withBridge(bridge, 1L)
        e.generate("p", GenParams(maxTokens = 5, temperature = 0.7, grammar = "root ::= \"{}\""), { true })
        assertEquals("root ::= \"{}\"", bridge.lastGrammar)
        assertEquals(0.7f, bridge.lastTemp, 0.0001f)
        e.generate("p", GenParams(maxTokens = 5, grammar = "  "), { true })
        assertEquals(null, bridge.lastGrammar)
        assertEquals(0f, bridge.lastTemp, 0f)
    }

    @Test
    fun consumidorPodeInterromper() {
        val bridge = FakeBridge(listOf(b("a"), b("b"), b("c")))
        val e = NativeLlamaEngine.withBridge(bridge, 1L)
        val r = e.generate("p", GenParams(maxTokens = 10), { false })
        assertEquals("a", r.text)
        assertEquals(1, bridge.delivered)
    }

    @Test
    fun fechaUmaVezEnaoUsaDepoisDeFechado() {
        val bridge = FakeBridge(emptyList())
        val e = NativeLlamaEngine.withBridge(bridge, 1L)
        e.close()
        e.close()
        assertEquals(1, bridge.freed)
        assertThrows(LlamaException::class.java) { e.generate("p", GenParams(maxTokens = 1), { true }) }
        assertThrows(LlamaException::class.java) { e.countTokens("x") }
    }

    @Test
    fun contagemNegativaViraErro() {
        val e = NativeLlamaEngine.withBridge(FakeBridge(emptyList(), tokens = 9), 1L)
        assertEquals(9, e.countTokens("oi"))
        assertThrows(LlamaException::class.java) { e.countTokens("boom") }
    }

    @Test
    fun stopFilterSoltaPrefixoQueNaoViraParada() {
        val f = StopFilter(listOf("<|im_end|>"))
        assertEquals("a", f.feed("a<|im"))
        assertEquals("<|im" + "x", f.feed("x"))
        assertFalse(f.stopped)
        assertEquals("", f.feed("<|im_end|>depois"))
        assertTrue(f.stopped)
        assertEquals("", f.feed("mais"))
    }

    @Test
    fun stopFilterFlushLiberaRetido() {
        val f = StopFilter(listOf("###"))
        assertEquals("fim", f.feed("fim##"))
        assertEquals("##", f.flush())
    }
}
