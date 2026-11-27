package dev.rpgsolo.ai

import dev.rpgsolo.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Submódulo 2.2.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class TemplateNarratorTest {
    private val request = AiRequest(listOf(AiMessage(Role.USER, "ignorado")))

    private fun session(seed: Long = 3L) =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", seed, EngineConfig())).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Kira", EntityKind.PLAYER)),
                    CreateEntity(Entity("ana", "Ana", EntityKind.NPC)),
                ),
            )
        }

    private fun turn(
        s: CampaignSession,
        check: CheckResult? = null,
        npcs: Set<String> = emptySet(),
        onChunk: (String) -> Unit = {},
    ) = NarratorTurn(s, request, check = check, playerEntityId = "hero", sceneNpcIds = npcs, onNarrativeChunk = onChunk)

    private fun result(outcome: Outcome) =
        CheckResult(
            spec = CheckSpec(label = "Furtividade · d20", diceCount = 1, diceSides = 20, difficulty = 10),
            roll = RollResult("1d20", listOf(12), 0),
            margin = 2,
            outcome = outcome,
        )

    @Test
    fun `identidade e disponibilidade sem rede nem chave`() {
        val n = TemplateNarrator()
        assertEquals(NarratorKind.TEMPLATE, n.kind)
        assertTrue(n.isAvailable())
    }

    @Test
    fun `devolve narracao com propostas vazias e sem eventos`() {
        val s = session()
        val before = s.eventCount
        val out = TemplateNarrator().narrate(turn(s)) as TurnOutcome.Applied
        assertTrue(out.narrative.isNotBlank())
        assertTrue(out.events.isEmpty())
        assertNull(out.checkRequest)
        assertNull(out.rollRequest)
        assertNull(out.powerUse)
        assertEquals(before, s.eventCount)
    }

    @Test
    fun `mesmo turno narra a mesma frase`() {
        val a = TemplateNarrator().narrate(turn(session(), result(Outcome.SUCCESS))) as TurnOutcome.Applied
        val b = TemplateNarrator().narrate(turn(session(), result(Outcome.SUCCESS))) as TurnOutcome.Applied
        assertEquals(a.narrative, b.narrative)
    }

    @Test
    fun `nome do jogador entra e nenhum marcador fica sem preencher`() {
        Outcome.values().forEach { o ->
            val out = TemplateNarrator().narrate(turn(session(), result(o), setOf("ana"))) as TurnOutcome.Applied
            assertTrue(out.narrative, out.narrative.contains("Kira") || out.narrative.contains("Ana"))
            assertFalse(out.narrative, out.narrative.contains("{"))
        }
    }

    @Test
    fun `sem teste usa a categoria SEM_TESTE`() {
        val out = TemplateNarrator().narrate(turn(session())) as TurnOutcome.Applied
        val slots = TemplateSlots("Kira")
        val possible = NarrativeTemplates.eligible(TemplateCategory.SEM_TESTE, slots).map { NarrativeTemplates.fill(it, slots) }
        assertTrue(out.narrative, out.narrative in possible)
    }

    @Test
    fun `entrega a frase tambem pelo callback de trecho`() {
        val chunks = mutableListOf<String>()
        val out = TemplateNarrator().narrate(turn(session(), onChunk = { chunks += it })) as TurnOutcome.Applied
        assertEquals(listOf(out.narrative), chunks)
    }

    @Test
    fun `jogador ausente usa o nome de reserva`() {
        val s = session()
        val t = NarratorTurn(s, request, playerEntityId = "nao-existe")
        val out = TemplateNarrator(fallbackPlayerName = "Viajante").narrate(t) as TurnOutcome.Applied
        assertTrue(out.narrative.isNotBlank())
        assertFalse(out.narrative.contains("{"))
    }

    @Test
    fun `npc morto nao e escolhido para a frase`() {
        val s = session()
        s.execute(CreateEntity(Entity("bob", "Bob", EntityKind.NPC, alive = false)))
        repeat(20) { i ->
            val out = TemplateNarrator().narrate(turn(session(i.toLong()), npcs = setOf("bob"))) as TurnOutcome.Applied
            assertFalse(out.narrative.contains("Bob"))
        }
    }
}
