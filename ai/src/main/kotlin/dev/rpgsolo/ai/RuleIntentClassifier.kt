package dev.rpgsolo.ai

/**
 * Submódulo 3.3.1: veredito do classificador por regras (sem chamada de IA).
 * [Local] = ação resolvida pelo [LocalActions]; [NoCheck] = sem teste, com confiança; [Test] = um teste do pacote com
 * margem clara sobre os demais; [Ambiguous] = as regras não bastam e a 3.3.2 decide se chama o modelo.
 */
sealed interface RuleVerdict {
    data class Local(val action: LocalAction) : RuleVerdict

    data object NoCheck : RuleVerdict

    data class Test(val option: CheckOption, val reason: String) : RuleVerdict

    /** [candidates] = opções plausíveis (todas, se as regras não acharam pista alguma). Nunca vazia se houver opções. */
    data class Ambiguous(val candidates: List<CheckOption>, val reason: String) : RuleVerdict
}

/**
 * Fase 3 (A6): resolve por regras a maior parte das ações do jogador, para chegar a 1 chamada de LLM por jogada
 * (só a narração). Como o [IntentClassifier] de IA, nunca cria teste, dificuldade nem dado: só aponta uma das
 * [options] que o pacote ofereceu (ver `CheckMenu.options`). Texto livre fora do léxico é [RuleVerdict.Ambiguous],
 * nunca um palpite.
 *
 * Método: (1) frases exatas do [LocalActions]; (2) conceitos de risco por verbo (ataque, força, destreza, esquiva,
 * resistência, inteligência, sorte, social), com negação ("não ataco") descartada; (3) cada conceito pontua as opções
 * cujo id/nome (+3) ou atributo usado (+1) tem a ver com ele; (4) o nome do teste citado no texto soma +4.
 * Vence o teste com pelo menos [MARGIN] pontos de vantagem; empate ou nenhum ponto = ambíguo.
 */
class RuleIntentClassifier(private val options: List<CheckOption>) {
    private class Indexed(val option: CheckOption, val name: String, val uses: String, val nameTokens: List<String>)

    private val indexed: List<Indexed> =
        options.map { o ->
            val d = o.description
            val cut = d.indexOf(" (usa ")
            val namePart = LocalActions.normalize(o.id + " " + if (cut >= 0) d.substring(0, cut) else d)
            val usesPart = if (cut >= 0) LocalActions.normalize(d.substring(cut)) else ""
            Indexed(
                o,
                namePart,
                usesPart,
                namePart.split(' ').filter { it.length >= 4 && it !in STOP }.distinct(),
            )
        }

    fun classify(text: String): RuleVerdict {
        if (text.isBlank()) return RuleVerdict.NoCheck
        LocalActions.match(text)?.let { return RuleVerdict.Local(it) }
        if (options.isEmpty()) return RuleVerdict.NoCheck
        val n = " " + LocalActions.normalize(text).replace("boa sorte", " ") + " "
        val hits = Concept.entries.filter { c -> c.matchesNonNegated(n) }
        val tokens = n.trim().split(' ').filter { it.isNotEmpty() }
        val scores = IntArray(indexed.size)
        for (c in hits) {
            indexed.forEachIndexed { i, ix ->
                scores[i] +=
                    when {
                        c.optionKeys.any { it in ix.name } -> 3
                        c.optionKeys.any { it in ix.uses } -> 1
                        else -> 0
                    }
            }
        }
        var direct = false
        indexed.forEachIndexed { i, ix ->
            if (ix.nameTokens.any { nt -> tokens.any { it.startsWith(nt.take(minOf(5, nt.length))) && it.length >= 4 } }) {
                scores[i] += 4
                direct = true
            }
        }
        val calm = CALM.containsMatchIn(n) || text.trimStart().firstOrNull() in QUOTES
        if (hits.isEmpty() && !direct) {
            return if (calm) {
                RuleVerdict.NoCheck
            } else {
                RuleVerdict.Ambiguous(options, "sem pista nas regras")
            }
        }
        val order = indexed.indices.sortedByDescending { scores[it] }
        val best = order.first()
        val second = order.getOrNull(1)
        if (scores[best] <= 0) {
            return RuleVerdict.Ambiguous(options, "verbo de risco sem teste correspondente no pacote")
        }
        val margin = scores[best] - (second?.let { scores[it] } ?: 0)
        if (margin >= MARGIN) {
            val why = hits.joinToString { it.name.lowercase() }.ifEmpty { "nome do teste citado" }
            return RuleVerdict.Test(indexed[best].option, why)
        }
        val close = order.filter { scores[it] >= scores[best] - 1 && scores[it] > 0 }.take(4).map { indexed[it].option }
        return RuleVerdict.Ambiguous(close, "testes empatados: " + close.joinToString { it.id })
    }

    /**
     * Mesmo formato do [IntentClassifier.asCheckFor] (alimenta o `checkFor` do [PlayController]). [fallback] resolve o
     * caso ambíguo; a 3.3.2 liga aqui a chamada de LLM. Padrão: sem teste, para não inventar mecânica.
     */
    fun asCheckFor(
        fallback: (text: String, candidates: List<CheckOption>) -> Intent = { _, _ -> Intent.NoCheck },
        onUnavailable: (String) -> Unit = {},
    ): (String) -> dev.rpgsolo.engine.CheckSpec? =
        { text ->
            val intent =
                when (val v = classify(text)) {
                    is RuleVerdict.Local, RuleVerdict.NoCheck -> Intent.NoCheck
                    is RuleVerdict.Test -> Intent.Test(v.option)
                    is RuleVerdict.Ambiguous -> fallback(text, v.candidates)
                }
            when (intent) {
                is Intent.Test -> intent.option.spec
                Intent.NoCheck -> null
                is Intent.Unavailable -> {
                    onUnavailable(intent.reason)
                    null
                }
            }
        }

    /** Conceito de risco: padrão no texto normalizado (sem acentos) e chaves que o ligam a opções do pacote. */
    internal enum class Concept(pattern: String, val optionKeys: List<String>) {
        ATTACK(
            "ataq\\w*|atac\\w*|golpe\\w*|soc(?:o|ar)|chut\\w*|dispar\\w*|atir\\w*|invist\\w*|mat(?:o|ar)|lut(?:o|ar|a)|firo|ferir|estoc\\w*|esfaque\\w*|decap\\w*|arremess\\w*",
            listOf("ataq", "atac", "combat", "luta", "golpe"),
        ),
        STRENGTH(
            "empurr\\w*|arromb\\w*|derrub\\w*|quebr\\w*|forc(?:o|ar|a)\\w*|arrast\\w*|pux(?:o|ar)|ergu\\w*|ergo",
            listOf("forca", "poder", "vigor", "atletis"),
        ),
        DEXTERITY(
            "pul(?:o|ar|a|am)|salt\\w*|escal\\w*|equilibr\\w*|furt\\w*|roub\\w*|esgueir\\w*|sorrate\\w*|desarm\\w*|fechadura|ganzua|escond\\w*",
            listOf("destre", "furtiv", "agil", "acrobac"),
        ),
        DODGE("esquiv\\w*|desvi\\w*|me abaix\\w*|mergulh\\w*", listOf("esquiv", "desvi")),
        RESIST("resist\\w*|aguent\\w*|suport\\w*|engol\\w*", listOf("resist", "vigor", "fortitude")),
        INTELLECT(
            "investig\\w*|decifr\\w*|analis\\w*|deduz\\w*|estud\\w*|lembr\\w*|memoriz\\w*|traduz\\w*|examin\\w*|inspecion\\w*|revist\\w*|vasculh\\w*",
            listOf("intelig", "investig", "conhec", "arcan", "percep"),
        ),
        LUCK("sort(?:e|ear)|apost\\w*|cara ou coroa|jogo os dados|arrisco", listOf("sorte", "destino", "acaso")),
        SOCIAL(
            "persuad\\w*|convenc\\w*|intimid\\w*|blef\\w*|engan\\w*|seduz\\w*|barganh\\w*|negoci\\w*",
            listOf("persuas", "carisma", "social", "labia", "presen", "interpess"),
        ),
        ;

        private val regex = Regex("(?<![a-z0-9])(?:$pattern)(?![a-z0-9])")

        /** Há ocorrência que não venha logo depois de "não"/"nunca"/"sem" (negação de uma palavra). */
        fun matchesNonNegated(n: String): Boolean =
            regex.findAll(n).any { m ->
                val before = n.substring(0, m.range.first).trimEnd().split(' ').lastOrNull().orEmpty()
                before !in NEGATIONS
            }
    }

    companion object {
        /** Vantagem mínima do melhor teste sobre o segundo para decidir sem o modelo. */
        const val MARGIN = 2

        private val STOP = setOf("teste", "testes", "de", "da", "do", "para", "com", "uso", "usa")
        private val NEGATIONS = setOf("nao", "nunca", "jamais", "sem")
        private val QUOTES = setOf('"', '“', '«', '—', '–')
        private val CALM =
            Regex(
                "(?<![a-z0-9])(?:falo|digo|pergunto|converso|cumprimento|saudo|agradeco|respondo|ando|caminho|vou|sigo|entro|sento|observo|olho|espero|aguardo|conversar|falar|perguntar|cumprimentar)(?![a-z0-9])",
            )
    }
}
