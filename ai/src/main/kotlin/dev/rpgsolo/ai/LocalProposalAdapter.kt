package dev.rpgsolo.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Roadmap do motor local, submódulo 3.2.1: converte a saída do Narrador-Lite (`{"narracao", "intencoes"}`, ver
 * [LiteSchema]) no JSON que o [ProposalParser] já entende (`{"narrative", "proposals"}` ou um pedido isolado), e
 * entrega o resultado já lido pelo próprio parser. A validação do motor, o `CanonGuard` e o lote atômico continuam
 * onde estavam; a política de recusa das intenções fora da lista (3.2.2) é decidida depois: aqui elas só ficam em
 * [LiteResult.Ok.skipped], com o motivo, e nunca viram comando.
 *
 * Regras de conversão (todas em favor do motor):
 * - o modelo nunca escolhe quem é o jogador: `relation_hint` vira `change_relation(npcId → jogador)`;
 * - `delta` é limitado a [-DELTA_LIMIT, DELTA_LIMIT]; `offer_quest` nunca leva XP, legado nem rival;
 * - `new_npc` usa os atributos-base do pacote ([LiteContext.npcBaseStats]); sem eles a intenção é pulada;
 * - `request_npc` e `request_quest` só valem sozinhos no parser: com outras propostas na mesma resposta, as
 *   propostas comuns têm prioridade e o pedido fica em [LiteResult.Ok.skipped] (motivo "pedido deve vir sozinho").
 */
data class LiteContext(
    /** Id do jogador no motor (o mesmo usado pelos pedidos de grupo: `player`). */
    val playerId: String = "player",
    /** Atributos-base de um NPC comum, vindos do pacote ativo; vazio = o pacote não os define e `new_npc` é pulado. */
    val npcBaseStats: Map<String, Int> = emptyMap(),
)

/** Intenção não convertida: posição na lista, nome como veio do modelo e motivo. */
data class LiteSkip(val index: Int, val type: String, val reason: String)

sealed interface LiteResult {
    data class Ok(
        val output: TurnOutput,
        /** JSON entregue ao [ProposalParser]; útil para registro e testes. */
        val proposalJson: String,
        val converted: List<LiteIntent>,
        val skipped: List<LiteSkip>,
    ) : LiteResult

    data class Invalid(val errors: List<String>) : LiteResult
}

object LocalProposalAdapter {
    const val MAX_INTENTS = 6
    const val DELTA_LIMIT = 2
    const val MAX_OBJECTIVES = 20
    private const val ID_MIN = 2
    private const val ID_MAX = 40

    fun adapt(
        raw: String,
        ctx: LiteContext = LiteContext(),
    ): LiteResult {
        val text = ProposalParser.extractJson(raw) ?: return LiteResult.Invalid(listOf("a resposta não contém um objeto JSON"))
        val root =
            try {
                Json.parseToJsonElement(text)
            } catch (e: Exception) {
                return LiteResult.Invalid(listOf("JSON inválido"))
            }
        val obj = root as? JsonObject ?: return LiteResult.Invalid(listOf("a resposta deve ser um objeto JSON"))
        val narration = (obj[LiteSchema.KEY_NARRATION] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        if (narration.isNullOrEmpty()) return LiteResult.Invalid(listOf("campo '${LiteSchema.KEY_NARRATION}' ausente ou vazio"))
        val rawIntents: List<JsonElement> =
            when (val v = obj[LiteSchema.KEY_INTENTS]) {
                null -> emptyList()
                is JsonArray -> v
                else -> return LiteResult.Invalid(listOf("'${LiteSchema.KEY_INTENTS}' deve ser uma lista"))
            }

        val skipped = mutableListOf<LiteSkip>()
        val converted = mutableListOf<LiteIntent>()
        val proposals = mutableListOf<JsonObject>()
        val requests = mutableListOf<Pair<LiteIntent, JsonObject>>()
        rawIntents.forEachIndexed { i, el ->
            val o = el as? JsonObject
            val name = (o?.get(LiteSchema.KEY_TYPE) as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
            when {
                o == null -> skipped += LiteSkip(i, "", "intenção deve ser um objeto")
                i >= MAX_INTENTS -> skipped += LiteSkip(i, name, "excede o limite de $MAX_INTENTS intenções por resposta")
                else ->
                    when (LiteIntent.classify(name)) {
                        LiteIntent.Kind.ENGINE_ONLY -> skipped += LiteSkip(i, name, "decidida só pelo motor")
                        LiteIntent.Kind.UNKNOWN -> skipped += LiteSkip(i, name, "tipo fora da lista fechada")
                        LiteIntent.Kind.ALLOWED -> {
                            val intent = LiteIntent.fromWire(name)!!
                            when (val c = convert(intent, o, ctx)) {
                                is Conv.Fail -> skipped += LiteSkip(i, name, c.reason)
                                is Conv.Proposal -> {
                                    converted += intent
                                    proposals += c.json
                                }
                                is Conv.Request -> requests += intent to c.json
                            }
                        }
                    }
            }
        }
        // Pedido (request_npc/request_quest) só vale sozinho: propostas comuns têm prioridade; entre pedidos, o primeiro.
        val request: Pair<LiteIntent, JsonObject>? = if (proposals.isEmpty()) requests.firstOrNull() else null
        requests.forEach { r ->
            if (r === request) {
                converted += r.first
            } else {
                val why = if (proposals.isNotEmpty()) "pedido deve vir sozinho" else "só um pedido por resposta"
                skipped += LiteSkip(-1, r.first.wire, why)
            }
        }

        val json =
            buildJsonObject {
                put("narrative", narration)
                when {
                    request != null -> put(request.first.target, request.second)
                    else -> put("proposals", buildJsonArray { proposals.forEach { add(it) } })
                }
            }.toString()
        return when (val parsed = ProposalParser.parse(json)) {
            is ParseResult.Ok -> LiteResult.Ok(parsed.output, json, converted.toList(), skipped.toList())
            is ParseResult.Invalid -> LiteResult.Invalid(parsed.errors)
        }
    }

    private sealed interface Conv {
        data class Proposal(val json: JsonObject) : Conv

        data class Request(val json: JsonObject) : Conv

        data class Fail(val reason: String) : Conv
    }

    private fun convert(
        intent: LiteIntent,
        o: JsonObject,
        ctx: LiteContext,
    ): Conv {
        fun text(k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }

        fun missing(vararg keys: String): Conv.Fail? =
            keys.firstOrNull { text(it) == null }?.let { Conv.Fail("campo '$it' ausente ou vazio") }

        return when (intent) {
            LiteIntent.NOTE_MEMORY ->
                missing("id", "text") ?: Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("subjectId", slug(text("id")!!))
                        put("text", text("text")!!)
                    },
                )
            LiteIntent.RECORD_FACT ->
                missing("key", "value") ?: Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("key", text("key")!!)
                        put("value", text("value")!!)
                    },
                )
            LiteIntent.NEW_PLACE ->
                missing("id", "name") ?: Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("id", slug(text("id")!!))
                        put("name", text("name")!!)
                        text("description")?.let { put("description", it) }
                    },
                )
            LiteIntent.NEW_NPC -> {
                if (ctx.npcBaseStats.isEmpty()) return Conv.Fail("o pacote não define atributos-base de NPC")
                missing("name") ?: Conv.Request(
                    buildJsonObject {
                        npcId(text("id") ?: text("name")!!)?.let { put("id", it) }
                        put("name", text("name")!!)
                        text("concept")?.let { put("concept", it) }
                        putJsonObject("stats") { ctx.npcBaseStats.forEach { (k, v) -> put(k, v) } }
                    },
                )
            }
            LiteIntent.OFFER_QUEST -> {
                val title = text("title") ?: return Conv.Fail("campo 'title' ausente ou vazio")
                val objectives =
                    (o["objectives"] as? JsonArray).orEmpty()
                        .mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content?.trim()?.takeIf { s -> s.isNotEmpty() } }
                        .take(MAX_OBJECTIVES)
                Conv.Request(
                    buildJsonObject {
                        put("title", title)
                        putJsonArray("objectives") { objectives.forEach { add(JsonPrimitive(it)) } }
                        put("xpReward", 0)
                        put("legacy", false)
                        put("rival", false)
                        text("samcheonQuestId")?.let { put("samcheonQuestId", it) }
                    },
                )
            }
            LiteIntent.RELATION_HINT -> {
                missing("npcId", "reason")?.let { return it }
                val raw = o["delta"] as? JsonPrimitive
                val delta =
                    raw?.takeIf { !it.isString }?.intOrNull
                        ?: return Conv.Fail("campo 'delta' ausente ou não numérico")
                Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("fromId", slug(text("npcId")!!))
                        put("toId", ctx.playerId)
                        put("delta", delta.coerceIn(-DELTA_LIMIT, DELTA_LIMIT))
                        put("reason", text("reason")!!)
                    },
                )
            }
            LiteIntent.MAKE_PROMISE ->
                missing("id", "npcId", "text") ?: Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("id", text("id")!!)
                        put("npcId", slug(text("npcId")!!))
                        put("text", text("text")!!)
                    },
                )
            LiteIntent.KEEP_PROMISE ->
                missing("id") ?: Conv.Proposal(
                    buildJsonObject {
                        put("type", intent.target)
                        put("id", text("id")!!)
                    },
                )
        }
    }

    /** Slug de id de NPC aceito pelo parser (2 a 40 caracteres); `null` se não der para formar um (o parser gera o id). */
    private fun npcId(raw: String): String? = slug(raw).take(ID_MAX).trim('-').takeIf { it.length >= ID_MIN }

    private fun slug(s: String): String =
        java.text.Normalizer.normalize(s.trim().lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), "-").trim('-')
}
