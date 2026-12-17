package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Submódulo 6.1.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class ExternalRequestBudgetTest {
    private var now = 1_000_000_000_000L
    private val events = mutableListOf<Triple<Int, Long, Int>>()

    private fun budget(
        limit: Int = 10,
        day: Long = -1L,
        used: Int = 0,
    ) = ExternalRequestBudget(limit, day, used, { now }, { 0 }) { l, d, u -> events += Triple(l, d, u) }

    private class Counting : AiProvider {
        override val name = "net"
        var calls = 0

        override fun complete(request: AiRequest): AiResponse {
            calls++
            return AiResponse("ok")
        }
    }

    private val req = AiRequest(listOf(AiMessage(Role.USER, "x")))

    @Test
    fun `recusa depois do teto e nao consome alem dele`() {
        val b = budget(limit = 10).also { it.setLimit(10) }
        repeat(10) { assertTrue(b.tryAcquire()) }
        assertFalse(b.tryAcquire())
        assertEquals(10, b.used())
        assertEquals(0, b.remaining())
    }

    @Test
    fun `novo dia zera a contagem`() {
        val b = budget(limit = 10)
        repeat(10) { b.tryAcquire() }
        assertFalse(b.tryAcquire())
        now += 86_400_000L
        assertEquals(0, b.used())
        assertTrue(b.tryAcquire())
    }

    @Test
    fun `estado salvo do mesmo dia e retomado e o de outro dia e descartado`() {
        val today = Math.floorDiv(now, 86_400_000L)
        assertEquals(7, budget(day = today, used = 7).used())
        assertEquals(0, budget(day = today - 1, used = 7).used())
    }

    @Test
    fun `teto fica entre o minimo e o maximo e persiste via onChange`() {
        val b = budget()
        b.setLimit(1)
        assertEquals(ExternalRequestBudget.MIN_DAILY_LIMIT, b.limit)
        b.setLimit(1_000_000)
        assertEquals(ExternalRequestBudget.MAX_DAILY_LIMIT, b.limit)
        b.tryAcquire()
        assertEquals(1, events.last().third)
    }

    @Test
    fun `provedor recusa sem abrir a rede quando o teto acabou`() {
        val net = Counting()
        val b = budget(limit = 10)
        val p = ExternalBudgetProvider(net, b)
        repeat(10) { p.complete(req) }
        try {
            p.complete(req)
            fail("deveria recusar")
        } catch (e: AiError.QuotaReached) {
            assertEquals(10, e.limit)
            assertFalse(e.retryable)
        }
        assertEquals(10, net.calls)
    }

    @Test
    fun `fabrica conta cada tentativa e o modo gratuito e externo`() {
        val b = budget(limit = 10)
        val roles =
            ProviderFactory.buildFreeFallback(
                ProviderConfig("https://openrouter.ai/api/v1/chat/completions", "m1", "k"),
                listOf("m2"),
                budget = b,
                transport =
                    object : HttpTransport {
                        override fun post(
                            url: String,
                            headers: Map<String, String>,
                            body: String,
                        ): HttpReply = HttpReply(500, "erro")
                    },
            )
        assertTrue(roles.external)
        runCatching { roles.narrator.complete(req) }
        assertNotNull(b.used().takeIf { it > 0 })
        assertTrue("retentativas e reservas consomem o teto", b.used() >= 1)
    }
}
