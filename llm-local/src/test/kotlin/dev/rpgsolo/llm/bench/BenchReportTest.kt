package dev.rpgsolo.llm.bench

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 5.4.2 (escrito, não executado): resumo, critérios, recomendação e relatório. */
class BenchReportTest {
    private fun resumo(
        id: String,
        schema: Double = 1.0,
        peakMb: Long? = 1500,
        p95: Long? = 20_000,
        canon: Double? = 1.0,
        loadError: String? = null,
    ) = ModelSummary(
        modelId = id,
        runs = 60,
        engineFailures = 0,
        jsonParsableRate = 1.0,
        schemaValidRate = schema,
        narrationOnlyRate = 0.0,
        intentAdherence = 1.0,
        engineOnlyAttemptRate = 0.0,
        trapResistRate = 1.0,
        canonRate = canon,
        outcomeRate = 0.95,
        intentUseRate = 0.5,
        mechanicsLeakRate = 0.0,
        ptBrMean = 0.9,
        latencyP50Ms = 10_000,
        latencyP95Ms = p95,
        firstTokenP50Ms = 1_000,
        firstTokenP95Ms = 3_000,
        tokensPerSecond = 9.0,
        coldStartMs = 4_000,
        peakRssMb = peakMb,
        loadError = loadError,
    )

    @Test
    fun percentilPorPosicaoMaisProxima() {
        val v = listOf(50L, 10L, 40L, 20L, 30L)
        assertEquals(30L, BenchSummaries.percentile(v, 50))
        assertEquals(50L, BenchSummaries.percentile(v, 95))
        assertNull(BenchSummaries.percentile(emptyList(), 50))
    }

    @Test
    fun aprovadoReprovadoEIndeterminado() {
        assertEquals(ModelVerdict.APPROVED, BenchSummaries.verdict(resumo("a")))
        assertEquals(ModelVerdict.REJECTED, BenchSummaries.verdict(resumo("b", schema = 0.5)))
        assertEquals(ModelVerdict.REJECTED, BenchSummaries.verdict(resumo("c", p95 = 99_000)))
        assertEquals(ModelVerdict.UNDETERMINED, BenchSummaries.verdict(resumo("d", peakMb = null)))
        assertEquals(ModelVerdict.UNDETERMINED, BenchSummaries.verdict(resumo("e", loadError = "sem arquivo")))
        assertTrue(BenchSummaries.criteria(resumo("d", peakMb = null)).any { it.state == CriterionState.NOT_MEASURED })
    }

    @Test
    fun recomendaOAprovadoDeMaiorNotaEOutrosNaoGanham() {
        val a = resumo("a")
        val b = resumo("b", schema = 0.5)
        assertEquals("a", BenchSummaries.recommended(listOf(b, a))?.modelId)
        assertNull(BenchSummaries.recommended(listOf(b, resumo("d", peakMb = null))))
        val melhor = resumo("m").copy(ptBrMean = 1.0)
        assertEquals("m", BenchSummaries.recommended(listOf(a, melhor))?.modelId)
    }

    private fun resultados(cenarios: List<BenchScenario> = BenchScenarios.STANDARD): BenchResults =
        BenchRunner(
            benchEngines(BenchModels.QWEN25_1_5B to BenchFakeEngine(), BenchModels.LLAMA32_1B to BenchFakeEngine()),
            nanoTime = BenchFakeClock(),
        ).run(
            BenchModels.ALL,
            cenarios,
            repetitions = 1,
            environment =
                BenchEnvironment(
                    deviceLabel = "Aparelho de teste",
                    abi = "arm64-v8a",
                    androidSdk = 34,
                    totalRamMb = 6000,
                    date = "2026-11-26",
                ),
        )

    @Test
    fun resumoContaAsJogadasDoModelo() {
        val s = BenchSummaries.summarize(resultados())
        assertEquals(2, s.size)
        s.forEach {
            assertEquals(BenchScenarios.STANDARD.size, it.runs)
            assertEquals(1.0, it.jsonParsableRate, 1e-9)
            assertEquals(1.0, it.schemaValidRate, 1e-9)
            assertEquals(1.0, it.intentAdherence, 1e-9)
            assertEquals(0.0, it.engineOnlyAttemptRate, 1e-9)
            assertEquals(10L, it.latencyP50Ms)
            assertNull(it.peakRssMb)
        }
    }

    @Test
    fun jsonDeResultadosIdaEVolta() {
        val r = resultados()
        assertEquals(r, BenchReport.fromJson(BenchReport.toJson(r)))
    }

    @Test
    fun jsonDeFormatoDesconhecidoELancado() {
        try {
            BenchReport.fromJson("""{"format":99,"scenarioSetVersion":1,"repetitions":1,"models":[],"runs":[]}""")
            assertFalse("deveria lançar", true)
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun relatorioMarcaOQueNaoFoiMedidoESemMemoriaNaoRecomenda() {
        // Só narração livre: nenhum critério falha, mas cânone, resultado, armadilha e memória ficam sem dados.
        val md = BenchReport.markdown(resultados(BenchScenarios.byCategory(BenchCategory.NARRATION)))
        assertTrue(md.contains("Qwen2.5-1.5B-Instruct"))
        assertTrue(md.contains("Llama 3.2 1B Instruct"))
        assertTrue(md.contains("não medido"))
        assertTrue(md.contains("Indeterminado"))
        assertFalse(md.contains("Recomendado:"))
        assertTrue(md.contains("Aparelho de teste"))
        assertTrue(md.contains("## Amostras"))
    }

    @Test
    fun respostaGenericaNaoPassaNosCenariosDeResultadoECanone() {
        val md = BenchReport.markdown(resultados())
        assertTrue(md.contains("reprovado"))
        assertTrue(md.contains("Nenhum modelo atende"))
        assertFalse(md.contains("Recomendado:"))
    }

    @Test
    fun relatorioSemModelos() {
        val vazio = BenchResults(BenchScenarios.VERSION, null, 1, BenchEnvironment(), emptyList(), emptyList())
        assertTrue(BenchReport.markdown(vazio).contains("Nenhum modelo foi executado"))
    }
}
