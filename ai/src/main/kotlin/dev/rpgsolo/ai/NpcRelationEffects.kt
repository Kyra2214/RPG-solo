package dev.rpgsolo.ai

import dev.rpgsolo.engine.ChangeRelation
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.NpcSocialInteractionRecord
import dev.rpgsolo.engine.RecordNpcSocialInteraction
import dev.rpgsolo.engine.npcSocialInteractionKey

/** Ação confirmada pelo jogo; a narração não escolhe nem aplica estes gatilhos sozinha. */
enum class NpcSocialInteraction {
    PROFESSIONAL_GREETING,
    PROFESSIONAL_HELP,
    PROFESSIONAL_INSULT,
}

data class NpcRelationEffectRule(
    val id: String,
    val interaction: NpcSocialInteraction,
    val identityRule: NpcInitialReactionRule,
    /** Variação explícita conforme a relação já registrada. Zero = sem mudança. */
    val deltaByTone: Map<NpcReactionTone, Int>,
    val reason: String,
)

data class NpcRelationEffectPlan(
    val ruleId: String,
    val npcId: String,
    val heroId: String,
    val tone: NpcReactionTone,
    val delta: Int,
    val reason: String,
    val commands: List<dev.rpgsolo.engine.Command>,
)

/**
 * PF-07.3.2: traduz apenas interações confirmadas em mudanças relacionais explícitas.
 * Usa ChangeRelation do motor e grava chave idempotente no mesmo lote.
 */
object NpcRelationEffects {
    private val greeting =
        mapOf(
            NpcReactionTone.PROFESSIONAL_RECOGNITION to 2,
            NpcReactionTone.PROFESSIONAL_WARMTH to 1,
            NpcReactionTone.PROFESSIONAL_RESERVE to 0,
        )
    private val help =
        mapOf(
            NpcReactionTone.PROFESSIONAL_RECOGNITION to 4,
            NpcReactionTone.PROFESSIONAL_WARMTH to 3,
            NpcReactionTone.PROFESSIONAL_RESERVE to 1,
        )
    private val insult =
        mapOf(
            NpcReactionTone.PROFESSIONAL_RECOGNITION to -4,
            NpcReactionTone.PROFESSIONAL_WARMTH to -5,
            NpcReactionTone.PROFESSIONAL_RESERVE to -3,
        )

    /** Valores iniciais propostos: pequenos deltas, limitados pelo motor a -100..100. */
    val DEFAULT_RULES: List<NpcRelationEffectRule> =
        listOf("ferreiro", "cacador", "curandeiro", "mercador", "soldado", "ladino").flatMap { profession ->
            val identity =
                NpcInitialReactionRule(
                    id = "mesmo-oficio-$profession",
                    heroProfessionId = profession,
                    npcProfessionId = profession,
                    guidance = "Reconhecimento de prática profissional compartilhada.",
                )
            listOf(
                NpcRelationEffectRule(
                    "saudacao-profissional-$profession",
                    NpcSocialInteraction.PROFESSIONAL_GREETING,
                    identity,
                    greeting,
                    "saudação profissional",
                ),
                NpcRelationEffectRule(
                    "ajuda-profissional-$profession",
                    NpcSocialInteraction.PROFESSIONAL_HELP,
                    identity,
                    help,
                    "ajuda profissional",
                ),
                NpcRelationEffectRule(
                    "insulto-profissional-$profession",
                    NpcSocialInteraction.PROFESSIONAL_INSULT,
                    identity,
                    insult,
                    "ofensa profissional",
                ),
            )
        }

    fun plan(
        state: GameState,
        heroId: String,
        npcId: String,
        profile: PerfilPersonagem,
        interaction: NpcSocialInteraction,
        interactionId: String,
        rules: List<NpcRelationEffectRule> = DEFAULT_RULES,
    ): NpcRelationEffectPlan? {
        if (interactionId.isBlank() || interactionId.length > 80 || interactionId != interactionId.trim()) return null
        val recordKey = npcSocialInteractionKey(npcId, heroId, interactionId)
        if (recordKey in state.npcSocialInteractions) return null
        val matched =
            rules.firstNotNullOfOrNull { rule ->
                if (rule.interaction != interaction) return@firstNotNullOfOrNull null
                val reaction =
                    NpcInitialReaction.resolve(state, heroId, npcId, profile, listOf(rule.identityRule))
                        ?: return@firstNotNullOfOrNull null
                val configuredDelta = rule.deltaByTone[reaction.tone] ?: return@firstNotNullOfOrNull null
                val old = state.relations["$npcId\u0000$heroId"] ?: 0
                val next = (old + configuredDelta).coerceIn(-100, 100)
                val delta = next - old
                if (delta == 0) return@firstNotNullOfOrNull null
                val reason = "${rule.reason} [${rule.id}]"
                val record =
                    NpcSocialInteractionRecord(
                        key = recordKey,
                        npcId = npcId,
                        heroId = heroId,
                        interactionId = interactionId,
                        kind = interaction.name,
                        placeId = reaction.placeId,
                    )
                NpcRelationEffectPlan(
                    rule.id,
                    npcId,
                    heroId,
                    reaction.tone,
                    delta,
                    reason,
                    listOf(
                        ChangeRelation(npcId, heroId, delta, reason),
                        RecordNpcSocialInteraction(record),
                    ),
                )
            }
        return matched
    }
}
