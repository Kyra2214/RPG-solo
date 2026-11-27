package dev.rpgsolo.ai

import dev.rpgsolo.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CancellationException

/** Submódulo 2.3.1 do roadmap do motor local. (Escrito; execução na validação final.) */
class NarratorRouterTest {
    private class Fake(
        override val kind: NarratorKind,
        private val result: () -> TurnOutcome,
        private val available: Boolean = true,
        override val name: String = kind.name.lowercase(),
    ) : NarratorPort {
        var calls = 0

        override fun isAvailable() = available

        override fun narrate(turn: NarratorTurn): TurnOutcome {
            calls++
            return result()
        }
    }

    private fun ok(text: String) = { TurnOutcome.Applied(text, emptyList()) }

    private val turn by lazy {
        NarratorTurn(
            CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 1L, EngineConfig())),
            AiRequest(listOf(AiMessage(Role.USER, "x"))),
        )
    }

    @Test
    fun `ordem D5 independe da ordem de declaracao`() {
        val api = Fake(NarratorKind.API, ok("api"))
        val loc = Fake(NarratorKind.LOCAL, ok("local"))
        val tpl = Fake(NarratorKind.TEMPLATE, ok("tpl"))
        val r = NarratorRouter(tpl, loc, api)
        assertEquals(listOf(api, loc, tpl), r.order())
        assertEquals("api", (r.narrate(turn) as TurnOutcome.Applied).narrative)
        assertEquals(0, loc.calls + tpl.calls)
    }

    @Test
    fun `api indisponivel cai no local`() {
        val api = Fake(NarratorKind.API, ok("api"), available = false)
        val loc = Fake(NarratorKind.LOCAL, ok("local"))
        val routed = NarratorRouter(api, loc, Fake(NarratorKind.TEMPLATE, ok("t"))).route(turn)
        assertEquals(loc, routed.narrator)
        assertEquals(0, api.calls)
        assertEquals("api", routed.skipped.single().name)
    }

    @Test
    fun `falha refusa e excecao passam ao proximo e o template fecha`() {
        val api = Fake(NarratorKind.API, { TurnOutcome.Failed("sem rede", AiError.NoInternet()) })
        val loc = Fake(NarratorKind.LOCAL, { throw IllegalStateException("modelo corrompido") })
        val tpl = Fake(NarratorKind.TEMPLATE, ok("modelo"))
        val routed = NarratorRouter(api, loc, tpl).route(turn)
        assertSame(tpl, routed.narrator)
        assertEquals(2, routed.skipped.size)
        assertTrue(routed.skipped[1].reason.contains("modelo corrompido"))
        val refused = Fake(NarratorKind.API, { TurnOutcome.Refused("recusado") })
        assertSame(tpl, NarratorRouter(refused, tpl).route(turn).narrator)
    }

    @Test
    fun `politica STOP devolve a falha sem tentar os demais`() {
        val api = Fake(NarratorKind.API, { TurnOutcome.Failed("limite") })
        val tpl = Fake(NarratorKind.TEMPLATE, ok("t"))
        val routed = NarratorRouter(listOf(NarratorSlot(api, FailurePolicy.STOP), NarratorSlot(tpl))).route(turn)
        assertTrue(routed.outcome is TurnOutcome.Failed)
        assertNull(routed.narrator)
        assertEquals(0, tpl.calls)
    }

    @Test
    fun `cancelamento nao e engolido`() {
        val api = Fake(NarratorKind.API, { throw CancellationException("x") })
        val tpl = Fake(NarratorKind.TEMPLATE, ok("t"))
        assertThrows(CancellationException::class.java) { NarratorRouter(api, tpl).narrate(turn) }
        assertEquals(0, tpl.calls)
    }

    @Test
    fun `sem narrador devolve Failed e ativo reflete a disponibilidade`() {
        assertTrue(NarratorRouter(emptyList<NarratorSlot>()).narrate(turn) is TurnOutcome.Failed)
        val api = Fake(NarratorKind.API, ok("a"), available = false)
        val tpl = Fake(NarratorKind.TEMPLATE, ok("t"))
        val r = NarratorRouter(api, tpl)
        assertSame(tpl, r.active()?.narrator)
        assertEquals(NarratorKind.TEMPLATE, r.kind)
    }

    @Test
    fun `com TemplateNarrator real a jogada nunca se perde`() {
        val api = Fake(NarratorKind.API, { TurnOutcome.Failed("fora do ar") })
        val out = NarratorRouter(api, TemplateNarrator()).narrate(turn)
        assertTrue(out is TurnOutcome.Applied)
    }
}
