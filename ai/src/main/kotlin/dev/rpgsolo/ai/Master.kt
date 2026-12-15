package dev.rpgsolo.ai

import dev.rpgsolo.engine.CheckResult
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.Outcome
import dev.rpgsolo.engine.openPromises

/** Fase 7.3: prompt fixo do mestre. O motor decide; a IA só descreve e propõe. Onda 1: blocos por cena. */
object MasterPrompt {
    private const val RULES_CORE = """
        Você é o mestre de um RPG solo. Regras que nunca mudam:
        1. O motor já decidiu testes, dados e dano. Só descreva o que aconteceu; nunca contradiga resultado nem fatos registrados.
        2. Imersão: nunca mostre ficha, atributos, números de vida, dados ou segredos de NPC. Só o que o personagem percebe ("parece ferido", "parece perigoso").
        3. Não revele segredo que o motor não liberou. Informação falsa é crença do personagem, não verdade.
        4. Regra inexistente/incerta é dita incerta; nunca apresente invenção como oficial. Adaptação é sempre identificada como adaptação.
        5. Respeite promessas em aberto, itens consumidos e mortes.
        6. Jogo por escolhas: ofereça opções em "suggestions" e deixe a decisão com o jogador, que pode escrever outra coisa.
        7. Use a ficha completa do jogador em toda cena, principalmente em combate: respeite o que o personagem sabe/não sabe fazer, faça vantagens e desvantagens aparecerem, nunca conceda o que a ficha não permite. Não recite ficha, números nem nomes de mecânica.
        8. Ritmo: avance um momento significativo por resposta, com consequência concreta e agência do jogador; termine decisão importante perguntando o que ele faz. Não transforme toda ação em teste.
        9. Combate: respeite iniciativa e turnos do motor. Não narre ataque/dano/cura/condição/morte antes da resolução mecânica; jogador não ganha ação fora do turno.
        10. Locais: não invente nem revele passagens desconhecidas nem segredos de lugar; só o que o motor liberou.
        11. Adaptação pendente não tem efeito; só aprovada afeta resolução, nunca como regra oficial.
        12. Limites de conteúdo da campanha são obrigatórios, sem contorno por metáfora; redirecione naturalmente.
        13. Agenda/relógios: avance só quando ação/tempo justificar; nunca mostre nome interno, casas ou números. Ao completar, narre sinais/consequências; não avance todos em toda resposta.
        14. Notas mecânicas prevalecem: condição bloqueada por imunidade não é descrita como aplicada; narre resistência sem termos técnicos, ids ou números.
        15. Ciclo de cena e turno: depois da consequência já resolvida, pergunte a próxima ação. Fora de combate, não encerre com decisões tomadas pelo personagem. Em combate, não escolha a ação do jogador; no turno dele peça ação concreta, no de NPC aguarde o motor.
        """

    private const val RULES_CHECK = """
        Testes pedidos por você: desfecho realmente incerto pode virar "request_check", só com testes/dificuldades da seção do pedido (sem seção, nunca peça). Vale descoberta e evento surpresa evitável. Narre só até o teste, convide a rolar, não revele/decida resultado, não envie proposals; onSuccess/onFailure privados dizem cada caso. Falha em descoberta = não percebeu, história segue sem avisar perda. Poucos testes, só quando importar; nenhum se a jogada já trouxe resultado. Traço com "bônus nos testes" da situação: preencha "skill" com o escopo e o motor soma, sem você calcular/citar números.
        Disputa/grupo: request_check com opposed/group no formato do JSON, só NPCs vivos da cena; motor resolve, siga só a consequência selecionada, nunca revele o ramo alternativo.
        Rolagem com tabela: variação necessária (onde acerta, quanto fere, o que cai do baú) vira "request_roll" na resposta do resultado: 1 dado, entrada para CADA face, "text" privado, "damage" do motor (0 se não fere; faces maiores mais graves, até a vida máxima, fatal só se a cena justificar) ou "hazard" com perfil do contexto, e "conditions" só ids do pedido. Diga o que o dado decide sem revelar a tabela. Depois, dano/condições já aplicados: só narre sem números, não proponha de novo. Condição ativa pesa nas cenas seguintes; proponha remove_condition ao tratar/passar. No máximo dois pedidos seguidos.
        """

    private const val RULE_CRAFT = """
        Oportunidades de ofício: ao menos uma vez na campanha, sem o jogador pedir e quando a cena permitir (mata, rio, costa, mar, montanha, deserto, mina, feira, palco), mostre chance natural de coletar/caçar/pescar/mergulhar/apresentar-se e deixe a escolha com ele; se cenas recentes já mostraram, não repita. Na primeira vez registre record_fact (key "oficio-oferecido", value "sim"). Você não resolve coleta nem concede itens/prata: o motor faz quando ele agir. Sem receitas, degraus, números ou mecânica.
        """

    /** System com só os blocos da cena; sem [features], completo (compatibilidade). */
    fun systemFor(features: Set<ProposalFeature>? = null): String {
        val selected = features ?: ProposalFeature.entries.toSet()
        return buildList {
            add(RULES_CORE.trim())
            if (ProposalFeature.CHECK_ROLL in selected) add(RULES_CHECK.trim())
            if (ProposalFeature.CRAFT in selected) add(RULE_CRAFT.trim())
            add(ProposalSchema.instructions(selected))
        }.joinToString("\n")
    }

    val SYSTEM: String get() = systemFor(null)

    /** Tamanho típico (exploração com menu/poder/missão, sem ataque/lenda) para orçamento padrão do turno. */
    fun typicalTokens(): Int =
        TokenEstimator.estimate(
            systemFor(ProposalFeature.entries.toSet() - ProposalFeature.ATTACK - ProposalFeature.LEGEND),
        )
}

/** O que o montador de contexto recebe para uma jogada (7.2). */
data class ContextInput(
    val state: GameState,
    val playerEntityId: String,
    val playerText: String,
    val check: CheckResult? = null,
    val healthResource: String? = null,
    val recentNarrative: List<String> = emptyList(),
    val playerSheet: String? = null,
    val ruleSnippets: List<String> = emptyList(),
    val chapterSummary: String? = null,
    /** Texto privado de NPCs da cena (ver DossierBook.contextFor); só o que a cena exige (8.5.1). */
    val npcPrivate: List<String> = emptyList(),
    val checkMenu: String? = null,
    val resolving: Pending? = null,
    val budgetTokens: Int = 5000,
    /**
     * 6.2.2: o pedido vai para o narrador local (prompt de sistema enxuto). O custo do sistema passa a ser o do
     * [MasterPromptLite] e as seções são medidas pelo contador do modelo local ([TokenEstimator.estimateLocal]).
     */
    val lite: Boolean = false,
    /** IDs de NPCs realmente presentes na cena, para não vazar estado de toda a campanha. */
    val sceneNpcIds: Set<String> = emptySet(),
    val worldContext: String? = null,
    val generationPreferences: String? = null,
    /** Relógios que avançaram entre a última narração e esta jogada (descanso, viagem, capítulo...); o mestre deve mostrar um sinal. */
    val advancedClockIds: Set<String> = emptySet(),
    /** Relógios que cruzaram a metade nesta janela; evita repetir a mesma pista em avanços posteriores. */
    val midpointClockIds: Set<String> = emptySet(),
    /** Notas mecânicas privadas da resolução atual que a narração precisa respeitar. */
    val mechanicalNotes: List<String> = emptyList(),
    /** CP-03: briefing de retomada (ver [ResumeBriefing]); só na primeira jogada depois de abrir a campanha. */
    val resumeBriefing: String? = null,
    /** DC-05.1: trechos do documento-fonte escolhidos pelo código para esta cena (ver [SourceContext]); cortável pelo orçamento. */
    val sourceContext: String? = null,
    /** MI-20: contexto do mundo (resumos da cidade, presentes, rumores) só da cena; cortável pelo orçamento. */
    val mundoContext: String? = null,
    /** Há receitas de ofício no pacote ativo; liga o lembrete da regra 18 enquanto o fato [CRAFT_OFFER_FACT] não existe. */
    val craftOpportunity: Boolean = false,
    /** PF-04: seção do perfil do herói, só rótulos (ver [PerfilNarrador]); cortável pelo orçamento, mas é a primeira das opcionais. */
    val perfil: String? = null,
    /** Onda 1: blocos de esquema que esta cena pode usar; null = derivar do estado (compatibilidade). */
    val schemaFeatures: Set<ProposalFeature>? = null,
)

/** Fato gravado pelo mestre (record_fact) depois de oferecer a primeira oportunidade de ofício. */
const val CRAFT_OFFER_FACT = "oficio-oferecido"

object ContextAssembler {
    /** Onda 1: teto de saída do turno comum (antes herdava 1.000). Criação/capítulo têm tetos próprios. */
    const val TURN_MAX_TOKENS = 500

    // Tetos por seção em caracteres (~4 chars/token). Justificativa: orçamento externo de contexto é
    // 2.000 tok além do system; nenhuma seção sozinha pode comer o turno nem crescer com a campanha.
    internal const val CAP_SHEET_CHARS = 2_400
    internal const val CAP_MENU_CHARS = 2_000
    internal const val CAP_WORLD_CHARS = 1_600
    internal const val CAP_RESUME_CHARS = 1_200
    internal const val CAP_NPC_PRIVATE_CHARS = 1_600
    internal const val CAP_SECTION_CHARS = 1_500
    internal const val CAP_HISTORY_CHARS = 1_600

    internal fun cap(
        text: String,
        maxChars: Int,
    ): String =
        if (text.length <= maxChars) {
            text
        } else {
            text.take((maxChars - 24).coerceAtLeast(0)).trimEnd() + "\n… (trecho cortado pelo orçamento)"
        }

    private fun outcomeWord(result: CheckResult): String =
        when (result.outcome) {
            Outcome.CRITICAL_FAILURE -> "falha crítica"
            Outcome.FAILURE -> if (result.margin >= -4) "falha por pouco" else "falha clara"
            Outcome.PARTIAL_SUCCESS -> "sucesso parcial, com custo ou complicação"
            Outcome.SUCCESS -> if (result.margin <= 4) "sucesso por pouco" else "sucesso convincente"
            Outcome.CRITICAL_SUCCESS -> "sucesso crítico"
        }

    internal fun relationWord(v: Int): String =
        when {
            v >= 70 -> "devoção"
            v >= 30 -> "confiança"
            v >= 10 -> "simpatia"
            v > -10 -> "neutra"
            v > -30 -> "antipatia"
            v > -70 -> "hostilidade"
            else -> "ódio"
        }

    /** Nota privada da face sorteada. O dano, se houver, já foi aplicado pelo motor: a IA não o repete nem cita valores. */
    internal fun rollNote(e: RollEntry): String {
        val applied =
            buildList {
                if (e.damage > 0 || e.hazard != null) add("o dano")
                if (e.conditions.isNotEmpty()) add("a condição (${e.conditions.joinToString(", ")})")
            }
        val tail =
            if (applied.isEmpty()) {
                "Esta face não causa dano."
            } else {
                "O motor JÁ aplicou ${applied.joinToString(
                    " e ",
                )}: não proponha damage nem add_condition para isso nem cite valores; descreva o ferimento e o efeito só em palavras."
            }
        return "Nota privada para este resultado (siga-a; narre sem números): ${e.text}. $tail"
    }

    /** Só a nota privada que corresponde ao resultado: a outra nunca volta para a IA, para não vazar. */
    internal fun notesFor(
        req: CheckRequest,
        o: Outcome,
    ): String =
        when (o) {
            Outcome.SUCCESS, Outcome.CRITICAL_SUCCESS ->
                "Nota privada do seu pedido para este resultado (siga-a; não revele nada além dela): ${req.onSuccess}"
            Outcome.FAILURE, Outcome.CRITICAL_FAILURE ->
                "Nota privada do seu pedido para este resultado (siga-a): ${req.onFailure}. " +
                    "Não revele o que o personagem deixou de perceber nem avise que perdeu algo; a história segue."
            Outcome.PARTIAL_SUCCESS ->
                (
                    req.onPartial?.let { "Nota privada para sucesso parcial (siga-a): $it" }
                        ?: "Sucesso parcial: o personagem consegue só em parte, com custo ou complicação. " +
                        "Se passasse: ${req.onSuccess}. Se falhasse: ${req.onFailure}."
                )
        }

    /** Estado de saúde só em palavras: nada de números vai para a narração. */
    internal fun healthWord(
        e: Entity,
        resource: String?,
    ): String {
        if (!e.alive) return "morto"
        val r = resource?.let { e.resources[it] } ?: return "vivo"
        return when {
            r.max == 0 || r.current >= r.max -> "ileso"
            r.current * 2 > r.max -> "ferido"
            else -> "gravemente ferido"
        }
    }

    /**
     * Monta só o necessário. Sempre entram: prompt fixo, ação do jogador e resultado do teste.
     * O resto entra por prioridade enquanto couber no orçamento. Segredos de NPC não fazem parte do estado
     * canônico atual (Fase 8) e só entrariam aqui se a cena exigisse.
     */
    fun build(input: ContextInput): AiRequest {
        val s = input.state
        val resolving = input.resolving
        val required =
            buildString {
                append(if (resolving == null) "Ação do jogador: " else "Ação do jogador (antes do teste ou rolagem que você pediu): ")
                append(input.playerText.trim())
                val rolled = input.check
                if (rolled != null && resolving is PendingRoll) {
                    // Rolagem com tabela: não há sucesso nem falha; a face decide. Só a nota da face sorteada volta à IA.
                    val face = rolled.roll.dice.singleOrNull()
                    append(
                        "\nO jogador rolou '",
                    ).append(resolving.label).append("' e saiu ").append(face ?: "?").append(". Narre exatamente esse resultado.")
                    face?.let { resolving.request.table[it] }?.let { append("\n").append(rollNote(it)) }
                } else if (rolled != null) {
                    append("\nResultado decidido pelo motor para '").append(rolled.spec.label).append("': ")
                    append(
                        outcomeWord(rolled),
                    ).append(". Narre exatamente esse resultado, sem mencionar dados, totais, margens ou números de regra.")
                    if (resolving is PendingCheck) append("\n").append(resolving.resultNote ?: notesFor(resolving.request, rolled.outcome))
                }
            }
        // Uma lista explícita limita a cena aos NPCs presentes. Sem lista, preserva o contexto completo da campanha (incluindo testes e chamadas legadas).
        val sceneIds = (if (input.sceneNpcIds.isEmpty()) s.entities.keys else input.sceneNpcIds) + input.playerEntityId
        val present =
            s.entities.values.filter { it.id in sceneIds }.joinToString("\n") { e ->
                val conds = s.conditions[e.id].orEmpty()
                "- ${e.id} (${e.name}, ${if (e.id == input.playerEntityId) "jogador" else "NPC"}): ${healthWord(e, input.healthResource)}" +
                    if (conds.isEmpty()) "" else ", condições: ${conds.joinToString(", ")}"
            }
        val optional =
            listOfNotNull(
                input.perfil?.takeIf { it.isNotBlank() },
                "Personagens e estado:\n$present".takeIf { s.entities.isNotEmpty() },
                s.combat?.let { "Combate: rodada ${it.round}, vez de ${s.entities[it.current]?.name ?: it.current}" },
                s.openPromises().filter { it.npcId in sceneIds }.takeIf { it.isNotEmpty() }
                    ?.let { ps -> "Promessas em aberto:\n" + ps.joinToString("\n") { "- ${it.npcId}: ${it.text}" } },
                s.memories.filterKeys { it in sceneIds }.takeIf { it.isNotEmpty() }
                    ?.let { memories ->
                        "Memórias relevantes da cena (privadas do mestre):\n" +
                            memories.entries.joinToString("\n") { (id, notes) ->
                                "- ${s.entities[id]?.name ?: id}: ${notes.joinToString(" | ")}"
                            }
                    },
                s.relations.filterKeys { key ->
                    val pair = key.split('\u0000', limit = 2)
                    pair.size == 2 && (pair[0] in sceneIds || pair[1] in sceneIds)
                }.takeIf { it.isNotEmpty() }?.let { r ->
                    "Relações (só em palavras, nunca números):\n" +
                        r.entries.joinToString("\n") { (k, v) ->
                            val (a, b) = k.split('\u0000', limit = 2)
                            "- ${s.entities[a]?.name ?: a} em relação a ${s.entities[b]?.name ?: b}: ${relationWord(v)}"
                        }
                },
                s.clocks.values.takeIf { it.isNotEmpty() }?.let { cs ->
                    "Relógios de agenda (privado; não mostre números, só sinais no mundo):\n" +
                        cs.joinToString("\n") {
                            "- ${it.name}: ${it.filled}/${it.segments}" +
                                if (it.full && it.id in input.advancedClockIds) {
                                    " — COMPLETO nesta jogada: narre a consequência agora" +
                                        (if (it.consequence.isNotBlank()) " planejada: ${it.consequence}" else "") +
                                        (if (it.id in input.midpointClockIds && it.midClue.isNotBlank()) "; inclua também a pista da metade: ${it.midClue}" else "")
                                } else if (it.full) {
                                    " — já estava completo antes desta jogada; não repita a consequência"
                                } else if (it.id in input.midpointClockIds && it.midClue.isNotBlank() && it.filled >= it.midpoint) {
                                    " — AVANÇOU desde sua última fala e passou da metade: deixe o jogador perceber esta pista, sem números nem o nome do relógio: ${it.midClue}"
                                } else if (it.id in input.advancedClockIds) {
                                    " — AVANÇOU desde sua última fala: mostre um sinal sutil no mundo, sem números nem o nome do relógio"
                                } else {
                                    ""
                                }
                        }
                },
                s.facts.takeIf { it.isNotEmpty() }
                    ?.let { f -> "Fatos registrados:\n" + f.entries.joinToString("\n") { "- ${it.key}: ${it.value}" } },
                s.additionalRules.values.takeIf { it.isNotEmpty() }?.let { rules ->
                    "Adaptações da campanha (nunca trate como regra oficial):\n" +
                        rules.joinToString("\n") { rule ->
                            val status = if (rule.approved) "APROVADA — efeito ativo" else "PENDENTE — não aplique ainda"
                            "- ${rule.name} [$status]: ${rule.description}; efeitos ${rule.effects}; limite ${rule.limit}"
                        }
                },
                s.knowledge.values.takeIf { it.isNotEmpty() }
                    ?.let {
                            k ->
                        "O jogador sabe:\n" + k.joinToString("\n") { "- ${it.text}" + if (it.believed) " (apenas acreditado)" else "" }
                    },
                input.ruleSnippets.takeIf { it.isNotEmpty() }?.let { "Regras relevantes:\n" + it.joinToString("\n") },
                input.chapterSummary?.takeIf { it.isNotBlank() }?.let { "Resumo do capítulo:\n$it" },
                input.sourceContext?.takeIf { it.isNotBlank() },
                input.mundoContext?.takeIf { it.isNotBlank() },
                input.generationPreferences?.takeIf { it.isNotBlank() },
                input.recentNarrative.takeIf { it.isNotEmpty() }?.let { scenes ->
                    // Onda 1: última cena quase inteira, anteriores em lead curto; nunca cresce com a campanha.
                    val last5 = scenes.takeLast(5)
                    val parts =
                        last5.mapIndexed { i, scene ->
                            if (i == last5.lastIndex) cap(scene, 900) else ExtractiveText.lead(scene, 160)
                        }.filter { it.isNotBlank() }
                    cap("Últimas cenas:\n" + parts.joinToString("\n"), CAP_HISTORY_CHARS)
                },
            )
        // Sempre entram (não são cortadas pelo orçamento): ficha, menu, cena e contexto privado relevante.
        val always =
            listOfNotNull(
                input.playerSheet?.takeIf { it.isNotBlank() }?.let { cap(it, CAP_SHEET_CHARS) },
                input.checkMenu?.takeIf { it.isNotBlank() }?.let { cap(it, CAP_MENU_CHARS) },
                input.worldContext?.takeIf { it.isNotBlank() }?.let { cap(it, CAP_WORLD_CHARS) },
                input.resumeBriefing?.takeIf { it.isNotBlank() }?.let { cap(it, CAP_RESUME_CHARS) },
                if (input.craftOpportunity && resolving == null && s.combat == null && CRAFT_OFFER_FACT !in s.facts) {
                    "Lembrete (regra 18): você ainda não ofereceu ao jogador uma oportunidade de ofício nesta campanha. Se a cena permitir, ofereça uma agora, na narração, e envie record_fact com key \"$CRAFT_OFFER_FACT\" e value \"sim\"; se não couber, deixe para a próxima cena."
                } else {
                    null
                },
                input.mechanicalNotes.takeIf { it.isNotEmpty() }
                    ?.let { "Notas mecânicas desta resolução (obrigatórias; não exponha termos técnicos):\n" + it.joinToString("\n") { note -> "- $note" } },
            ) + listOfNotNull(
                input.npcPrivate.takeIf { it.isNotEmpty() }?.let { cap(it.joinToString("\n\n"), CAP_NPC_PRIVATE_CHARS) },
            )
        val count: (String) -> Int = if (input.lite) TokenEstimator::estimateLocal else TokenEstimator::estimate
        val features = input.schemaFeatures ?: deriveFeatures(input)
        val system = MasterPrompt.systemFor(features)
        val systemCost = if (input.lite) MasterPromptLite.estimatedTokens() else TokenEstimator.estimate(system)
        var used = systemCost + count(required) + always.sumOf { count(it) }
        val kept = mutableListOf<String>()
        for (rawSection in optional) {
            // Onda 1: teto por seção e truncamento para caber, em vez de tudo-ou-nada.
            val section = cap(rawSection, CAP_SECTION_CHARS)
            val cost = count(section)
            val remaining = input.budgetTokens - used
            when {
                cost <= remaining -> {
                    kept += section
                    used += cost
                }
                remaining >= 80 -> {
                    val truncated = cap(section, remaining * 4)
                    kept += truncated
                    used += count(truncated)
                }
            }
        }
        val user = (always + kept + required).joinToString("\n\n")
        return AiRequest(
            listOf(AiMessage(Role.SYSTEM, system), AiMessage(Role.USER, user)),
            maxTokens = TURN_MAX_TOKENS,
        )
    }
    /** Sinais determinísticos da cena quando quem chama não informa os blocos (compatibilidade/testes). */
    internal fun deriveFeatures(input: ContextInput): Set<ProposalFeature> {
        val s = input.state
        val haystack =
            listOfNotNull(
                input.playerText, input.worldContext, input.mundoContext, input.perfil, input.chapterSummary,
            ).joinToString(" ").lowercase()
        return buildSet {
            if (input.checkMenu != null && input.resolving == null) add(ProposalFeature.CHECK_ROLL)
            if (input.checkMenu?.contains("poder", ignoreCase = true) == true) add(ProposalFeature.POWER)
            if (s.combat == null) {
                add(ProposalFeature.COMBAT_NPC)
                add(ProposalFeature.QUEST)
            }
            if (s.combat?.current == input.playerEntityId) add(ProposalFeature.ATTACK)
            if (input.sceneNpcIds.isNotEmpty() || s.entities.size > 1) add(ProposalFeature.MILESTONE)
            if (s.currentPlaceId != null) {
                add(ProposalFeature.WANTED_RELIC)
                add(ProposalFeature.RUMOR_FAME)
            }
            if ("lenda" in haystack) add(ProposalFeature.LEGEND)
            if (input.craftOpportunity && input.resolving == null && s.combat == null && CRAFT_OFFER_FACT !in s.facts) {
                add(ProposalFeature.CRAFT)
            }
        }
    }
}
