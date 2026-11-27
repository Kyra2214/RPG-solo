package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 6.1.1 do roadmap do motor local. (Escrito; execução na validação final.) */
class ExternalNarratorDisclosureTest {
    @Test
    fun `host sai do endereco sem porta, caminho nem credenciais`() {
        assertEquals("api.anthropic.com", ExternalNarratorDisclosure.hostOf("https://api.anthropic.com/v1/messages"))
        assertEquals("example.org", ExternalNarratorDisclosure.hostOf(" https://user:pw@Example.org:8443/x?y=1#z "))
        assertEquals("", ExternalNarratorDisclosure.hostOf("sem-esquema"))
        assertEquals("", ExternalNarratorDisclosure.hostOf(""))
    }

    @Test
    fun `provedor gratuito pre-configurado usa o host e o rotulo do preset`() {
        val d = ExternalNarratorDisclosure.of("ignorado", preset = ProviderPreset.GROQ.name)
        assertTrue(d.freeTier)
        assertEquals(ProviderPreset.GROQ.label, d.presetLabel)
        assertEquals("api.groq.com", d.host)
        assertFalse(d.mayTryMoreThanOneModel)
    }

    @Test
    fun `provedor proprio nao e gratuito e modelo extra e sinalizado`() {
        val d = ExternalNarratorDisclosure.of("https://api.anthropic.com/v1/messages", premiumModel = "modelo-x")
        assertFalse(d.freeTier)
        assertNull(d.presetLabel)
        assertEquals("api.anthropic.com", d.host)
        assertTrue(d.mayTryMoreThanOneModel)
        assertTrue(ExternalNarratorDisclosure.of("https://a.b/c", fallbackModels = listOf("m2")).mayTryMoreThanOneModel)
        assertFalse(ExternalNarratorDisclosure.of("https://a.b/c", fallbackModels = listOf(" ")).mayTryMoreThanOneModel)
    }

    @Test
    fun `preset desconhecido cai no endereco informado`() {
        val d = ExternalNarratorDisclosure.of("https://a.b/c", preset = "NAO_EXISTE")
        assertFalse(d.freeTier)
        assertEquals("a.b", d.host)
    }

    @Test
    fun `consentimento so ativa se ja estava ativo ou se confirmou agora`() {
        assertFalse(ExternalNarratorConsent.mayActivate(alreadyActive = false, acknowledgedNow = false))
        assertTrue(ExternalNarratorConsent.mayActivate(alreadyActive = false, acknowledgedNow = true))
        assertTrue(ExternalNarratorConsent.mayActivate(alreadyActive = true, acknowledgedNow = false))
    }
}
