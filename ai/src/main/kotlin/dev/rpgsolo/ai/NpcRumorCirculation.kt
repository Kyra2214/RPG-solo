package dev.rpgsolo.ai

import dev.rpgsolo.engine.Command
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.LearnKnowledge
import dev.rpgsolo.engine.NpcSocialInteractionRecord
import dev.rpgsolo.engine.RecordNpcSocialInteraction
import dev.rpgsolo.engine.npcSocialInteractionKey

data class NpcRumorSharePlan(
    val candidate: NpcRumorCandidate,
    val commands: List<Command>,
)

/**
 * PF-07.4.2: transforma um candidato existente em rumor ouvido pelo jogador.
 * O texto é aprendido como acreditado/não confirmado; compartilhar e registrar idempotência é atômico.
 */
object NpcRumorCirculation {
    fun plan(state: GameState, npcId: String, heroId: String): NpcRumorSharePlan? {
        val hero = state.entities[heroId] ?: return null
        if (hero.kind != dev.rpgsolo.engine.EntityKind.PLAYER || !hero.alive) return null
        val candidate = NpcRumorSelection.select(state, npcId, heroId, 1).firstOrNull() ?: return null
        val interactionId = "rumor:${candidate.factKey}"
        if (interactionId.length > 180) return null
        val record = NpcSocialInteractionRecord(
            key = npcSocialInteractionKey(npcId, heroId, interactionId),
            npcId = npcId,
            heroId = heroId,
            interactionId = interactionId,
            kind = "RUMOR_SHARED",
            placeId = candidate.placeId,
        )
        return NpcRumorSharePlan(
            candidate,
            listOf(
                LearnKnowledge(candidate.factKey, candidate.text, "npc-rumor:$npcId", believed = true),
                RecordNpcSocialInteraction(record),
            ),
        )
    }
}
