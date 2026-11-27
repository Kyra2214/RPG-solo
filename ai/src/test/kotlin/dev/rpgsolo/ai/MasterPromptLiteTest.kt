package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulos 3.1.1 e 3.1.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class MasterPromptLiteTest {
    @Test
    fun `regras cabem no limite e o prompt e bem menor que o completo`() {
        assertTrue(TokenEstimator.estimate(MasterPromptLite.RULES) <= MasterPromptLite.RULES_MAX_TOKENS)
        assertTrue(MasterPromptLite.estimatedTokens() <= MasterPromptLite.SYSTEM_MAX_TOKENS)
        assertTrue(MasterPromptLite.estimatedTokens() * 10 < TokenEstimator.estimate(MasterPrompt.SYSTEM))
    }

    @Test
    fun `mantem as regras que o motor nao garante`() {
        val t = MasterPromptLite.SYSTEM
        assertTrue(t.contains("resultado do teste"))
        assertTrue(t.contains("segredos de NPC"))
        assertTrue(t.contains("promessas"))
        assertTrue(t.contains("o que o jogador faz"))
    }

    @Test
    fun `nao pede propostas mecanicas nem cita ferramentas do prompt completo`() {
        val t = MasterPromptLite.SYSTEM
        assertTrue(t.contains("Não decida dano"))
        for (banido in listOf("request_check", "request_roll", "suggestions", "proposals")) assertFalse(t.contains(banido))
    }

    @Test
    fun `sem espacos de borda e system e regras mais esquema`() {
        assertEquals(MasterPromptLite.SYSTEM.trim(), MasterPromptLite.SYSTEM)
        assertEquals(MasterPromptLite.RULES + "\n\n" + MasterPromptLite.SCHEMA, MasterPromptLite.SYSTEM)
        assertTrue(MasterPromptLite.SYSTEM.startsWith(MasterPromptLite.RULES))
    }
}
