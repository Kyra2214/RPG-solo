package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.openPromises

/** Pacote de cena montado sem IA (4.2.1): [text] pronto para o prompt, [tokens] estimado e o que ficou de fora. */
data class ScenePackage(
    val text: String,
    val tokens: Int,
    /** NPCs que entraram no texto, na ordem de prioridade recebida. */
    val npcIds: List<String>,
    /** Rótulos das seções que não couberam no orçamento. */
    val omitted: List<String>,
)

/**
 * 4.2.1: pacote de cena compacto (alvo [TARGET_TOKENS], ≈ 4 caracteres/token) para o narrador pequeno, lido só do estado
 * do motor. Só palavras: sem números de ficha, sem segredo de local ([dev.rpgsolo.engine.Place.secret] nunca entra) e sem
 * saídas desconhecidas. A ordem dos NPCs é a recebida em `npcIds` (a pontuação por relevância é da 4.2.2).
 * Seções, da mais para a menos importante: local (sempre entra, cortado se preciso), saídas, combate, presentes,
 * promessas abertas, memórias, fatos e última cena. Cada seção tenta entrar inteira e depois com menos itens.
 */
object SceneQuery {
    const val TARGET_TOKENS = 350
    const val MAX_NPCS = 5

    private const val DESC_MAX = 200
    private const val CONCEPT_MAX = 80
    private const val NOTE_MAX = 100
    private const val LAST_SCENE_MAX = 220

    /** Prefixos de fatos internos do mundo/campanha que não são para o narrador. */
    private val INTERNAL_FACT_PREFIXES = listOf("mundo.", "rumores.", "sim.")

    private class Section(val label: String, val max: Int, val render: (Int) -> String?)

    fun build(
        state: GameState,
        playerId: String,
        npcIds: List<String> = emptyList(),
        healthResource: String? = null,
        lastScene: String? = null,
        budgetTokens: Int = TARGET_TOKENS,
    ): ScenePackage {
        val present =
            npcIds.distinct().mapNotNull { state.entities[it] }
                .filter { it.alive && it.id != playerId && it.kind == EntityKind.NPC }
        val shown = mutableListOf<String>()

        val place = state.currentPlaceId?.let { state.places[it] }
        val sections =
            listOf(
                Section("exits", 6) { n ->
                    val here = state.currentPlaceId ?: return@Section null
                    val names =
                        state.placeLinks[here].orEmpty().filter { it in state.knownPlaces }
                            .mapNotNull { state.places[it]?.name }.sorted().take(n)
                    names.takeIf { it.isNotEmpty() }?.let { "Saídas: ${it.joinToString(", ")}" }
                },
                Section("combat", 1) {
                    state.combat?.let { "Combate: rodada ${it.round}, vez de ${state.entities[it.current]?.name ?: it.current}" }
                },
                Section("present", MAX_NPCS) { n ->
                    present.take(n).takeIf { it.isNotEmpty() }?.let { list ->
                        shown.clear()
                        shown += list.map { it.id }
                        "Presentes:\n" +
                            list.joinToString("\n") { e ->
                                val rel =
                                    state.relations["${e.id}\u0000$playerId"]?.let {
                                        ", ${ContextAssembler.relationWord(
                                            it,
                                        )}"
                                    }.orEmpty()
                                val concept = e.concept.trim().take(CONCEPT_MAX).let { if (it.isBlank()) "" else " — $it" }
                                "- ${e.name} (${e.id}): ${ContextAssembler.healthWord(e, healthResource)}$rel$concept"
                            }
                    }
                },
                Section("promises", 3) { n ->
                    state.openPromises().filter { p -> present.any { it.id == p.npcId } }.take(n).takeIf { it.isNotEmpty() }
                        ?.let { ps ->
                            "Promessas em aberto:\n" +
                                ps.joinToString("\n") { "- ${state.entities[it.npcId]?.name ?: it.npcId}: ${it.text.take(NOTE_MAX)}" }
                        }
                },
                Section("memories", 3) { n ->
                    present.mapNotNull { e -> state.memories[e.id]?.lastOrNull()?.let { e to it } }.take(n).takeIf { it.isNotEmpty() }
                        ?.let { ms -> "Memórias:\n" + ms.joinToString("\n") { (e, note) -> "- ${e.name}: ${note.take(NOTE_MAX)}" } }
                },
                Section("facts", 3) { n ->
                    state.facts.entries.filter { (k, _) -> INTERNAL_FACT_PREFIXES.none { k.startsWith(it) } }
                        .toList().takeLast(n).takeIf { it.isNotEmpty() }
                        ?.let { fs -> "Fatos:\n" + fs.joinToString("\n") { "- ${it.second.take(NOTE_MAX)}" } }
                },
                Section("lastScene", 1) {
                    lastScene?.trim()?.takeIf { it.isNotBlank() }?.let { "Última cena: ${it.take(LAST_SCENE_MAX)}" }
                },
            )

        // Local: sempre entra; a descrição encolhe se for preciso.
        val title = place?.let { "Local: ${it.name}" } ?: "Local: desconhecido"
        var head = place?.description?.trim()?.takeIf { it.isNotBlank() }?.let { "$title. ${it.take(DESC_MAX)}" } ?: title
        while (TokenEstimator.estimate(head) > budgetTokens && head.length > title.length) head = head.dropLast(20).trimEnd()
        var used = TokenEstimator.estimate(head)

        val parts = mutableListOf(head)
        val omitted = mutableListOf<String>()
        val keptNpcs = mutableListOf<String>()
        for (s in sections) {
            var n = s.max
            var text: String? = null
            while (n >= 1) {
                val candidate = s.render(n)
                if (candidate == null) break
                if (used + TokenEstimator.estimate(candidate) + 1 <= budgetTokens) {
                    text = candidate
                    break
                }
                n--
            }
            if (text != null) {
                parts += text
                used += TokenEstimator.estimate(text) + 1
                if (s.label == "present") keptNpcs += shown.toList()
            } else if (s.render(1) != null) {
                omitted += s.label
            }
        }
        val out = parts.joinToString("\n")
        return ScenePackage(out, TokenEstimator.estimate(out), keptNpcs, omitted)
    }
}
