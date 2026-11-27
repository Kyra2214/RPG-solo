package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CheckSpec
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 2.3.2 do roadmap do motor local: ligação do `NarratorRouter` ao `GameLoop`. (Escrito; execução na validação final.) */
class GameLoopNarratorTest {
    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(listOf(CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10))))))
        }

    private val input = PlayInput("hero", "tento passar escondido", CheckSpec("furtividade", 1, 20, 0, 10), healthResource = "pv")

    private class Fake(
        override val kind: NarratorKind,
        private val result: () -> TurnOutcome,
        override val name: String = kind.name.lowercase(),
    ) : NarratorPort {
        var lastTurn: NarratorTurn? = null

        override fun narrate(turn: NarratorTurn): TurnOutcome {
            lastTurn = turn
            return result()
        }
    }

    @Test fun semNarradorUsaOCaminhoDeSempreEFalhaDesfazAJogada() {
        val s = session()
        val before = s.mark()
        val loop = GameLoop(ScriptedProvider(emptyList()))
        val r = loop.play(s, input)
        assertTrue(r is PlayResult.Failed)
        assertEquals(before, s.mark())
        assertNull(loop.lastNarrator)
    }

    @Test fun roteadorRepassaOPedidoEORegistraQuemNarrou() {
        val s = session()
        val api = Fake(NarratorKind.API, { TurnOutcome.Applied("da api", emptyList()) })
        val loop = GameLoop(ScriptedProvider(emptyList()), narrator = NarratorRouter(api, TemplateNarrator()))
        val r = loop.play(s, input) as PlayResult.Played
        assertEquals("da api", r.record.narrative)
        val turn = api.lastTurn!!
        assertEquals("hero", turn.playerEntityId)
        assertEquals("tento passar escondido", turn.input?.text)
        assertNotNull(turn.check)
        assertEquals(NarratorInfo(NarratorKind.API, "api"), loop.lastNarrator)
    }

    @Test fun quedaDaApiPassaAoTemplateSemPerderOTurno() {
        val s = session()
        val api = Fake(NarratorKind.API, { TurnOutcome.Failed("sem rede", AiError.NoInternet()) })
        val loop = GameLoop(ScriptedProvider(emptyList()), narrator = NarratorRouter(api, TemplateNarrator()))
        val r = loop.play(s, input) as PlayResult.Played
        assertTrue(r.record.narrative.isNotBlank())
        assertEquals(1, loop.turns.size)
        val info = loop.lastNarrator!!
        assertEquals(NarratorKind.TEMPLATE, info.kind)
        assertTrue(info.fallbackReason!!.contains("api: sem rede"))
    }

    @Test fun falhaTotalDesfazAJogadaComOMotivoDoRoteador() {
        val s = session()
        val before = s.mark()
        val api = Fake(NarratorKind.API, { TurnOutcome.Failed("limite") })
        val loop = GameLoop(ScriptedProvider(emptyList()), narrator = NarratorRouter(listOf(NarratorSlot(api, FailurePolicy.STOP))))
        val r = loop.play(s, input) as PlayResult.Failed
        assertTrue(r.reason.contains("limite"))
        assertEquals(before, s.mark())
    }

    @Test fun indicadorAntesDaPrimeiraJogadaMostraOPrimeiroDisponivel() {
        val loop = GameLoop(ScriptedProvider(emptyList()), narrator = NarratorRouter(TemplateNarrator()))
        assertEquals(NarratorKind.TEMPLATE, loop.activeNarrator()?.kind)
        assertNull(loop.lastNarrator)
    }
}
