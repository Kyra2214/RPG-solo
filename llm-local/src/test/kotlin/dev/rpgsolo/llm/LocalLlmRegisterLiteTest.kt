package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.AiRequest
import dev.rpgsolo.ai.LocalProviderRegistry
import dev.rpgsolo.ai.MasterPrompt
import dev.rpgsolo.ai.MasterPromptLite
import dev.rpgsolo.ai.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Onda 1: registrar o modelo local liga o caminho Lite (system curto), não o prompt de API. */
class LocalLlmRegisterLiteTest {
    @Test
    fun registroUsaPromptLite() {
        var prompt = ""
        var params: GenParams? = null
        val engine = object : UnloadableEngine {
            override fun generate(prompt: String, params: GenParams, onToken: (String) -> Boolean): GenResult {
                // captura via closure externa
                capturedPrompt = prompt
                capturedParams = params
                val text = """{"narracao":"A cena segue.","intencoes":[]}"""
                onToken(text)
                return GenResult(text, promptTokens = 10, generatedTokens = 5)
            }
            override fun close() {}
        }
        try {
            assertTrue(LocalLlm.register({ "/tmp/modelo.gguf" }, { engine }))
            val provider = LocalProviderRegistry.factory!!.invoke()
            val response = provider.complete(
                AiRequest(
                    listOf(
                        AiMessage(Role.SYSTEM, MasterPrompt.SYSTEM),
                        AiMessage(Role.USER, "Abro a porta."),
                    ),
                    maxTokens = 1000,
                ),
            )
            assertTrue(response.text.contains("A cena segue."))
            assertTrue("prompt contém system Lite", MasterPromptLite.RULES.lineSequence().first() in capturedPrompt)
            assertFalse("prompt não contém esquema de API", "request_check" in capturedPrompt)
            assertTrue((capturedParams?.maxTokens ?: 999) <= 260)
            assertTrue(capturedParams?.grammar != null)
        } finally {
            LocalLlm.unregister()
        }
        assertEquals(null, LocalProviderRegistry.factory)
    }

    companion object {
        var capturedPrompt: String = ""
        var capturedParams: GenParams? = null
    }
}
