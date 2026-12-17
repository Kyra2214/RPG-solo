package dev.rpgsolo.engine

import kotlinx.serialization.Serializable

/** PF-07.1.1: dados editoriais explícitos; IDs vazios significam desconhecido, nunca inferido da prosa. */
@Serializable
data class NpcStructuredIdentity(
    val originId: String = "",
    val roleId: String = "",
    val professionId: String = "",
    val originPublic: Boolean = false,
    val rolePublic: Boolean = false,
    val professionPublic: Boolean = false,
)

/** Visibilidade do conhecimento atribuído ao NPC; privado é o padrão seguro. */
@Serializable
enum class NpcKnowledgeVisibility { PUBLIC, PRIVATE }

/** Referência a fato já registrado na campanha; não duplica nem inventa o texto do fato. */
@Serializable
data class NpcKnowledgeReference(
    val factKey: String,
    val visibility: NpcKnowledgeVisibility = NpcKnowledgeVisibility.PRIVATE,
    val placeId: String? = null,
    /** PF-07.4.1: assunto editorial explícito do rumor; null = fato não selecionável como boato. */
    val rumorTopicId: String? = null,
)

/** Fase 8.1.3: segredo ou informação falsa de um NPC. [falseInfo] = o NPC acredita/diz algo que não é verdade. */
@Serializable
data class Secret(val id: String, val text: String, val falseInfo: Boolean = false)

/**
 * Fase 8.1: dossiê PRIVADO de NPC. Não existe tela para ele; o jogador só vê o que descobriu.
 * Fica fora do [GameState]: só vai para a IA quando a cena exige (8.5.1).
 */
@Serializable
data class NpcDossier(
    val npcId: String,
    val personality: String = "",
    val goals: List<String> = emptyList(),
    val motivations: List<String> = emptyList(),
    /** outro id -> natureza da relação (aliado, rival, deve favor...). */
    val relations: Map<String, String> = emptyMap(),
    val secrets: List<Secret> = emptyList(),
    /** Identidade própria do NPC, definida pelo Mestre ao apresentá-lo (nome completo, origem, ofício...). Só o Mestre vê até o jogador assumir o NPC. */
    val identity: String = "",
    /** Idade do NPC em anos, escolhida pelo Mestre; vira a idade do herói se o jogador assumir o NPC. 0 = não definida. */
    val age: Int = 0,
    val sex: String = "",
    /** Classe de longevidade do povo do NPC (ex.: `humana`); vazio = usa a do herói anterior. */
    val longevityClass: String = "",
    /** O que qualquer um vê ao conhecer o NPC (aparência, idade aparente). Aparece para o jogador desde a apresentação. */
    val publicInfo: List<String> = emptyList(),
    /** PF-07.1.1: identidade por IDs editoriais explícitos; vazia em dossiês/campanhas anteriores. */
    val structuredIdentity: NpcStructuredIdentity = NpcStructuredIdentity(),
    /** PF-07.1.1: fatos da campanha que este NPC conhece; a visibilidade nunca é inferida. */
    val knowledge: List<NpcKnowledgeReference> = emptyList(),
    /** PF-07.3.1: presença física explícita do NPC; null = local desconhecido/não confirmado. */
    val presentPlaceId: String? = null,
)

/** Validação local do novo modelo; a existência de factKey/placeId é validada pelo motor contra o estado. */
fun NpcDossier.structuredDataProblems(): List<String> =
    buildList {
        val identityValues =
            listOf(
                "origem" to structuredIdentity.originId,
                "papel" to structuredIdentity.roleId,
                "profissão" to structuredIdentity.professionId,
            )
        if (identityValues.any {
                    (_, id) ->
                id.length > 80 || id != id.trim()
            }
        ) {
            add("IDs de identidade devem ter até 80 caracteres e não conter espaços externos")
        }
        if (structuredIdentity.originPublic && structuredIdentity.originId.isBlank()) add("origem pública exige um ID de origem")
        if (structuredIdentity.rolePublic && structuredIdentity.roleId.isBlank()) add("papel público exige um ID de papel")
        if (structuredIdentity.professionPublic && structuredIdentity.professionId.isBlank()) {
            add(
                "profissão pública exige um ID de profissão",
            )
        }
        if (presentPlaceId != null && (presentPlaceId.isBlank() || presentPlaceId.length > 80 || presentPlaceId != presentPlaceId.trim())) {
            add("local de presença do NPC inválido")
        }
        if (knowledge.size > MAX_KNOWLEDGE_REFERENCES) add("conhecimento do NPC excede $MAX_KNOWLEDGE_REFERENCES referências")
        if (knowledge.any { it.factKey.isBlank() || it.factKey.length > 160 || it.factKey != it.factKey.trim() }) {
            add("referência de conhecimento exige chave de fato válida")
        }
        if (knowledge.map { it.factKey }.distinct().size != knowledge.size) add("referência de conhecimento duplicada")
        if (knowledge.any {
                it.rumorTopicId != null && (it.rumorTopicId.isBlank() || it.rumorTopicId.length > 80 || it.rumorTopicId != it.rumorTopicId.trim())
            }
        ) {
            add("referência de rumor contém tópico inválido")
        }
        if (knowledge.any { it.placeId != null && (it.placeId.isBlank() || it.placeId.length > 80 || it.placeId != it.placeId.trim()) }) {
            add("referência de conhecimento contém ID de local inválido")
        }
    }

const val MAX_KNOWLEDGE_REFERENCES = 100

class DossierBook {
    private val dossiers = mutableMapOf<String, NpcDossier>()

    fun put(d: NpcDossier) {
        dossiers[d.npcId] = d
    }

    fun get(npcId: String): NpcDossier? = dossiers[npcId]

    /**
     * Texto privado para a IA (8.5): só dos NPCs presentes na cena e só com os segredos que [exposed] pede
     * (cena que exige) ou que o motor liberou. Segredo não liberado ainda vai marcado como proibido de revelar.
     */
    fun contextFor(
        sceneNpcIds: Collection<String>,
        exposed: Set<String> = emptySet(),
        released: Set<String> = emptySet(),
    ): List<String> =
        sceneNpcIds.mapNotNull { dossiers[it] }.map { d ->
            buildString {
                append("NPC ${d.npcId}")
                if (d.identity.isNotBlank()) append(" (${d.identity})")
                if (d.age > 0) append(", ${d.age} anos")
                if (d.sex.isNotBlank()) append(", ${d.sex}")
                if (d.personality.isNotBlank()) append(": ${d.personality}")
                if (d.goals.isNotEmpty()) append("; objetivos: ${d.goals.joinToString(", ")}")
                if (d.motivations.isNotEmpty()) append("; motivações: ${d.motivations.joinToString(", ")}")
                if (d.relations.isNotEmpty()) {
                    append("; relações conhecidas pelo mestre: ")
                    append(
                        d.relations.toSortedMap().entries.joinToString("; ") { (otherId, relation) ->
                            "$otherId: $relation"
                        },
                    )
                }
                d.secrets.filter { it.id in exposed || it.id in released }.forEach {
                    val label = if (it.id in released) "liberado ao jogador" else "NÃO revelar sem o motor liberar"
                    append("\n  segredo ($label)${if (it.falseInfo) " [informação falsa]" else ""}: ${it.text}")
                }
            }
        }
}

/** Níveis de informação que um teste de análise pode liberar (8.4.3), do mais vago ao mais detalhado. */
data class RevealPlan(
    val npcId: String,
    /** Atributo/perícia que o personagem precisa ter (8.4.1). */
    val requiredStat: String,
    /** Teste definido pelo pacote (8.4.2). */
    val check: CheckSpec,
    /** Textos por nível: estimativa, condição, detalhe... */
    val levels: List<String>,
)

sealed interface RevealResult {
    data class Revealed(val outcome: Outcome, val levelsReleased: Int, val texts: List<String>) : RevealResult

    data class NotAllowed(val reason: String) : RevealResult
}

object Reveal {
    /**
     * Registra um segredo no diário somente depois de o motor resolver um teste como sucesso parcial ou melhor.
     * O texto nunca é retornado por esta função; passa ao contexto da IA pelo conhecimento já registrado.
     */
    fun discoverSecret(
        session: CampaignSession,
        playerId: String,
        npcId: String,
        secretId: String,
        result: CheckResult,
    ): ExecResult? {
        if (result.outcome !in setOf(Outcome.PARTIAL_SUCCESS, Outcome.SUCCESS, Outcome.CRITICAL_SUCCESS)) return null
        val player = session.state.entities[playerId] ?: return ExecResult.Rejected("personagem inexistente: $playerId", 0)
        if (!player.alive) return ExecResult.Rejected("personagem está morto", 0)
        val dossier = session.state.npcDossiers[npcId] ?: return ExecResult.Rejected("dossiê inexistente: $npcId", 0)
        val secret =
            dossier.secrets.firstOrNull { it.id == secretId }
                ?: return ExecResult.Rejected("segredo inexistente: $secretId", 0)
        val key = "npc-secret:$npcId:$secretId"
        if (session.state.knowledge.containsKey(key)) return null
        return session.execute(LearnKnowledge(key, secret.text, "teste:${result.spec.label}", secret.falseInfo))
    }

    /** Descobre o segredo do local atual após sucesso parcial ou melhor; o texto vai ao diário do jogador. */
    fun discoverPlaceSecret(
        session: CampaignSession,
        playerId: String,
        placeId: String,
        result: CheckResult,
    ): ExecResult? {
        if (result.outcome !in setOf(Outcome.PARTIAL_SUCCESS, Outcome.SUCCESS, Outcome.CRITICAL_SUCCESS)) return null
        val player = session.state.entities[playerId] ?: return ExecResult.Rejected("personagem inexistente: $playerId", 0)
        if (!player.alive) return ExecResult.Rejected("personagem está morto", 0)
        if (session.state.currentPlaceId != placeId || placeId !in session.state.knownPlaces) {
            return ExecResult.Rejected("o personagem não está neste local descoberto", 0)
        }
        val place = session.state.places[placeId] ?: return ExecResult.Rejected("local inexistente: $placeId", 0)
        if (place.secret.isBlank()) return ExecResult.Rejected("local sem segredo", 0)
        val key = "place-secret:$placeId"
        if (session.state.knowledge.containsKey(key)) return null
        return session.execute(LearnKnowledge(key, place.secret, "teste:${result.spec.label}", false))
    }

    private fun levelsFor(o: Outcome) =
        when (o) {
            Outcome.CRITICAL_FAILURE, Outcome.FAILURE -> 0
            Outcome.PARTIAL_SUCCESS -> 1
            Outcome.SUCCESS -> 2
            Outcome.CRITICAL_SUCCESS -> 3
        }

    /**
     * Verifica a habilidade, rola pelo motor e registra como conhecimento só o nível liberado.
     * A IA narra apenas o que sair em `texts` (8.4.4). Sem a habilidade, nada é rolado.
     */
    fun run(
        session: CampaignSession,
        playerId: String,
        plan: RevealPlan,
    ): RevealResult {
        val player = session.state.entities[playerId] ?: return RevealResult.NotAllowed("personagem inexistente: $playerId")
        if (!player.alive) return RevealResult.NotAllowed("${player.name} está morto")
        if (!plan.requiredStat.let { player.stats.containsKey(it) }) {
            return RevealResult.NotAllowed("${player.name} não tem ${plan.requiredStat}")
        }
        val npc = session.state.entities[plan.npcId] ?: return RevealResult.NotAllowed("entidade inexistente: ${plan.npcId}")

        val result = session.check(plan.check)
        val n = minOf(levelsFor(result.outcome), plan.levels.size)
        val texts = plan.levels.take(n)
        if (texts.isNotEmpty()) {
            val cmds =
                texts.mapIndexed { i, t ->
                    LearnKnowledge("analise:${npc.id}:${i + 1}", t, "teste:${plan.check.label}")
                }
            // Cada nível já descoberto antes é ignorado em vez de falhar o lote.
            val novos = cmds.filter { session.state.knowledge[it.key] == null }
            if (novos.isNotEmpty()) session.executeAll(novos)
        }
        return RevealResult.Revealed(result.outcome, n, texts)
    }
}

/** Fase 8.3.2: diário automático, só com o que o jogador descobriu. Informação falsa aparece como crença. */
fun journal(state: GameState): List<String> {
    val discoveries =
        state.knowledge.values.sortedBy { it.key }.map {
            if (it.believed) "${it.text} (acreditado; fonte: ${it.source})" else "${it.text} (fonte: ${it.source})"
        }
    val places =
        state.knownPlaces.mapNotNull { id ->
            state.places[id]?.let { place ->
                "Lugar descoberto: ${place.name}" +
                    place.description.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
            }
        }.sorted()
    return (discoveries + places).distinct()
}

/**
 * M-04: o que o jogador pode ver da ficha de [id]. Enquanto for só um NPC, atributos, perícias, recursos, traços,
 * habilidades, conceito, inventário e equipamento ficam `null` (só o mestre os conhece); o jogador vê o nome, se
 * está vivo e o que descobriu em [discovered]. Depois de [AssumeNpc] ([assumed] = true) a ficha vem completa.
 * Os campos ocultos são `null`, nunca vazios, para a interface não confundir "oculto" com "sem nada".
 */
data class NpcSheetView(
    val id: String,
    val name: String,
    val alive: Boolean,
    val assumed: Boolean,
    /** Conhecimento já registrado sobre o NPC (análises e segredos descobertos), em ordem estável. */
    val discovered: List<String>,
    val level: Int? = null,
    val xp: Int? = null,
    val stats: Map<String, Int>? = null,
    val skills: Map<String, Int>? = null,
    val resources: Map<String, Resource>? = null,
    val traits: List<String>? = null,
    val abilities: Set<String>? = null,
    val concept: String? = null,
    val inventory: Map<String, Int>? = null,
    val equipped: Map<String, String>? = null,
    /** O que o jogador pode ver desde a apresentação (aparência, idade aparente). */
    val publicInfo: List<String> = emptyList(),
    /** Só depois de assumir o NPC: identidade, idade, sexo, personalidade, objetivos, motivações e segredos. */
    val identity: String? = null,
    val age: Int? = null,
    val sex: String? = null,
    val personality: String? = null,
    val goals: List<String>? = null,
    val motivations: List<String>? = null,
    val secrets: List<String>? = null,
)

/** Visão da ficha de [id] para o jogador (M-04); `null` se a entidade não existe. Nunca inclui o dossiê. */
fun GameState.npcSheet(id: String): NpcSheetView? {
    val ent = entities[id] ?: return null
    val discovered =
        knowledge.entries
            .filter { (key, _) -> key.startsWith("analise:$id:") || key.startsWith("npc-secret:$id:") }
            .sortedBy { it.key }
            .map { it.value.text }
    val assumed = ent.kind == EntityKind.PLAYER
    val dossier = npcDossiers[id]
    val publicInfo = dossier?.publicInfo.orEmpty()
    if (!assumed) {
        return NpcSheetView(ent.id, ent.name, ent.alive, assumed = false, discovered = discovered, publicInfo = publicInfo)
    }
    return NpcSheetView(
        id = ent.id,
        name = ent.name,
        alive = ent.alive,
        assumed = true,
        discovered = discovered,
        level = ent.level,
        xp = ent.xp,
        stats = ent.stats,
        skills = ent.skills,
        resources = ent.resources,
        traits = ent.traits,
        abilities = ent.abilities,
        concept = ent.concept,
        inventory = inventory[ent.id].orEmpty(),
        equipped = equipped[ent.id].orEmpty(),
        publicInfo = publicInfo,
        identity = dossier?.identity?.takeIf { it.isNotBlank() },
        age = dossier?.age?.takeIf { it > 0 },
        sex = dossier?.sex?.takeIf { it.isNotBlank() },
        personality = dossier?.personality?.takeIf { it.isNotBlank() },
        goals = dossier?.goals,
        motivations = dossier?.motivations,
        secrets = dossier?.secrets?.map { it.text },
    )
}

/** PF-07.3.2: chave idempotente de uma interação social confirmada. */
@Serializable
data class NpcSocialInteractionRecord(
    val key: String,
    val npcId: String,
    val heroId: String,
    val interactionId: String,
    val kind: String,
    val placeId: String,
)

/** Chave estável para idempotência de interações NPC→herói. */
fun npcSocialInteractionKey(
    npcId: String,
    heroId: String,
    interactionId: String,
): String = "npc-social:${npcId.length}:$npcId:${heroId.length}:$heroId:$interactionId"
