package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.LiteGrammar
import dev.rpgsolo.ai.LiteProposalProvider
import dev.rpgsolo.ai.MasterPromptLite
import dev.rpgsolo.llm.LlamaException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 5.4.2 (escrito, não executado): o runner percorre o caminho de produção do Narrador-Lite com motor falso. */
class BenchRunnerTest {
    private val duas = BenchScenarios.STANDARD.take(2)

    @Test
    fun rodaCadaModeloVezesCenarioVezesRepeticoes() {
        val q = BenchFakeEngine()
        val l = BenchFakeEngine()
        val r =
            BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to q, BenchModels.LLAMA32_1B to l), nanoTime = BenchFakeClock())
                .run(BenchModels.ALL, duas, repetitions = 3)
        assertEquals(12, r.runs.size)
        assertEquals(2, r.models.size)
        assertEquals(6, r.runs.count { it.modelId == BenchModels.QWEN25_1_5B.id })
        assertTrue(r.runs.all { it.score.verdict == VerdictKind.ACCEPTED })
        assertTrue(q.closed && l.closed)
    }

    @Test
    fun usaOPromptLiteAGramaticaEOTemplateDeCadaModelo() {
        val q = BenchFakeEngine()
        val l = BenchFakeEngine()
        BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to q, BenchModels.LLAMA32_1B to l), nanoTime = BenchFakeClock())
            .run(BenchModels.ALL, duas.take(1), repetitions = 1)
        // prompts[0] é o aquecimento; prompts[1] é a jogada.
        val pq = q.prompts[1]
        val pl = l.prompts[1]
        assertTrue(pq.startsWith("<|im_start|>system\n${MasterPromptLite.SYSTEM}"))
        assertTrue(pl.startsWith("<|start_header_id|>system<|end_header_id|>\n\n${MasterPromptLite.SYSTEM}"))
        assertTrue(pq.contains("Local: "))
        assertEquals(LiteGrammar.GBNF, q.params[1].grammar)
        assertEquals(LiteProposalProvider.LITE_MAX_OUTPUT_TOKENS, q.params[1].maxTokens)
        assertEquals(0.7, q.params[1].temperature!!, 1e-9)
        assertNull(q.params[0].grammar)
    }

    @Test
    fun temposVemDoRelogioInjetado() {
        val r =
            BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to BenchFakeEngine()), nanoTime = BenchFakeClock())
                .run(listOf(BenchModels.QWEN25_1_5B), duas.take(1), repetitions = 1)
        val run = r.runs.single()
        assertEquals(10L, run.latencyMs)
        assertEquals(5L, run.firstTokenMs)
        assertEquals(100, run.promptTokens)
        assertEquals(20, run.generatedTokens)
        assertNotNull(r.models.single().coldStartMs)
    }

    @Test
    fun falhaNoAquecimentoViraErroDeCargaESemJogadas() {
        val r =
            BenchRunner(
                benchEngines(BenchModels.QWEN25_1_5B to BenchFakeEngine(failWith = LlamaException("contexto cheio"))),
                nanoTime = BenchFakeClock(),
            )
                .run(listOf(BenchModels.QWEN25_1_5B), duas, repetitions = 1)
        // O aquecimento falha: o modelo é marcado com erro de carga e nenhuma jogada roda.
        assertEquals(0, r.runs.size)
        assertTrue(r.models.single().loadError!!.contains("contexto cheio"))
    }

    @Test
    fun falhaSoNasJogadasFicaRegistradaComoFalhaDoMotor() {
        var chamadas = 0
        val engine =
            BenchFakeEngine(responder = { if (++chamadas == 1) BenchFakeEngine.GOOD else throw LlamaException("sem memória") })
        val r =
            BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to engine), nanoTime = BenchFakeClock())
                .run(listOf(BenchModels.QWEN25_1_5B), duas.take(1), repetitions = 2)
        assertEquals(2, r.runs.size)
        assertTrue(r.runs.all { it.score.verdict == VerdictKind.ENGINE_FAILURE && it.raw == null })
        assertTrue(r.runs.all { it.engineError!!.contains("sem memória") })
    }

    @Test
    fun motorQueNaoAbreViraErroDeCargaESegueParaOProximoModelo() {
        val r =
            BenchRunner(benchEngines(BenchModels.LLAMA32_1B to BenchFakeEngine()), nanoTime = BenchFakeClock())
                .run(BenchModels.ALL, duas.take(1), repetitions = 1)
        assertNotNull(r.models.first { it.modelId == BenchModels.QWEN25_1_5B.id }.loadError)
        assertNull(r.models.first { it.modelId == BenchModels.LLAMA32_1B.id }.loadError)
        assertEquals(1, r.runs.size)
        assertEquals(BenchModels.LLAMA32_1B.id, r.runs.single().modelId)
    }

    @Test
    fun cancelamentoParaEntreJogadas() {
        var feitas = 0
        val r =
            BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to BenchFakeEngine()), nanoTime = BenchFakeClock())
                .run(
                    listOf(
                        BenchModels.QWEN25_1_5B,
                    ),
                    BenchScenarios.STANDARD,
                    repetitions = 2,
                    isCancelled = { feitas >= 3 },
                    onProgress = {
                            d,
                            _,
                        ->
                        feitas = d
                    },
                )
        assertEquals(3, r.runs.size)
    }

    @Test
    fun registraMemoriaDaSondaEProgresso() {
        val sonda =
            object : MemoryProbe {
                override fun rssKb(): Long = 1_500_000

                override fun peakKb(): Long = 1_900_000
            }
        val progresso = mutableListOf<Pair<Int, Int>>()
        val r =
            BenchRunner(benchEngines(BenchModels.QWEN25_1_5B to BenchFakeEngine()), sonda, BenchFakeClock())
                .run(listOf(BenchModels.QWEN25_1_5B), duas, repetitions = 1, onProgress = { d, t -> progresso += d to t })
        assertEquals(1_500_000L, r.models.single().baselineRssKb)
        assertTrue(r.runs.all { it.peakKb == 1_900_000L })
        assertEquals(listOf(1 to 2, 2 to 2), progresso)
    }

    @Test
    fun sondaDeProcLeVmRssEVmHwm() {
        val f = File.createTempFile("status", ".txt")
        f.writeText("Name:\tapp\nVmHWM:\t  2048 kB\nVmRSS:\t  1024 kB\n")
        val p = ProcMemoryProbe(f)
        assertEquals(1024L, p.rssKb())
        assertEquals(2048L, p.peakKb())
        assertNull(ProcMemoryProbe(File("/nao/existe")).rssKb())
        f.delete()
    }

    @Test
    fun exigeModeloCenarioERepeticao() {
        val runner = BenchRunner(benchEngines())
        listOf<() -> Unit>(
            { runner.run(emptyList()) },
            { runner.run(BenchModels.ALL, emptyList()) },
            { runner.run(BenchModels.ALL, duas, repetitions = 0) },
        ).forEach {
            try {
                it()
                assertFalse("deveria lançar", true)
            } catch (_: IllegalArgumentException) {
            }
        }
    }
}
