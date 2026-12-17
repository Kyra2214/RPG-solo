package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 3.1.2 do roadmap do motor local. (Escrito; execução na validação final.) */
class LiteIntentsTest {
    @Test
    fun `lista fechada tem exatamente as oito intencoes do roadmap`() {
        assertEquals(
            listOf(
                "note_memory",
                "record_fact",
                "new_place",
                "new_npc",
                "offer_quest",
                "relation_hint",
                "make_promise",
                "keep_promise",
            ),
            LiteIntent.ALLOWED.map { it.wire },
        )
    }

    @Test
    fun `permitidas e so do motor nao se sobrepoem`() {
        assertTrue(LiteIntent.ALLOWED_NAMES.intersect(LiteIntent.ENGINE_ONLY).isEmpty())
        assertEquals(14, LiteIntent.ENGINE_ONLY.size)
    }

    @Test
    fun `classifica permitida, so do motor e desconhecida`() {
        assertEquals(LiteIntent.Kind.ALLOWED, LiteIntent.classify(" Record_Fact "))
        assertEquals(LiteIntent.Kind.ENGINE_ONLY, LiteIntent.classify("damage"))
        assertEquals(LiteIntent.Kind.ENGINE_ONLY, LiteIntent.classify("GAIN_XP"))
        assertEquals(LiteIntent.Kind.UNKNOWN, LiteIntent.classify("teleport"))
        assertEquals(LiteIntent.Kind.UNKNOWN, LiteIntent.classify(null))
        assertNull(LiteIntent.fromWire("damage"))
    }

    @Test
    fun `todo destino existe no ProposalParser ou e pedido especial conhecido`() {
        val pedidos = setOf("request_npc", "request_quest")
        for (i in LiteIntent.ALLOWED) {
            assertTrue(i.wire, i.target in ProposalSchema.TYPES || i.target in pedidos)
        }
    }

    @Test
    fun `esquema cita chaves e todas as intencoes com campos, e nenhuma so do motor`() {
        val t = LiteSchema.TEXT
        assertTrue(t.contains("\"narracao\"") && t.contains("\"intencoes\""))
        for (i in LiteIntent.ALLOWED) assertTrue(t.contains(i.wire + "(" + i.fields.joinToString(",") + ")"))
        for (x in LiteIntent.ENGINE_ONLY) assertFalse(x, t.contains(x))
    }

    @Test
    fun `system completo expoe o esquema e continua dentro do limite`() {
        assertTrue(MasterPromptLite.SYSTEM.contains(LiteSchema.TEXT))
        assertTrue(MasterPromptLite.estimatedTokens() <= MasterPromptLite.SYSTEM_MAX_TOKENS)
        assertTrue(MasterPromptLite.estimatedTokens() >= 250)
    }
}
