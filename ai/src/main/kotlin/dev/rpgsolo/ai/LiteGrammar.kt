package dev.rpgsolo.ai

/**
 * Roadmap do motor local, submódulo 5.4.1: gramáticas GBNF para a decodificação restrita do modelo local. O motor
 * (llama.cpp, 5.1.2) só consegue emitir tokens que a gramática aceita; a validação do motor continua depois, em
 * [LocalProposalAdapter] e no `CanonGuard`. O texto da gramática viaja em [AiRequest.grammar]; provedores de API o ignoram.
 */
object JsonGrammar {
    /** Qualquer objeto JSON. Usada pelo modelo local quando o pedido quer JSON mas não traz gramática própria. */
    val ANY_OBJECT: String =
        (
            """
            root ::= object
            value ::= object | array | string | number | ("true" | "false" | "null") ws
            object ::= "{" ws (string ":" ws value ("," ws string ":" ws value)*)? "}" ws
            array ::= "[" ws (value ("," ws value)*)? "]" ws
            string ::= "\"" ([^"\\\x7F\x00-\x1F] | "\\" (["\\bfnrt] | "u" [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F]))* "\"" ws
            number ::= "-"? ([0-9] | [1-9] [0-9]*) ("." [0-9]+)? ([eE] [-+]? [0-9]+)? ws
            ws ::= [ \n]?
            """
                .trimIndent() + "\n"
        )
}

/**
 * Gramática do Narrador-Lite: `{"narracao":"...","intencoes":[...]}` com a lista fechada de [LiteIntent.ALLOWED].
 * Garante, na origem, o que o prompt só pede: tipos só da lista (as intenções ENGINE_ONLY e as desconhecidas não podem
 * ser escritas), campos de cada tipo na ordem de [LiteIntent.fields], ids em slug minúsculo, `delta` inteiro de
 * -[LocalProposalAdapter.DELTA_LIMIT] a [LocalProposalAdapter.DELTA_LIMIT] e no máximo [LocalProposalAdapter.MAX_INTENTS]
 * intenções. Textos não vazios (o adaptador recusa campo vazio). JSON compacto: no máximo um espaço ou quebra de linha
 * entre símbolos, para o modelo não se perder em espaços.
 *
 * Só construções aceitas por qualquer versão do llama.cpp (sem repetição `{m,n}`; o limite de intenções vem de
 * regras encadeadas). Não limita o comprimento dos textos: isso é do `maxTokens`.
 */
object LiteGrammar {
    /** Gramática padrão: todas as intenções permitidas e o limite do adaptador. */
    val GBNF: String by lazy { build() }

    /** Nome da regra de um tipo: `note_memory` vira `i-note-memory`. */
    private fun ruleName(i: LiteIntent) = "i-" + i.wire.replace('_', '-')

    private fun lit(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    private fun key(k: String) = lit("\"" + k + "\"")

    private fun valueRule(field: String): String =
        when (field) {
            "id", "npcId" -> "slug"
            "delta" -> "delta"
            "objectives" -> "texts"
            else -> "text"
        }

    fun build(
        intents: List<LiteIntent> = LiteIntent.ALLOWED,
        maxIntents: Int = LocalProposalAdapter.MAX_INTENTS,
        deltaLimit: Int = LocalProposalAdapter.DELTA_LIMIT,
    ): String {
        require(intents.isNotEmpty()) { "a gramática precisa de ao menos uma intenção" }
        require(maxIntents >= 1) { "maxIntents deve ser >= 1" }
        require(deltaLimit in 1..9) { "deltaLimit deve estar entre 1 e 9" }
        val sb = StringBuilder()

        fun rule(
            name: String,
            body: String,
        ) {
            sb.append(name).append(" ::= ").append(body).append('\n')
        }
        val narrationKey = key(LiteSchema.KEY_NARRATION)
        val intentsKey = key(LiteSchema.KEY_INTENTS)
        rule(
            "root",
            "\"{\" ws $narrationKey ws \":\" ws text ws \",\" ws $intentsKey ws \":\" ws intents ws \"}\"",
        )
        // Lista de 0 a maxIntents intenções, por regras encadeadas (rest1 ... rest{n-1}).
        if (maxIntents == 1) {
            rule("intents", "\"[\" ws intent? ws \"]\"")
        } else {
            rule("intents", "\"[\" ws (intent rest1)? ws \"]\"")
            for (k in 1 until maxIntents) {
                val tail = if (k < maxIntents - 1) " rest${k + 1}" else ""
                rule("rest$k", "(ws \",\" ws intent$tail)?")
            }
        }
        rule("intent", intents.joinToString(" | ") { ruleName(it) })
        intents.forEach { i ->
            val fields =
                i.fields.joinToString(" ") { f ->
                    val segment = "ws \",\" ws ${key(f)} ws \":\" ws ${valueRule(f)}"
                    // samcheonQuestId só existe quando o motor oferece missão Samcheon; fora disso é omitido.
                    if (f == "samcheonQuestId") "($segment)?" else segment
                }
            rule(ruleName(i), "\"{\" ws ${key(LiteSchema.KEY_TYPE)} ws \":\" ws ${lit("\"" + i.wire + "\"")} $fields ws \"}\"")
        }
        rule("texts", "\"[\" ws (text (ws \",\" ws text)*)? ws \"]\"")
        rule("text", "\"\\\"\" char+ \"\\\"\"")
        rule(
            "char",
            "[^\"\\\\\\x7F\\x00-\\x1F] | \"\\\\\" ([\"\\\\/bfnrt] | \"u\" [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F])",
        )
        rule("slug", "\"\\\"\" [a-z0-9] [a-z0-9-]* \"\\\"\"")
        rule("delta", "\"0\" | [1-$deltaLimit] | \"-\" [1-$deltaLimit]")
        rule("ws", "[ \\n]?")
        return sb.toString()
    }
}
