package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.Chapter
import dev.rpgsolo.engine.ChapterBook
import dev.rpgsolo.engine.ChapterDigest
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.digestOf

/**
 * Fase 9.2.2 + Onda 1: resumo extrativo/local é o padrão (zero API). O caminho de IA continua disponível
 * chamando [closeWithSummary] explicitamente, com input limitado por [MAX_AI_INPUT_CHARS].
 */
class ChapterSummarizer(private val provider: AiProvider? = null) {
    companion object {
        /** Teto do prompt de resumo por IA: ~1.000 tokens estimados, independente do tamanho do capítulo. */
        const val MAX_AI_INPUT_CHARS = 4_000
    }

    sealed interface Result {
        data class Closed(val chapter: Chapter, val extractive: Boolean = false) : Result

        data class Failed(val reason: String, val error: AiError? = null) : Result
    }

    fun closeWithSummary(
        session: CampaignSession,
        book: ChapterBook,
        narrations: List<String>,
    ): Result {
        val cur = book.current() ?: return Result.Failed("não há capítulo aberto")
        val provider = provider ?: return Result.Failed("sem provedor de IA")
        val d = digestOf(book.eventsOfCurrent(session))
        val prompt =
            buildString {
                append("Resuma em até 6 frases, em português, o capítulo '${cur.title}' do ponto de vista do personagem. ")
                append("Não inclua números de ficha, vida ou dados, nem segredos que o jogador não descobriu.\n")
                if (narrations.isNotEmpty()) {
                    val sampled = ExtractiveChapterSummary.pickScenes(narrations) +
                        listOfNotNull(narrations.lastOrNull()?.takeIf { it !in ExtractiveChapterSummary.pickScenes(narrations) })
                    append("Cenas:\n")
                        .append(sampled.distinct().joinToString("\n") { ExtractiveText.lead(it, 200) })
                        .append('\n')
                }
                if (d.itemDeltas.isNotEmpty()) {
                    append(
                        "Itens: ",
                    ).append(d.itemDeltas.entries.take(20).joinToString { "${it.key} ${it.value}" }).append('\n')
                }
                if (d.deaths.isNotEmpty()) append("Mortes: ").append(d.deaths.distinct().take(20).joinToString()).append('\n')
                if (d.promisesMade.isNotEmpty()) append("Promessas feitas: ").append(d.promisesMade.distinct().take(10).joinToString()).append('\n')
                if (d.promisesKept.isNotEmpty()) append("Promessas cumpridas: ").append(d.promisesKept.distinct().take(10).joinToString()).append('\n')
            }
        val text =
            try {
                provider.complete(AiRequest(listOf(AiMessage(Role.USER, prompt.take(MAX_AI_INPUT_CHARS))), maxTokens = 400)).text.trim().take(ExtractiveChapterSummary.MAX_CHARS)
            } catch (e: AiError) {
                return Result.Failed(e.message ?: "erro de IA", e)
            }
        if (text.isBlank()) return Result.Failed("a IA devolveu resumo vazio")
        return Result.Closed(book.close(session, text))
    }

    /**
     * 4.4.2: encerra o capítulo com resumo extrativo, sem IA (frases das cenas + resumo mecânico do que aconteceu).
     * Nunca falha por rede; só falha se não há capítulo aberto.
     */
    fun closeExtractive(
        session: CampaignSession,
        book: ChapterBook,
        narrations: List<String>,
    ): Result {
        val cur = book.current() ?: return Result.Failed("não há capítulo aberto")
        val d = digestOf(book.eventsOfCurrent(session))
        val text = ExtractiveChapterSummary.build(cur.title, d, narrations, session.state)
        return Result.Closed(book.close(session, text), extractive = true)
    }

    /**
     * Onda 1: padrão extrativo/local, zero API, mesmo com provedor configurado. Quem quiser resumo por IA
     * chama [closeWithSummary] explicitamente (criação rara, contada no orçamento). Nome mantido por compatibilidade.
     */
    fun closeWithFallback(
        session: CampaignSession,
        book: ChapterBook,
        narrations: List<String>,
    ): Result = closeExtractive(session, book, narrations)
}

/** 4.4.2: texto do resumo extrativo de capítulo. Só palavras: sem números de ficha, ids de item com quantidade ou segredos. */
object ExtractiveChapterSummary {
    const val MAX_CHARS = 700

    fun build(
        title: String,
        digest: ChapterDigest,
        narrations: List<String>,
        state: GameState,
    ): String {
        fun name(id: String) = state.entities[id]?.name ?: id

        fun promiseLabel(id: String) = state.promises[id]?.let { "${it.text.trim().take(60)} (${name(it.npcId)})" } ?: id
        val leads = pickScenes(narrations).map { ExtractiveText.lead(it, 140) }.filter { it.isNotEmpty() }
        val gained = digest.itemDeltas.filterValues { it > 0 }.keys.map { it.substringAfter('/') }
        val lost = digest.itemDeltas.filterValues { it < 0 }.keys.map { it.substringAfter('/') }
        val parts =
            buildList {
                add("Capítulo \"${title.trim()}\".")
                if (leads.isNotEmpty()) add(leads.joinToString(" "))
                if (digest.deaths.isNotEmpty()) add("Morreram: ${digest.deaths.distinct().joinToString { name(it) }}.")
                if (digest.promisesMade.isNotEmpty()) add("Promessas feitas: ${digest.promisesMade.distinct().joinToString("; ") { promiseLabel(it) }}.")
                if (digest.promisesKept.isNotEmpty()) add("Promessas cumpridas: ${digest.promisesKept.distinct().joinToString("; ") { promiseLabel(it) }}.")
                if (gained.isNotEmpty()) add("Ganhou: ${gained.joinToString()}.")
                if (lost.isNotEmpty()) add("Perdeu: ${lost.joinToString()}.")
            }
        val joined = parts.joinToString(" ")
        return if (joined.length <= MAX_CHARS) joined else joined.take(MAX_CHARS - 1).trimEnd() + "…"
    }

    /** Primeira, uma do meio e a última cena (sem repetir), na ordem. */
    internal fun pickScenes(narrations: List<String>): List<String> {
        val n = narrations.filter { it.isNotBlank() }
        if (n.size <= 3) return n
        return listOf(n.first(), n[n.size / 2], n.last())
    }
}
