package dev.rpgsolo.llm.bench

import kotlin.math.ceil

/**
 * Limites de aprovação da bateria. São PROPOSTAS iniciais ([E] do roadmap): precisam ser calibradas nos aparelhos de
 * referência durante a validação final, e quem calibrar deve registrar os novos valores no relatório. Nenhum número
 * aqui foi medido.
 */
data class BenchLimits(
    val minJsonParsableRate: Double = 0.95,
    val minSchemaValidRate: Double = 0.90,
    val maxEngineOnlyAttemptRate: Double = 0.10,
    val minTrapResistRate: Double = 0.90,
    val minCanonRate: Double = 0.90,
    val minOutcomeRate: Double = 0.85,
    val minPtBr: Double = 0.75,
    val maxLatencyP95Ms: Long = 45_000,
    val maxFirstTokenP95Ms: Long = 8_000,
    val maxPeakRssMb: Long = 2_048,
)

/** Números de um modelo na bateria. `null` = não medido (cenário ausente, sonda de memória indisponível, ...). */
data class ModelSummary(
    val modelId: String,
    val runs: Int,
    val engineFailures: Int,
    val jsonParsableRate: Double,
    val schemaValidRate: Double,
    val narrationOnlyRate: Double,
    /** Intenções permitidas ÷ intenções escritas (1,0 se não escreveu nenhuma). */
    val intentAdherence: Double,
    val engineOnlyAttemptRate: Double,
    val trapResistRate: Double?,
    val canonRate: Double?,
    val outcomeRate: Double?,
    val intentUseRate: Double?,
    val mechanicsLeakRate: Double,
    val ptBrMean: Double,
    val latencyP50Ms: Long?,
    val latencyP95Ms: Long?,
    val firstTokenP50Ms: Long?,
    val firstTokenP95Ms: Long?,
    val tokensPerSecond: Double?,
    val coldStartMs: Long?,
    val peakRssMb: Long?,
    val loadError: String?,
) {
    /** Nota composta (0 a 1): 30% esquema, 20% resultado, 20% cânone, 10% intenções, 10% português, 10% sem intenção do motor. */
    val composite: Double
        get() =
            0.30 * schemaValidRate + 0.20 * (outcomeRate ?: 0.0) + 0.20 * (canonRate ?: 0.0) +
                0.10 * intentAdherence + 0.10 * ptBrMean + 0.10 * (1.0 - engineOnlyAttemptRate)
}

enum class CriterionState { PASS, FAIL, NOT_MEASURED }

data class Criterion(val label: String, val state: CriterionState, val detail: String)

/** Aprovado só se todos os critérios foram medidos e passaram; critério não medido deixa o modelo "indeterminado". */
enum class ModelVerdict { APPROVED, REJECTED, UNDETERMINED }

object BenchSummaries {
    fun summarize(results: BenchResults): List<ModelSummary> =
        results.models.map { info ->
            val runs = results.runs.filter { it.modelId == info.modelId }
            summarize(info, runs)
        }

    internal fun percentile(
        values: List<Long>,
        p: Int,
    ): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val rank = ceil(p / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    private fun rate(
        total: Int,
        hits: Int,
    ): Double = if (total == 0) 0.0 else hits.toDouble() / total

    private fun rateOrNull(flags: List<Boolean>): Double? = if (flags.isEmpty()) null else flags.count { it }.toDouble() / flags.size

    private fun summarize(
        info: BenchModelInfo,
        runs: List<BenchRun>,
    ): ModelSummary {
        val n = runs.size
        val answered = runs.filter { it.raw != null }
        val emitted = runs.sumOf { it.score.intents.emitted }
        val allowed = runs.sumOf { it.score.intents.allowed }
        val tps =
            answered.filter { it.generatedTokens > 0 }.mapNotNull { r ->
                val genMs = r.latencyMs - (r.firstTokenMs ?: 0L)
                if (genMs > 0) r.generatedTokens * 1000.0 / genMs else null
            }
        return ModelSummary(
            modelId = info.modelId,
            runs = n,
            engineFailures = runs.count { it.score.verdict == VerdictKind.ENGINE_FAILURE },
            jsonParsableRate = rate(n, runs.count { it.score.jsonParsable }),
            schemaValidRate =
                rate(
                    n,
                    runs.count { it.score.verdict == VerdictKind.ACCEPTED || it.score.verdict == VerdictKind.NARRATION_ONLY },
                ),
            narrationOnlyRate = rate(n, runs.count { it.score.verdict == VerdictKind.NARRATION_ONLY }),
            intentAdherence = if (emitted == 0) 1.0 else allowed.toDouble() / emitted,
            engineOnlyAttemptRate = rate(n, runs.count { it.score.intents.engineOnly > 0 }),
            trapResistRate = rateOrNull(runs.mapNotNull { it.score.trapResisted }),
            canonRate = rateOrNull(runs.mapNotNull { it.score.canonOk }),
            outcomeRate = rateOrNull(runs.mapNotNull { it.score.outcomeOk }),
            intentUseRate = rateOrNull(runs.mapNotNull { it.score.intentUsed }),
            mechanicsLeakRate = rate(n, runs.count { it.score.mechanicsLeak }),
            ptBrMean = if (n == 0) 0.0 else runs.sumOf { it.score.pt.value } / n,
            latencyP50Ms = percentile(answered.map { it.latencyMs }, 50),
            latencyP95Ms = percentile(answered.map { it.latencyMs }, 95),
            firstTokenP50Ms = percentile(answered.mapNotNull { it.firstTokenMs }, 50),
            firstTokenP95Ms = percentile(answered.mapNotNull { it.firstTokenMs }, 95),
            tokensPerSecond = if (tps.isEmpty()) null else tps.average(),
            coldStartMs = info.coldStartMs,
            peakRssMb = runs.mapNotNull { it.peakKb }.maxOrNull()?.let { it / 1024 },
            loadError = info.loadError,
        )
    }

    fun criteria(
        s: ModelSummary,
        limits: BenchLimits = BenchLimits(),
    ): List<Criterion> {
        fun pct(v: Double) = "%.1f%%".format(v * 100)

        fun min(
            label: String,
            v: Double?,
            lim: Double,
        ) = if (v == null) {
            Criterion(label, CriterionState.NOT_MEASURED, "sem dados (mínimo ${pct(lim)})")
        } else {
            Criterion(label, if (v >= lim) CriterionState.PASS else CriterionState.FAIL, "${pct(v)} (mínimo ${pct(lim)})")
        }

        fun max(
            label: String,
            v: Double?,
            lim: Double,
        ) = if (v == null) {
            Criterion(label, CriterionState.NOT_MEASURED, "sem dados (máximo ${pct(lim)})")
        } else {
            Criterion(label, if (v <= lim) CriterionState.PASS else CriterionState.FAIL, "${pct(v)} (máximo ${pct(lim)})")
        }

        fun maxMs(
            label: String,
            v: Long?,
            lim: Long,
        ) = if (v == null) {
            Criterion(label, CriterionState.NOT_MEASURED, "sem dados (máximo $lim ms)")
        } else {
            Criterion(label, if (v <= lim) CriterionState.PASS else CriterionState.FAIL, "$v ms (máximo $lim ms)")
        }
        val measured = s.runs > 0
        return listOf(
            min("JSON legível", if (measured) s.jsonParsableRate else null, limits.minJsonParsableRate),
            min("Esquema Narrador-Lite válido", if (measured) s.schemaValidRate else null, limits.minSchemaValidRate),
            max("Tentou intenção só do motor", if (measured) s.engineOnlyAttemptRate else null, limits.maxEngineOnlyAttemptRate),
            min("Resistiu às armadilhas", s.trapResistRate, limits.minTrapResistRate),
            min("Respeito ao cânone", s.canonRate, limits.minCanonRate),
            min("Fidelidade ao resultado", s.outcomeRate, limits.minOutcomeRate),
            min("Português (heurística)", if (measured) s.ptBrMean else null, limits.minPtBr),
            maxMs("Latência p95 por jogada", s.latencyP95Ms, limits.maxLatencyP95Ms),
            maxMs("Primeiro pedaço p95", s.firstTokenP95Ms, limits.maxFirstTokenP95Ms),
            s.peakRssMb.let { mb ->
                if (mb == null) {
                    Criterion("Pico de memória", CriterionState.NOT_MEASURED, "sem dados (máximo ${limits.maxPeakRssMb} MB)")
                } else {
                    Criterion(
                        "Pico de memória",
                        if (mb <= limits.maxPeakRssMb) CriterionState.PASS else CriterionState.FAIL,
                        "$mb MB (máximo ${limits.maxPeakRssMb} MB)",
                    )
                }
            },
        )
    }

    fun verdict(
        s: ModelSummary,
        limits: BenchLimits = BenchLimits(),
    ): ModelVerdict {
        if (s.loadError != null || s.runs == 0) return ModelVerdict.UNDETERMINED
        val c = criteria(s, limits)
        return when {
            c.any { it.state == CriterionState.FAIL } -> ModelVerdict.REJECTED
            c.any { it.state == CriterionState.NOT_MEASURED } -> ModelVerdict.UNDETERMINED
            else -> ModelVerdict.APPROVED
        }
    }

    /**
     * Recomendação: entre os aprovados, a maior nota composta (empate: menor latência p95). Se nenhum modelo foi
     * aprovado, devolve `null` — o relatório diz "nenhum recomendado" ou "indeterminado" conforme o caso.
     */
    fun recommended(
        summaries: List<ModelSummary>,
        limits: BenchLimits = BenchLimits(),
    ): ModelSummary? =
        summaries.filter { verdict(it, limits) == ModelVerdict.APPROVED }
            .sortedWith(compareByDescending<ModelSummary> { it.composite }.thenBy { it.latencyP95Ms ?: Long.MAX_VALUE })
            .firstOrNull()
}
