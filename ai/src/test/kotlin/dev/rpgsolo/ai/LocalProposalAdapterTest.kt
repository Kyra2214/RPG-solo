package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.ChangeRelation
import dev.rpgsolo.engine.KeepPromise
import dev.rpgsolo.engine.MakePromise
import dev.rpgsolo.engine.NoteMemory
import dev.rpgsolo.engine.RecordFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 3.2.1 do roadmap do motor local. (Escrito; execução na validação final.) */
class LocalProposalAdapterTest {
    private val ctx = LiteContext(playerId = "player", npcBaseStats = mapOf("poder" to 1, "agilidade" to 1))

    private fun ok(
        raw: String,
        c: LiteContext = ctx,
    ): LiteResult.Ok = adapt(raw, c) as LiteResult.Ok

    private fun adapt(
        raw: String,
        c: LiteContext = ctx,
    ): LiteResult = LocalProposalAdapter.adapt(raw, c)

    @Test
    fun `so narracao vira turno sem propostas`() {
        val r = ok("""{"narracao":"A chuva cai.","intencoes":[]}""")
        assertEquals("A chuva cai.", r.output.narrative)
        assertTrue(r.output.proposals.isEmpty())
        assertTrue(r.converted.isEmpty() && r.skipped.isEmpty())
    }

    @Test
    fun `intencoes ausentes e cerca de codigo sao aceitas`() {
        val r = ok("```json\n{\"narracao\":\"Silêncio.\"}\n```")
        assertEquals("Silêncio.", r.output.narrative)
    }

    @Test
    fun `converte intencoes simples em comandos do motor`() {
        val r =
            ok(
                """{"narracao":"Mara aceita.","intencoes":[
                {"tipo":"note_memory","id":"Mara","text":"gosta de chá"},
                {"tipo":"record_fact","key":"ponte","value":"está quebrada"},
                {"tipo":"new_place","id":"Taverna do Corvo","name":"Taverna do Corvo","description":"fumaça e cantoria"},
                {"tipo":"make_promise","id":"p1","npcId":"mara","text":"trazer o remédio"},
                {"tipo":"keep_promise","id":"p0"}]}""",
            )
        val cmds = r.output.proposals
        assertEquals(5, cmds.size)
        assertEquals(NoteMemory("mara", "gosta de chá"), cmds[0])
        assertEquals(RecordFact("ponte", "está quebrada"), cmds[1])
        assertEquals("taverna-do-corvo", (cmds[2] as AddPlace).place.id)
        assertEquals(MakePromise("p1", "mara", "trazer o remédio"), cmds[3])
        assertEquals(KeepPromise("p0"), cmds[4])
        assertEquals(5, r.converted.size)
    }

    @Test
    fun `relation_hint aponta para o jogador e limita o delta`() {
        val c =
            ok("""{"narracao":"x","intencoes":[{"tipo":"relation_hint","npcId":"Mara","delta":50,"reason":"ajuda"}]}""")
                .output.proposals.single() as ChangeRelation
        assertEquals("mara", c.fromId)
        assertEquals("player", c.toId)
        assertEquals(LocalProposalAdapter.DELTA_LIMIT, c.delta)
        val neg =
            ok("""{"narracao":"x","intencoes":[{"tipo":"relation_hint","npcId":"mara","delta":-9,"reason":"ofensa"}]}""")
                .output.proposals.single() as ChangeRelation
        assertEquals(-LocalProposalAdapter.DELTA_LIMIT, neg.delta)
    }

    @Test
    fun `intencao so do motor ou desconhecida nunca vira comando`() {
        val r =
            ok(
                """{"narracao":"x","intencoes":[
                {"tipo":"damage","entityId":"player","resource":"vida","amount":99},
                {"tipo":"gain_xp","entityId":"player","amount":500},
                {"tipo":"teleport"},
                {"tipo":"record_fact","key":"a","value":"b"}]}""",
            )
        assertEquals(1, r.output.proposals.size)
        assertEquals(listOf("decidida só pelo motor", "decidida só pelo motor", "tipo fora da lista fechada"), r.skipped.map { it.reason })
        assertEquals(listOf("damage", "gain_xp", "teleport"), r.skipped.map { it.type })
    }

    @Test
    fun `campo obrigatorio ausente pula so aquela intencao`() {
        val r =
            ok(
                """{"narracao":"x","intencoes":[
                {"tipo":"record_fact","key":"a"},
                {"tipo":"keep_promise","id":"p1"}]}""",
            )
        assertEquals(listOf(KeepPromise("p1")), r.output.proposals)
        assertEquals(1, r.skipped.size)
        assertTrue(r.skipped[0].reason.contains("value"))
    }

    @Test
    fun `offer_quest vira pedido sem xp, legado nem rival`() {
        val r =
            ok(
                """{"narracao":"Há um pedido.","intencoes":[{"tipo":"offer_quest","title":"Achar o anel","objectives":["falar com o ferreiro","  "]}]}""",
            )
        val q = r.output.questRequest
        assertNotNull(q)
        assertEquals("Achar o anel", q!!.title)
        assertEquals(listOf("falar com o ferreiro"), q.objectives)
        assertEquals(0, q.xpReward)
        assertFalse(q.legacy)
        assertFalse(q.rival)
        assertTrue(r.output.proposals.isEmpty())
    }

    @Test
    fun `offer_quest ignora xp e legado enviados pelo modelo`() {
        val r =
            ok(
                """{"narracao":"x","intencoes":[{"tipo":"offer_quest","title":"T","objectives":[],"xpReward":999,"legacy":true,"rival":true}]}""",
            )
        val q = r.output.questRequest!!
        assertEquals(0, q.xpReward)
        assertFalse(q.legacy || q.rival)
    }

    @Test
    fun `new_npc usa atributos-base do pacote e id normalizado`() {
        val r =
            ok(
                """{"narracao":"Entra um ferreiro.","intencoes":[{"tipo":"new_npc","id":"Ferreiro Dão","name":"Dão","concept":"ferreiro"}]}""",
            )
        val npc = r.output.npcProposal
        assertNotNull(npc)
        assertTrue(r.output.requestNpc)
        assertEquals("ferreiro-dao", npc!!.id)
        assertEquals(ctx.npcBaseStats, npc.stats)
        assertEquals(1, r.converted.size)
    }

    @Test
    fun `new_npc sem atributos-base no pacote e pulado`() {
        val r = ok("""{"narracao":"x","intencoes":[{"tipo":"new_npc","name":"Dão"}]}""", LiteContext())
        assertNull(r.output.npcProposal)
        assertEquals("o pacote não define atributos-base de NPC", r.skipped.single().reason)
    }

    @Test
    fun `new_npc sem id usa o nome e id muito curto deixa o parser gerar`() {
        val r = ok("""{"narracao":"x","intencoes":[{"tipo":"new_npc","id":"!","name":"?"}]}""")
        assertEquals("pending", r.output.npcProposal!!.id)
    }

    @Test
    fun `pedido junto de propostas comuns fica de fora`() {
        val r =
            ok(
                """{"narracao":"x","intencoes":[
                {"tipo":"offer_quest","title":"T","objectives":["a"]},
                {"tipo":"record_fact","key":"k","value":"v"}]}""",
            )
        assertNull(r.output.questRequest)
        assertEquals(1, r.output.proposals.size)
        val s = r.skipped.single()
        assertEquals("offer_quest", s.type)
        assertEquals("pedido deve vir sozinho", s.reason)
    }

    @Test
    fun `dois pedidos ficam so com o primeiro`() {
        val r =
            ok(
                """{"narracao":"x","intencoes":[
                {"tipo":"offer_quest","title":"A","objectives":[]},
                {"tipo":"new_npc","name":"Dão"}]}""",
            )
        assertEquals("A", r.output.questRequest!!.title)
        assertNull(r.output.npcProposal)
        assertEquals("só um pedido por resposta", r.skipped.single().reason)
    }

    @Test
    fun `limite de intencoes por resposta`() {
        val items = (0 until 8).joinToString(",") { """{"tipo":"record_fact","key":"k$it","value":"v"}""" }
        val r = ok("""{"narracao":"x","intencoes":[$items]}""")
        assertEquals(LocalProposalAdapter.MAX_INTENTS, r.output.proposals.size)
        assertEquals(2, r.skipped.size)
    }

    @Test
    fun `respostas malformadas sao invalidas`() {
        assertTrue(adapt("sem json") is LiteResult.Invalid)
        assertTrue(adapt("""{"narracao":"  ","intencoes":[]}""") is LiteResult.Invalid)
        assertTrue(adapt("""{"narrative":"formato antigo","proposals":[]}""") is LiteResult.Invalid)
        assertTrue(adapt("""{"narracao":"x","intencoes":"nada"}""") is LiteResult.Invalid)
        assertTrue(adapt("{narracao: x") is LiteResult.Invalid)
    }

    @Test
    fun `intencao que nao e objeto e pulada`() {
        val r = ok("""{"narracao":"x","intencoes":["note_memory", 3]}""")
        assertEquals(2, r.skipped.size)
        assertTrue(r.output.proposals.isEmpty())
    }
}
