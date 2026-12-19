package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.NpcKnowledgeVisibility
import dev.rpgsolo.engine.npcSocialInteractionKey

/** Um rumor candidato é sempre texto já existente em fato conhecido pelo NPC; nunca é criado pelo seletor. */
data class NpcRumorCandidate(
    val npcId: String,
    val factKey: String,
    val text: String,
    val topicId: String,
    val placeId: String,
    val relevance: Int,
)

/**
 * PF-07.4.1: seleção determinística de fatos públicos que um NPC pode transformar em rumor.
 * O NPC precisa estar vivo e explicitamente presente; conhecimento privado, de outro local ou sem tópico não circula.
 */
object NpcRumorSelection {
    const val MAX_RUMORS = 5
    private const val PROFESSION_RELEVANCE = 3
    private const val ROLE_RELEVANCE = 2
    private const val ORIGIN_RELEVANCE = 1
    private const val LOCAL_RELEVANCE = 0

    fun select(
        state: GameState,
        npcId: String,
        heroId: String,
        maxResults: Int = 3,
    ): List<NpcRumorCandidate> {
        if (maxResults <= 0) return emptyList()
        val hero = state.entities[heroId] ?: return emptyList()
        if (hero.kind != EntityKind.PLAYER || !hero.alive) return emptyList()
        val npc = state.entities[npcId] ?: return emptyList()
        if (npc.kind != EntityKind.NPC || !npc.alive) return emptyList()
        val placeId = state.currentPlaceId ?: return emptyList()
        val dossier = state.npcDossiers[npcId] ?: return emptyList()
        if (dossier.presentPlaceId != placeId) return emptyList()

        val identity = dossier.structuredIdentity
        val relevanceByTopic =
            buildMap {
                identity.professionId.takeIf { it.isNotBlank() }?.let { put(it, PROFESSION_RELEVANCE) }
                identity.roleId.takeIf { it.isNotBlank() }?.let { put(it, maxOf(get(it) ?: 0, ROLE_RELEVANCE)) }
                identity.originId.takeIf { it.isNotBlank() }?.let { put(it, maxOf(get(it) ?: 0, ORIGIN_RELEVANCE)) }
                put("local", maxOf(get("local") ?: 0, LOCAL_RELEVANCE))
            }
        return dossier.knowledge.mapNotNull { reference ->
            if (reference.visibility != NpcKnowledgeVisibility.PUBLIC || reference.placeId != placeId) return@mapNotNull null
            if (reference.factKey in state.knowledge) return@mapNotNull null
            val shareKey = npcSocialInteractionKey(npcId, heroId, "rumor:${reference.factKey}")
            if (shareKey in state.npcSocialInteractions) return@mapNotNull null
            val topic = reference.rumorTopicId ?: return@mapNotNull null
            val relevance = relevanceByTopic[topic] ?: return@mapNotNull null
            val text = state.facts[reference.factKey]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NpcRumorCandidate(npcId, reference.factKey, text, topic, placeId, relevance)
        }.sortedWith(compareByDescending<NpcRumorCandidate> { it.relevance }.thenBy { it.factKey })
            .take(maxResults.coerceAtMost(MAX_RUMORS))
    }
}
