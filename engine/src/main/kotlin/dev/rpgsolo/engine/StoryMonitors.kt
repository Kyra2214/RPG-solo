package dev.rpgsolo.engine

import kotlin.random.Random

/**
 * Monitores de autoria/validação do banco de histórias (ver docs/FORMATO_BANCO_HISTORIAS.md).
 *
 * São agentes de autoria, não de runtime: leem a história (e o banco de secundárias do mundo)
 * já parseados e devolvem problemas legíveis em português. Lista vazia = íntegro.
 * Zero API/rede por construção: nenhum monitor tem provedor, cliente ou acesso a disco.
 *
 * Correção de desenho (Alexandre, 2026-12-15): secundária pertence ao MUNDO (Mythralis),
 * não à campanha. A campanha só autora a principal e referencia o banco via gatilho
 * `secundaria:<id>`. Secundária embutida na história ([Story.sideQuests], linha deprecada)
 * é acusada pelo validador; no simulador ela nasce em cena-gatilho ao chegar a um lugar
 * (nada de quadro/lista — segundo refino de Alexandre, 2026-12-15).
 *
 * Convenções assumidas onde o contrato é omisso (documentadas para o coordenador conferir
 * contra a frente de motor):
 * - Cena inicial = a mesma regra do StoryEngine.firstScene: menor número de capítulo,
 *   depois menor `order`, depois id.
 * - Negação `!` aceita nos termos de presença (flag/item/mapa/escolha/secundaria/evento);
 *   recusada em igualdade/comparação (raca=, nivel>=, reputacao...), onde o contrato não a prevê.
 * - Final cuja condição vale encerra a campanha mesmo se a cena também tiver escolhas.
 */

// ---------------------------------------------------------------------------
// Curva de nível
// ---------------------------------------------------------------------------

/**
 * Curva real do pacote (limiares 10/25/45/70/100, fator 5; nível 30 = 2.320 XP),
 * a mesma de [EngineConfig.levelFor]/[EngineConfig.levelCost] com
 * `levelThresholds = [10, 25, 45, 70, 100]` e `levelCostFactor = 5`.
 * Replicada aqui (e não chamada de StoryEngine.level) porque StoryEngine ainda não
 * existia quando esta frente foi escrita; se o coordenador preferir, trocar por
 * StoryEngine.level/EngineConfig é mecânico — os números são os mesmos e há teste
 * travando 2.320 XP = nível 30.
 */
internal object StoryLevelCurve {
    private val thresholds = listOf(10, 25, 45, 70, 100)
    private const val FACTOR = 5

    fun levelFor(xp: Int): Int {
        var level = 1 + thresholds.count { xp >= it }
        if (level == thresholds.size + 1) {
            var total = thresholds.last().toLong()
            while (true) {
                total += FACTOR.toLong() * (level + 1)
                if (xp < total) break
                level++
            }
        }
        return level
    }

    /** XP total mínimo para estar no [level] (nível 1 = 0; nível 30 = 2.320). */
    fun xpForLevel(level: Int): Int {
        if (level <= 1) return 0
        if (level - 2 < thresholds.size) return thresholds[level - 2]
        var total = thresholds.last()
        for (l in thresholds.size + 1 until level) total += FACTOR * (l + 1)
        return total
    }

    /** XP para sair do [level] para o seguinte = teto de XP por missão (maxQuestXp). */
    fun levelCost(level: Int): Int {
        val l = level.coerceAtLeast(1)
        val i = l - 1
        return if (i < thresholds.size) {
            thresholds[i] - if (i == 0) 0 else thresholds[i - 1]
        } else {
            FACTOR * (l + 1)
        }
    }
}

// ---------------------------------------------------------------------------
// DSL de condições/efeitos (parse compartilhado pelos três monitores)
// ---------------------------------------------------------------------------

internal enum class CondKind {
    RACA, CLASSE, PROFISSAO, REINO, ALINHAMENTO, NIVEL_MIN, NIVEL_MAX,
    FLAG, ITEM, MAPA, REPUTACAO_MIN, REPUTACAO_MAX, ESCOLHA, SECUNDARIA, EVENTO,
}

internal data class CondTerm(
    val kind: CondKind,
    val value: String = "",
    val number: Int = 0,
    val negated: Boolean = false,
)

internal enum class EffKind { XP, OURO, ITEM, FLAG, REPUTACAO, MAPA, CONHECIMENTO }

internal data class EffTerm(val kind: EffKind, val value: String = "", val number: Int = 0)

internal object StoryDsl {
    private val idRegex = Regex("""[^\s;|=!<>]+""")
    private val nivelRegex = Regex("""nivel(>=|<=)(\d+)""")
    private val reputacaoCondRegex = Regex("""reputacao:([^\s;|=!<>]+)(>=|<=)(-?\d+)""")
    private val reputacaoEffRegex = Regex("""reputacao:([^\s;:=]+):([+-]\d+)""")

    private val equalityKinds = mapOf(
        "raca" to CondKind.RACA, "classe" to CondKind.CLASSE,
        "profissao" to CondKind.PROFISSAO, "reino" to CondKind.REINO,
        "alinhamento" to CondKind.ALINHAMENTO,
    )
    private val presenceKinds = mapOf(
        "flag" to CondKind.FLAG, "item" to CondKind.ITEM, "mapa" to CondKind.MAPA,
        "escolha" to CondKind.ESCOLHA, "secundaria" to CondKind.SECUNDARIA,
        "evento" to CondKind.EVENTO,
    )

    /** Devolve (termos válidos, erros legíveis). Condição vazia = sempre verdadeira. */
    fun parseCondition(raw: String): Pair<List<CondTerm>, List<String>> {
        if (raw.isBlank()) return emptyList<CondTerm>() to emptyList()
        val terms = mutableListOf<CondTerm>()
        val errors = mutableListOf<String>()
        for (piece in raw.split(';')) {
            val term = piece.trim()
            if (term.isEmpty()) {
                errors += "termo vazio em condição '$raw' (';' sobrando?)"
                continue
            }
            val negated = term.startsWith('!')
            val body = if (negated) term.drop(1) else term
            val nivel = nivelRegex.matchEntire(body)
            val reputacao = reputacaoCondRegex.matchEntire(body)
            val equality = equalityKinds.entries.firstOrNull { body.startsWith(it.key + "=") }
            val presence = presenceKinds.entries.firstOrNull { body.startsWith(it.key + ":") }
            when {
                nivel != null -> {
                    if (negated) errors += "negação não vale em '$term' (use o comparador oposto)"
                    else terms += CondTerm(
                        if (nivel.groupValues[1] == ">=") CondKind.NIVEL_MIN else CondKind.NIVEL_MAX,
                        number = nivel.groupValues[2].toInt(),
                    )
                }
                reputacao != null -> {
                    if (negated) errors += "negação não vale em '$term' (use o comparador oposto)"
                    else terms += CondTerm(
                        if (reputacao.groupValues[2] == ">=") CondKind.REPUTACAO_MIN else CondKind.REPUTACAO_MAX,
                        value = reputacao.groupValues[1],
                        number = reputacao.groupValues[3].toInt(),
                    )
                }
                equality != null -> {
                    val value = body.substringAfter('=')
                    when {
                        negated -> errors += "negação não vale em '$term'"
                        !idRegex.matches(value) -> errors += "valor inválido em '$term'"
                        else -> terms += CondTerm(equality.value, value = value)
                    }
                }
                presence != null -> {
                    val value = body.substringAfter(':')
                    if (!idRegex.matches(value)) errors += "valor inválido em '$term'"
                    else terms += CondTerm(presence.value, value = value, negated = negated)
                }
                body.startsWith("nivel") ->
                    errors += "sintaxe inválida em '$term' (esperado nivel>=<n> ou nivel<=<n>)"
                body.startsWith("reputacao") ->
                    errors += "sintaxe inválida em '$term' (esperado reputacao:<faccao>>=<n> ou <=<n>)"
                else -> errors += "tipo de condição desconhecido ou sintaxe inválida: '$term'"
            }
        }
        return terms to errors
    }

    /** Devolve (efeitos válidos, erros legíveis). Efeitos vazios = nada acontece. */
    fun parseEffects(raw: String): Pair<List<EffTerm>, List<String>> {
        if (raw.isBlank()) return emptyList<EffTerm>() to emptyList()
        val terms = mutableListOf<EffTerm>()
        val errors = mutableListOf<String>()
        for (piece in raw.split(';')) {
            val term = piece.trim()
            if (term.isEmpty()) {
                errors += "termo vazio em efeitos '$raw' (';' sobrando?)"
                continue
            }
            val reputacao = reputacaoEffRegex.matchEntire(term)
            when {
                reputacao != null -> terms += EffTerm(
                    EffKind.REPUTACAO,
                    value = reputacao.groupValues[1],
                    number = reputacao.groupValues[2].toInt(),
                )
                term.startsWith("xp=") -> {
                    val n = term.substringAfter('=').toIntOrNull()
                    if (n == null || n < 0) errors += "xp inválido em '$term' (esperado xp=<n> com n >= 0)"
                    else terms += EffTerm(EffKind.XP, number = n)
                }
                term.startsWith("ouro=") -> {
                    // Ouro negativo é pagamento legítimo (comprar mapa, suborno...).
                    val n = term.substringAfter('=').toIntOrNull()
                    if (n == null) errors += "ouro inválido em '$term' (esperado ouro=<n>)"
                    else terms += EffTerm(EffKind.OURO, number = n)
                }
                term.startsWith("item=") -> addIdEffect(term, EffKind.ITEM, terms, errors)
                term.startsWith("mapa=") -> addIdEffect(term, EffKind.MAPA, terms, errors)
                term.startsWith("conhecimento=") -> addIdEffect(term, EffKind.CONHECIMENTO, terms, errors)
                term.startsWith("flag:") -> {
                    val value = term.substringAfter(':')
                    if (!idRegex.matches(value)) errors += "flag inválida em '$term'"
                    else terms += EffTerm(EffKind.FLAG, value = value)
                }
                term.substringBefore('=').substringBefore(':') in
                    setOf("pericia", "habilidade", "ponto-pericia", "ponto_habilidade", "skill") ->
                    errors += "efeito '$term' concede perícia/habilidade fora da regra: ponto de " +
                        "perícia só vem da prova nos múltiplos de 5 (AdvanceSkillByTrial), " +
                        "ponto de habilidade só ao subir de nível — quest não concede nenhum dos dois"
                term.startsWith("reputacao") ->
                    errors += "sintaxe inválida em '$term' (esperado reputacao:<faccao>:<+n|-n>)"
                else -> errors += "tipo de efeito desconhecido ou sintaxe inválida: '$term'"
            }
        }
        return terms to errors
    }

    private fun addIdEffect(
        term: String,
        kind: EffKind,
        terms: MutableList<EffTerm>,
        errors: MutableList<String>,
    ) {
        val value = term.substringAfter('=')
        if (!idRegex.matches(value)) errors += "valor inválido em '$term'"
        else terms += EffTerm(kind, value = value)
    }
}

/** O que a história + banco do mundo concedem no total (para impossibilidade estrutural). */
internal class StoryGrants(effectStrings: List<String>) {
    val flags = mutableSetOf<String>()
    val items = mutableSetOf<String>()
    val maps = mutableSetOf<String>()
    val reputationPositive = mutableMapOf<String, Int>()
    var xpTotal = 0
        private set

    init {
        for (raw in effectStrings) {
            for (eff in StoryDsl.parseEffects(raw).first) {
                when (eff.kind) {
                    EffKind.FLAG -> flags += eff.value
                    EffKind.ITEM -> items += eff.value
                    EffKind.MAPA -> maps += eff.value
                    EffKind.REPUTACAO ->
                        if (eff.number > 0) {
                            reputationPositive[eff.value] =
                                (reputationPositive[eff.value] ?: 0) + eff.number
                        }
                    EffKind.XP -> xpTotal += eff.number
                    else -> Unit
                }
            }
        }
    }
}

internal fun storyStartScene(story: Story): StoryScene? {
    val chapterNumber = story.chapters.associate { it.id to it.number }
    return story.scenes.minWithOrNull(
        compareBy<StoryScene>({ chapterNumber[it.chapterId] ?: Int.MAX_VALUE }, { it.order }, { it.id }),
    )
}

/**
 * Motivos pelos quais uma condição NUNCA pode valer, olhando só a estrutura
 * (o que algum efeito concede, ids que existem, contradições internas).
 * Não julga raça/classe/profissão/reino/alinhamento (dependem do personagem sorteado)
 * nem evento vivo (estado do mundo pode ativar).
 */
internal fun impossibleReasons(
    terms: List<CondTerm>,
    story: Story,
    grants: StoryGrants,
    knownSideQuestIds: Set<String>?,
    maxLevelPossible: Int,
): List<String> {
    val reasons = mutableListOf<String>()
    val choiceIds = story.choices.mapTo(mutableSetOf()) { it.id }
    val embeddedSideQuestIds = story.sideQuests.mapTo(mutableSetOf()) { it.id }
    for (term in terms) {
        if (term.negated) continue
        when (term.kind) {
            CondKind.FLAG ->
                if (term.value !in grants.flags) {
                    reasons += "flag '${term.value}' nunca é concedida por nenhum efeito"
                }
            CondKind.ITEM ->
                if (term.value !in grants.items) {
                    reasons += "item '${term.value}' nunca é concedido por nenhum efeito"
                }
            CondKind.MAPA ->
                if (term.value !in grants.maps) {
                    reasons += "mapa '${term.value}' nunca é concedido por nenhum efeito mapa="
                }
            CondKind.ESCOLHA ->
                if (term.value !in choiceIds) {
                    reasons += "escolha '${term.value}' não existe na história"
                }
            CondKind.SECUNDARIA ->
                if (knownSideQuestIds != null &&
                    term.value !in knownSideQuestIds &&
                    term.value !in embeddedSideQuestIds
                ) {
                    reasons += "secundária '${term.value}' não existe no banco do mundo"
                }
            CondKind.REPUTACAO_MIN -> {
                val attainable = grants.reputationPositive[term.value] ?: 0
                if (term.number > attainable) {
                    reasons += "reputação ${term.number} com '${term.value}' inalcançável " +
                        "(efeitos concedem no máximo +$attainable)"
                }
            }
            CondKind.NIVEL_MIN ->
                if (term.number > maxLevelPossible) {
                    reasons += "nível ${term.number} inalcançável " +
                        "(XP total da história leva no máximo ao nível $maxLevelPossible)"
                }
            else -> Unit
        }
    }
    // Contradições internas da própria condição.
    val equalityKinds = listOf(
        CondKind.RACA, CondKind.CLASSE, CondKind.PROFISSAO, CondKind.REINO, CondKind.ALINHAMENTO,
    )
    for (kind in equalityKinds) {
        val values = terms.filter { it.kind == kind }.map { it.value }.distinct()
        if (values.size > 1) reasons += "condição contraditória: ${kind.name.lowercase()} exigido como $values"
    }
    val nivelMin = terms.filter { it.kind == CondKind.NIVEL_MIN }.maxOfOrNull { it.number }
    val nivelMax = terms.filter { it.kind == CondKind.NIVEL_MAX }.minOfOrNull { it.number }
    if (nivelMin != null && nivelMax != null && nivelMin > nivelMax) {
        reasons += "condição contraditória: nivel>=$nivelMin e nivel<=$nivelMax"
    }
    val presenceKinds = listOf(
        CondKind.FLAG, CondKind.ITEM, CondKind.MAPA,
        CondKind.ESCOLHA, CondKind.SECUNDARIA, CondKind.EVENTO,
    )
    for (kind in presenceKinds) {
        val positive = terms.filter { it.kind == kind && !it.negated }.mapTo(mutableSetOf()) { it.value }
        val negative = terms.filter { it.kind == kind && it.negated }.mapTo(mutableSetOf()) { it.value }
        for (value in positive intersect negative) {
            reasons += "condição contraditória: exige e proíbe ${kind.name.lowercase()} '$value'"
        }
    }
    return reasons
}

// ---------------------------------------------------------------------------
// Validador de grafo (+ banco de secundárias do mundo)
// ---------------------------------------------------------------------------

object StoryGraphValidator {

    private val sceneKinds = setOf(
        "narrativa", "dialogo", "exploracao", "combate", "descanso", "viagem", "mapa",
    )

    /**
     * Valida a campanha principal. [knownSideQuestIds] = ids do banco do mundo, para
     * acusar gatilho `secundaria:<id>` apontando para o vazio (null = não conferir,
     * porque o banco não foi passado). [worldSideQuests] = o banco em si, para a
     * análise de impossibilidade contar o que uma secundária do mundo concede
     * (flag/item/mapa/reputação/XP) — sem ele, uma flag que só o mundo concede
     * pode ser acusada por engano; passe o banco quando tiver.
     */
    fun validate(
        story: Story,
        knownSideQuestIds: Set<String>? = null,
        worldSideQuests: List<WorldSideQuest> = emptyList(),
    ): List<String> {
        val problems = mutableListOf<String>()
        val sceneById = story.scenes.associateBy { it.id }
        val chapterById = story.chapters.associateBy { it.id }
        val actById = story.acts.associateBy { it.id }

        // --- estrutura básica -------------------------------------------------
        if (story.levelMin > story.levelMax) {
            problems += "[estrutura] história '${story.id}': nivel_min ${story.levelMin} > nivel_max ${story.levelMax}"
        }
        fun duplicates(name: String, ids: List<String>) {
            ids.groupBy { it }.filterValues { it.size > 1 }.keys.sorted().forEach {
                problems += "[estrutura] $name com id duplicado: '$it'"
            }
        }
        duplicates("ato", story.acts.map { it.id })
        duplicates("capítulo", story.chapters.map { it.id })
        duplicates("cena", story.scenes.map { it.id })
        duplicates("escolha", story.choices.map { it.id })
        duplicates("final", story.endings.map { it.id })
        duplicates("npc_novo", story.newNpcs.map { it.id })
        duplicates("local_novo", story.newPlaces.map { it.id })

        for (act in story.acts) {
            if (act.levelMin > act.levelMax) {
                problems += "[estrutura] ato '${act.id}': nivel_min ${act.levelMin} > nivel_max ${act.levelMax}"
            }
            if (story.chapters.none { it.actId == act.id }) {
                problems += "[estrutura] ato '${act.id}' (nº ${act.number}) sem nenhum capítulo"
            }
        }
        for (chapter in story.chapters) {
            val act = actById[chapter.actId]
            if (act == null) {
                problems += "[estrutura] capítulo '${chapter.id}' referencia ato inexistente '${chapter.actId}'"
            } else if (chapter.targetLevel !in act.levelMin..act.levelMax) {
                problems += "[estrutura] capítulo '${chapter.id}': nível-alvo ${chapter.targetLevel} " +
                    "fora da faixa do ato '${act.id}' (${act.levelMin}–${act.levelMax})"
            }
            if (story.scenes.none { it.chapterId == chapter.id }) {
                problems += "[estrutura] capítulo '${chapter.id}' sem nenhuma cena"
            }
        }
        for (scene in story.scenes) {
            if (scene.chapterId !in chapterById) {
                problems += "[estrutura] cena '${scene.id}' referencia capítulo inexistente '${scene.chapterId}'"
            }
            if (scene.kind !in sceneKinds) {
                problems += "[estrutura] cena '${scene.id}': tipo desconhecido '${scene.kind}' " +
                    "(válidos: ${sceneKinds.sorted().joinToString(", ")})"
            }
        }
        for (variant in story.variants) {
            if (variant.sceneId !in sceneById) {
                problems += "[estrutura] variante referencia cena inexistente '${variant.sceneId}'"
            }
        }
        for (ending in story.endings) {
            if (ending.sceneId !in sceneById) {
                problems += "[estrutura] final '${ending.id}' referencia cena inexistente '${ending.sceneId}'"
            }
        }
        if (story.endings.size < 3) {
            problems += "[finais] história com ${story.endings.size} final(is); história longa exige pelo menos 3"
        }
        // Secundária é do mundo: embutida na campanha é desenho deprecado.
        for (sideQuest in story.sideQuests) {
            problems += "[deprecado] secundária '${sideQuest.id}' embutida na campanha; " +
                "secundária pertence ao banco do mundo (secundarias.txt) — a campanha só referencia via gatilho"
        }

        // --- condições/efeitos: sintaxe + impossibilidade estrutural ----------
        val grants = StoryGrants(
            story.choices.map { it.effects } +
                story.sideQuests.map { it.effects } +
                worldSideQuests.map { it.effects },
        )
        // Secundária repetível com XP quebra o teto de XP total (farm): sem teto de nível.
        val repeatableXp = worldSideQuests.any { quest ->
            quest.repeatable.trim().lowercase() !in setOf("nao", "não") &&
                StoryDsl.parseEffects(quest.effects).first.any { it.kind == EffKind.XP && it.number > 0 }
        }
        val maxLevelPossible = if (repeatableXp) {
            Int.MAX_VALUE
        } else {
            StoryLevelCurve.levelFor(StoryLevelCurve.xpForLevel(story.levelMin) + grants.xpTotal)
        }

        fun checkCondition(owner: String, raw: String): List<CondTerm> {
            val (terms, errors) = StoryDsl.parseCondition(raw)
            errors.forEach { problems += "[condição] $owner: $it" }
            if (errors.isEmpty()) {
                impossibleReasons(terms, story, grants, knownSideQuestIds, maxLevelPossible)
                    .forEach { problems += "[condição impossível] $owner: $it" }
            }
            return terms
        }
        fun checkEffects(owner: String, raw: String): List<EffTerm> {
            val (terms, errors) = StoryDsl.parseEffects(raw)
            errors.forEach { problems += "[efeito] $owner: $it" }
            return terms
        }
        fun checkXpCeiling(owner: String, effects: List<EffTerm>, targetLevel: Int) {
            val xp = effects.filter { it.kind == EffKind.XP }.sumOf { it.number }
            val cap = StoryLevelCurve.levelCost(targetLevel)
            if (xp > cap) {
                problems += "[xp] $owner concede $xp XP, acima do teto de um nível no " +
                    "nível-alvo $targetLevel (maxQuestXp = $cap)"
            }
        }

        val choiceConditionFeasible = mutableMapOf<String, Boolean>()
        for (choice in story.choices) {
            if (choice.sceneId !in sceneById) {
                problems += "[grafo] escolha '${choice.id}' parte de cena inexistente '${choice.sceneId}'"
            }
            if (choice.nextSceneId !in sceneById) {
                problems += "[grafo] escolha '${choice.id}' aponta para cena inexistente '${choice.nextSceneId}'"
            }
            val terms = checkCondition("escolha '${choice.id}'", choice.condition)
            val (_, condErrors) = StoryDsl.parseCondition(choice.condition)
            choiceConditionFeasible[choice.id] = condErrors.isEmpty() &&
                impossibleReasons(terms, story, grants, knownSideQuestIds, maxLevelPossible).isEmpty()
            val effects = checkEffects("escolha '${choice.id}'", choice.effects)
            sceneById[choice.sceneId]?.let { scene ->
                chapterById[scene.chapterId]?.let { chapter ->
                    checkXpCeiling("escolha '${choice.id}'", effects, chapter.targetLevel)
                }
            }
        }
        for (sideQuest in story.sideQuests) {
            checkCondition("secundária embutida '${sideQuest.id}'", sideQuest.condition)
            val effects = checkEffects("secundária embutida '${sideQuest.id}'", sideQuest.effects)
            chapterById[sideQuest.chapterId]?.let { chapter ->
                checkXpCeiling("secundária embutida '${sideQuest.id}'", effects, chapter.targetLevel)
            }
        }
        for (variant in story.variants) {
            checkCondition("variante da cena '${variant.sceneId}'", variant.condition)
        }
        for (ending in story.endings) {
            checkCondition("final '${ending.id}'", ending.condition)
        }

        // --- grafo -------------------------------------------------------------
        val start = storyStartScene(story)
        if (start == null) {
            problems += "[grafo] história sem cena inicial (nenhuma cena)"
            return problems.distinct()
        }
        val outgoing = story.choices
            .filter { it.sceneId in sceneById && it.nextSceneId in sceneById }
            .groupBy { it.sceneId }
        val endingSceneIds = story.endings.mapTo(mutableSetOf()) { it.sceneId }

        fun reachable(feasibleOnly: Boolean): Set<String> {
            val seen = mutableSetOf(start.id)
            val queue = ArrayDeque(listOf(start.id))
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                for (choice in outgoing[current].orEmpty()) {
                    if (feasibleOnly && choiceConditionFeasible[choice.id] != true) continue
                    if (seen.add(choice.nextSceneId)) queue.addLast(choice.nextSceneId)
                }
            }
            return seen
        }
        val reachableIgnoring = reachable(feasibleOnly = false)
        val reachableFeasible = reachable(feasibleOnly = true)

        for (scene in story.scenes.sortedBy { it.id }) {
            when {
                scene.id !in reachableIgnoring ->
                    problems += "[grafo] cena '${scene.id}' inalcançável a partir da cena inicial '${start.id}'"
                scene.id !in reachableFeasible ->
                    problems += "[grafo] cena '${scene.id}' só é alcançável por condição " +
                        "estruturalmente impossível (ver [condição impossível])"
            }
        }

        // Cenas que conseguem chegar a algum final (grafo reverso a partir dos finais).
        val incoming = story.choices
            .filter { it.sceneId in sceneById && it.nextSceneId in sceneById }
            .groupBy { it.nextSceneId }
        val canReachEnding = endingSceneIds.filter { it in sceneById }.toMutableSet()
        val queue = ArrayDeque(canReachEnding)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (choice in incoming[current].orEmpty()) {
                if (canReachEnding.add(choice.sceneId)) queue.addLast(choice.sceneId)
            }
        }
        for (scene in story.scenes.sortedBy { it.id }) {
            if (scene.id !in reachableIgnoring) continue
            val hasExit = outgoing[scene.id].orEmpty().isNotEmpty()
            val hasEnding = scene.id in endingSceneIds
            when {
                !hasExit && !hasEnding ->
                    problems += "[grafo] cena '${scene.id}' sem saída e sem final (beco)"
                hasExit && scene.id !in canReachEnding ->
                    problems += "[grafo] cena '${scene.id}': nenhum caminho leva a um final " +
                        "(ciclo sem saída para final ou beco adiante)"
            }
        }
        return problems.distinct()
    }

    private val worldCategories = setOf(
        "dinheiro", "habilidade", "item", "reputacao", "exploracao", "ajuda", "caca", "oficio",
    )

    private val worldHooks = setOf(
        "nenhum", "ponto-habilidade", "prova-pericia",
        "encontro-aleatorio", "evento-vivo", "principal",
    )

    /**
     * Valida o banco de secundárias do mundo (secundarias.txt já parseado).
     * [knownPlaceIds]/[knownFactionIds] null = não conferir contra os dados reais.
     * Recompensa por faixa: a faixa é o maior `nivel>=` da condição (sem pré-requisito
     * de nível, faixa 1 — se a recompensa é de nível alto, declare o pré-requisito);
     * XP acima de maxQuestXp(faixa) e ouro acima do teto da faixa são acusados.
     * Apresentação (cena-gatilho): arquétipo/lugar_gatilho/fala/história/gancho
     * presentes e válidos; prova-pericia só na faixa de múltiplo de 5; categoria
     * habilidade só com gancho de progressão; efeito que concede perícia é acusado
     * em qualquer DSL (ponto de perícia só via prova, nunca via quest).
     */
    fun validateWorldSideQuests(
        quests: List<WorldSideQuest>,
        knownPlaceIds: Set<String>? = null,
        knownFactionIds: Set<String>? = null,
    ): List<String> {
        val problems = mutableListOf<String>()
        quests.groupBy { it.id }.filterValues { it.size > 1 }.keys.sorted().forEach {
            problems += "[banco do mundo] secundária com id duplicado: '$it'"
        }
        for (quest in quests) {
            val owner = "secundária do mundo '${quest.id}'"
            if (quest.category !in worldCategories) {
                problems += "[banco do mundo] $owner: categoria inválida '${quest.category}' " +
                    "(válidas: ${worldCategories.sorted().joinToString(", ")})"
            }
            if (knownPlaceIds != null && quest.placeId !in knownPlaceIds) {
                problems += "[banco do mundo] $owner: local '${quest.placeId}' não existe nos dados do mundo"
            }
            val (condTerms, condErrors) = StoryDsl.parseCondition(quest.condition)
            condErrors.forEach { problems += "[condição] $owner: $it" }
            val (effTerms, effErrors) = StoryDsl.parseEffects(quest.effects)
            effErrors.forEach { problems += "[efeito] $owner: $it" }
            if (knownFactionIds != null) {
                val factions = condTerms
                    .filter { it.kind == CondKind.REPUTACAO_MIN || it.kind == CondKind.REPUTACAO_MAX }
                    .map { it.value } +
                    effTerms.filter { it.kind == EffKind.REPUTACAO }.map { it.value }
                for (faction in factions.distinct()) {
                    if (faction !in knownFactionIds) {
                        problems += "[banco do mundo] $owner: facção desconhecida '$faction'"
                    }
                }
            }
            val faixa = condTerms.filter { it.kind == CondKind.NIVEL_MIN }
                .maxOfOrNull { it.number } ?: 1
            val xp = effTerms.filter { it.kind == EffKind.XP }.sumOf { it.number }
            val xpCap = StoryLevelCurve.levelCost(faixa)
            if (xp > xpCap) {
                problems += "[xp] $owner concede $xp XP, acima do teto da faixa de nível $faixa " +
                    "(maxQuestXp = $xpCap; declare nivel>= maior se ela é para nível alto)"
            }
            val gold = effTerms.filter { it.kind == EffKind.OURO }.sumOf { it.number }
            val goldCap = StoryConsistencyAudit.goldCapForLevel(faixa)
            if (gold > goldCap) {
                problems += "[ouro] $owner concede $gold de ouro, acima do teto da faixa de " +
                    "nível $faixa ($goldCap)"
            }
            parseRepeatable(quest.repeatable) ?: run {
                problems += "[banco do mundo] $owner: repetibilidade inválida '${quest.repeatable}' " +
                    "(válido: nao, sim ou cooldown:<dias>)"
            }
            val liveEvent = quest.liveEvent.trim()
            if (liveEvent.isNotEmpty()) {
                val eventId = liveEvent.removePrefix("!")
                if (!Regex("""[^\s;|=!<>]+""").matches(eventId)) {
                    problems += "[banco do mundo] $owner: evento_vivo mal formado '${quest.liveEvent}' " +
                        "(esperado vazio, <evento_id> ou !<evento_id>)"
                }
            }

            // --- apresentação: cena-gatilho, nada de quadro -------------------
            // Arquétipo/lugar são vocabulário aberto (o contrato lista exemplos com
            // reticências): confere presença e formato de id, não conjunto fechado.
            val idLike = Regex("""[a-z0-9]+(-[a-z0-9]+)*""")
            if (!idLike.matches(quest.archetype.trim())) {
                problems += "[apresentação] $owner: arquétipo ausente ou inválido " +
                    "'${quest.archetype}' (quem apresenta a cena? ex.: velho-barbado-taverna)"
            }
            if (!idLike.matches(quest.triggerPlace.trim())) {
                problems += "[apresentação] $owner: lugar_gatilho ausente ou inválido " +
                    "'${quest.triggerPlace}' (onde dispara? ex.: taverna, estrada, mato)"
            }
            if (quest.openingLine.isBlank()) {
                problems += "[apresentação] $owner: fala_abertura vazia (o chamado curto da cena)"
            } else if (quest.openingLine.length > 200) {
                problems += "[apresentação] $owner: fala_abertura longa demais " +
                    "(${quest.openingLine.length} chars; é o chamado curto, a história vai em historia_oferta)"
            }
            if (quest.offerStory.isBlank()) {
                problems += "[apresentação] $owner: historia_oferta vazia " +
                    "(o que ele conta ao investigar + oferta clara)"
            }
            val hook = quest.hook.trim()
            if (hook !in worldHooks) {
                problems += "[apresentação] $owner: gancho inválido '$hook' " +
                    "(válidos: ${worldHooks.sorted().joinToString(", ")})"
            }
            // Prova de perícia só existe nos múltiplos de 5 (5,10,15...): a cena
            // dispara na faixa de chegada (4–5, 9–10, ...), nunca fora dela.
            if (hook == "prova-pericia") {
                if (faixa % 5 != 4 && faixa % 5 != 0) {
                    problems += "[progressão] $owner: gancho prova-pericia fora da faixa de " +
                        "múltiplo de 5 (faixa $faixa; prova é nos níveis 5, 10, 15... — " +
                        "declare nivel>=4, 9, 14... ou o próprio múltiplo)"
                }
                val nivelMax = condTerms.filter { it.kind == CondKind.NIVEL_MAX }
                    .minOfOrNull { it.number }
                val nextMultiple = ((faixa + 4) / 5) * 5
                if (nivelMax != null && nivelMax > nextMultiple) {
                    problems += "[progressão] $owner: janela da prova-pericia larga demais " +
                        "(nivel<=$nivelMax passa do múltiplo $nextMultiple)"
                }
            }
            // Recompensa de habilidade amarrada aos ganchos reais de progressão:
            // ponto novo a cada nível ou prova nos múltiplos de 5. Sem gancho,
            // vira atalho de progressão disfarçado de quest comum.
            if (quest.category == "habilidade" && hook !in setOf("ponto-habilidade", "prova-pericia")) {
                problems += "[progressão] $owner: categoria habilidade exige gancho " +
                    "ponto-habilidade ou prova-pericia (veio '$hook')"
            }
            if (hook == "evento-vivo" && quest.liveEvent.isBlank()) {
                problems += "[apresentação] $owner: gancho evento-vivo sem evento_vivo declarado"
            }
        }
        return problems.distinct()
    }

    /**
     * Cobertura da subida 1→[targetLevel] só com o banco do mundo (a principal
     * cobre 1–30; o banco precisa sustentar até 99): para cada personagem e cada
     * nível, tem que existir pelo menos uma secundária cuja faixa/condição de
     * identidade (raça/classe/profissão/reino/alinhamento/nível) e gancho permitam
     * disparar naquele nível; e cada múltiplo de 5 até 95 precisa de prova-pericia
     * na faixa. Termos de estado (flag/item/mapa/reputação/evento/secundária) são
     * tratados como satisfazíveis — isto confere existência de gatilho na faixa,
     * não a travessia (quem prova a travessia é StorySimulator.simulateClimb).
     */
    fun climbCoverageProblems(
        quests: List<WorldSideQuest>,
        characters: List<StoryCharacter>,
        targetLevel: Int = 99,
        perimeterPlaceIds: Set<String>? = null,
    ): List<String> {
        // Sequência 1→99 vive numa cidade e arredores imediatos: cobertura só
        // conta secundária do perímetro (encontro aleatório é do entorno).
        val scoped = if (perimeterPlaceIds == null) {
            quests
        } else {
            quests.filter {
                it.placeId in perimeterPlaceIds || it.hook.trim() == "encontro-aleatorio"
            }
        }
        val problems = mutableListOf<String>()
        fun identityAllows(quest: WorldSideQuest, character: StoryCharacter, level: Int): Boolean {
            val (terms, errors) = StoryDsl.parseCondition(quest.condition)
            if (errors.isNotEmpty()) return false
            val hook = quest.hook.trim()
            if (hook == "prova-pericia" && level % 5 != 4 && level % 5 != 0) return false
            if (hook == "ponto-habilidade" && level < 2) return false
            return terms.all { term ->
                val holds = when (term.kind) {
                    CondKind.RACA -> character.race == term.value
                    CondKind.CLASSE -> character.clazz == term.value
                    CondKind.PROFISSAO -> character.profession == term.value
                    CondKind.REINO -> character.homeKingdom == term.value
                    CondKind.ALINHAMENTO -> character.alignment == term.value
                    CondKind.NIVEL_MIN -> level >= term.number
                    CondKind.NIVEL_MAX -> level <= term.number
                    else -> true // estado/evento: satisfazível em princípio
                }
                holds != term.negated
            }
        }
        for (character in characters) {
            val uncovered = (1 until targetLevel).filter { level ->
                scoped.none { identityAllows(it, character, level) }
            }
            if (uncovered.isNotEmpty()) {
                problems += "[subida] ${character.clazz}/${character.race}: sem gatilho de " +
                    "secundária nos níveis ${uncovered.joinToString(", ")} " +
                    "(banco não sustenta a subida até $targetLevel para essa classe)"
            }
        }
        for (multiple in 5..95 step 5) {
            val hasTrial = scoped.any { quest ->
                quest.hook.trim() == "prova-pericia" &&
                    characters.any { identityAllows(quest, it, multiple - 1) || identityAllows(quest, it, multiple) }
            }
            if (!hasTrial) {
                problems += "[subida] sem prova-pericia na faixa do nível $multiple " +
                    "(prova a cada 5 até 95)"
            }
        }
        return problems.distinct()
    }

    /** nao/não = uma vez; sim = repetível; cooldown:<dias> com dias > 0. Null = inválido. */
    internal fun parseRepeatable(raw: String): Repeatable? {
        val value = raw.trim().lowercase()
        return when {
            value == "nao" || value == "não" -> Repeatable.Once
            value == "sim" -> Repeatable.Always
            value.startsWith("cooldown:") -> {
                val days = value.substringAfter(':').toIntOrNull()
                if (days != null && days > 0) Repeatable.Cooldown(days) else null
            }
            else -> null
        }
    }

    internal sealed interface Repeatable {
        data object Once : Repeatable
        data object Always : Repeatable
        data class Cooldown(val days: Int) : Repeatable
    }
}

// ---------------------------------------------------------------------------
// Simulador
// ---------------------------------------------------------------------------

/**
 * Resultado de uma travessia simulada. [apiCalls] é 0 por construção: o simulador
 * não tem provedor nenhum — é só grafo + DSL + semente. Se a travessia trava,
 * [stuck] = true com a cena e o motivo: isso é achado de autoria, não exceção.
 *
 * Frequência anti-spam: [triggersPerChapter] conta cenas-gatilho disparadas por
 * capítulo visitado; [averageTriggersPerChapter] e [maxTriggersInChapter] resumem.
 * O teto por capítulo é imposto pelo simulador ([StorySimulator.MAX_TRIGGER_SCENES_PER_CHAPTER]),
 * então max <= teto por construção — o que a simulação prova é a média real com o
 * banco dado (banco grande não vira spam porque só uma cena dispara por chegada).
 */
data class StorySimulationResult(
    val endingId: String?,
    val finalLevel: Int,
    val xp: Int,
    val gold: Int,
    val chaptersVisited: List<String>,
    val scenesVisited: List<String>,
    val choicesMade: List<String>,
    /** Secundárias do mundo concluídas ao menos uma vez, em ordem de primeira conclusão. */
    val sideQuestsDone: List<String>,
    /** id -> vezes concluída (repetível/cooldown podem passar de 1). */
    val sideQuestCompletions: Map<String, Int>,
    /** XP/ouro vindos só das secundárias do mundo (o resto veio da principal). */
    val worldSideQuestXp: Int,
    val worldSideQuestGold: Int,
    /** Eventos vivos sorteados ativos em algum capítulo da travessia. */
    val liveEventsSeen: List<String>,
    /** Cenas-gatilho de secundária: disparadas e o destino de cada uma. */
    val triggerScenesFired: Int = 0,
    val triggerScenesAccepted: Int = 0,
    val triggerScenesRefused: Int = 0,
    val triggerScenesPostponed: Int = 0,
    /** Dessas, quantas eram encontro aleatório (gancho encontro-aleatorio). */
    val randomEncountersFired: Int = 0,
    val triggersPerChapter: Map<String, Int> = emptyMap(),
    /** Improvisação do mini-LLM local nas cenas-gatilho: aceitas x rejeitadas (fallback texto-base). */
    val improvisedScenesAccepted: Int = 0,
    val improvisedScenesRejected: Int = 0,
    /** Texto apresentado de cada cena-gatilho disparada (improvisado válido ou texto-base). */
    val triggerSceneTexts: List<String> = emptyList(),
    /** Maior cartão de cena renderizado na travessia, em caracteres (meta ≤ ~600 além do system Lite). */
    val maxSceneCardChars: Int = 0,
    val averageTriggersPerChapter: Double = 0.0,
    val maxTriggersInChapter: Int = 0,
    val apiCalls: Int = 0,
    val stuck: Boolean = false,
    val stuckSceneId: String? = null,
    val stuckReason: String? = null,
    val steps: Int = 0,
)

object StorySimulator {

    /** Teto anti-spam: cenas-gatilho de secundária por capítulo (calibrar aqui). */
    const val MAX_TRIGGER_SCENES_PER_CHAPTER = 2

    /** Encontro aleatório é tempero: probabilidade de ele estar elegível numa chegada. */
    const val RANDOM_ENCOUNTER_CHANCE = 0.35

    /**
     * Atravessa a história do início a um final, escolhendo entre as escolhas
     * disponíveis com [Random] de [seed] (determinístico por semente). A principal
     * segue o fluxo dela; as secundárias do mundo entram engatilhadas dentro dele:
     *
     * Nada de quadro: ao CHEGAR a um lugar novo (placeId da cena muda) ou entrar
     * num capítulo novo, no máximo UMA cena-gatilho dispara — sorteio por semente
     * entre as elegíveis naquele lugar (placeId da secundária = lugar atual;
     * encontro-aleatorio é exceção e pode disparar em qualquer lugar, com
     * probabilidade [RANDOM_ENCOUNTER_CHANCE] por chegada), respeitando condição,
     * evento vivo, repetibilidade, recusadas (não redisparam) e o teto de
     * [MAX_TRIGGER_SCENES_PER_CHAPTER] por capítulo. Ganchos de progressão:
     * ponto-habilidade só dispara com nível novo desde a última oferta desse
     * gancho; prova-pericia só na faixa de chegada ao múltiplo de 5 (nível 4–5,
     * 9–10, ...), uma oferta por faixa.
     *
     * Política do personagem diante da cena: aceitar com probabilidade
     * [sideQuestChance]; do restante, metade adia e metade recusa (semente).
     * Aceitar conclui na hora, antes de avançar a principal (simplificação
     * documentada: sem tempo de viagem; é o que exercita o gatilho da principal
     * a partir de secundária concluída — `secundaria:<id>`, flag/item/mapa/
     * reputação concedidos). Adiada pode redisparar numa chegada futura;
     * recusada não redispara nesta travessia. Repetibilidade: nao = uma vez;
     * sim = pode redisparar em chegada futura; cooldown:<dias> = de novo após
     * <dias> chegadas (proxy documentado — o simulador não tem relógio de dias).
     *
     * Eventos vivos: o conjunto referenciado pelo banco/principal (evento_vivo e
     * condição evento:) é sorteado a cada capítulo, cada um ativo com p = 0,3
     * pela mesma semente — a disponibilidade muda entre capítulos como no mundo vivo.
     *
     * Com [improviser] (mini-LLM local; nos testes, mock determinístico), cada
     * cena-gatilho disparada monta o pacote fechado mínimo e sem estado
     * ([ScenePacket] — quem/onde/tom/objetivo, sem histórico), pede a improvisação
     * e valida com [ImprovisationValidator] contra [allPlaceNames] (id -> nome de
     * todos os lugares, para detectar vazamento de área escura). Saída inválida,
     * null ou exceção cai no texto-base autorado. Improvisação NUNCA muda estado:
     * com e sem improvisador, a travessia de mesma semente termina igual e
     * apiCalls continua 0 (improvisador é local ou não existe).
     *
     * XP inicial = limiar do nível mínimo da história (campanha 1→30 começa com 0).
     * Nível final pela curva real (ver [StoryLevelCurve]).
     */
    fun run(
        story: Story,
        character: StoryCharacter,
        seed: Long,
        sideQuestChance: Double = 0.5,
        worldSideQuests: List<WorldSideQuest> = emptyList(),
        maxSteps: Int = 10_000,
        improviser: SceneImproviser? = null,
        allPlaceNames: Map<String, String> = emptyMap(),
    ): StorySimulationResult {
        val rng = Random(seed)
        val sceneById = story.scenes.associateBy { it.id }
        val choicesByScene = story.choices.groupBy { it.sceneId }
        val endingsByScene = story.endings.groupBy { it.sceneId }
        val eventPool = (
            worldSideQuests.map { it.liveEvent.trim().removePrefix("!") }.filter { it.isNotEmpty() } +
                worldSideQuests.flatMap { StoryDsl.parseCondition(it.condition).first }
                    .filter { it.kind == CondKind.EVENTO }.map { it.value } +
                story.choices.flatMap { StoryDsl.parseCondition(it.condition).first }
                    .filter { it.kind == CondKind.EVENTO }.map { it.value }
            ).distinct().sorted()

        val state = SimState(xp = StoryLevelCurve.xpForLevel(story.levelMin))
        val chaptersVisited = mutableListOf<String>()
        val scenesVisited = mutableListOf<String>()
        val choicesMade = mutableListOf<String>()
        val sideQuestsDoneOrder = mutableListOf<String>()
        val completions = mutableMapOf<String, Int>()
        val lastCompletionArrival = mutableMapOf<String, Int>()
        val refused = mutableSetOf<String>()
        val liveEventsSeen = mutableSetOf<String>()
        val triggersPerChapter = mutableMapOf<String, Int>()
        var worldXp = 0
        var worldGold = 0
        var arrivals = 0
        var fired = 0
        var accepted = 0
        var refusedCount = 0
        var postponedCount = 0
        var randomEncounters = 0
        var improvisedAccepted = 0
        var improvisedRejected = 0
        val triggerSceneTexts = mutableListOf<String>()
        var maxSceneCardChars = 0
        var currentChapterId: String? = null
        var currentPlaceId: String? = null
        var lastSkillPointHookLevel = story.levelMin
        val offeredTrialBands = mutableSetOf<Int>()
        var steps = 0

        fun result(
            endingId: String?,
            stuck: Boolean = false,
            stuckSceneId: String? = null,
            stuckReason: String? = null,
        ): StorySimulationResult {
            val perChapter = chaptersVisited.associateWith { triggersPerChapter[it] ?: 0 }
            return StorySimulationResult(
                endingId = endingId,
                finalLevel = StoryLevelCurve.levelFor(state.xp),
                xp = state.xp,
                gold = state.gold,
                chaptersVisited = chaptersVisited.toList(),
                scenesVisited = scenesVisited.toList(),
                choicesMade = choicesMade.toList(),
                sideQuestsDone = sideQuestsDoneOrder.toList(),
                sideQuestCompletions = completions.toMap(),
                worldSideQuestXp = worldXp,
                worldSideQuestGold = worldGold,
                liveEventsSeen = liveEventsSeen.sorted(),
                triggerScenesFired = fired,
                triggerScenesAccepted = accepted,
                triggerScenesRefused = refusedCount,
                triggerScenesPostponed = postponedCount,
                randomEncountersFired = randomEncounters,
                triggersPerChapter = perChapter,
                improvisedScenesAccepted = improvisedAccepted,
                improvisedScenesRejected = improvisedRejected,
                triggerSceneTexts = triggerSceneTexts.toList(),
                maxSceneCardChars = maxSceneCardChars,
                averageTriggersPerChapter =
                    if (perChapter.isEmpty()) 0.0 else perChapter.values.average(),
                maxTriggersInChapter = perChapter.values.maxOrNull() ?: 0,
                apiCalls = 0, // por construção: não há provedor neste objeto
                stuck = stuck,
                stuckSceneId = stuckSceneId,
                stuckReason = stuckReason,
                steps = steps,
            )
        }

        val start = storyStartScene(story)
            ?: return result(null, stuck = true, stuckReason = "história sem cena inicial")
        var scene = start

        while (true) {
            if (steps >= maxSteps) {
                return result(
                    null, stuck = true, stuckSceneId = scene.id,
                    stuckReason = "teto de $maxSteps passos atingido (loop sem chegar a final?)",
                )
            }
            steps++
            scenesVisited += scene.id
            if (scene.chapterId !in chaptersVisited) chaptersVisited += scene.chapterId

            val newChapter = scene.chapterId != currentChapterId
            if (newChapter) {
                currentChapterId = scene.chapterId
                state.liveEvents = eventPool.filter { rng.nextDouble() < 0.3 }.toSet()
                liveEventsSeen += state.liveEvents
            }

            // Chegada a lugar novo (ou capítulo novo): no máximo uma cena-gatilho.
            val arrival = newChapter || scene.placeId != currentPlaceId
            currentPlaceId = scene.placeId
            if (arrival && worldSideQuests.isNotEmpty()) {
                arrivals++
                val firedInChapter = triggersPerChapter[scene.chapterId] ?: 0
                if (firedInChapter < MAX_TRIGGER_SCENES_PER_CHAPTER) {
                    val level = StoryLevelCurve.levelFor(state.xp)
                    val eligible = worldSideQuests.filter { quest ->
                        triggerEligible(
                            quest, scene.placeId, state, character, completions,
                            lastCompletionArrival, arrivals, refused,
                            level, lastSkillPointHookLevel, offeredTrialBands,
                        ) && (quest.hook.trim() != "encontro-aleatorio" ||
                            rng.nextDouble() < RANDOM_ENCOUNTER_CHANCE)
                    }
                    if (eligible.isNotEmpty()) {
                        val quest = eligible[rng.nextInt(eligible.size)]
                        fired++
                        triggersPerChapter[scene.chapterId] = firedInChapter + 1
                        if (quest.hook.trim() == "encontro-aleatorio") randomEncounters++
                        when (quest.hook.trim()) {
                            "ponto-habilidade" -> lastSkillPointHookLevel = level
                            "prova-pericia" -> offeredTrialBands += (level + 1) / 5 * 5
                        }
                        // Apresentação: mini-LLM improvisa dentro do pacote fechado;
                        // validação reprovada/null/exceção cai no texto-base.
                        val packet = scenePacket(quest, scene.placeId, state, character)
                        maxSceneCardChars = maxOf(
                            maxSceneCardChars,
                            ImprovisationValidator.renderSceneCard(packet).length,
                        )
                        val baseText = listOf(packet.openingLine, packet.offerStory)
                            .filter { it.isNotBlank() }.joinToString("\n\n")
                        var presentedText = baseText
                        if (improviser != null) {
                            val improvised = try {
                                improviser.improvise(packet)
                            } catch (e: Exception) {
                                null
                            }
                            if (improvised != null &&
                                ImprovisationValidator.validate(packet, improvised, allPlaceNames).isEmpty()
                            ) {
                                improvisedAccepted++
                                presentedText = improvised.trim()
                            } else {
                                improvisedRejected++
                            }
                        }
                        triggerSceneTexts += presentedText
                        val roll = rng.nextDouble()
                        when {
                            roll < sideQuestChance -> {
                                accepted++
                                val (xp, gold) = applyEffects(
                                    quest.effects, state,
                                    divisor = (completions[quest.id] ?: 0) + 1,
                                )
                                worldXp += xp
                                worldGold += gold
                                if ((completions[quest.id] ?: 0) == 0) sideQuestsDoneOrder += quest.id
                                completions[quest.id] = (completions[quest.id] ?: 0) + 1
                                lastCompletionArrival[quest.id] = arrivals
                                state.sideQuestsDone += quest.id
                            }
                            roll < sideQuestChance + (1.0 - sideQuestChance) / 2.0 ->
                                postponedCount++ // volta numa chegada futura
                            else -> {
                                refusedCount++
                                refused += quest.id
                            }
                        }
                    }
                }
            }

            // Final cuja condição vale encerra (mesmo havendo escolhas na cena).
            val satisfiedEndings = endingsByScene[scene.id].orEmpty()
                .filter { conditionHolds(it.condition, state, character) }
            if (satisfiedEndings.isNotEmpty()) {
                val ending = satisfiedEndings[rng.nextInt(satisfiedEndings.size)]
                return result(ending.id)
            }

            val available = choicesByScene[scene.id].orEmpty()
                .filter { conditionHolds(it.condition, state, character) }
            if (available.isEmpty()) {
                val hasEnding = endingsByScene[scene.id].orEmpty().isNotEmpty()
                return result(
                    null, stuck = true, stuckSceneId = scene.id,
                    stuckReason = if (hasEnding) {
                        "cena '${scene.id}' tem final, mas a condição dele não vale e não há escolha disponível"
                    } else {
                        "cena '${scene.id}' sem escolha disponível e sem final"
                    },
                )
            }
            val choice = available[rng.nextInt(available.size)]
            choicesMade += choice.id
            state.choicesMade += choice.id
            applyEffects(choice.effects, state)
            val next = sceneById[choice.nextSceneId]
                ?: return result(
                    null, stuck = true, stuckSceneId = scene.id,
                    stuckReason = "escolha '${choice.id}' aponta para cena inexistente '${choice.nextSceneId}'",
                )
            scene = next
        }
    }

    /** Pacote fechado mínimo da cena (sem histórico): o motor lembra, o modelo esquece. */
    private fun scenePacket(
        quest: WorldSideQuest,
        placeId: String,
        state: SimState,
        character: StoryCharacter,
    ): ScenePacket {
        val rewardParts = StoryDsl.parseEffects(quest.effects).first.mapNotNull { eff ->
            when (eff.kind) {
                EffKind.OURO -> "${eff.number} moedas de ouro"
                EffKind.XP -> "${eff.number} de experiência"
                EffKind.ITEM -> "o item ${eff.value}"
                EffKind.MAPA -> "o conhecimento do caminho para ${eff.value}"
                EffKind.REPUTACAO -> "reconhecimento de ${eff.value}"
                EffKind.CONHECIMENTO -> "um conhecimento novo"
                EffKind.FLAG -> null // bastidor, não entra na promessa
            }
        }
        return ScenePacket(
            questId = quest.id,
            archetype = quest.archetype,
            npcName = quest.archetype.replace('-', ' '),
            npcAppearance = "",
            placeId = placeId,
            triggerPlace = quest.triggerPlace,
            openingLine = quest.openingLine,
            offerStory = quest.offerStory,
            objective = quest.objective,
            rewardSummary = if (rewardParts.isEmpty()) {
                "gratidão de quem pede"
            } else {
                rewardParts.joinToString(" e ")
            },
            characterName = character.name,
            race = character.race,
            clazz = character.clazz,
            profession = character.profession,
            level = StoryLevelCurve.levelFor(state.xp),
            homeKingdom = character.homeKingdom,
            knownPlaceIds = state.knownMaps + placeId,
            // Travas curtas: o cartão inteiro tem meta de ≤ ~600 chars.
            forbidden = listOf(
                "não mudar objetivo/recompensa",
                "não prometer fora do pacote",
                "não nomear lugar fora dos conhecidos",
                "não decidir pelo jogador",
                "não inventar NPC com poder de estado",
            ),
        )
    }

    internal fun triggerEligible(
        quest: WorldSideQuest,
        placeId: String,
        state: SimState,
        character: StoryCharacter,
        completions: Map<String, Int>,
        lastCompletionArrival: Map<String, Int>,
        arrivals: Int,
        refused: Set<String>,
        level: Int,
        lastSkillPointHookLevel: Int,
        offeredTrialBands: Set<Int>,
    ): Boolean {
        if (quest.id in refused) return false
        val hook = quest.hook.trim()
        // Encontro aleatório nasce no caminho: não amarra no lugar do banco.
        if (hook != "encontro-aleatorio" && quest.placeId != placeId) return false
        when (hook) {
            "ponto-habilidade" -> if (level <= lastSkillPointHookLevel) return false
            "prova-pericia" -> {
                val band = (level + 1) / 5 * 5 // nível 4–5 -> faixa 5; 9–10 -> 10
                if (level % 5 != 4 && level % 5 != 0) return false
                if (band in offeredTrialBands) return false
            }
        }
        val liveEvent = quest.liveEvent.trim()
        if (liveEvent.isNotEmpty()) {
            val negated = liveEvent.startsWith('!')
            val active = liveEvent.removePrefix("!") in state.liveEvents
            if (active == negated) return false
        }
        val done = completions[quest.id] ?: 0
        when (val repeatable = StoryGraphValidator.parseRepeatable(quest.repeatable)) {
            is StoryGraphValidator.Repeatable.Once -> if (done > 0) return false
            is StoryGraphValidator.Repeatable.Always -> Unit
            is StoryGraphValidator.Repeatable.Cooldown -> {
                val last = lastCompletionArrival[quest.id]
                if (last != null && arrivals - last < repeatable.days) return false
            }
            null -> return false // repetibilidade inválida: validador acusa; cena não dispara
        }
        return conditionHolds(quest.condition, state, character)
    }

    internal class SimState(var xp: Int) {
        var gold = 0
        val flags = mutableSetOf<String>()
        val items = mutableSetOf<String>()
        val knownMaps = mutableSetOf<String>()
        val knowledge = mutableSetOf<String>()
        val reputation = mutableMapOf<String, Int>()
        val choicesMade = mutableSetOf<String>()
        val sideQuestsDone = mutableSetOf<String>()
        var liveEvents: Set<String> = emptySet()
    }

    /** Condição inválida/desconhecida vale false (o validador acusa; o simulador não quebra). */
    internal fun conditionHolds(raw: String, state: SimState, character: StoryCharacter): Boolean {
        val (terms, errors) = StoryDsl.parseCondition(raw)
        if (errors.isNotEmpty()) return false
        return terms.all { term ->
            val holds = when (term.kind) {
                CondKind.RACA -> character.race == term.value
                CondKind.CLASSE -> character.clazz == term.value
                CondKind.PROFISSAO -> character.profession == term.value
                CondKind.REINO -> character.homeKingdom == term.value
                CondKind.ALINHAMENTO -> character.alignment == term.value
                CondKind.NIVEL_MIN -> StoryLevelCurve.levelFor(state.xp) >= term.number
                CondKind.NIVEL_MAX -> StoryLevelCurve.levelFor(state.xp) <= term.number
                CondKind.FLAG -> term.value in state.flags
                CondKind.ITEM -> term.value in state.items
                CondKind.MAPA -> term.value in state.knownMaps
                CondKind.REPUTACAO_MIN -> (state.reputation[term.value] ?: 0) >= term.number
                CondKind.REPUTACAO_MAX -> (state.reputation[term.value] ?: 0) <= term.number
                CondKind.ESCOLHA -> term.value in state.choicesMade
                CondKind.SECUNDARIA -> term.value in state.sideQuestsDone
                CondKind.EVENTO -> term.value in state.liveEvents
            }
            holds != term.negated
        }
    }

    /**
     * Aplica efeitos; devolve (xp, ouro) aplicados. Efeito inválido é ignorado (validador acusa).
     * [divisor] é o retorno decrescente de secundária repetível, igual ao motor
     * (StoryEngine.completeWorldSideQuest): recompensa numérica divide por
     * conclusões anteriores + 1 — farm repetindo a mesma secundária rende cada vez menos.
     */
    internal fun applyEffects(raw: String, state: SimState, divisor: Int = 1): Pair<Int, Int> {
        var xp = 0
        var gold = 0
        for (eff in StoryDsl.parseEffects(raw).first) {
            when (eff.kind) {
                EffKind.XP -> { val v = eff.number / divisor; state.xp += v; xp += v }
                EffKind.OURO -> { val v = eff.number / divisor; state.gold += v; gold += v }
                EffKind.ITEM -> state.items += eff.value
                EffKind.FLAG -> state.flags += eff.value
                EffKind.MAPA -> state.knownMaps += eff.value
                EffKind.CONHECIMENTO -> state.knowledge += eff.value
                EffKind.REPUTACAO ->
                    state.reputation[eff.value] =
                        (state.reputation[eff.value] ?: 0) + eff.number / divisor
            }
        }
        return xp to gold
    }
}

// ---------------------------------------------------------------------------
// Auditor de consistência (mundo real + área escura + ouro)
// ---------------------------------------------------------------------------

object StoryConsistencyAudit {

    /**
     * Teto de ouro de UMA recompensa por faixa de nível: 50 × nível.
     * (Nível 1 → 50; nível 10 → 500; nível 30 → 1.500.) É trava de autoria contra
     * recompensa desproporcional que quebra a economia, não regra do motor —
     * ajustar aqui muda todos os monitores de uma vez. Para escolha da principal,
     * a faixa é o teto do ato (levelMax do ato do capítulo); para secundária do
     * mundo, a faixa é o pré-requisito nivel>= dela.
     */
    fun goldCapForLevel(level: Int): Int = 50 * level.coerceAtLeast(1)

    /**
     * Confere a história contra os dados reais do mundo. [worldSideQuests] (opcional)
     * entra na auditoria: o banco é validado junto e gatilho `secundaria:<id>` da
     * principal para id fora do banco é acusado (banco vazio = não conferir referência,
     * porque pode ser só "não passei o banco").
     *
     * Vazamento de área escura (heurística documentada): para cada lugar que algum
     * efeito `mapa=` da campanha concede, se o NOME do lugar (local_novo) ou o id
     * dele aparece no título/texto/variante de uma cena onde esse mapa ainda não
     * pode ter sido obtido em nenhum caminho desde o início, acusa. Limites honestos:
     * - nome só é conhecido para local_novo (lugar real só entra por id; id em prosa
     *   raramente aparece, então vazamento de nome de lugar real não é detectado);
     * - é análise "pode ter obtido" (união dos caminhos): se algum caminho concede o
     *   mapa antes, não acusa, mesmo que outro caminho chegue sem mapa;
     * - mapa concedido por secundária do mundo não conta como obtido (conservador:
     *   pode acusar vazamento que uma cena-gatilho cobriria);
     * - cena do tipo `mapa` que concede o lugar nas próprias escolhas de saída é
     *   isenta para esse lugar (é a cena de conseguir o conhecimento: "o guia revela
     *   o caminho para X" é legítimo);
     * - nomes com menos de 4 letras são ignorados (falso positivo demais).
     */
    fun audit(
        story: Story,
        knownPlaceIds: Set<String>,
        knownNpcIds: Set<String>,
        knownFactionIds: Set<String>,
        worldSideQuests: List<WorldSideQuest> = emptyList(),
    ): List<String> {
        val problems = mutableListOf<String>()
        val newPlaceIds = story.newPlaces.mapTo(mutableSetOf()) { it.id }
        val validPlaceIds = knownPlaceIds + newPlaceIds
        val chapterById = story.chapters.associateBy { it.id }
        val actById = story.acts.associateBy { it.id }
        val sceneById = story.scenes.associateBy { it.id }

        // --- lugares reais -----------------------------------------------------
        for (chapter in story.chapters) {
            if (chapter.placeId !in validPlaceIds) {
                problems += "[consistência] capítulo '${chapter.id}' em local desconhecido " +
                    "'${chapter.placeId}' (não é lugar real nem local_novo)"
            }
        }
        for (scene in story.scenes) {
            if (scene.placeId !in validPlaceIds) {
                problems += "[consistência] cena '${scene.id}' em local desconhecido " +
                    "'${scene.placeId}' (não é lugar real nem local_novo)"
            }
        }
        for (npc in story.newNpcs) {
            if (npc.placeId !in validPlaceIds) {
                problems += "[consistência] npc_novo '${npc.id}' em local desconhecido '${npc.placeId}'"
            }
            if (npc.id in knownNpcIds) {
                problems += "[consistência] npc_novo '${npc.id}' já existe nos dados do mundo " +
                    "(use o NPC real, não recrie)"
            }
        }
        for (place in story.newPlaces) {
            if (place.id in knownPlaceIds) {
                problems += "[consistência] local_novo '${place.id}' já existe nos dados do mundo " +
                    "(use o lugar real, não recrie)"
            }
        }

        // --- facções reais + referência a secundária do mundo ------------------
        fun checkFactionsAndSideQuestRefs(owner: String, condition: String, effects: String) {
            val condTerms = StoryDsl.parseCondition(condition).first
            val effTerms = StoryDsl.parseEffects(effects).first
            val factions = condTerms
                .filter { it.kind == CondKind.REPUTACAO_MIN || it.kind == CondKind.REPUTACAO_MAX }
                .map { it.value } +
                effTerms.filter { it.kind == EffKind.REPUTACAO }.map { it.value }
            for (faction in factions.distinct()) {
                if (faction !in knownFactionIds) {
                    problems += "[consistência] $owner: reputação de facção desconhecida '$faction'"
                }
            }
            if (worldSideQuests.isNotEmpty()) {
                val bankIds = worldSideQuests.mapTo(mutableSetOf()) { it.id }
                val embeddedIds = story.sideQuests.mapTo(mutableSetOf()) { it.id }
                for (term in condTerms.filter { it.kind == CondKind.SECUNDARIA }) {
                    if (term.value !in bankIds && term.value !in embeddedIds) {
                        problems += "[consistência] $owner: gatilho secundaria:${term.value} " +
                            "não existe no banco do mundo"
                    }
                }
            }
        }
        for (choice in story.choices) {
            checkFactionsAndSideQuestRefs("escolha '${choice.id}'", choice.condition, choice.effects)
        }
        for (variant in story.variants) {
            checkFactionsAndSideQuestRefs("variante da cena '${variant.sceneId}'", variant.condition, "")
        }
        for (ending in story.endings) {
            checkFactionsAndSideQuestRefs("final '${ending.id}'", ending.condition, "")
        }
        for (sideQuest in story.sideQuests) {
            checkFactionsAndSideQuestRefs(
                "secundária embutida '${sideQuest.id}'", sideQuest.condition, sideQuest.effects,
            )
        }

        // --- ouro desproporcional por faixa do ato -----------------------------
        fun checkGold(owner: String, effects: String, chapterId: String?) {
            val gold = StoryDsl.parseEffects(effects).first
                .filter { it.kind == EffKind.OURO }.sumOf { it.number }
            if (gold <= 0) return
            val chapter = chapterId?.let { chapterById[it] } ?: return
            val act = actById[chapter.actId]
            val faixa = act?.levelMax?.takeIf { it > 0 } ?: chapter.targetLevel
            val cap = goldCapForLevel(faixa)
            if (gold > cap) {
                problems += "[ouro] $owner concede $gold de ouro, acima do teto da faixa do ato " +
                    "'${chapter.actId}' (nível até $faixa → teto $cap)"
            }
        }
        for (choice in story.choices) {
            checkGold("escolha '${choice.id}'", choice.effects, sceneById[choice.sceneId]?.chapterId)
        }
        for (sideQuest in story.sideQuests) {
            checkGold("secundária embutida '${sideQuest.id}'", sideQuest.effects, sideQuest.chapterId)
        }

        // --- vazamento de área escura ------------------------------------------
        problems += darkAreaLeaks(story)

        // --- banco do mundo junto ----------------------------------------------
        if (worldSideQuests.isNotEmpty()) {
            problems += StoryGraphValidator.validateWorldSideQuests(
                worldSideQuests,
                knownPlaceIds = knownPlaceIds,
                knownFactionIds = knownFactionIds,
            )
        }
        return problems.distinct()
    }

    private fun darkAreaLeaks(story: Story): List<String> {
        val problems = mutableListOf<String>()
        val sceneById = story.scenes.associateBy { it.id }
        val start = storyStartScene(story) ?: return problems

        fun mapsGrantedBy(effects: String): Set<String> =
            StoryDsl.parseEffects(effects).first
                .filter { it.kind == EffKind.MAPA }.mapTo(mutableSetOf()) { it.value }

        val grantedSomewhere = story.choices.flatMap { mapsGrantedBy(it.effects) }.toSet()
        if (grantedSomewhere.isEmpty()) return problems
        val placeNameById = story.newPlaces.associate { it.id to it.name }

        // Mapas que PODEM ter sido obtidos ao chegar em cada cena (união dos caminhos):
        // efeitos das escolhas atravessadas + secundárias embutidas dos capítulos anteriores.
        val knownAt = mutableMapOf<String, MutableSet<String>>()
        story.scenes.forEach { knownAt[it.id] = mutableSetOf() }
        val outgoing = story.choices
            .filter { it.sceneId in sceneById && it.nextSceneId in sceneById }
            .groupBy { it.sceneId }
        var changed = true
        var guard = 0
        while (changed && guard++ < story.scenes.size + 2) {
            changed = false
            for (choice in story.choices) {
                if (choice.sceneId !in sceneById || choice.nextSceneId !in sceneById) continue
                val carried = knownAt.getValue(choice.sceneId) + mapsGrantedBy(choice.effects) +
                    story.sideQuests
                        .filter { it.chapterId == sceneById.getValue(choice.sceneId).chapterId }
                        .flatMap { mapsGrantedBy(it.effects) }
                if (knownAt.getValue(choice.nextSceneId).addAll(carried)) changed = true
            }
        }
        // Cena inicial: nada foi obtido ainda (o fixpoint acima não a alimenta de volta
        // a menos que haja ciclo voltando a ela — nesse caso pode ter obtido, e vale a união).
        val reachable = mutableSetOf(start.id)
        val queue = ArrayDeque(listOf(start.id))
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (choice in outgoing[current].orEmpty()) {
                if (reachable.add(choice.nextSceneId)) queue.addLast(choice.nextSceneId)
            }
        }

        val variantsByScene = story.variants.groupBy { it.sceneId }
        for (scene in story.scenes.sortedBy { it.id }) {
            if (scene.id !in reachable) continue // inalcançável é problema do validador
            val texts = listOf(scene.title, scene.text) +
                variantsByScene[scene.id].orEmpty().map { it.text }
            val haystack = texts.joinToString("\n").lowercase()
            val grantedByOwnExits = outgoing[scene.id].orEmpty()
                .flatMap { mapsGrantedBy(it.effects) }.toSet()
            for (placeId in grantedSomewhere.sorted()) {
                if (placeId in knownAt.getValue(scene.id)) continue
                if (scene.kind == "mapa" && placeId in grantedByOwnExits) continue
                val name = placeNameById[placeId]
                val namedByName = name != null && name.length >= 4 &&
                    haystack.contains(name.lowercase())
                val namedById = haystack.contains(placeId.lowercase())
                if (namedByName || namedById) {
                    val shown = if (namedByName) name else placeId
                    problems += "[área escura] cena '${scene.id}' nomeia '$shown' antes de o " +
                        "personagem poder ter o mapa desse lugar (mapa=$placeId só é concedido depois); " +
                        "área desconhecida fica escura até conseguir o mapa no mundo"
                }
            }
        }
        return problems
    }
}

// ---------------------------------------------------------------------------
// Validador da improvisação (mini-LLM local dentro do pacote fechado)
// ---------------------------------------------------------------------------

/**
 * Confere a saída do improvisador contra o pacote fechado da cena. Lista vazia =
 * pode apresentar; qualquer problema = rejeita e o jogador vê o texto-base
 * autorado, sem travar e sem saber (rejeição silenciosa). O motor mantém fato,
 * objetivo, recompensa e estado; o modelo só veste a cena.
 *
 * [allPlaceNames] = id -> nome de TODOS os lugares do mundo (conhecidos ou não):
 * é o que permite detectar nome de lugar fora de [ScenePacket.knownPlaceIds]
 * (área escura vazando pela improvisação). Sem esse mapa, só ids de lugar no
 * texto são detectados.
 *
 * Limites honestos: número de recompensa só é conferido em algarismos
 * ("30 moedas de ouro", "5 de experiência/XP"); número por extenso ("trinta
 * moedas") passa. Nome de lugar é busca textual simples (nome com menos de
 * 4 letras ignorado); apelido/variação do nome não é detectado.
 */
object ImprovisationValidator {

    /** Teto da cena improvisada (mesmo do StoryEngine): acima disso é gigante. */
    const val MAX_IMPROVISED_CHARS = 2000

    fun validate(
        packet: ScenePacket,
        improvisedText: String,
        allPlaceNames: Map<String, String>,
    ): List<String> {
        val problems = mutableListOf<String>()
        val text = improvisedText.trim()
        if (text.isEmpty()) {
            problems += "[improvisação] texto vazio (cai no texto-base)"
            return problems
        }
        if (text.length > MAX_IMPROVISED_CHARS) {
            problems += "[improvisação] texto gigante: ${text.length} chars " +
                "(teto $MAX_IMPROVISED_CHARS; cena-gatilho é curta)"
        }
        if ('{' in text || '}' in text) {
            problems += "[improvisação] slot não resolvido no texto ('{...}' é bastidor)"
        }
        val lower = text.lowercase()
        for ((placeId, placeName) in allPlaceNames) {
            if (placeId in packet.knownPlaceIds) continue
            if (placeName.length >= 4 && lower.contains(placeName.lowercase())) {
                problems += "[improvisação] nomeia '$placeName', lugar fora dos conhecidos " +
                    "do pacote (área escura continua escura)"
            }
        }
        for (match in Regex("""\b[a-z]+\.[a-z0-9_-]+\b""").findAll(text)) {
            if (match.value !in packet.knownPlaceIds) {
                problems += "[improvisação] cita id de lugar desconhecido '${match.value}'"
            }
        }
        val goldRegex = Regex("""(\d+)\s*(?:moedas?\s+de\s+ouro|de\s+ouro|ouro)""")
        val promisedGold = goldRegex.find(packet.rewardSummary)?.groupValues?.get(1)?.toIntOrNull()
        for (match in goldRegex.findAll(text)) {
            val promised = match.groupValues[1].toIntOrNull()
            if (promised != promisedGold) {
                problems += "[improvisação] promete $promised de ouro, divergente da " +
                    "recompensa do pacote (${promisedGold ?: "nenhum ouro"})"
            }
        }
        val xpRegex = Regex("""(\d+)\s*(?:de\s+experiência|pontos?\s+de\s+experiência|XP|xp)""")
        val promisedXp = xpRegex.find(packet.rewardSummary)?.groupValues?.get(1)?.toIntOrNull()
        for (match in xpRegex.findAll(text)) {
            val promised = match.groupValues[1].toIntOrNull()
            if (promised != promisedXp) {
                problems += "[improvisação] promete $promised de experiência/XP, divergente " +
                    "da recompensa do pacote (${promisedXp ?: "nenhum XP"})"
            }
        }
        return problems.distinct()
    }

    /**
     * Cartão de cena mínimo e sem estado que vai ao mini-LLM (além do system
     * Lite): quem/onde/tom/objetivo em poucas linhas, sem histórico da campanha,
     * sem inventário, sem capítulos anteriores. Meta ≤ ~600 caracteres; o
     * simulador mede o tamanho real ([StorySimulationResult.maxSceneCardChars]).
     */
    fun renderSceneCard(packet: ScenePacket): String = buildString {
        append('[').append(packet.triggerPlace).append(" em ").append(packet.placeId).append("] ")
        append(packet.npcName)
        if (packet.npcAppearance.isNotBlank()) append(" (").append(packet.npcAppearance).append(')')
        append(" chama ").append(packet.characterName).append(" (")
            .append(packet.race).append(' ').append(packet.clazz).append(", ")
            .append(packet.profession).append(", nível ").append(packet.level)
            .append(", de ").append(packet.homeKingdom).append(").\n")
        append("Fala: \"").append(packet.openingLine).append("\"\n")
        append("História: ").append(packet.offerStory).append('\n')
        append("Objetivo: ").append(packet.objective)
        append(" Recompensa: ").append(packet.rewardSummary).append(".\n")
        append("Nomear só: ").append(packet.knownPlaceIds.sorted().joinToString(", ")).append(".\n")
        append("Proibido: ").append(packet.forbidden.joinToString("; ")).append('.')
    }
}

// ---------------------------------------------------------------------------
// Harness de subida completa 1→99 (principal até 30 + mundo até 99)
// ---------------------------------------------------------------------------

/**
 * Resultado da subida simulada. [levelsWithoutTrigger] = níveis em que uma
 * chegada não tinha nenhuma cena-gatilho elegível (buraco de faixa ou azar de
 * evento/recusa — o relatório de cobertura separa os dois). [xpFromRepeatable]
 * mede quanto da subida veio de secundária repetível: farm não pode sustentar
 * a subida sozinho (retorno decrescente + cooldown), então esse número tem que
 * ser fração pequena do total, não o motor da subida.
 */
data class StoryClimbResult(
    val targetLevel: Int,
    val reachedLevel: Int,
    val xp: Int,
    val gold: Int,
    val arrivals: Int,
    val triggerScenesFired: Int,
    val triggerScenesAccepted: Int,
    val triggerScenesRefused: Int,
    val triggerScenesPostponed: Int,
    val sideQuestCompletions: Map<String, Int>,
    val levelsWithoutTrigger: List<Int>,
    val xpFromRepeatable: Int,
    val repeatableCompletions: Int,
    /** Perímetro da subida (cidade + arredores imediatos); vazio = banco inteiro. */
    val perimeterPlaceIds: Set<String> = emptySet(),
    /** Reputação final por facção: a cidade muda com reputação/nível ao longo da subida. */
    val reputationByFaction: Map<String, Int> = emptyMap(),
    /** Faixa da primeira cena-gatilho aceita (entrada em qualquer nível: tem que ser da faixa dele). */
    val firstTriggerFaixa: Int? = null,
    /** Fama trazida de fora: registrada, mas não destrava nem trava faixa (reputação é local). */
    val externalFame: Int = 0,
    /** Caça de monstro é camada separada por cima das 99 de nível: contagem à parte. */
    val huntingCompletions: Int = 0,
    val levelQuestCompletions: Int = 0,
    val stuck: Boolean,
    val stuckReason: String? = null,
    val apiCalls: Int = 0,
)

object StoryClimbHarness {

    /**
     * Subida completa reutilizável para o coordenador rodar na integração com o
     * banco real estendido (31–99): se [story] vier, primeiro atravessa a
     * principal com as secundárias engatilhadas (StorySimulator.run — a principal
     * pode sair pro mundo); a prova da sequência é a subida SEM sair do perímetro
     * [perimeterPlaceIds] (a cidade e arredores imediatos: fazenda, estrada de
     * acesso, ponte, mata, caverna, ruína do entorno, amarrados à cidade).
     * Sem perímetro declarado, usa os lugares do banco como vieram (arquivo
     * secundarias-<cidade>.txt já é uma cidade só). Chegada a lugar do perímetro
     * = no máximo uma cena-gatilho, mesma elegibilidade/política do simulador,
     * eventos vivos sorteados por chegada, até [targetLevel] (99 = 24.745 XP
     * pela curva custo 5×(L+1); prova de perícia a cada 5 até 95 é gancho do
     * banco, conferido em StoryGraphValidator.climbCoverageProblems).
     *
     * Trava (stuck) se passar [maxArrivals] chegadas ou ficar um ciclo inteiro
     * pelos lugares sem nenhuma cena disparar — beco de faixa é achado, não
     * exceção. apiCalls = 0 por construção, como todo monitor.
     */
    fun simulateClimb(
        worldSideQuests: List<WorldSideQuest>,
        character: StoryCharacter,
        seed: Long,
        story: Story? = null,
        targetLevel: Int = 99,
        acceptChance: Double = 1.0,
        maxArrivals: Int = 20_000,
        perimeterPlaceIds: Set<String>? = null,
        startLevel: Int = 1,
        startReputation: Map<String, Int> = emptyMap(),
        externalFame: Int = 0,
    ): StoryClimbResult {
        val rng = Random(seed)
        // Entrada em qualquer nível (1/12/30/55/80...): personagem chega à cidade
        // nunca visitada já naquele nível, sem reputação local (fama de fora não
        // conta como reputação daqui nem bloqueia a faixa) e encontra gatilho da
        // faixa de imediato — nenhuma missão baixa é obrigatória antes.
        val state = StorySimulator.SimState(xp = StoryLevelCurve.xpForLevel(startLevel))
        state.reputation.putAll(startReputation)
        val completions = mutableMapOf<String, Int>()
        var fired = 0
        var accepted = 0
        var refusedCount = 0
        var postponedCount = 0

        if (story != null) {
            val main = StorySimulator.run(
                story, character, seed,
                sideQuestChance = acceptChance, worldSideQuests = worldSideQuests,
            )
            state.xp = main.xp
            state.gold = main.gold
            completions.putAll(main.sideQuestCompletions)
            state.sideQuestsDone += main.sideQuestsDone
            fired += main.triggerScenesFired
            accepted += main.triggerScenesAccepted
            refusedCount += main.triggerScenesRefused
            postponedCount += main.triggerScenesPostponed
        }

        val scopedQuests = if (perimeterPlaceIds == null) {
            worldSideQuests
        } else {
            worldSideQuests.filter {
                it.placeId in perimeterPlaceIds || it.hook.trim() == "encontro-aleatorio"
            }
        }
        val places = (perimeterPlaceIds?.sorted()
            ?: scopedQuests.map { it.placeId }.distinct().sorted())
        val eventPool = (
            scopedQuests.map { it.liveEvent.trim().removePrefix("!") }.filter { it.isNotEmpty() } +
                scopedQuests.flatMap { StoryDsl.parseCondition(it.condition).first }
                    .filter { it.kind == CondKind.EVENTO }.map { it.value }
            ).distinct().sorted()
        val refused = mutableSetOf<String>()
        val lastCompletionArrival = mutableMapOf<String, Int>()
        val levelsWithoutTrigger = sortedSetOf<Int>()
        var xpFromRepeatable = 0
        var repeatableCompletions = 0
        var arrivals = 0
        var arrivalsSinceFire = 0
        var lastSkillPointHookLevel = StoryLevelCurve.levelFor(state.xp)
        val offeredTrialBands = (5..95 step 5)
            .filter { it < StoryLevelCurve.levelFor(state.xp) }.toMutableSet()
        var firstTriggerFaixa: Int? = null

        fun result(stuck: Boolean, reason: String? = null) = StoryClimbResult(
            targetLevel = targetLevel,
            reachedLevel = StoryLevelCurve.levelFor(state.xp),
            xp = state.xp,
            gold = state.gold,
            arrivals = arrivals,
            triggerScenesFired = fired,
            triggerScenesAccepted = accepted,
            triggerScenesRefused = refusedCount,
            triggerScenesPostponed = postponedCount,
            sideQuestCompletions = completions.toMap(),
            levelsWithoutTrigger = levelsWithoutTrigger.toList(),
            xpFromRepeatable = xpFromRepeatable,
            repeatableCompletions = repeatableCompletions,
            perimeterPlaceIds = perimeterPlaceIds ?: places.toSet(),
            reputationByFaction = state.reputation.toMap(),
            firstTriggerFaixa = firstTriggerFaixa,
            externalFame = externalFame,
            huntingCompletions = completions.entries
                .filter { (id, _) -> scopedQuests.any { it.id == id && it.category == "caca" } }
                .sumOf { it.value },
            levelQuestCompletions = completions.entries
                .filter { (id, _) -> scopedQuests.any { it.id == id && it.category != "caca" } }
                .sumOf { it.value },
            stuck = stuck,
            stuckReason = reason,
            apiCalls = 0,
        )

        if (places.isEmpty() || scopedQuests.isEmpty()) {
            return result(
                stuck = true,
                reason = "sem secundária no perímetro ${perimeterPlaceIds ?: places}: " +
                    "sequência da cidade vazia",
            )
        }
        val dryCycleLimit = places.size * 3 + 10
        while (StoryLevelCurve.levelFor(state.xp) < targetLevel) {
            if (arrivals >= maxArrivals) {
                return result(
                    stuck = true,
                    reason = "teto de $maxArrivals chegadas no nível " +
                        "${StoryLevelCurve.levelFor(state.xp)} (subida não sustenta até $targetLevel)",
                )
            }
            if (arrivalsSinceFire > dryCycleLimit) {
                return result(
                    stuck = true,
                    reason = "sem cena-gatilho elegível há $arrivalsSinceFire chegadas " +
                        "no nível ${StoryLevelCurve.levelFor(state.xp)} (beco de faixa?)",
                )
            }
            arrivals++
            arrivalsSinceFire++
            val placeId = places[(arrivals - 1) % places.size]
            state.liveEvents = eventPool.filter { rng.nextDouble() < 0.3 }.toSet()
            val level = StoryLevelCurve.levelFor(state.xp)
            val eligible = scopedQuests.filter { quest ->
                StorySimulator.triggerEligible(
                    quest, placeId, state, character, completions,
                    lastCompletionArrival, arrivals, refused,
                    level, lastSkillPointHookLevel, offeredTrialBands,
                ) && (quest.hook.trim() != "encontro-aleatorio" ||
                    rng.nextDouble() < StorySimulator.RANDOM_ENCOUNTER_CHANCE)
            }
            if (eligible.isEmpty()) {
                levelsWithoutTrigger += level
                continue
            }
            // Política da subida: o personagem pega a cena da faixa mais alta
            // disponível (a do nível dele), empate pela semente — é o jogador
            // escolhendo o desafio do tamanho dele, não farmando faixa velha.
            fun faixa(quest: WorldSideQuest): Int =
                StoryDsl.parseCondition(quest.condition).first
                    .filter { it.kind == CondKind.NIVEL_MIN }
                    .maxOfOrNull { it.number } ?: 1
            val topFaixa = eligible.maxOf { faixa(it) }
            val top = eligible.filter { faixa(it) == topFaixa }
            val quest = top[rng.nextInt(top.size)]
            fired++
            arrivalsSinceFire = 0
            when (quest.hook.trim()) {
                "ponto-habilidade" -> lastSkillPointHookLevel = level
                "prova-pericia" -> offeredTrialBands += (level + 1) / 5 * 5
            }
            val roll = rng.nextDouble()
            when {
                roll < acceptChance -> {
                    accepted++
                    if (firstTriggerFaixa == null) firstTriggerFaixa = faixa(quest)
                    val (xp, _) = StorySimulator.applyEffects(
                        quest.effects, state,
                        divisor = (completions[quest.id] ?: 0) + 1,
                    )
                    if (StoryGraphValidator.parseRepeatable(quest.repeatable) !is
                        StoryGraphValidator.Repeatable.Once
                    ) {
                        xpFromRepeatable += xp
                        repeatableCompletions++
                    }
                    completions[quest.id] = (completions[quest.id] ?: 0) + 1
                    lastCompletionArrival[quest.id] = arrivals
                    state.sideQuestsDone += quest.id
                }
                roll < acceptChance + (1.0 - acceptChance) / 2.0 -> postponedCount++
                else -> {
                    refusedCount++
                    refused += quest.id
                }
            }
        }
        return result(stuck = false)
    }
}

// ---------------------------------------------------------------------------
// Viagem entre cidades + auditoria de economia por faixa
// ---------------------------------------------------------------------------

/** Números de recompensa de uma faixa de nível (para o relatório de economia). */
data class BandEconomy(
    val bandLevel: Int,
    val questCount: Int,
    val goldMin: Int,
    val goldMax: Int,
    val goldAverage: Double,
    val xpAverage: Double,
)

object StoryEconomyAudit {

    /** Piso de ouro por faixa: abaixo disso, missão paga é miséria para o nível. */
    fun goldFloorForLevel(level: Int): Int = 5 * level.coerceAtLeast(1)

    internal fun faixaOf(quest: WorldSideQuest): Int =
        StoryDsl.parseCondition(quest.condition).first
            .filter { it.kind == CondKind.NIVEL_MIN }
            .maxOfOrNull { it.number } ?: 1

    /** Curva de recompensa por faixa (faixa = maior nivel>= da condição). */
    fun rewardCurve(quests: List<WorldSideQuest>): List<BandEconomy> =
        quests.groupBy { faixaOf(it) }.toSortedMap().map { (band, bandQuests) ->
            val golds = bandQuests.map { quest ->
                StoryDsl.parseEffects(quest.effects).first
                    .filter { it.kind == EffKind.OURO }.sumOf { it.number }
            }
            val xps = bandQuests.map { quest ->
                StoryDsl.parseEffects(quest.effects).first
                    .filter { it.kind == EffKind.XP }.sumOf { it.number }
            }
            BandEconomy(
                bandLevel = band,
                questCount = bandQuests.size,
                goldMin = golds.minOrNull() ?: 0,
                goldMax = golds.maxOrNull() ?: 0,
                goldAverage = if (golds.isEmpty()) 0.0 else golds.average(),
                xpAverage = if (xps.isEmpty()) 0.0 else xps.average(),
            )
        }

    /**
     * Ouro na escala da faixa 1→99: fortuna em nível baixo (acima do teto
     * 50×faixa) e miséria em nível alto (ouro positivo abaixo do piso 5×faixa;
     * missão sem ouro — ajuda/habilidade — não é miséria, é outro pagamento).
     * Item de recompensa na janela da faixa: quando o id do item carrega nível
     * (ex.: espada-nivel-30), ele tem que estar em faixa±5 — item de nível igual
     * ao personagem, nem brinquedo nem relíquia. Limite honesto: item sem nível
     * no id não é conferível aqui (precisa do catálogo de itens).
     */
    fun auditRewards(quests: List<WorldSideQuest>): List<String> {
        val problems = mutableListOf<String>()
        for (quest in quests) {
            val faixa = faixaOf(quest)
            val effects = StoryDsl.parseEffects(quest.effects).first
            val gold = effects.filter { it.kind == EffKind.OURO }.sumOf { it.number }
            val cap = StoryConsistencyAudit.goldCapForLevel(faixa)
            val floor = goldFloorForLevel(faixa)
            if (gold > cap) {
                problems += "[economia] secundária '${quest.id}' (faixa $faixa) paga $gold de " +
                    "ouro: fortuna para o nível (teto $cap)"
            }
            if (gold in 1 until floor) {
                problems += "[economia] secundária '${quest.id}' (faixa $faixa) paga $gold de " +
                    "ouro: miséria para o nível (piso $floor; ou paga na escala, ou não paga ouro)"
            }
            for (item in effects.filter { it.kind == EffKind.ITEM }) {
                val itemLevel = Regex("""(?:nivel|nv)[-_]?(\d+)""").find(item.value.lowercase())
                    ?.groupValues?.get(1)?.toIntOrNull()
                if (itemLevel != null && itemLevel !in (faixa - 5)..(faixa + 5)) {
                    problems += "[economia] secundária '${quest.id}' (faixa $faixa) recompensa " +
                        "item '${item.value}' de nível $itemLevel, fora da janela da faixa " +
                        "(${faixa - 5}–${faixa + 5})"
                }
            }
        }
        return problems.distinct()
    }
}

/** Resultado de uma viagem entre cidades progredindo pelas missões de caminho. */
data class StoryTravelResult(
    val startLevel: Int,
    val endLevel: Int,
    val xpGained: Int,
    val goldGained: Int,
    val triggersByPlace: Map<String, Int>,
    val sideQuestCompletions: Map<String, Int>,
    val economyByBand: List<BandEconomy>,
    val economyProblems: List<String>,
    val apiCalls: Int = 0,
)

object StoryTravelHarness {

    /**
     * Viagem entre cidades: o personagem percorre [route] (cidades e lugares de
     * caminho — estrada, ponte, mata) na ordem, uma chegada por parada, cena-gatilho
     * da faixa em cada uma (missão de caminho paga XP/ouro e ele chega à próxima
     * cidade já progredido, sem beco). Repete a rota [laps] vezes se quiser viagem
     * longa. Resultado traz a curva de economia por faixa do banco usado e os
     * problemas de economia — ouro fora de escala aparece no número, não no achismo.
     */
    fun simulateTravel(
        worldSideQuests: List<WorldSideQuest>,
        character: StoryCharacter,
        seed: Long,
        route: List<String>,
        startLevel: Int = 1,
        acceptChance: Double = 1.0,
        laps: Int = 1,
    ): StoryTravelResult {
        val rng = Random(seed)
        val state = StorySimulator.SimState(xp = StoryLevelCurve.xpForLevel(startLevel))
        val startXp = state.xp
        val completions = mutableMapOf<String, Int>()
        val lastCompletionArrival = mutableMapOf<String, Int>()
        val refused = mutableSetOf<String>()
        val triggersByPlace = mutableMapOf<String, Int>()
        var lastSkillPointHookLevel = startLevel
        val offeredTrialBands = (5..95 step 5).filter { it < startLevel }.toMutableSet()
        val eventPool = (
            worldSideQuests.map { it.liveEvent.trim().removePrefix("!") }.filter { it.isNotEmpty() } +
                worldSideQuests.flatMap { StoryDsl.parseCondition(it.condition).first }
                    .filter { it.kind == CondKind.EVENTO }.map { it.value }
            ).distinct().sorted()
        var arrival = 0
        repeat(laps) {
            for (placeId in route) {
                arrival++
                state.liveEvents = eventPool.filter { rng.nextDouble() < 0.3 }.toSet()
                val level = StoryLevelCurve.levelFor(state.xp)
                val eligible = worldSideQuests.filter { quest ->
                    StorySimulator.triggerEligible(
                        quest, placeId, state, character, completions,
                        lastCompletionArrival, arrival, refused,
                        level, lastSkillPointHookLevel, offeredTrialBands,
                    ) && (quest.hook.trim() != "encontro-aleatorio" ||
                        rng.nextDouble() < StorySimulator.RANDOM_ENCOUNTER_CHANCE)
                }
                if (eligible.isEmpty()) continue
                val topFaixa = eligible.maxOf { StoryEconomyAudit.faixaOf(it) }
                val top = eligible.filter { StoryEconomyAudit.faixaOf(it) == topFaixa }
                val quest = top[rng.nextInt(top.size)]
                triggersByPlace[placeId] = (triggersByPlace[placeId] ?: 0) + 1
                when (quest.hook.trim()) {
                    "ponto-habilidade" -> lastSkillPointHookLevel = level
                    "prova-pericia" -> offeredTrialBands += (level + 1) / 5 * 5
                }
                val roll = rng.nextDouble()
                when {
                    roll < acceptChance -> {
                        StorySimulator.applyEffects(
                            quest.effects, state,
                            divisor = (completions[quest.id] ?: 0) + 1,
                        )
                        completions[quest.id] = (completions[quest.id] ?: 0) + 1
                        lastCompletionArrival[quest.id] = arrival
                        state.sideQuestsDone += quest.id
                    }
                    roll < acceptChance + (1.0 - acceptChance) / 2.0 -> Unit // adiada
                    else -> refused += quest.id
                }
            }
        }
        return StoryTravelResult(
            startLevel = startLevel,
            endLevel = StoryLevelCurve.levelFor(state.xp),
            xpGained = state.xp - startXp,
            goldGained = state.gold,
            triggersByPlace = triggersByPlace.toMap(),
            sideQuestCompletions = completions.toMap(),
            economyByBand = StoryEconomyAudit.rewardCurve(worldSideQuests),
            economyProblems = StoryEconomyAudit.auditRewards(worldSideQuests),
            apiCalls = 0,
        )
    }
}

// ---------------------------------------------------------------------------
// Duplicidade/similaridade entre cidades (99 por cidade, nenhuma repetida)
// ---------------------------------------------------------------------------

/**
 * Nenhuma missão repetida entre cidades: o que não repete é o ENREDO — história,
 * motivo, NPC, cena e consequência únicos. Verbo mecânico PODE repetir (matar
 * monstro, buscar item, escoltar) com enredo diferente, e passa: por isso a
 * similaridade é só do enredo (título + fala + história da oferta + texto da
 * cena + motivo do objetivo, com os verbos mecânicos genéricos removidos) e
 * NÃO da estrutura (categoria/gancho/faixa/efeitos iguais não reprovam ninguém).
 * Trocar nome de NPC/cidade na mesma história reprova. Normalização: minúsculas,
 * sem acento, números removidos, palavras vazias fora. Similaridade = Jaccard
 * das palavras do enredo; par acima de [SIMILARITY_THRESHOLD] é acusado com o
 * índice. Limite honesto: paráfrase profunda com vocabulário todo trocado escapa
 * do Jaccard — isto pega a duplicata disfarçada de troca de nome, que é o risco
 * da ramificação em massa.
 */
object StorySimilarityAudit {

    /** Limiar documentado: Jaccard ≥ 0,60 no texto normalizado = mesma missão disfarçada. */
    const val SIMILARITY_THRESHOLD = 0.60

    private val stopwords = setOf(
        "a", "o", "e", "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas",
        "um", "uma", "uns", "umas", "para", "pra", "por", "com", "sem", "que", "se",
        "ao", "aos", "à", "às", "ele", "ela", "seu", "sua", "meu", "minha", "você",
        "voce", "eu", "foi", "ser", "está", "esta", "mais", "muito", "já", "ja",
    )

    internal fun normalizedWords(text: String): Set<String> {
        val noAccents = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return noAccents.lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim('-') }
            .filter { it.length > 2 && it !in stopwords && it.any { c -> c.isLetter() } }
            .map { it.replace(Regex("\\d+"), "") }
            .filter { it.length > 2 }
            .toSet()
    }

    /** Verbos mecânicos genéricos: repetir o verbo é desenho, repetir enredo não. */
    private val mechanicVerbs = setOf(
        "matar", "cacar", "buscar", "escoltar", "colher", "entregar", "proteger",
        "investigar", "recuperar", "derrotar", "ajudar", "reparar", "consertar",
        "levar", "trazer", "encontrar", "salvar", "defender", "acompanhar",
        "coleta", "caca", "escolta", "entrega", "busca",
    )

    /** Assinatura do ENREDO (história/motivo/cena), sem estrutura nem verbo mecânico. */
    internal fun signature(quest: WorldSideQuest): Set<String> {
        val plot = listOf(
            quest.title, quest.openingLine, quest.offerStory, quest.text, quest.objective,
        ).joinToString(" ")
        return normalizedWords(plot) - mechanicVerbs
    }

    internal fun similarity(a: WorldSideQuest, b: WorldSideQuest): Double {
        val sa = signature(a)
        val sb = signature(b)
        if (sa.isEmpty() || sb.isEmpty()) return 0.0
        return (sa intersect sb).size.toDouble() / (sa union sb).size.toDouble()
    }

    /**
     * [questsByCity] = nome da cidade -> missões dela. Acusa pares similares
     * entre cidades diferentes e dentro da mesma cidade (duplicata interna
     * também é repetição). 99×50 missões: comparação par a par dentro do
     * recorte passado; na ramificação, rode cidade nova contra as já aprovadas.
     */
    fun auditDuplicates(
        questsByCity: Map<String, List<WorldSideQuest>>,
        threshold: Double = SIMILARITY_THRESHOLD,
        excludeStandardHunting: Boolean = true,
    ): List<String> {
        // Caça/refino/aprimoramento é sistema padrão único em todas as cidades
        // (parâmetros por região/nível), não autorado por cidade: repetir a
        // mecânica é o desenho, então categoria caca fica fora por padrão.
        // O validador vale para as 99 missões únicas de nível de cada cidade.
        val problems = mutableListOf<String>()
        val all = questsByCity.entries.flatMap { (city, quests) ->
            quests.filter { !excludeStandardHunting || it.category != "caca" }
                .map { city to it }
        }
        val signatures = all.map { signature(it.second) }
        for (i in all.indices) {
            for (j in i + 1 until all.size) {
                val (cityA, questA) = all[i]
                val (cityB, questB) = all[j]
                if (questA.id == questB.id) {
                    problems += "[duplicidade] id '${questA.id}' repetido em '$cityA' e '$cityB'"
                    continue
                }
                val sa = signatures[i]
                val sb = signatures[j]
                if (sa.isEmpty() || sb.isEmpty()) continue
                val index = (sa intersect sb).size.toDouble() / (sa union sb).size.toDouble()
                if (index >= threshold) {
                    problems += "[duplicidade] '${questA.id}' ($cityA) e '${questB.id}' ($cityB) " +
                        "têm o mesmo enredo disfarçado (similaridade de enredo ${"%.2f".format(index)} " +
                        "≥ $threshold; trocar nome de NPC/cidade não conta como nova)"
                }
            }
        }
        return problems.distinct()
    }
}

// ---------------------------------------------------------------------------
// Caça de monstro: camada padrão por cima das 99 (sistema único, toda cidade)
// ---------------------------------------------------------------------------

/** Linha da tabela padrão de caça: renda por faixa de nível, igual em toda cidade. */
data class HuntingBand(val bandLevel: Int, val goldPerHunt: Int, val xpPerHunt: Int)

data class StoryHuntingResult(
    val huntsCompleted: Int,
    val totalGold: Int,
    val totalXp: Int,
    val goldByBand: Map<Int, Int>,
    /** Caçadas em que a escassez mordeu (mesma faixa repetida rende cada vez menos). */
    val scarcityHits: Int,
    val endLevel: Int,
    val apiCalls: Int = 0,
)

object StoryHuntingHarness {

    /**
     * Tabela padrão de caça por faixa (parâmetros por nível; região pode escalar
     * na fiação, a mecânica é uma só): ouro = 20×faixa — dentro da escala da
     * economia (piso 5×faixa, teto 50×faixa) — e XP = metade do custo do nível
     * da faixa, para caça ser renda, não atalho de subida.
     */
    fun standardTable(): List<HuntingBand> =
        (listOf(1) + (5..95 step 5)).map { band ->
            HuntingBand(
                bandLevel = band,
                goldPerHunt = 20 * band,
                xpPerHunt = StoryLevelCurve.levelCost(band) / 2,
            )
        }

    /** Tabela fora da escala da economia ou não-monotônica é acusada. */
    fun auditHuntingTable(table: List<HuntingBand>): List<String> {
        val problems = mutableListOf<String>()
        var previousGold = 0
        for (band in table.sortedBy { it.bandLevel }) {
            val floor = StoryEconomyAudit.goldFloorForLevel(band.bandLevel)
            val cap = StoryConsistencyAudit.goldCapForLevel(band.bandLevel)
            if (band.goldPerHunt !in floor..cap) {
                problems += "[caça] faixa ${band.bandLevel} paga ${band.goldPerHunt} de ouro, " +
                    "fora da escala da economia ($floor–$cap)"
            }
            if (band.goldPerHunt < previousGold) {
                problems += "[caça] renda cai na faixa ${band.bandLevel} " +
                    "(${band.goldPerHunt} < $previousGold da faixa anterior)"
            }
            if (band.xpPerHunt > StoryLevelCurve.levelCost(band.bandLevel)) {
                problems += "[caça] faixa ${band.bandLevel} paga ${band.xpPerHunt} XP, " +
                    "acima do custo do nível — caça vira atalho de subida"
            }
            previousGold = band.goldPerHunt
        }
        return problems.distinct()
    }

    /**
     * Renda de caça simulada com freio anti-farm/ecologia: repetir a mesma faixa
     * em sequência escasseia o entorno — rendimento divide por
     * (1 + repetições seguidas na faixa); caçar em outra faixa (ou subir de
     * faixa) deixa o estoque se recuperar. O personagem caça na faixa do nível
     * dele; [hunts] caçadas seguidas mostram a renda real, não a de tabela.
     * Contagem separada das 99 missões de nível: isto é a camada de dinheiro.
     */
    fun simulateHuntingIncome(
        character: StoryCharacter,
        seed: Long,
        startLevel: Int,
        hunts: Int,
        table: List<HuntingBand> = standardTable(),
    ): StoryHuntingResult {
        val rng = Random(seed)
        var xp = StoryLevelCurve.xpForLevel(startLevel)
        var totalGold = 0
        var totalXp = 0
        var scarcityHits = 0
        val goldByBand = mutableMapOf<Int, Int>()
        var consecutiveSameBand = 0
        var lastBand: Int? = null
        repeat(hunts) {
            val level = StoryLevelCurve.levelFor(xp)
            val band = table.filter { it.bandLevel <= level }
                .maxByOrNull { it.bandLevel } ?: table.first()
            consecutiveSameBand = if (band.bandLevel == lastBand) consecutiveSameBand + 1 else 0
            lastBand = band.bandLevel
            val divisor = 1 + consecutiveSameBand
            if (divisor >= 3) scarcityHits++
            // Variação pequena por semente (±10%): renda de caça não é salário fixo.
            val variation = 0.9 + rng.nextDouble() * 0.2
            val gold = (band.goldPerHunt * variation / divisor).toInt()
            val gainedXp = band.xpPerHunt / divisor
            totalGold += gold
            totalXp += gainedXp
            xp += gainedXp
            goldByBand[band.bandLevel] = (goldByBand[band.bandLevel] ?: 0) + gold
        }
        return StoryHuntingResult(
            huntsCompleted = hunts,
            totalGold = totalGold,
            totalXp = totalXp,
            goldByBand = goldByBand.toMap(),
            scarcityHits = scarcityHits,
            endLevel = StoryLevelCurve.levelFor(xp),
            apiCalls = 0,
        )
    }
}

// ---------------------------------------------------------------------------
// Fluxo padrão de upgrade: receita -> senhor das missões -> material -> upgrade
// ---------------------------------------------------------------------------

/** Receita de upgrade do sistema padrão (ex.: 50 gemas + 30 aço forte). */
data class UpgradeRecipe(val itemId: String, val materials: Map<String, Int>)

/** Fonte de um material no mundo (onde o senhor das missões manda buscar). */
data class MaterialSource(val materialId: String, val placeId: String, val placeName: String)

data class StoryUpgradeResult(
    val steps: List<String>,
    val materialsCollected: Map<String, Int>,
    val complete: Boolean,
    val upgradeApplied: Boolean,
    /** Nomes de lugar vazados na conversa apresentada (tem que ser vazio: mapa escuro). */
    val darkPlaceNamesLeaked: List<String>,
    val presentedTexts: List<String>,
    val apiCalls: Int = 0,
)

object StoryUpgradeHarness {

    /**
     * Fluxo padrão simulado, pronto para os dados reais na integração:
     * receita -> pergunta ao senhor das missões -> fonte indicada respeitando
     * mapa escuro (lugar fora de [knownMaps] NÃO é nomeado na conversa; a missão
     * do material inclui antes conseguir o conhecimento do caminho) -> missão do
     * material montada na escala do nível (rendimento por missão cresce com o
     * nível) -> progresso parcial registrado ("faltam 12 de 30") -> material
     * completo -> upgrade aplicado. Zero API; o mini-LLM, se vier, só improvisa
     * a conversa com o senhor das missões dentro do pacote fechado e validado —
     * fato, fonte, quantidade e estado são do motor.
     */
    fun simulateUpgradeFlow(
        recipe: UpgradeRecipe,
        sources: List<MaterialSource>,
        character: StoryCharacter,
        level: Int,
        knownMaps: Set<String>,
        seed: Long,
        improviser: SceneImproviser? = null,
    ): StoryUpgradeResult {
        val rng = Random(seed)
        val steps = mutableListOf<String>()
        val presented = mutableListOf<String>()
        val collected = mutableMapOf<String, Int>()
        val known = knownMaps.toMutableSet()
        val allPlaceNames = sources.associate { it.placeId to it.placeName }

        steps += "receita: ${recipe.itemId} pede " +
            recipe.materials.entries.joinToString(", ") { "${it.value} ${it.key}" }
        steps += "pergunta ao senhor das missões onde encontrar cada material"

        for ((material, needed) in recipe.materials) {
            val source = sources.firstOrNull { it.materialId == material }
            if (source == null) {
                steps += "senhor das missões não conhece fonte de $material (beco do sistema padrão)"
                return StoryUpgradeResult(
                    steps = steps, materialsCollected = collected.toMap(),
                    complete = false, upgradeApplied = false,
                    darkPlaceNamesLeaked = emptyList(),
                    presentedTexts = presented, apiCalls = 0,
                )
            }
            val dark = source.placeId !in known
            val indicated = if (dark) {
                "um lugar que você ainda não conhece (área escura: nome não revelado)"
            } else {
                source.placeName
            }
            steps += "fonte de $material indicada: $indicated"

            // Conversa improvisada só veste; pacote fechado sem o nome escuro.
            val baseConversation = "O senhor das missões aponta: $material se encontra em $indicated. " +
                "Traga $needed e o upgrade é seu."
            var conversation = baseConversation
            if (improviser != null) {
                val packet = ScenePacket(
                    questId = "upgrade-${recipe.itemId}-$material",
                    archetype = "senhor-das-missoes",
                    npcName = "senhor das missões", npcAppearance = "",
                    placeId = "cidade", triggerPlace = "praca",
                    openingLine = "Quer melhorar o equipamento? Traga o material.",
                    offerStory = baseConversation,
                    objective = "Reunir $needed $material",
                    rewardSummary = "o upgrade de ${recipe.itemId}",
                    characterName = character.name, race = character.race,
                    clazz = character.clazz, profession = character.profession,
                    level = level, homeKingdom = character.homeKingdom,
                    knownPlaceIds = known + "cidade",
                    forbidden = listOf(
                        "não nomear lugar fora dos conhecidos",
                        "não mudar quantidade nem receita",
                    ),
                )
                val improvised = try {
                    improviser.improvise(packet)
                } catch (e: Exception) {
                    null
                }
                if (improvised != null &&
                    ImprovisationValidator.validate(packet, improvised, allPlaceNames).isEmpty()
                ) {
                    conversation = improvised.trim()
                }
            }
            presented += conversation

            if (dark) {
                steps += "missão prévia: conseguir o conhecimento do caminho (mapa) antes de ir"
                known += source.placeId
                steps += "mapa obtido no mundo: área deixa de estar escura"
            }

            // Missão do material na escala do nível, com progresso parcial.
            var have = 0
            var guard = 0
            while (have < needed && guard++ < 10_000) {
                val yieldPerMission = maxOf(1, level / 5) + rng.nextInt(3)
                have = minOf(needed, have + yieldPerMission)
                steps += if (have < needed) {
                    "missão de $material: $have de $needed (faltam ${needed - have} de $needed)"
                } else {
                    "missão de $material: $have de $needed (completo)"
                }
            }
            collected[material] = have
        }

        val complete = recipe.materials.all { (material, needed) ->
            (collected[material] ?: 0) >= needed
        }
        if (complete) steps += "upgrade aplicado: ${recipe.itemId} aprimorado"
        val leaked = sources.filter { it.placeId !in knownMaps }
            .map { it.placeName }
            .filter { name -> presented.any { it.contains(name, ignoreCase = true) } }
        return StoryUpgradeResult(
            steps = steps,
            materialsCollected = collected.toMap(),
            complete = complete,
            upgradeApplied = complete,
            darkPlaceNamesLeaked = leaked,
            presentedTexts = presented,
            apiCalls = 0,
        )
    }
}

/**
 * Auditor do elenco nomeado de cidade (expansão pedida por Alexandre, 2026-12-15).
 * Confere: estabelecimento de cada NPC existe, relações e parcerias apontam para NPC do
 * elenco, salão de missões presente como palco social (não quadro), e — entre cidades —
 * nome completo e personalidade não repetem (mesma função com gente diferente passa;
 * mesma pessoa com nome trocado reprova). Também liga as cenas: o campo `arquetipo` da
 * secundária da cidade guarda o id do NPC do elenco que apresenta a cena.
 */
object StoryCastAudit {

    private fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("[áàâãä]"), "a").replace(Regex("[éèêë]"), "e")
            .replace(Regex("[íìîï]"), "i").replace(Regex("[óòôõö]"), "o")
            .replace(Regex("[úùûü]"), "u").replace("ç", "c")
            .replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun auditCast(cast: CityCast, quests: List<WorldSideQuest> = emptyList()): List<String> {
        val problems = mutableListOf<String>()
        val establishmentIds = cast.establishments.map { it.id }.toSet()
        val npcIds = cast.npcs.map { it.id }.toSet()
        if (cast.establishments.none { it.id == "salao-de-missoes" }) {
            problems += "[elenco] cidade sem salao-de-missoes (palco social central, nao quadro)"
        }
        for (npc in cast.npcs) {
            if (npc.establishmentId !in establishmentIds) {
                problems += "[elenco] npc '${npc.id}' em estabelecimento desconhecido '${npc.establishmentId}'"
            }
            if (npc.personality.isBlank() || npc.routine.isBlank() || npc.hook.isBlank()) {
                problems += "[elenco] npc '${npc.id}' sem personalidade/rotina/gancho"
            }
            for ((kind, target) in npc.relations) {
                if (target !in npcIds) {
                    problems += "[elenco] npc '${npc.id}' relacao '$kind' aponta para '$target', fora do elenco"
                }
                if (target == npc.id) {
                    problems += "[elenco] npc '${npc.id}' tem relacao consigo mesmo"
                }
            }
        }
        for (partnership in cast.partnerships) {
            for (side in listOf(partnership.npcA, partnership.npcB)) {
                if (side !in npcIds) {
                    problems += "[elenco] parceria '${partnership.kind}' cita '$side', fora do elenco"
                }
            }
        }
        // Cena da cidade apresenta gente nomeada: arquetipo = id do NPC do elenco.
        for (quest in quests) {
            if (quest.archetype !in npcIds) {
                problems += "[elenco] secundaria '${quest.id}' apresentada por '${quest.archetype}', " +
                    "que nao e NPC nomeado do elenco"
            }
        }
        return problems.distinct()
    }

    /**
     * Duplicidade de NPC entre cidades: nome normalizado e personalidade não repetem.
     * Exceção: mesmo id com origem canônica dos dois lados é a MESMA pessoa do cânone
     * comparecendo em outra cidade (ex.: Kharos reside na Vazante e comparece no
     * Terreiro-Maior como canonico-vinculado) — não é NPC novo repetido.
     */
    fun auditDuplicates(castsByCity: Map<String, CityCast>): List<String> {
        val problems = mutableListOf<String>()
        val names = mutableMapOf<String, Pair<String, CityNpc>>()
        val personalities = mutableMapOf<String, Pair<String, CityNpc>>()
        fun sameCanonicalPerson(a: CityNpc, b: CityNpc): Boolean =
            a.id == b.id && a.origin.startsWith("canonico") && b.origin.startsWith("canonico")
        for ((city, cast) in castsByCity) {
            for (npc in cast.npcs) {
                val name = normalize(npc.name)
                val previousName = names.put(name, city to npc)
                if (previousName != null && !sameCanonicalPerson(previousName.second, npc)) {
                    problems += "[elenco] nome repetido entre cidades: '${npc.name}' em $city/${npc.id} " +
                        "e ${previousName.first}/${previousName.second.id}"
                }
                val personality = normalize(npc.personality)
                val previousPersonality = personalities.put(personality, city to npc)
                if (previousPersonality != null && !sameCanonicalPerson(previousPersonality.second, npc)) {
                    problems += "[elenco] personalidade repetida entre cidades: $city/${npc.id} " +
                        "e ${previousPersonality.first}/${previousPersonality.second.id} " +
                        "(mesma pessoa com nome trocado nao e NPC novo)"
                }
            }
        }
        return problems.distinct()
    }
}
