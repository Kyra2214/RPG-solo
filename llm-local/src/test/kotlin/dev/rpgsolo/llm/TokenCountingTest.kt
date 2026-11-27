package dev.rpgsolo.llm

import dev.rpgsolo.ai.TokenEstimator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 6.2.1 (escrito, não executado): calibração, contagem pelo motor carregado e registro no estimador. */
class TokenCountingTest {
    private class Motor(private val exato: Boolean) : UnloadableEngine, TokenizingEngine {
        override fun generate(
            prompt: String,
            params: GenParams,
            onToken: (String) -> Boolean,
        ): GenResult = GenResult("ok", prompt.length / 2, 1)

        override fun countTokens(text: String): Int = if (exato) text.length / 3 else error("sem tokenizador")

        override fun close() = Unit
    }

    @After fun limpar() = LocalLlm.unregister()

    @Test
    fun `calibracao ignora amostra invalida e converge para a razao observada`() {
        val c = TokenCalibration()
        assertNull(c.estimate("abc"))
        c.observe(0, 5)
        c.observe(10, 0)
        assertNull(c.charsPerToken())
        c.observe(40, 10)
        assertEquals(4.0, c.charsPerToken()!!, 1e-9)
        assertEquals(10, c.estimate("x".repeat(40)))
        c.observe(20, 10)
        assertEquals(3.4, c.charsPerToken()!!, 1e-9)
    }

    @Test
    fun `razao fica limitada entre 1 e 8`() {
        val c = TokenCalibration()
        c.observe(1000, 1)
        assertEquals(TokenCalibration.MAX_RATIO, c.charsPerToken()!!, 1e-9)
    }

    @Test
    fun `motor descarregado conta pela calibracao e nunca carrega o modelo`() {
        var cargas = 0
        val od =
            OnDemandEngine(
                load = {
                    cargas++
                    Motor(true)
                },
            )
        assertNull(od.countTokens("abc"))
        od.generate("x".repeat(20), GenParams(5)) { true }
        assertEquals(1, cargas)
        od.unload()
        assertEquals(10, od.countTokens("x".repeat(20)))
        assertEquals(1, cargas)
    }

    @Test
    fun `motor carregado conta pelo vocabulario e cai na calibracao se falhar`() {
        val exato = OnDemandEngine(load = { Motor(true) })
        exato.generate("x".repeat(20), GenParams(5)) { true }
        assertEquals(6, exato.countTokens("x".repeat(18)))
        val falho = OnDemandEngine(load = { Motor(false) })
        falho.generate("x".repeat(20), GenParams(5)) { true }
        assertEquals(9, falho.countTokens("x".repeat(18)))
    }

    @Test
    fun `registro liga e desliga o contador local do estimador`() {
        assertEquals(5, TokenEstimator.estimateLocal("x".repeat(20)))
        LocalLlm.register({ "/modelo.gguf" }, { Motor(true) })
        LocalLlm.register({ "/modelo.gguf" }, { Motor(true) })
        assertEquals(5, TokenEstimator.estimateLocal("x".repeat(20)))
        LocalLlm.unregister()
        assertEquals(5, TokenEstimator.estimateLocal("x".repeat(20)))
        assertNull(TokenEstimator.localCounter)
    }
}
