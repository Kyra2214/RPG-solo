package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.RecordFact
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Submódulo 3.2.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class LiteGuardTest {
    private val ctx = LiteContext(playerId = "player", npcBaseStats = mapOf("poder" to 1, "agilidade" to 1))

    private val guard =
        object : CanonGuard {
            override fun recusaFato(
                chave: String,
                valor: String,
            ): String? = if (chave == "rei") "o rei está vivo no cânone" else null

            override fun recusaNpc(id: String): String? = if (id == "dauren") "Dauren está morto no cânone" else null
        }

    private val comMotor =
        """{"narracao":"A espada acerta.","intencoes":[
        {"tipo":"note_memory","id":"mara","text":"viu a luta"},
        {"tipo":"damage","entityId":"orc","amount":5}]}"""

    @Test
    fun `lote limpo e aceito sem descartes`() {
        val v =
            LiteGuard.review(
                """{"narracao":"Mara sorri.","intencoes":[{"tipo":"note_memory","id":"mara","text":"sorriu"}]}""",
                ctx,
                guard,
            )
        v as LiteVerdict.Accepted
        assertEquals(1, v.output.proposals.size)
        assertEquals(1, v.converted.size)
        assertTrue(v.ignored.isEmpty())
    }

    @Test
    fun `intencao so do motor recusa o lote e deixa so a narracao`() {
        val v = LiteGuard.review(comMotor, ctx, guard)
        v as LiteVerdict.NarrationOnly
        assertEquals("A espada acerta.", v.output.narrative)
        assertTrue(v.output.proposals.isEmpty())
        assertTrue(v.reasons.single().contains("damage"))
    }

    @Test
    fun `politica ignorar descarta so a intencao do motor`() {
        val v = LiteGuard.review(comMotor, ctx, guard, LitePolicy(engineOnly = LiteRefusal.IGNORE))
        v as LiteVerdict.Accepted
        assertEquals(1, v.output.proposals.size)
        assertEquals("damage", v.ignored.single().type)
    }

    @Test
    fun `tipo desconhecido e so ignorado mesmo na politica padrao`() {
        val v =
            LiteGuard.review(
                """{"narracao":"Vento.","intencoes":[{"tipo":"teleport","id":"x"},{"tipo":"keep_promise","id":"p1"}]}""",
                ctx,
                guard,
            )
        v as LiteVerdict.Accepted
        assertEquals(1, v.output.proposals.size)
        assertEquals("teleport", v.ignored.single().type)
    }

    @Test
    fun `fato que contradiz o canone recusa o lote inteiro`() {
        val raw =
            """{"narracao":"O rei cai.","intencoes":[
            {"tipo":"record_fact","key":"rei","value":"morto"},
            {"tipo":"note_memory","id":"mara","text":"chorou"}]}"""
        val v = LiteGuard.review(raw, ctx, guard)
        v as LiteVerdict.NarrationOnly
        assertEquals("O rei cai.", v.output.narrative)
        assertTrue(v.output.proposals.isEmpty())
        assertTrue(v.reasons.single().contains("cânone"))
    }

    @Test
    fun `new_npc com id de npc morto no canone e recusado`() {
        val raw = """{"narracao":"Um vulto surge.","intencoes":[{"tipo":"new_npc","id":"dauren","name":"Dauren"}]}"""
        val v = LiteGuard.review(raw, ctx, guard)
        v as LiteVerdict.NarrationOnly
        assertTrue(v.reasons.single().contains("Dauren"))
    }

    @Test
    fun `sem canonGuard o cânone nao interfere`() {
        val v = LiteGuard.review("""{"narracao":"x","intencoes":[{"tipo":"record_fact","key":"rei","value":"morto"}]}""", ctx, null)
        assertTrue(v is LiteVerdict.Accepted)
    }

    @Test
    fun `resposta fora do esquema e invalida`() {
        assertTrue(LiteGuard.review("nada de json", ctx, guard) is LiteVerdict.Invalid)
        assertTrue(LiteGuard.review("""{"intencoes":[]}""", ctx, guard) is LiteVerdict.Invalid)
    }

    @Test
    fun `provedor Lite entrega o JSON do parser e guarda o veredicto`() {
        val raw = """{"narracao":"Mara sorri.","intencoes":[{"tipo":"record_fact","key":"ponte","value":"quebrada"}]}"""
        val provider = LiteProposalProvider(ScriptedProvider(listOf(raw)), { ctx }, guard)
        val text = provider.complete(AiRequest(listOf(AiMessage(Role.USER, "olho")))).text
        val parsed = ProposalParser.parse(text) as ParseResult.Ok
        assertEquals(RecordFact("ponte", "quebrada"), parsed.output.proposals.single())
        assertTrue(provider.lastVerdict is LiteVerdict.Accepted)
    }

    @Test
    fun `provedor Lite falha com BadResponse quando o esquema esta errado`() {
        val provider = liteProvider(listOf("sem json"))
        try {
            provider.complete(AiRequest(listOf(AiMessage(Role.USER, "olho"))))
            fail("devia lançar AiError.BadResponse")
        } catch (e: AiError.BadResponse) {
            assertTrue(provider.lastVerdict is LiteVerdict.Invalid)
        }
    }

    // --- integração com o lote atômico do TurnRunner ---

    private val store = InMemoryEventStore()
    private val session =
        CampaignSession.create(store, CampaignRecord("c1", "Teste", 1L, EngineConfig())).also {
            it.executeAll(listOf(CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("hp" to Resource(10, 10))))))
        }
    private val request = AiRequest(listOf(AiMessage(Role.USER, "observo")))

    private fun runner(vararg replies: String): Pair<TurnRunner, LiteProposalProvider> {
        val provider = LiteProposalProvider(ScriptedProvider(replies.toList()), { ctx }, guard)
        return TurnRunner(provider, canonGuard = guard) to provider
    }

    @Test
    fun `TurnRunner aplica o lote Lite aprovado`() {
        val before = session.engine.eventCount
        val (runner, _) = runner("""{"narracao":"A ponte cede.","intencoes":[{"tipo":"record_fact","key":"ponte","value":"quebrada"}]}""")
        val out = runner.run(session, request) as TurnOutcome.Applied
        assertEquals("A ponte cede.", out.narrative)
        assertTrue(session.engine.eventCount > before)
    }

    @Test
    fun `TurnRunner com lote Lite recusado narra sem gravar nada`() {
        val before = session.engine.eventCount
        val (runner, provider) = runner(comMotor)
        val out = runner.run(session, request) as TurnOutcome.Applied
        assertEquals("A espada acerta.", out.narrative)
        assertTrue(out.events.isEmpty())
        assertEquals(before, session.engine.eventCount)
        assertTrue(provider.lastVerdict is LiteVerdict.NarrationOnly)
    }

    @Test
    fun `TurnRunner com esquema Lite invalido falha sem tocar no estado`() {
        val before = session.engine.eventCount
        val (runner, _) = runner("lixo")
        assertTrue(runner.run(session, request) is TurnOutcome.Failed)
        assertEquals(before, session.engine.eventCount)
    }

    private fun liteProvider(script: List<Any>) = LiteProposalProvider(ScriptedProvider(script), { ctx }, guard)
}
