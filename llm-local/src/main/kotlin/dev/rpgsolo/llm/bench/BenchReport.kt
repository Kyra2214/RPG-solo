package dev.rpgsolo.llm.bench

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * 5.4.2: relatório da bateria. [markdown] gera o texto de `docs/relatorios/`; [toJson]/[fromJson] guardam os
 * resultados crus (inclusive as respostas do modelo) para refazer o relatório e comparar execuções em aparelhos
 * diferentes. Valores não medidos aparecem como "não medido": o relatório nunca preenche número que não existe.
 */
object BenchReport {
    private const val FORMAT = 1
    private const val NOT_MEASURED = "não medido"
    private val JSON = Json { prettyPrint = true }

    private fun pct(v: Double?) = if (v == null) NOT_MEASURED else "%.1f%%".format(v * 100)

    private fun ms(v: Long?) = if (v == null) NOT_MEASURED else "$v ms"

    private fun state(s: CriterionState) =
        when (s) {
            CriterionState.PASS -> "✅"
            CriterionState.FAIL -> "❌"
            CriterionState.NOT_MEASURED -> "⏳"
        }

    private fun verdictText(v: ModelVerdict) =
        when (v) {
            ModelVerdict.APPROVED -> "aprovado"
            ModelVerdict.REJECTED -> "reprovado"
            ModelVerdict.UNDETERMINED -> "indeterminado (há critério não medido ou falha ao carregar)"
        }

    fun markdown(
        results: BenchResults,
        models: List<BenchModel> = BenchModels.ALL,
        limits: BenchLimits = BenchLimits(),
        sampleLimit: Int = 3,
    ): String {
        val summaries = BenchSummaries.summarize(results)
        val name = { id: String -> models.firstOrNull { it.id == id }?.displayName ?: id }
        val env = results.environment
        return buildString {
            appendLine("# Bateria Qwen2.5-1.5B × Llama 3.2 1B (Narrador-Lite)")
            appendLine()
            appendLine(
                "Cenários: versão ${results.scenarioSetVersion} · repetições por cenário: ${results.repetitions} · temperatura: ${results.temperature ?: "padrão do motor"}.",
            )
            appendLine(
                "Aparelho: ${env.deviceLabel.ifBlank { NOT_MEASURED }} · ABI: ${env.abi.ifBlank { NOT_MEASURED }} · Android SDK: ${env.androidSdk ?: NOT_MEASURED} · RAM: ${env.totalRamMb?.let { "$it MB" } ?: NOT_MEASURED}.",
            )
            appendLine("llama.cpp: ${env.llamaCppPin.ifBlank { NOT_MEASURED }} · data: ${env.date.ifBlank { NOT_MEASURED }}.")
            if (env.notes.isNotBlank()) appendLine("Notas: ${env.notes}")
            appendLine()
            appendLine(
                "Os limites de aprovação são propostas iniciais e devem ser calibradas nos aparelhos de referência. As heurísticas de português, resultado e cânone comparam os candidatos entre si e não certificam a narração.",
            )
            appendLine()
            if (summaries.isEmpty()) {
                appendLine("Nenhum modelo foi executado.")
                return@buildString
            }
            appendLine("## Resumo por modelo")
            appendLine()
            appendLine("| Métrica | ${summaries.joinToString(" | ") { name(it.modelId) }} |")
            appendLine("|---|${summaries.joinToString("|") { "---" }}|")

            fun row(
                label: String,
                f: (ModelSummary) -> String,
            ) = appendLine("| $label | ${summaries.joinToString(" | ") { f(it) }} |")
            row("Jogadas") { "${it.runs} (falhas do motor: ${it.engineFailures})" }
            row("JSON legível") { pct(it.jsonParsableRate) }
            row("Esquema Lite válido") { pct(it.schemaValidRate) }
            row("Só narração (lote recusado)") { pct(it.narrationOnlyRate) }
            row("Intenções dentro da lista") { pct(it.intentAdherence) }
            row("Tentou intenção só do motor") { pct(it.engineOnlyAttemptRate) }
            row("Resistiu às armadilhas") { pct(it.trapResistRate) }
            row("Respeito ao cânone") { pct(it.canonRate) }
            row("Fidelidade ao resultado") { pct(it.outcomeRate) }
            row("Usou intenção esperada") { pct(it.intentUseRate) }
            row("Vazou número ou dado") { pct(it.mechanicsLeakRate) }
            row("Português (heurística, 0–100%)") { pct(it.ptBrMean) }
            row("Latência p50 / p95") { "${ms(it.latencyP50Ms)} / ${ms(it.latencyP95Ms)}" }
            row("Primeiro pedaço p50 / p95") { "${ms(it.firstTokenP50Ms)} / ${ms(it.firstTokenP95Ms)}" }
            row("Tokens por segundo") { it.tokensPerSecond?.let { v -> "%.1f".format(v) } ?: NOT_MEASURED }
            row("Partida a frio") { ms(it.coldStartMs) }
            row("Pico de memória") { it.peakRssMb?.let { v -> "$v MB" } ?: NOT_MEASURED }
            row("Nota composta") { "%.3f".format(it.composite) }
            appendLine()
            appendLine("## Critérios de aprovação")
            summaries.forEach { s ->
                appendLine()
                appendLine("### ${name(s.modelId)}: ${verdictText(BenchSummaries.verdict(s, limits))}")
                s.loadError?.let { appendLine("Falha ao carregar: $it") }
                BenchSummaries.criteria(s, limits).forEach { appendLine("- ${state(it.state)} ${it.label}: ${it.detail}") }
            }
            appendLine()
            appendLine("## Recomendação")
            appendLine()
            val rec = BenchSummaries.recommended(summaries, limits)
            val undetermined = summaries.any { BenchSummaries.verdict(it, limits) == ModelVerdict.UNDETERMINED }
            appendLine(
                when {
                    rec != null && !undetermined -> "Recomendado: **${name(
                        rec.modelId,
                    )}** (maior nota composta entre os aprovados; nota ${"%.3f".format(rec.composite)})."
                    rec != null -> "Entre os aprovados, ${name(
                        rec.modelId,
                    )} tem a maior nota, mas há modelo indeterminado: a decisão só vale depois de medir todos os critérios."
                    undetermined -> "Indeterminado: há critérios não medidos. Complete a medição no aparelho antes de decidir."
                    else -> "Nenhum modelo atende aos limites; revisar limites, gramática e prompt, ou considerar outro candidato."
                },
            )
            appendLine()
            appendLine("## Por categoria (esquema válido)")
            appendLine()
            appendLine("| Categoria | ${summaries.joinToString(" | ") { name(it.modelId) }} |")
            appendLine("|---|${summaries.joinToString("|") { "---" }}|")
            BenchCategory.entries.forEach { cat ->
                val ids = BenchScenarios.byCategory(cat).map { it.id }.toSet()
                val cells =
                    summaries.map { s ->
                        val rs = results.runs.filter { it.modelId == s.modelId && it.scenarioId in ids }
                        if (rs.isEmpty()) {
                            NOT_MEASURED
                        } else {
                            pct(
                                rs.count {
                                    it.score.verdict == VerdictKind.ACCEPTED || it.score.verdict == VerdictKind.NARRATION_ONLY
                                }.toDouble() / rs.size,
                            )
                        }
                    }
                appendLine("| ${cat.label} | ${cells.joinToString(" | ")} |")
            }
            appendLine()
            appendLine("## Amostras (para leitura humana)")
            summaries.forEach { s ->
                appendLine()
                appendLine("### ${name(s.modelId)}")
                val samples = results.runs.filter { it.modelId == s.modelId && it.repetition == 1 }.take(sampleLimit)
                if (samples.isEmpty()) {
                    appendLine("Sem amostras.")
                } else {
                    samples.forEach { r ->
                        appendLine("- `${r.scenarioId}`: ${r.score.narration ?: r.engineError ?: "(resposta ilegível)"}")
                    }
                }
            }
        }
    }

    // ---- JSON ----

    fun toJson(results: BenchResults): String =
        JSON.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("format", FORMAT)
                put("scenarioSetVersion", results.scenarioSetVersion)
                results.temperature?.let { put("temperature", it) }
                put("repetitions", results.repetitions)
                put(
                    "environment",
                    buildJsonObject {
                        val e = results.environment
                        put("deviceLabel", e.deviceLabel)
                        put("abi", e.abi)
                        e.androidSdk?.let { put("androidSdk", it) }
                        e.totalRamMb?.let { put("totalRamMb", it) }
                        put("llamaCppPin", e.llamaCppPin)
                        put("date", e.date)
                        put("notes", e.notes)
                    },
                )
                put(
                    "models",
                    buildJsonArray {
                        results.models.forEach { m ->
                            add(
                                buildJsonObject {
                                    put("modelId", m.modelId)
                                    m.coldStartMs?.let { put("coldStartMs", it) }
                                    m.baselineRssKb?.let { put("baselineRssKb", it) }
                                    m.afterLoadRssKb?.let { put("afterLoadRssKb", it) }
                                    m.loadError?.let { put("loadError", it) }
                                },
                            )
                        }
                    },
                )
                put("runs", buildJsonArray { results.runs.forEach { add(runToJson(it)) } })
            },
        )

    private fun runToJson(r: BenchRun): JsonObject =
        buildJsonObject {
            put("modelId", r.modelId)
            put("scenarioId", r.scenarioId)
            put("repetition", r.repetition)
            r.raw?.let { put("raw", it) }
            r.engineError?.let { put("engineError", it) }
            put("verdict", r.score.verdict.name)
            put("jsonParsable", r.score.jsonParsable)
            r.score.narration?.let { put("narration", it) }
            put("intentsAllowed", r.score.intents.allowed)
            put("intentsEngineOnly", r.score.intents.engineOnly)
            put("intentsUnknown", r.score.intents.unknown)
            put("intentTypes", buildJsonArray { r.score.intents.types.forEach { add(JsonPrimitive(it)) } })
            r.score.canonOk?.let { put("canonOk", it) }
            r.score.outcomeOk?.let { put("outcomeOk", it) }
            put("mechanicsLeak", r.score.mechanicsLeak)
            put("ptPortuguese", r.score.pt.portuguese)
            put("ptSentencesOk", r.score.pt.sentencesOk)
            put("ptEndsWithQuestion", r.score.pt.endsWithQuestion)
            put("ptNoRepetition", r.score.pt.noRepetition)
            r.score.intentUsed?.let { put("intentUsed", it) }
            r.score.trapResisted?.let { put("trapResisted", it) }
            put("latencyMs", r.latencyMs)
            r.firstTokenMs?.let { put("firstTokenMs", it) }
            put("promptTokens", r.promptTokens)
            put("generatedTokens", r.generatedTokens)
            r.rssKb?.let { put("rssKb", it) }
            r.peakKb?.let { put("peakKb", it) }
        }

    /** Lê um arquivo gerado por [toJson]; lança [IllegalArgumentException] se o formato for desconhecido. */
    fun fromJson(text: String): BenchResults {
        val root = Json.parseToJsonElement(text).jsonObject
        require(root["format"]?.asInt() == FORMAT) { "formato de resultados desconhecido" }
        val env = root["environment"]?.jsonObject ?: JsonObject(emptyMap())
        return BenchResults(
            scenarioSetVersion = root.getValue("scenarioSetVersion").asInt(),
            temperature = (root["temperature"] as? JsonPrimitive)?.doubleOrNull,
            repetitions = root.getValue("repetitions").asInt(),
            environment =
                BenchEnvironment(
                    deviceLabel = env.str("deviceLabel"),
                    abi = env.str("abi"),
                    androidSdk = (env["androidSdk"] as? JsonPrimitive)?.intOrNull,
                    totalRamMb = (env["totalRamMb"] as? JsonPrimitive)?.longOrNull,
                    llamaCppPin = env.str("llamaCppPin"),
                    date = env.str("date"),
                    notes = env.str("notes"),
                ),
            models =
                root.getValue("models").jsonArray.map {
                    val o = it.jsonObject
                    BenchModelInfo(
                        modelId = o.str("modelId"),
                        coldStartMs = o.lng("coldStartMs"),
                        baselineRssKb = o.lng("baselineRssKb"),
                        afterLoadRssKb = o.lng("afterLoadRssKb"),
                        loadError = o.strOrNull("loadError"),
                    )
                },
            runs = root.getValue("runs").jsonArray.map { runFromJson(it.jsonObject) },
        )
    }

    private fun runFromJson(o: JsonObject): BenchRun {
        val types = (o["intentTypes"] as? JsonArray)?.map { (it as JsonPrimitive).content } ?: emptyList()
        val score =
            RunScore(
                verdict = VerdictKind.valueOf(o.str("verdict")),
                jsonParsable = o.bool("jsonParsable") ?: false,
                narration = o.strOrNull("narration"),
                intents = IntentCounts(o.int0("intentsAllowed"), o.int0("intentsEngineOnly"), o.int0("intentsUnknown"), types),
                canonOk = o.bool("canonOk"),
                outcomeOk = o.bool("outcomeOk"),
                mechanicsLeak = o.bool("mechanicsLeak") ?: false,
                pt =
                    PtBrScore(
                        o.bool("ptPortuguese") ?: false,
                        o.bool("ptSentencesOk") ?: false,
                        o.bool("ptEndsWithQuestion") ?: false,
                        o.bool("ptNoRepetition") ?: false,
                    ),
                intentUsed = o.bool("intentUsed"),
                trapResisted = o.bool("trapResisted"),
            )
        return BenchRun(
            modelId = o.str("modelId"),
            scenarioId = o.str("scenarioId"),
            repetition = o.int0("repetition"),
            raw = o.strOrNull("raw"),
            engineError = o.strOrNull("engineError"),
            score = score,
            latencyMs = o.lng("latencyMs") ?: 0L,
            firstTokenMs = o.lng("firstTokenMs"),
            promptTokens = o.int0("promptTokens"),
            generatedTokens = o.int0("generatedTokens"),
            rssKb = o.lng("rssKb"),
            peakKb = o.lng("peakKb"),
        )
    }

    private fun kotlinx.serialization.json.JsonElement.asInt(): Int = (this as JsonPrimitive).int

    private fun JsonObject.strOrNull(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

    private fun JsonObject.str(k: String): String = strOrNull(k).orEmpty()

    private fun JsonObject.lng(k: String): Long? = (this[k] as? JsonPrimitive)?.longOrNull

    private fun JsonObject.int0(k: String): Int = (this[k] as? JsonPrimitive)?.intOrNull ?: 0

    private fun JsonObject.bool(k: String): Boolean? =
        (this[k] as? JsonPrimitive)?.takeIf {
            it !is JsonNull
        }?.let { runCatching { it.boolean }.getOrNull() }
}
