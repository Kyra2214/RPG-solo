package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.NpcKnowledgeVisibility
import dev.rpgsolo.engine.NpcStructuredIdentity

/** PF-07.3.1: reação social descritiva. Não altera relação, bônus, fatos ou estado. */
enum class NpcReactionTone {
    PROFESSIONAL_RECOGNITION,
    PROFESSIONAL_WARMTH,
    PROFESSIONAL_RESERVE,
}

/**
 * Regra editorial por IDs exatos. Campos nulos não participam da correspondência.
 * Para dimensões do herói, a regra exige que o NPC tenha a referência de conhecimento correspondente.
 */
data class NpcInitialReactionRule(
    val id: String,
    val heroOriginId: String? = null,
    val heroRoleId: String? = null,
    val heroProfessionId: String? = null,
    val npcOriginId: String? = null,
    val npcRoleId: String? = null,
    val npcProfessionId: String? = null,
    val tone: NpcReactionTone = NpcReactionTone.PROFESSIONAL_RECOGNITION,
    val guidance: String,
) {
    init {
        require(id.isNotBlank())
        require(listOf(heroOriginId, heroRoleId, heroProfessionId).any { !it.isNullOrBlank() })
        require(listOf(npcOriginId, npcRoleId, npcProfessionId).any { !it.isNullOrBlank() })
        require(guidance.isNotBlank())
    }
}

data class NpcReactionKnownFact(
    val key: String,
    val text: String,
    val visibility: NpcKnowledgeVisibility,
)

/** Resultado calculado somente para NPC vivo explicitamente presente no local atual. */
data class NpcInitialReactionResult(
    val ruleId: String,
    val npcId: String,
    val heroId: String,
    val placeId: String,
    val placeName: String,
    val tone: NpcReactionTone,
    val guidance: String,
    val recordedRelation: Int,
    val knownFacts: List<NpcReactionKnownFact>,
) {
    /** Contexto privado do mestre; fatos privados nunca podem ser apresentados como conhecimento público. */
    fun contextText(): String =
        buildString {
            append("Reação inicial por regra explícita ").append(ruleId).append(": ").append(tone.name)
            append(". Local confirmado: ").append(placeName).append(". Relação já registrada NPC→herói: ").append(recordedRelation)
            append(". Orientação: ").append(guidance)
            if (knownFacts.isNotEmpty()) {
                append(". Conhecimento atribuído ao NPC: ")
                append(
                    knownFacts.joinToString("; ") {
                        "${it.key}=${it.text}" + if (it.visibility == NpcKnowledgeVisibility.PRIVATE) " [PRIVADO: não revelar ao jogador]" else " [público]"
                    },
                )
            }
            append(". Não criar fatos, não alterar relação e não transformar orientação em bônus.")
        }
}

object NpcInitialReaction {
    /**
     * Primeiro lote editorial PF-07.3.1: reconhecimento profissional entre personagens do mesmo ofício.
     * A regra só dispara quando o NPC conhece explicitamente o ofício do herói e está marcado no local atual.
     */
    val DEFAULT_RULES: List<NpcInitialReactionRule> =
        listOf("ferreiro", "cacador", "curandeiro", "mercador", "soldado", "ladino").map { profession ->
            NpcInitialReactionRule(
                id = "mesmo-oficio-$profession",
                heroProfessionId = profession,
                npcProfessionId = profession,
                guidance = "O NPC reconhece a prática profissional compartilhada; adapte a cordialidade à personalidade e à relação já registrada.",
            )
        }

    fun resolve(
        state: GameState,
        heroId: String,
        npcId: String,
        profile: PerfilPersonagem,
        rules: List<NpcInitialReactionRule> = DEFAULT_RULES,
    ): NpcInitialReactionResult? {
        val hero = state.entities[heroId] ?: return null
        if (hero.kind != EntityKind.PLAYER || !hero.alive) return null
        val npc = state.entities[npcId] ?: return null
        if (npc.kind != EntityKind.NPC || !npc.alive) return null
        val placeId = state.currentPlaceId ?: return null
        val place = state.places[placeId] ?: return null
        val dossier = state.npcDossiers[npcId] ?: return null
        if (dossier.presentPlaceId != placeId) return null

        val identity: NpcStructuredIdentity = dossier.structuredIdentity
        val heroOrigins = profile.origens.map { it.id }.toSet()
        val heroRoles = profile.papeis.map { it.id }.toSet()
        val heroProfessions = profile.oficios.map { it.id }.toSet()
        val localKnowledge = dossier.knowledge.filter { it.placeId == null || it.placeId == placeId }
        val knownKeys = localKnowledge.map { it.factKey }.filter { it in state.facts }.toSet()

        val rule =
            rules.firstOrNull { candidate ->
                (candidate.heroOriginId == null || candidate.heroOriginId in heroOrigins) &&
                    (candidate.heroRoleId == null || candidate.heroRoleId in heroRoles) &&
                    (candidate.heroProfessionId == null || candidate.heroProfessionId in heroProfessions) &&
                    (candidate.npcOriginId == null || candidate.npcOriginId == identity.originId) &&
                    (candidate.npcRoleId == null || candidate.npcRoleId == identity.roleId) &&
                    (candidate.npcProfessionId == null || candidate.npcProfessionId == identity.professionId) &&
                    (candidate.heroOriginId == null || "hero-origin:$heroId:${candidate.heroOriginId}" in knownKeys) &&
                    (candidate.heroRoleId == null || "hero-role:$heroId:${candidate.heroRoleId}" in knownKeys) &&
                    (candidate.heroProfessionId == null || "hero-profession:$heroId:${candidate.heroProfessionId}" in knownKeys)
            } ?: return null

        val relation = state.relations["$npcId\u0000$heroId"] ?: 0
        val tone =
            when {
                relation <= -30 -> NpcReactionTone.PROFESSIONAL_RESERVE
                relation >= 30 -> NpcReactionTone.PROFESSIONAL_WARMTH
                else -> rule.tone
            }
        val relationNote =
            when {
                relation <= -30 -> "O reconhecimento não apaga a hostilidade registrada."
                relation >= 30 -> "O reconhecimento é coerente com a relação positiva já registrada."
                else -> ""
            }
        val facts =
            localKnowledge.mapNotNull { reference ->
                val value = state.facts[reference.factKey] ?: return@mapNotNull null
                NpcReactionKnownFact(reference.factKey, value, reference.visibility)
            }
        return NpcInitialReactionResult(
            rule.id,
            npcId,
            heroId,
            placeId,
            place.name,
            tone,
            listOf(rule.guidance, relationNote).filter { it.isNotBlank() }.joinToString(" "),
            relation,
            facts,
        )
    }
}
