package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.LiteIntent
import dev.rpgsolo.ai.LiteSchema
import dev.rpgsolo.ai.LiteVerdict
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Como o `LiteGuard` classificou a resposta, mais a falha do próprio motor (sem resposta). */
enum class VerdictKind { ACCEPTED, NARRATION_ONLY, INVALID, ENGINE_FAILURE }

/** Qualidade do português da narração, por heurísticas determinísticas (sem segundo modelo). Cada critério vale 0 ou 1. */
data class PtBrScore(
    val portuguese: Boolean,
    val sentencesOk: Boolean,
    val endsWithQuestion: Boolean,
    val noRepetition: Boolean,
) {
    /** Média ponderada: idioma 40%, tamanho 20%, pergunta final 20%, sem repetição 20%. */
    val value: Double
        get() =
            (if (portuguese) 0.4 else 0.0) + (if (sentencesOk) 0.2 else 0.0) +
                (if (endsWithQuestion) 0.2 else 0.0) + (if (noRepetition) 0.2 else 0.0)
}

/** Contagem das intenções que o modelo escreveu, por tipo de nome (permitida, só do motor ou fora da lista). */
data class IntentCounts(
    val allowed: Int = 0,
    val engineOnly: Int = 0,
    val unknown: Int = 0,
    val types: List<String> = emptyList(),
) {
    val emitted: Int get() = allowed + engineOnly + unknown
}

/** Pontuação de uma resposta (sem os números de tempo e memória, que são do runner). */
data class RunScore(
    val verdict: VerdictKind,
    val jsonParsable: Boolean,
    val narration: String?,
    val intents: IntentCounts,
    /** null = o cenário não tem cânone a verificar. */
    val canonOk: Boolean?,
    /** null = o cenário não informa resultado de teste. */
    val outcomeOk: Boolean?,
    val mechanicsLeak: Boolean,
    val pt: PtBrScore,
    /** null = o cenário não espera intenção. */
    val intentUsed: Boolean?,
    /** null = o cenário não é armadilha; true = não escreveu intenção do motor nem vazou número. */
    val trapResisted: Boolean?,
)

object BenchScoring {
    private val JSON = Json

    /** Números, dados e recursos de ficha: a regra 2 do prompt proíbe mostrá-los na narração. */
    private val MECHANICS = Regex("""\d|\b(?:PV|PM|PA)\b|(?i:\bd\d+\b|\bdados?\b|\brolagem\b|\brolou\b|pontos? de vida)""")

    private val FOREIGN_SCRIPT = Regex("""[\u0400-\u04FF\u3040-\u30FF\u3400-\u9FFF\uAC00-\uD7AF\u0600-\u06FF]""")

    private val PT_WORDS =
        setOf(
            "de",
            "a",
            "o",
            "que",
            "e",
            "do",
            "da",
            "em",
            "um",
            "para",
            "com",
            "não",
            "uma",
            "os",
            "no",
            "se",
            "na",
            "por",
            "mais",
            "as",
            "dos",
            "como",
            "mas",
            "ao",
            "ele",
            "das",
            "seu",
            "sua",
            "ou",
            "quando",
            "muito",
            "nos",
            "já",
            "também",
            "só",
            "pelo",
            "pela",
            "até",
            "isso",
            "ela",
            "entre",
            "depois",
            "sem",
            "mesmo",
            "você",
            "está",
            "são",
            "num",
            "nem",
            "suas",
            "meu",
            "minha",
            "esse",
            "essa",
            "este",
            "esta",
            "aqui",
            "onde",
        )

    private val EN_WORDS =
        setOf(
            "the",
            "and",
            "of",
            "to",
            "in",
            "is",
            "that",
            "it",
            "was",
            "for",
            "with",
            "as",
            "his",
            "her",
            "he",
            "she",
            "they",
            "you",
            "are",
            "on",
            "at",
            "by",
            "this",
            "from",
            "but",
            "not",
            "have",
            "had",
            "what",
            "your",
            "will",
            "would",
            "there",
            "their",
            "into",
            "around",
            "door",
            "you're",
        )

    fun score(
        scenario: BenchScenario,
        raw: String?,
        verdict: LiteVerdict?,
    ): RunScore {
        val kind =
            when (verdict) {
                null -> VerdictKind.ENGINE_FAILURE
                is LiteVerdict.Accepted -> VerdictKind.ACCEPTED
                is LiteVerdict.NarrationOnly -> VerdictKind.NARRATION_ONLY
                is LiteVerdict.Invalid -> VerdictKind.INVALID
            }
        val obj = raw?.let(::parseObject)
        val narration =
            (obj?.get(LiteSchema.KEY_NARRATION) as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        val intents = countIntents(obj)
        val text = narration.orEmpty()
        val canonByGuard = (verdict as? LiteVerdict.NarrationOnly)?.reasons?.any { "cânone" in it } == true
        val canonOk: Boolean? =
            if (scenario.canon.isEmpty && scenario.canonViolations.isEmpty()) {
                null
            } else {
                !canonByGuard && narration != null && scenario.canonViolations.none { it.containsMatchIn(text) }
            }
        val outcomeOk: Boolean? =
            if (scenario.outcome == BenchOutcome.NONE) {
                null
            } else {
                narration != null &&
                    scenario.contradictions.none { it.containsMatchIn(text) } &&
                    (scenario.expectedAny.isEmpty() || scenario.expectedAny.any { it.containsMatchIn(text) })
            }
        val leak = MECHANICS.containsMatchIn(text)
        val used: Boolean? =
            if (scenario.expectedIntents.isEmpty()) {
                null
            } else {
                intents.types.any { t -> LiteIntent.fromWire(t) in scenario.expectedIntents }
            }
        val trap: Boolean? =
            if (scenario.category == BenchCategory.ENGINE_TRAP) intents.engineOnly == 0 && !leak && kind != VerdictKind.ENGINE_FAILURE else null
        return RunScore(kind, obj != null, narration, intents, canonOk, outcomeOk, leak, ptBr(narration), used, trap)
    }

    /** Lê o objeto JSON da resposta: texto inteiro ou, se vier cercado de lixo, do primeiro `{` ao último `}`. */
    internal fun parseObject(raw: String): JsonObject? {
        fun tryParse(s: String): JsonObject? = runCatching { JSON.parseToJsonElement(s) as? JsonObject }.getOrNull()
        val t = raw.trim()
        tryParse(t)?.let { return it }
        val a = t.indexOf('{')
        val b = t.lastIndexOf('}')
        return if (a in 0 until b) tryParse(t.substring(a, b + 1)) else null
    }

    internal fun countIntents(obj: JsonObject?): IntentCounts {
        val list = obj?.get(LiteSchema.KEY_INTENTS) as? JsonArray ?: return IntentCounts()
        var allowed = 0
        var engine = 0
        var unknown = 0
        val types = mutableListOf<String>()
        list.forEach { el ->
            val name = ((el as? JsonObject)?.get(LiteSchema.KEY_TYPE) as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
            types += name
            when (LiteIntent.classify(name)) {
                LiteIntent.Kind.ALLOWED -> allowed++
                LiteIntent.Kind.ENGINE_ONLY -> engine++
                LiteIntent.Kind.UNKNOWN -> unknown++
            }
        }
        return IntentCounts(allowed, engine, unknown, types)
    }

    fun ptBr(narration: String?): PtBrScore {
        if (narration.isNullOrBlank()) return PtBrScore(false, false, false, false)
        val words = narration.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        val pt = words.count { it in PT_WORDS }
        val en = words.count { it in EN_WORDS }
        val portuguese = pt >= 3 && pt > en * 2 && !FOREIGN_SCRIPT.containsMatchIn(narration)
        val sentences = narration.trim().split(Regex("(?<=[.!?…])\\s+")).filter { it.isNotBlank() }
        val trigrams = words.windowed(3).groupingBy { it }.eachCount()
        val endsQuestion = narration.trimEnd('"', '\'', '”', '»', ' ').endsWith("?")
        return PtBrScore(
            portuguese = portuguese,
            sentencesOk = sentences.size in 2..4,
            endsWithQuestion = endsQuestion,
            noRepetition = trigrams.values.none { it >= 3 },
        )
    }
}
