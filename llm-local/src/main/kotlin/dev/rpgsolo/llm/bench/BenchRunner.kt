package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.AiError
import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.AiProvider
import dev.rpgsolo.ai.AiRequest
import dev.rpgsolo.ai.AiResponse
import dev.rpgsolo.ai.LiteContext
import dev.rpgsolo.ai.LiteProposalProvider
import dev.rpgsolo.ai.Role
import dev.rpgsolo.llm.LlamaEngine
import dev.rpgsolo.llm.LocalLlmProvider
import java.io.File
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicLong

/** Abre o motor de um candidato. A implementação real (JNI + GGUF no aparelho) vem da 5.1.2; nos testes é falsa. */
fun interface BenchEngineProvider {
    fun open(model: BenchModel): LlamaEngine
}

/** Memória do processo em KB; `null` = não medida. [peakKb] é o pico desde o início (ou desde [resetPeak]). */
interface MemoryProbe {
    fun rssKb(): Long?

    fun peakKb(): Long?

    /** Reinicia o pico; devolve false se o sistema não permite (então o pico inclui o que veio antes). */
    fun resetPeak(): Boolean = false

    object None : MemoryProbe {
        override fun rssKb(): Long? = null

        override fun peakKb(): Long? = null
    }
}

/** Lê `VmRSS` e `VmHWM` de `/proc/self/status` (Linux e Android). Sem o arquivo, devolve null. */
class ProcMemoryProbe(private val status: File = File("/proc/self/status")) : MemoryProbe {
    private fun field(name: String): Long? =
        runCatching {
            status.readLines().firstOrNull { it.startsWith("$name:") }
                ?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLongOrNull()
        }.getOrNull()

    override fun rssKb(): Long? = field("VmRSS")

    override fun peakKb(): Long? = field("VmHWM")

    /** Escrever 5 em `clear_refs` zera o `VmHWM` no Linux; no Android pode ser negado (então devolve false). */
    override fun resetPeak(): Boolean =
        runCatching {
            File("/proc/self/clear_refs").writeText("5")
            true
        }.getOrDefault(false)
}

/** Identificação do ambiente da medição; vai para o relatório. Texto livre, preenchido por quem roda. */
data class BenchEnvironment(
    val deviceLabel: String = "",
    val abi: String = "",
    val androidSdk: Int? = null,
    val totalRamMb: Long? = null,
    val llamaCppPin: String = "",
    val date: String = "",
    val notes: String = "",
)

/** Uma jogada da bateria: o que o modelo respondeu, como foi pontuado e quanto custou. */
data class BenchRun(
    val modelId: String,
    val scenarioId: String,
    val repetition: Int,
    val raw: String?,
    val engineError: String?,
    val score: RunScore,
    val latencyMs: Long,
    val firstTokenMs: Long?,
    val promptTokens: Int,
    val generatedTokens: Int,
    val rssKb: Long?,
    val peakKb: Long?,
)

/** Dados por modelo que não são de uma jogada só: partida a frio e memória. */
data class BenchModelInfo(
    val modelId: String,
    /** Tempo do pedido de aquecimento (carrega o modelo e avalia o prompt); null se falhou. */
    val coldStartMs: Long?,
    val baselineRssKb: Long?,
    val afterLoadRssKb: Long?,
    val loadError: String? = null,
)

data class BenchResults(
    val scenarioSetVersion: Int,
    val temperature: Double?,
    val repetitions: Int,
    val environment: BenchEnvironment,
    val models: List<BenchModelInfo>,
    val runs: List<BenchRun>,
)

/**
 * 5.4.2: executa a bateria. Cada jogada percorre o caminho de produção do Narrador-Lite:
 * `LiteProposalProvider(litePrompt = true)` → `LocalLlmProvider(engine, template do modelo)` → motor. Assim a
 * gramática GBNF, o limite de saída, o `LiteGuard` e o `CanonGuard` são os mesmos do jogo. A resposta crua é gravada
 * para que o relatório possa ser refeito, e as amostras, lidas.
 *
 * Os modelos rodam em sequência; para uma medição de memória justa, rode um modelo por processo (o pico do sistema
 * é do processo inteiro) ou confirme que [MemoryProbe.resetPeak] funcionou. Nada aqui é executado antes da validação
 * final: o runner só roda com um motor real ou com o motor falso dos testes.
 */
class BenchRunner(
    private val engines: BenchEngineProvider,
    private val memory: MemoryProbe = MemoryProbe.None,
    private val nanoTime: () -> Long = System::nanoTime,
    private val context: LiteContext = LiteContext(),
) {
    /** Provedor que registra o texto cru, o uso de tokens e o instante do primeiro pedaço. */
    private class Recorder(
        private val inner: AiProvider,
        private val nanoTime: () -> Long,
    ) : AiProvider {
        override val name: String get() = inner.name

        @Volatile var raw: String? = null

        @Volatile var usage: dev.rpgsolo.ai.AiUsage? = null
        val firstNanos = AtomicLong(0)

        fun reset() {
            raw = null
            usage = null
            firstNanos.set(0)
        }

        override fun complete(request: AiRequest): AiResponse {
            val r = inner.stream(request) { if (firstNanos.get() == 0L) firstNanos.compareAndSet(0, nanoTime()) }
            raw = r.text
            usage = r.usage
            return r
        }
    }

    fun run(
        models: List<BenchModel>,
        scenarios: List<BenchScenario> = BenchScenarios.STANDARD,
        repetitions: Int = 3,
        temperature: Double? = 0.7,
        environment: BenchEnvironment = BenchEnvironment(),
        isCancelled: () -> Boolean = { false },
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BenchResults {
        require(models.isNotEmpty()) { "informe ao menos um modelo" }
        require(scenarios.isNotEmpty()) { "informe ao menos um cenário" }
        require(repetitions >= 1) { "repetitions deve ser >= 1" }
        val total = models.size * scenarios.size * repetitions
        var done = 0
        val infos = mutableListOf<BenchModelInfo>()
        val runs = mutableListOf<BenchRun>()
        for (model in models) {
            if (isCancelled()) break
            memory.resetPeak()
            val baseline = memory.rssKb()
            val engine =
                try {
                    engines.open(model)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    infos += BenchModelInfo(model.id, null, baseline, null, e.message ?: "falha ao abrir o motor")
                    done += scenarios.size * repetitions
                    onProgress(done, total)
                    continue
                }
            try {
                val local = LocalLlmProvider(engine, model.template)
                val info = warmUp(model, local, baseline)
                infos += info
                if (info.loadError != null) {
                    done += scenarios.size * repetitions
                    onProgress(done, total)
                } else {
                    for (scenario in scenarios) {
                        for (rep in 1..repetitions) {
                            if (isCancelled()) break
                            runs += runOne(model, local, scenario, rep, temperature)
                            onProgress(++done, total)
                        }
                    }
                }
            } finally {
                (engine as? AutoCloseable)?.let { runCatching { it.close() } }
            }
        }
        return BenchResults(BenchScenarios.VERSION, temperature, repetitions, environment, infos, runs)
    }

    private fun warmUp(
        model: BenchModel,
        local: LocalLlmProvider,
        baseline: Long?,
    ): BenchModelInfo {
        val t0 = nanoTime()
        return try {
            local.complete(AiRequest(listOf(AiMessage(Role.USER, "Diga olá.")), maxTokens = 8))
            BenchModelInfo(model.id, (nanoTime() - t0) / NANOS_PER_MS, baseline, memory.rssKb())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BenchModelInfo(model.id, null, baseline, null, e.message ?: "falha ao carregar o modelo")
        }
    }

    private fun runOne(
        model: BenchModel,
        local: LocalLlmProvider,
        scenario: BenchScenario,
        repetition: Int,
        temperature: Double?,
    ): BenchRun {
        val recorder = Recorder(local, nanoTime)
        val lite = LiteProposalProvider(recorder, { context }, BenchCanonGuard(scenario.canon), litePrompt = true)
        val request = AiRequest(scenario.messages(), maxTokens = LiteProposalProvider.LITE_MAX_OUTPUT_TOKENS, temperature = temperature)
        val t0 = nanoTime()
        var error: String? = null
        try {
            lite.complete(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiError) {
            error = e.message
        }
        val t1 = nanoTime()
        val raw = recorder.raw
        // Sem resposta do motor, o veredicto do Lite é de uma jogada anterior: não vale.
        val verdict = if (raw == null) null else lite.lastVerdict
        val first = recorder.firstNanos.get().takeIf { it != 0L }
        return BenchRun(
            modelId = model.id,
            scenarioId = scenario.id,
            repetition = repetition,
            raw = raw,
            engineError = if (raw == null) error else null,
            score = BenchScoring.score(scenario, raw, verdict),
            latencyMs = (t1 - t0) / NANOS_PER_MS,
            firstTokenMs = first?.let { (it - t0) / NANOS_PER_MS },
            promptTokens = recorder.usage?.inputTokens ?: 0,
            generatedTokens = recorder.usage?.outputTokens ?: 0,
            rssKb = memory.rssKb(),
            peakKb = memory.peakKb(),
        )
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
    }
}
