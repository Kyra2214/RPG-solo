package dev.rpgsolo.ai

/**
 * Roadmap do motor local, submódulo 3.1.2: lista fechada de intenções do protocolo Narrador-Lite.
 *
 * Princípio D4: o motor decide, a LLM escreve. A LLM só pode sinalizar intenções de BAIXO RISCO, sem efeito mecânico
 * direto. Tudo o que altera números, inventário, vida, XP, condições, relógios, procurado, relíquias, lendas ou fama
 * fica em [ENGINE_ONLY] e é recusado pelo adaptador (3.2); a decisão pertence ao motor.
 *
 * Cada intenção traz o destino no `ProposalParser` ([LiteIntent.target]), usado pelo `LocalProposalAdapter` (3.2.1).
 * O destino não é exposto ao modelo: ele só vê os nomes e campos de [LiteIntent.fields].
 */
enum class LiteIntent(
    val wire: String,
    val fields: List<String>,
    val target: String,
) {
    NOTE_MEMORY("note_memory", listOf("id", "text"), "record_memory"),
    RECORD_FACT("record_fact", listOf("key", "value"), "record_fact"),
    NEW_PLACE("new_place", listOf("id", "name", "description"), "add_place"),
    NEW_NPC("new_npc", listOf("id", "name", "concept"), "request_npc"),
    OFFER_QUEST("offer_quest", listOf("title", "objectives", "samcheonQuestId"), "request_quest"),
    RELATION_HINT("relation_hint", listOf("npcId", "delta", "reason"), "change_relation"),
    MAKE_PROMISE("make_promise", listOf("id", "npcId", "text"), "make_promise"),
    KEEP_PROMISE("keep_promise", listOf("id"), "keep_promise"),
    ;

    companion object {
        /** Intenções que o modelo pode emitir, na ordem em que aparecem no prompt. */
        val ALLOWED: List<LiteIntent> = entries.toList()

        /** Nomes (`wire`) permitidos. */
        val ALLOWED_NAMES: Set<String> = ALLOWED.map { it.wire }.toSet()

        /** Intenções decididas só pelo motor; se o modelo as emitir, o adaptador as recusa (3.2.2). */
        val ENGINE_ONLY: Set<String> =
            setOf(
                "damage",
                "heal",
                "spend_resource",
                "add_item",
                "consume_item",
                "gain_xp",
                "revive",
                "add_condition",
                "remove_condition",
                "issue_wanted",
                "transfer_relic",
                "advance_legend",
                "change_fame",
                "create_clock",
            )

        /** Procura pelo nome emitido pelo modelo (sem diferenciar maiúsculas/espaços); `null` se fora da lista. */
        fun fromWire(raw: String?): LiteIntent? {
            val k = raw?.trim() ?: return null
            return ALLOWED.firstOrNull { it.wire.equals(k, ignoreCase = true) }
        }

        /** Classifica um nome vindo do modelo: permitida, só do motor ou desconhecida. */
        fun classify(raw: String?): Kind =
            when {
                fromWire(raw) != null -> Kind.ALLOWED
                raw?.trim()?.lowercase() in ENGINE_ONLY -> Kind.ENGINE_ONLY
                else -> Kind.UNKNOWN
            }
    }

    enum class Kind { ALLOWED, ENGINE_ONLY, UNKNOWN }
}

/** Esquema de saída do Narrador-Lite: `{"narracao": "...", "intencoes": [...]}`. */
object LiteSchema {
    const val KEY_NARRATION = "narracao"
    const val KEY_INTENTS = "intencoes"
    const val KEY_TYPE = "tipo"

    /** Texto do esquema que entra no system prompt (sem o espaçamento extra: o orçamento é de ≈ 4 caracteres/token). */
    val TEXT: String =
        buildString {
            append("Responda SOMENTE com JSON: {\"$KEY_NARRATION\":\"texto\",\"$KEY_INTENTS\":[{\"$KEY_TYPE\":\"...\"}]}\n")
            append("\"$KEY_INTENTS\" pode ser [] e só aceita estes tipos, com estes campos:\n")
            LiteIntent.ALLOWED.forEach { append(it.wire).append('(').append(it.fields.joinToString(",")).append(")\n") }
            append("ids: slug minúsculo com hífen. delta: de -2 a 2. objectives: lista de frases curtas.\n")
            append("Registre só o que aconteceu na cena; nunca invente o passado. Qualquer outro tipo é ignorado.")
        }.trim()
}
