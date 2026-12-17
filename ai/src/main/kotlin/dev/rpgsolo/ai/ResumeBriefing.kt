package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.Quest
import dev.rpgsolo.engine.QuestStatus

/**
 * CP-03: briefing de retomada, montado só de dados oficiais já salvos (missões, linha do tempo derivada do log e
 * resumos de capítulos). Vai ao mestre na primeira jogada depois de abrir a campanha, quando ainda não há cenas
 * recentes na memória. O estado mecânico (PV, condições, fatos, relações) continua vindo do estado oficial; este
 * texto nunca o substitui nem carrega números de regra.
 */
object ResumeBriefing {
    const val HEADER =
        "Retomada da campanha. O estado oficial (personagens, PV, condições, fatos, relações) vale sobre qualquer resumo; " +
            "este briefing é só memória narrativa e nunca substitui dados mecânicos."

    fun build(
        quests: List<Quest>,
        timeline: List<Pair<Int, String>>,
        chapterSummaries: List<String>,
        maxTimeline: Int = 8,
    ): String? {
        val active = quests.filter { it.status == QuestStatus.ACTIVE }
        val activeText =
            active.takeIf { it.isNotEmpty() }?.let { list ->
                "Missões em andamento:\n" +
                    list.joinToString("\n") { q ->
                        val pending = q.objectives.filterNot { it.done }.map { it.text }
                        "- ${q.title}" + if (pending.isEmpty()) "" else " (falta: ${pending.joinToString("; ")})"
                    }
            }
        val chaptersText =
            chapterSummaries.takeLast(3).takeIf { it.isNotEmpty() }
                ?.let { "Capítulos anteriores:\n" + it.joinToString("\n") }
        val recentText =
            timeline.takeLast(maxTimeline).takeIf { it.isNotEmpty() }
                ?.let { "Acontecimentos mais recentes:\n" + it.joinToString("\n") { (_, text) -> "- $text" } }
        val sections = listOfNotNull(activeText, chaptersText, recentText)
        if (sections.isEmpty()) return null
        return (listOf(HEADER) + sections).joinToString("\n")
    }

    /**
     * 4.4.2: briefing de retomada sem IA, lido do diário de cenas e dos índices ([CampaignIndex]) além do que [build] já usa.
     * Seções: missões, capítulos anteriores, cenas recentes (ação + primeira frase da narração), últimos contatos com NPCs
     * vivos e promessas em aberto. Sem diário (campanha antiga), cai na linha do tempo como [build]. Só palavras: nunca
     * segredo de local (`Place.secret`), números de ficha ou ids internos quando há nome. Devolve null se não há o que dizer.
     */
    fun buildLocal(
        state: GameState,
        scenes: List<SceneEntry>,
        index: CampaignIndex,
        quests: List<Quest>,
        timeline: List<Pair<Int, String>>,
        chapterSummaries: List<String>,
        playerId: String? = null,
        maxScenes: Int = 4,
        maxContacts: Int = 4,
        maxPromises: Int = 4,
    ): String? {
        fun npcName(id: String) = state.entities[id]?.name ?: id

        fun placeName(id: String?) = id?.let { state.places[it]?.name ?: it }
        val activeText = questsText(quests)
        val chaptersText =
            chapterSummaries.takeLast(
                3,
            ).takeIf { it.isNotEmpty() }?.let { "Capítulos anteriores:\n" + it.joinToString("\n") }
        val recent = scenes.takeLast(maxScenes.coerceAtLeast(0))
        val scenesText =
            recent.takeIf { it.isNotEmpty() }?.let { list ->
                "Cenas recentes:\n" +
                    list.joinToString("\n") { e ->
                        val where = placeName(e.placeId)?.let { " em $it" }.orEmpty()
                        val act = ExtractiveText.lead(e.action, 80).takeIf { it.isNotEmpty() }?.let { "$it → " }.orEmpty()
                        "- Dia ${e.day}$where: $act${ExtractiveText.lead(e.narration, 160)}"
                    }
            }
        val contacts =
            recent.flatMap { it.npcIds }.distinct().asReversed()
                .filter { id -> state.entities[id]?.let { it.alive && it.kind == EntityKind.NPC && it.id != playerId } == true }
                .take(maxContacts.coerceAtLeast(0))
        val contactsText =
            contacts.mapNotNull { id ->
                index.lastSeen(id)?.let { e ->
                    "- ${npcName(id)}" + (placeName(e.placeId)?.let { ", visto em $it" } ?: "") + " (dia ${e.day})"
                }
            }.takeIf { it.isNotEmpty() }?.let { "Últimos contatos:\n" + it.joinToString("\n") }
        val promisesText =
            index.openPromises()
                .filter { p -> state.entities[p.npcId]?.alive != false }
                .take(maxPromises.coerceAtLeast(0))
                .takeIf { it.isNotEmpty() }?.let { list ->
                    "Promessas em aberto:\n" +
                        list.joinToString("\n") { p ->
                            val origin = index.sceneOfPromise(p.id)?.let { e -> placeName(e.placeId)?.let { " (feita em $it)" } }.orEmpty()
                            "- ${npcName(p.npcId)}: ${ExtractiveText.lead(p.text, 100)}$origin"
                        }
                }
        val recentText =
            if (scenesText != null) {
                null
            } else {
                timeline.takeLast(8).takeIf { it.isNotEmpty() }
                    ?.let { "Acontecimentos mais recentes:\n" + it.joinToString("\n") { (_, text) -> "- $text" } }
            }
        val sections = listOfNotNull(activeText, chaptersText, scenesText, recentText, contactsText, promisesText)
        if (sections.isEmpty()) return null
        return (listOf(HEADER) + sections).joinToString("\n")
    }

    private fun questsText(quests: List<Quest>): String? =
        quests.filter { it.status == QuestStatus.ACTIVE }.takeIf { it.isNotEmpty() }?.let { list ->
            "Missões em andamento:\n" +
                list.joinToString("\n") { q ->
                    val pending = q.objectives.filterNot { it.done }.map { it.text }
                    "- ${q.title}" + if (pending.isEmpty()) "" else " (falta: ${pending.joinToString("; ")})"
                }
        }
}
