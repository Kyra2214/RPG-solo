package dev.rpgsolo.ai

import dev.rpgsolo.engine.Event
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.PromiseKept
import dev.rpgsolo.engine.PromiseMade

/** Uma promessa marcada no log de eventos: [eventIndex] é o número (1-based) do evento, igual a `SceneEntry.eventIndex`. */
data class PromiseMark(
    val promiseId: String,
    val eventIndex: Int,
    val kept: Boolean,
)

/**
 * Rastro de uma promessa na campanha (4.4.1). [madeScene] e [keptScene] são posições (0-based) no diário de cenas;
 * null quando o evento não cai em nenhuma cena (por exemplo, promessa feita por ação local, sem prosa).
 */
data class PromiseTrace(
    val id: String,
    val npcId: String,
    val text: String,
    val kept: Boolean,
    val madeScene: Int?,
    val keptScene: Int?,
)

/**
 * 4.4.1: índices por NPC, lugar e promessa, montados sem IA a partir do diário de cenas (4.3) e do estado do motor.
 * Serve à retomada (4.4.2): "onde vi este NPC pela última vez", "o que aconteceu neste lugar", "de que cena veio esta
 * promessa". Só leitura; nada aqui altera o motor. Posição de cena = índice na lista recebida (ordem do diário).
 */
class CampaignIndex private constructor(
    private val scenes: List<SceneEntry>,
    private val byNpc: Map<String, List<Int>>,
    private val byPlace: Map<String, List<Int>>,
    private val promiseTraces: Map<String, PromiseTrace>,
) {
    val sceneCount: Int get() = scenes.size

    /** NPCs que aparecem em alguma cena, em ordem de id. */
    fun npcIds(): List<String> = byNpc.keys.sorted()

    /** Lugares com alguma cena, em ordem de id. */
    fun placeIds(): List<String> = byPlace.keys.sorted()

    /** Cenas em que o NPC esteve presente, da mais antiga à mais recente; [limit] guarda as últimas. */
    fun scenesOfNpc(
        npcId: String,
        limit: Int = Int.MAX_VALUE,
    ): List<SceneEntry> = pick(byNpc[npcId], limit)

    /** Cenas ocorridas no lugar, da mais antiga à mais recente; [limit] guarda as últimas. */
    fun scenesAt(
        placeId: String,
        limit: Int = Int.MAX_VALUE,
    ): List<SceneEntry> = pick(byPlace[placeId], limit)

    /** Última cena em que o NPC apareceu, ou null se nunca apareceu. */
    fun lastSeen(npcId: String): SceneEntry? = byNpc[npcId]?.lastOrNull()?.let { scenes[it] }

    /** Última cena no lugar, ou null. */
    fun lastAt(placeId: String): SceneEntry? = byPlace[placeId]?.lastOrNull()?.let { scenes[it] }

    /** Lugares em que o NPC já foi visto, do mais frequente ao menos; empate por id. */
    fun placesOf(npcId: String): List<String> =
        byNpc[npcId].orEmpty().mapNotNull { scenes[it].placeId }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }

    /** NPCs vistos no lugar, do mais frequente ao menos; empate por id. */
    fun npcsAt(placeId: String): List<String> =
        byPlace[placeId].orEmpty().flatMap { scenes[it].npcIds.distinct() }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }

    /** Cenas em que o NPC esteve no lugar (interseção dos dois índices). */
    fun scenesOfNpcAt(
        npcId: String,
        placeId: String,
    ): List<SceneEntry> {
        val here = byPlace[placeId].orEmpty().toSet()
        return byNpc[npcId].orEmpty().filter { it in here }.map { scenes[it] }
    }

    fun promise(id: String): PromiseTrace? = promiseTraces[id]

    /** Promessas de um NPC (ou de todos, se [npcId] for null), em ordem de id. */
    fun promises(npcId: String? = null): List<PromiseTrace> =
        promiseTraces.values.filter { npcId == null || it.npcId == npcId }.sortedBy { it.id }

    /** Promessas ainda não cumpridas, em ordem de id. */
    fun openPromises(npcId: String? = null): List<PromiseTrace> = promises(npcId).filterNot { it.kept }

    /** Cena em que a promessa foi feita, quando o log a associa a uma cena. */
    fun sceneOfPromise(id: String): SceneEntry? = promiseTraces[id]?.madeScene?.let { scenes.getOrNull(it) }

    private fun pick(
        positions: List<Int>?,
        limit: Int,
    ): List<SceneEntry> = positions.orEmpty().takeLast(limit.coerceAtLeast(0)).map { scenes[it] }

    companion object {
        /** Índice vazio (campanha sem diário ainda). */
        val EMPTY: CampaignIndex = CampaignIndex(emptyList(), emptyMap(), emptyMap(), emptyMap())

        /**
         * Extrai das marcas do log as promessas feitas e cumpridas. [events] é o log completo na ordem; o evento na
         * posição `i` tem número `i + 1`, a mesma contagem de `SceneEntry.eventIndex`.
         */
        fun promiseMarks(events: List<Event>): List<PromiseMark> =
            events.mapIndexedNotNull { i, e ->
                when (e) {
                    is PromiseMade -> PromiseMark(e.id, i + 1, kept = false)
                    is PromiseKept -> PromiseMark(e.id, i + 1, kept = true)
                    else -> null
                }
            }

        /**
         * Monta o índice. [scenes] na ordem do diário; [state] dá o NPC e o texto das promessas e se foram cumpridas;
         * [marks] liga cada promessa à cena (a primeira cuja `eventIndex` alcança o evento). Promessa do estado sem marca
         * entra sem cena; marca de promessa que o estado não tem é ignorada.
         */
        fun build(
            scenes: List<SceneEntry>,
            state: GameState,
            marks: List<PromiseMark> = emptyList(),
        ): CampaignIndex {
            val npc = linkedMapOf<String, MutableList<Int>>()
            val place = linkedMapOf<String, MutableList<Int>>()
            scenes.forEachIndexed { i, s ->
                s.npcIds.distinct().forEach { npc.getOrPut(it) { mutableListOf() } += i }
                s.placeId?.let { place.getOrPut(it) { mutableListOf() } += i }
            }

            fun sceneFor(eventIndex: Int): Int? = scenes.indexOfFirst { it.eventIndex >= eventIndex }.takeIf { it >= 0 }
            val made = marks.filter { !it.kept }.groupBy { it.promiseId }
            val kept = marks.filter { it.kept }.groupBy { it.promiseId }
            val traces =
                state.promises.values.associate { p ->
                    p.id to
                        PromiseTrace(
                            id = p.id,
                            npcId = p.npcId,
                            text = p.text,
                            kept = p.kept,
                            madeScene = made[p.id]?.minOf { it.eventIndex }?.let(::sceneFor),
                            keptScene = if (p.kept) kept[p.id]?.maxOf { it.eventIndex }?.let(::sceneFor) else null,
                        )
                }
            return CampaignIndex(scenes.toList(), npc, place, traces)
        }
    }
}
