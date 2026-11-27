package dev.rpgsolo.ai

import dev.rpgsolo.engine.*
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 6.2.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class ContextBudgetLiteTest {
    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv"))).also {
            it.execute(CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))))
        }

    private fun userOf(
        lite: Boolean,
        budget: Int,
    ): String {
        val s = session()
        s.execute(RecordFact("local", "taverna ".repeat(100)))
        return ContextAssembler
            .build(ContextInput(s.state, "hero", "olho ao redor", budgetTokens = budget, lite = lite))
            .messages
            .last()
            .content
    }

    @Test
    fun `modo lite mede o sistema enxuto e deixa caber o que o sistema completo corta`() {
        val budget = MasterPromptLite.estimatedTokens() + 600
        assertTrue("taverna taverna" in userOf(lite = true, budget = budget))
        assertFalse("taverna taverna" in userOf(lite = false, budget = budget))
    }

    @Test
    fun `modo lite ainda corta o que passa do orcamento e mantem a acao`() {
        val user = userOf(lite = true, budget = MasterPromptLite.estimatedTokens() + 50)
        assertTrue("olho ao redor" in user)
        assertFalse("taverna taverna" in user)
    }

    @Test
    fun `padrao externo deixa de ser menor que o proprio prompt de sistema`() {
        val padrao = TokenEstimator.estimate(MasterPrompt.SYSTEM) + EXTERNAL_CONTEXT_TOKENS
        assertTrue(padrao > TokenEstimator.estimate(MasterPrompt.SYSTEM) + 1000)
        assertTrue("taverna taverna" in userOf(lite = false, budget = padrao))
    }

    @Test
    fun `padrao local cabe no contexto proposto`() {
        assertTrue(MasterPromptLite.estimatedTokens() + MasterPromptLite.CONTEXT_TOKENS < 4096 - 260)
    }
}
