package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 1 do roadmap: narrador local sem chave e endpoint de desenvolvimento em loopback. (Escrito; execução na validação final.) */
class LocalProviderSlotTest {
    private val request = AiRequest(listOf(AiMessage(Role.USER, "oi")))

    @Test
    fun `sem modelo registrado a chamada falha sem chave nem rede`() {
        LocalProviderRegistry.factory = null
        assertThrows(AiError.BadRequest::class.java) { LocalProviderSlot().complete(request) }
    }

    @Test
    fun `delega ao provedor registrado`() {
        val fake =
            object : AiProvider {
                override val name = "fake"

                override fun complete(request: AiRequest) = AiResponse("ok")
            }
        LocalProviderRegistry.factory = { fake }
        try {
            assertEquals("ok", ProviderFactory.buildLocalRoles().narrator.complete(request).text)
        } finally {
            LocalProviderRegistry.factory = null
        }
    }

    @Test
    fun `buildRoles local nao exige configuracao externa`() {
        val roles = ProviderFactory.buildRoles(ProviderKind.LOCAL, ProviderConfig("https://x", "m", ""))
        assertTrue(roles.narrator === roles.cheap)
    }

    @Test
    fun `http so e aceito em loopback quando liberado`() {
        ProviderConfig("http://127.0.0.1:8080/v1/chat/completions", "m", "", allowLoopbackHttp = true)
        assertThrows(IllegalArgumentException::class.java) { ProviderConfig("http://127.0.0.1:8080", "m", "") }
        assertThrows(IllegalArgumentException::class.java) {
            ProviderConfig("http://example.com", "m", "", allowLoopbackHttp = true)
        }
    }
}
