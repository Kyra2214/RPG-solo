package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiError
import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.AiRequest
import dev.rpgsolo.ai.CancelToken
import dev.rpgsolo.ai.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.concurrent.CancellationException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** 5.2.1 (escrito, não executado): contrato do provedor local com um motor falso, sem JNI. */
class LocalLlmProviderTest {
    private class Falso(
        private val pedacos: List<String> = listOf("Olá", ", ", "mundo"),
        private val erro: Exception? = null,
        private val aoIniciar: () -> Unit = {},
        private val pausaMs: Long = 0,
    ) : LlamaEngine {
        var ultimoPrompt = ""
        var ultimosParams: GenParams? = null
        var emitidos = 0
        val threads = mutableListOf<String>()

        override fun generate(
            prompt: String,
            params: GenParams,
            onToken: (String) -> Boolean,
        ): GenResult {
            threads += Thread.currentThread().name
            ultimoPrompt = prompt
            ultimosParams = params
            aoIniciar()
            if (erro != null) throw erro
            val sb = StringBuilder()
            for (p in pedacos) {
                emitidos++
                if (pausaMs > 0) Thread.sleep(pausaMs)
                sb.append(p)
                if (!onToken(p)) break
            }
            return GenResult(sb.toString(), promptTokens = 12, generatedTokens = emitidos)
        }
    }

    private fun pedido(json: Boolean = false) =
        AiRequest(
            listOf(AiMessage(Role.SYSTEM, "Você é o mestre."), AiMessage(Role.USER, "Abro a porta.")),
            maxTokens = 50,
            jsonMode = json,
        )

    @Test
    fun chatMlTerminaNaVezDoAssistente() {
        val t = ChatMlTemplate.render(pedido().messages)
        assertEquals(
            "<|im_start|>system\nVocê é o mestre.<|im_end|>\n<|im_start|>user\nAbro a porta.<|im_end|>\n<|im_start|>assistant\n",
            t,
        )
    }

    @Test
    fun completeJuntaOsPedacosEReportaUso() {
        val e = Falso()
        val r = LocalLlmProvider(e).complete(pedido(json = true))
        assertEquals("Olá, mundo", r.text)
        assertEquals(12, r.usage?.inputTokens)
        assertEquals(3, r.usage?.outputTokens)
        assertEquals(50, e.ultimosParams?.maxTokens)
        assertTrue(e.ultimosParams?.jsonMode == true)
        assertEquals(ChatMlTemplate.stop, e.ultimosParams?.stop)
        assertTrue(e.ultimoPrompt.endsWith("<|im_start|>assistant\n"))
    }

    @Test
    fun streamEntregaPedacosIncrementaisEmThreadPropria() {
        val e = Falso()
        val vistos = mutableListOf<String>()
        LocalLlmProvider(e).stream(pedido()) { vistos += it }
        assertEquals(listOf("Olá", ", ", "mundo"), vistos)
        assertEquals(listOf("rpgsolo-llm"), e.threads)
    }

    @Test
    fun falhaDoMotorViraAiErrorEFalhaInesperadaTambem() {
        try {
            LocalLlmProvider(Falso(erro = LlamaException("modelo não carregado"))).complete(pedido())
            fail("deveria lançar")
        } catch (e: AiError.BadResponse) {
            assertTrue(e.message!!.contains("modelo não carregado"))
        }
        try {
            LocalLlmProvider(Falso(erro = IllegalStateException("boom"))).complete(pedido())
            fail("deveria lançar")
        } catch (e: AiError.BadResponse) {
            assertTrue(e.message!!.contains("boom"))
        }
    }

    @Test
    fun tokenJaCanceladoNaoChamaOMotor() {
        val e = Falso()
        val token = CancelToken()
        token.cancel()
        try {
            CancelToken.bind(token) { LocalLlmProvider(e).complete(pedido()) }
            fail("deveria lançar")
        } catch (_: CancellationException) {
        }
        assertEquals(0, e.emitidos)
    }

    @Test
    fun cancelarNoMeioParaAGeracaoELancaCancelamento() {
        val iniciou = CountDownLatch(1)
        val e =
            Falso(pedacos = List(1000) { "x" }, aoIniciar = { iniciou.countDown() }, pausaMs = 2)
        val token = CancelToken()
        val canceladorPronto = Thread { if (iniciou.await(2, TimeUnit.SECONDS)) token.cancel() }
        canceladorPronto.start()
        try {
            CancelToken.bind(token) { LocalLlmProvider(e).complete(pedido()) }
            fail("deveria lançar")
        } catch (_: CancellationException) {
        }
        canceladorPronto.join()
        assertTrue("parou antes do fim", e.emitidos < 1000)
    }

    @Test
    fun gramaticaDoPedidoChegaAoMotorEVenceOModoJson() {
        val e = Falso()
        LocalLlmProvider(e).complete(pedido(json = true).copy(grammar = "root ::= \"x\"\n"))
        assertEquals("root ::= \"x\"\n", e.ultimosParams?.grammar)
        assertTrue(e.ultimosParams?.jsonMode == true)
    }

    @Test
    fun soModoJsonUsaAGramaticaDeQualquerObjetoJson() {
        val e = Falso()
        LocalLlmProvider(e).complete(pedido(json = true))
        assertEquals(dev.rpgsolo.ai.JsonGrammar.ANY_OBJECT, e.ultimosParams?.grammar)
    }

    @Test
    fun semJsonEntraSemGramatica() {
        val e = Falso()
        LocalLlmProvider(e).complete(pedido(json = false))
        assertEquals(null, e.ultimosParams?.grammar)
    }
}
