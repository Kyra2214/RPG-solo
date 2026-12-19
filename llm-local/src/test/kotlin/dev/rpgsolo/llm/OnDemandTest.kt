package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.AiRequest
import dev.rpgsolo.ai.LocalProviderRegistry
import dev.rpgsolo.ai.Role
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 5.2.2 (escrito, não executado): carga sob demanda, descarga por ociosidade, prefixo reaproveitável e registro. */
class OnDemandTest {
    private class Motor : UnloadableEngine {
        var fechado = false
        var prefixos = mutableListOf<String>()

        override fun generate(
            prompt: String,
            params: GenParams,
            onToken: (String) -> Boolean,
        ): GenResult {
            prefixos += params.reusablePrefix
            onToken("ok")
            return GenResult("ok", 5, 1)
        }

        override fun close() {
            fechado = true
        }
    }

    @After fun limpar() = LocalLlm.unregister()

    private val pedido =
        AiRequest(listOf(AiMessage(Role.SYSTEM, "Regras fixas."), AiMessage(Role.USER, "Ataco.")), maxTokens = 10)

    @Test
    fun carregaSoNaPrimeiraGeracaoEReusaDepois() {
        var cargas = 0
        val od =
            OnDemandEngine(load = {
                cargas++
                Motor()
            })
        assertFalse(od.isLoaded)
        assertEquals(0, cargas)
        val p = LocalLlmProvider(od)
        p.complete(pedido)
        p.complete(pedido)
        assertEquals(1, cargas)
        assertTrue(od.isLoaded)
    }

    @Test
    fun descarregaPorOciosidadeERecarregaNaProxima() {
        var t = 0L
        val motores = mutableListOf<Motor>()
        val od = OnDemandEngine(load = { Motor().also { motores += it } }, idleUnloadMs = 1000, now = { t })
        val p = LocalLlmProvider(od)
        p.complete(pedido)
        t = 500
        assertFalse(od.unloadIfIdle())
        t = 1500
        assertTrue(od.unloadIfIdle())
        assertTrue(motores[0].fechado)
        assertFalse(od.isLoaded)
        p.complete(pedido)
        assertEquals(2, motores.size)
    }

    @Test
    fun falhaAoCarregarViraLlamaException() {
        val od = OnDemandEngine(load = { error("arquivo corrompido") })
        try {
            od.generate("x", GenParams(5)) { true }
            org.junit.Assert.fail("deveria lançar")
        } catch (e: LlamaException) {
            assertTrue(e.message!!.contains("arquivo corrompido"))
        }
        assertFalse(od.isLoaded)
    }

    @Test
    fun prefixoReaproveitavelEhASistemaRenderizada() {
        val prefixo = ChatMlTemplate.renderPrefix(pedido.messages)
        assertEquals("<|im_start|>system\nRegras fixas.<|im_end|>\n", prefixo)
        assertTrue(ChatMlTemplate.render(pedido.messages).startsWith(prefixo))
        assertEquals("", ChatMlTemplate.renderPrefix(listOf(AiMessage(Role.USER, "oi"))))
        val m = Motor()
        LocalLlmProvider(OnDemandEngine(load = { m })).complete(pedido)
        assertEquals(listOf(prefixo), m.prefixos)
    }

    @Test
    fun registroSoComModeloInstaladoETrimMemoryLibera() {
        assertFalse(LocalLlm.register(modelPath = { null }, open = { Motor() }))
        assertNull(LocalProviderRegistry.factory)
        val m = Motor()
        assertTrue(LocalLlm.register(modelPath = { "/modelos/qwen.gguf" }, open = { m }))
        assertNotNull(LocalProviderRegistry.factory)
        assertFalse(LocalLlm.isLoaded())
        LocalProviderRegistry.factory!!.invoke().complete(pedido)
        assertTrue(LocalLlm.isLoaded())
        LocalLlm.trimMemory()
        assertTrue(m.fechado)
        assertFalse(LocalLlm.isLoaded())
        LocalLlm.unregister()
        assertNull(LocalProviderRegistry.factory)
    }
}
