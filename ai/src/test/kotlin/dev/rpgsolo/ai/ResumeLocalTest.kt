package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddItem
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ChapterBook
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.Promise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.4.2 (escrito, não executado): briefing de retomada e resumo de capítulo sem IA. */
class ResumeLocalTest {
    private val estado =
        GameState(
            entities =
                mapOf(
                    "hero" to Entity("hero", "Herói", EntityKind.PLAYER),
                    "ana" to Entity("ana", "Ana", EntityKind.NPC),
                    "bruno" to Entity("bruno", "Bruno", EntityKind.NPC, alive = false),
                ),
            places =
                mapOf(
                    "vila" to Place("vila", "Vila Verde", "Uma vila.", secret = "COFRE-ESCONDIDO"),
                    "taverna" to Place("taverna", "Taverna do Javali"),
                ),
            promises = mapOf("p1" to Promise("p1", "ana", "guardar o mapa"), "p2" to Promise("p2", "bruno", "pagar a dívida")),
        )

    private val cenas =
        listOf(
            SceneEntry(
                2,
                1,
                "vila",
                listOf("ana", "bruno"),
                "falo com Ana",
                "Ana sorri e aponta a estrada. Ela parece apressada.",
                "LOCAL",
            ),
            SceneEntry(5, 2, "taverna", listOf("ana", "hero"), "entro na taverna", "O salão cheira a fumaça.", "TEMPLATE"),
        )

    @Test
    fun extrativoPegaPrimeirasFrasesSemEstourarOLimite() {
        assertEquals("Ana sorri e aponta a estrada.", ExtractiveText.lead("Ana sorri e aponta a estrada. Ela parece apressada.", 40))
        assertEquals("", ExtractiveText.lead("   "))
        assertTrue(ExtractiveText.lead("x".repeat(500), 50).endsWith("…"))
        assertEquals("a b", ExtractiveText.collapse("a \n  b"))
    }

    @Test
    fun briefingLocalUsaDiarioContatosEPromessasSemSegredoNemMortos() {
        val idx = CampaignIndex.build(cenas, estado)
        val t = ResumeBriefing.buildLocal(estado, cenas, idx, emptyList(), emptyList(), emptyList(), playerId = "hero")
        assertNotNull(t)
        assertTrue(t!!.startsWith(ResumeBriefing.HEADER))
        assertTrue(t.contains("Cenas recentes"))
        assertTrue(t.contains("Taverna do Javali"))
        assertTrue(t.contains("Últimos contatos:\n- Ana"))
        assertTrue(t.contains("Promessas em aberto:\n- Ana: guardar o mapa"))
        assertFalse(t.contains("COFRE-ESCONDIDO"))
        assertFalse(t.contains("Bruno"))
    }

    @Test
    fun semDiarioCaiNaLinhaDoTempoESemNadaDevolveNull() {
        val vazio = CampaignIndex.EMPTY
        val t = ResumeBriefing.buildLocal(GameState(), emptyList(), vazio, emptyList(), listOf(1 to "Chegou à vila"), emptyList())
        assertTrue(t!!.contains("Acontecimentos mais recentes:\n- Chegou à vila"))
        assertNull(ResumeBriefing.buildLocal(GameState(), emptyList(), vazio, emptyList(), emptyList(), emptyList()))
    }

    private fun setup(): Pair<CampaignSession, ChapterBook> {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 1L, EngineConfig()))
        s.execute(CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER)))
        val b = ChapterBook()
        b.open(s, "Vila")
        s.execute(AddItem("hero", "mapa"))
        return s to b
    }

    @Test
    fun resumoExtrativoFechaCapituloSemProvedor() {
        val (s, b) = setup()
        val r = ChapterSummarizer().closeExtractive(s, b, listOf("A chuva cai. Ninguém sai.", "Um mapa é achado."))
        assertTrue(r is ChapterSummarizer.Result.Closed)
        val c = (r as ChapterSummarizer.Result.Closed)
        assertTrue(c.extractive)
        val resumo = c.chapter.summary.orEmpty()
        assertTrue(resumo.contains("A chuva cai."))
        assertTrue(resumo.contains("Ganhou: mapa."))
        assertTrue(resumo.length <= ExtractiveChapterSummary.MAX_CHARS)
    }

    @Test
    fun fallbackUsaExtrativoQuandoAIaFalhaEIaQuandoFunciona() {
        val (s, b) = setup()
        val r = ChapterSummarizer(ScriptedProvider(listOf(AiError.NoInternet()))).closeWithFallback(s, b, listOf("A chuva cai."))
        assertTrue((r as ChapterSummarizer.Result.Closed).extractive)
        val (s2, b2) = setup()
        val r2 = ChapterSummarizer(ScriptedProvider(listOf("Resumo da IA."))).closeWithFallback(s2, b2, listOf("A chuva cai."))
        assertFalse((r2 as ChapterSummarizer.Result.Closed).extractive)
        assertEquals("Resumo da IA.", r2.chapter.summary)
    }

    @Test
    fun semCapituloAbertoOExtrativoFalhaEConteudoLongoEhCortado() {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 1L, EngineConfig()))
        assertTrue(ChapterSummarizer().closeExtractive(s, ChapterBook(), emptyList()) is ChapterSummarizer.Result.Failed)
        val longo = List(10) { "Frase número $it. " + "y".repeat(120) }
        val t = ExtractiveChapterSummary.build("Longo", dev.rpgsolo.engine.ChapterDigest(), longo, GameState())
        assertTrue(t.length <= ExtractiveChapterSummary.MAX_CHARS)
    }
}
