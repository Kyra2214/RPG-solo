package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.openPromises

/** Um NPC pontuado e os motivos da nota (para depuração e teste). */
data class ScoredNpc(val id: String, val score: Int, val reasons: List<String>)

/**
 * Sinais externos ao estado do motor que a pontuação usa (4.2.2). Quem monta (AppModel/mundo) preenche; vazio = sem sinal.
 * - [placeNpcIds]: NPCs que moram ou estão no local atual (ex.: do `CenaInstanciavel` da cidade).
 * - [roles]: papéis de cada NPC no mundo (ex.: `governante`, `principal`, `guardiao`).
 * - [eventNpcIds]: NPCs ligados a eventos ativos (rumor em curso, missão ativa, relógio de agenda).
 */
data class NpcSignals(
    val placeNpcIds: Set<String> = emptySet(),
    val roles: Map<String, Set<String>> = emptyMap(),
    val eventNpcIds: Set<String> = emptySet(),
)

/**
 * 4.2.2: escolhe os NPCs da cena por pontuação de relevância, no lugar da ordem alfabética (A10). Determinístico:
 * mesma entrada, mesma ordem; empate desfeito pelo id. Só NPCs vivos entram.
 *
 * Pesos (🔶 ASSUMINDO; ajustáveis na bateria da Fase 5.4):
 * - no combate +100; citado pelo jogador (nome ou id) +80;
 * - presente no local atual +40; papel × lugar: só quem está no local ganha o bônus de papel
 *   (governante/principal +10, papel de destaque +6);
 * - promessa em aberto +25 (até 2); relação forte (|v| ≥ 30) +15, marcada (|v| ≥ 10) +5;
 * - ligado a evento ativo +20; tem memória registrada +3.
 */
object NpcRelevance {
    const val IN_COMBAT = 100
    const val MENTIONED = 80
    const val AT_PLACE = 40
    const val ROLE_TOP = 10
    const val ROLE_NOTABLE = 6
    const val PROMISE = 25
    const val MAX_PROMISES = 2
    const val STRONG_RELATION = 15
    const val MARKED_RELATION = 5
    const val ACTIVE_EVENT = 20
    const val HAS_MEMORY = 3

    private val TOP_ROLES = setOf("governante", "principal")
    private val NOTABLE_ROLES = setOf("heroi", "guardiao", "benfeitor", "general")

    fun rank(
        state: GameState,
        playerId: String,
        playerText: String = "",
        signals: NpcSignals = NpcSignals(),
    ): List<ScoredNpc> {
        val query = ContextText.fold(playerText)
        val inCombat = state.combat?.order.orEmpty().toSet()
        val promiseCount = state.openPromises().groupingBy { it.npcId }.eachCount()
        return state.entities.values
            .filter { it.kind == EntityKind.NPC && it.alive && it.id != playerId }
            .map { e ->
                val reasons = mutableListOf<String>()
                var score = 0

                fun add(
                    points: Int,
                    why: String,
                ) {
                    score += points
                    reasons += why
                }
                if (e.id in inCombat) add(IN_COMBAT, "combate")
                val named = e.name.isNotBlank() && ContextText.fold(e.name).let { it.isNotBlank() && query.contains(it) }
                if (named || (e.id.isNotBlank() && query.contains(ContextText.fold(e.id)))) add(MENTIONED, "citado")
                val here = e.id in signals.placeNpcIds
                if (here) {
                    add(AT_PLACE, "no local")
                    val roles = signals.roles[e.id].orEmpty()
                    if (roles.any { it in TOP_ROLES }) {
                        add(ROLE_TOP, "papel de topo")
                    } else if (roles.any { it in NOTABLE_ROLES }) {
                        add(ROLE_NOTABLE, "papel de destaque")
                    }
                }
                val promises = (promiseCount[e.id] ?: 0).coerceAtMost(MAX_PROMISES)
                if (promises > 0) add(PROMISE * promises, "promessa em aberto")
                val rel = state.relations["${e.id}\u0000$playerId"] ?: 0
                val mag = kotlin.math.abs(rel)
                if (mag >= 30) {
                    add(STRONG_RELATION, "relação forte")
                } else if (mag >= 10) {
                    add(MARKED_RELATION, "relação marcada")
                }
                if (e.id in signals.eventNpcIds) add(ACTIVE_EVENT, "evento ativo")
                if (state.memories[e.id].orEmpty().isNotEmpty()) add(HAS_MEMORY, "memória")
                ScoredNpc(e.id, score, reasons)
            }
            .sortedWith(compareByDescending<ScoredNpc> { it.score }.thenBy { it.id })
    }

    /** Ids dos [limit] NPCs mais relevantes, só os com nota positiva (sem pista nenhuma, ninguém entra). */
    fun top(
        state: GameState,
        playerId: String,
        playerText: String = "",
        signals: NpcSignals = NpcSignals(),
        limit: Int = SceneQuery.MAX_NPCS,
    ): List<String> = rank(state, playerId, playerText, signals).filter { it.score > 0 }.take(limit).map { it.id }
}

/** Normalização de texto (minúsculas, sem acento) para comparar nomes citados. */
internal object ContextText {
    fun fold(text: String): String =
        java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").trim()
}
