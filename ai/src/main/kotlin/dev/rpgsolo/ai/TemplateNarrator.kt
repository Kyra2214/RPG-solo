package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind

/**
 * Roadmap do motor local, submódulo 2.2.2: narrador sem LLM e sem rede, a rede de segurança final da ordem D5.
 *
 * Escreve uma frase do [NarrativeTemplates] escolhida pelo resultado do teste do motor e preenchida só com nomes do
 * estado (jogador, lugar atual, um NPC da cena) e o rótulo do teste. Não lê o texto digitado pelo jogador e nunca
 * propõe mudanças: devolve [TurnOutcome.Applied] com lista de eventos vazia, então o motor continua sendo o único
 * a alterar o estado (D4). A escolha é determinística: depende só da semente da campanha, da posição no log de
 * eventos e dos dados do turno, então refazer a mesma jogada devolve a mesma frase.
 */
class TemplateNarrator(
    override val name: String = "template",
    /** Nome usado quando a entidade do jogador não existe no estado (não deve ocorrer em campanha válida). */
    private val fallbackPlayerName: String = "O aventureiro",
) : NarratorPort {
    override val kind: NarratorKind get() = NarratorKind.TEMPLATE

    /** Sempre disponível: não depende de chave, rede nem modelo instalado. */
    override fun isAvailable(): Boolean = true

    override fun narrate(turn: NarratorTurn): TurnOutcome {
        // Abertura da campanha: o motor já montou lugar, NPC presente e primeira situação; sem LLM, é isso que se narra.
        turn.input?.opening?.let { draft ->
            turn.onNarrativeChunk(draft.text)
            return TurnOutcome.Applied(narrative = draft.text, events = emptyList(), suggestions = draft.options)
        }
        val (slots, seed) =
            turn.session.atomically {
                val state = turn.session.state
                val playerId = turn.playerEntityId ?: turn.input?.playerEntityId
                val playerName = playerId?.let { state.entities[it]?.name }?.takeIf { it.isNotBlank() } ?: fallbackPlayerName
                val place = state.currentPlaceId?.let { state.places[it]?.name }?.takeIf { it.isNotBlank() }
                val npcIds = turn.sceneNpcIds.ifEmpty { turn.input?.sceneNpcIds.orEmpty() }
                val npcName =
                    npcIds
                        .sorted()
                        .asSequence()
                        .mapNotNull { state.entities[it] }
                        .firstOrNull { it.alive && it.kind != EntityKind.PLAYER }
                        ?.name
                        ?.takeIf { it.isNotBlank() }
                val label = turn.check?.spec?.label?.substringBefore(" · ")?.trim()?.takeIf { it.isNotEmpty() }
                TemplateSlots(playerName, place, npcName, label) to turnSeed(turn)
            }
        val narrative = NarrativeTemplates.select(turn.check?.outcome, slots, seed)
        turn.onNarrativeChunk(narrative)
        return TurnOutcome.Applied(narrative = narrative, events = emptyList())
    }

    /** Semente do turno: semente da campanha + tamanho do log + total do dado, sem relógio nem aleatoriedade externa. */
    private fun turnSeed(turn: NarratorTurn): Long {
        var seed = turn.session.engine.seed
        seed = seed * 31 + turn.session.eventCount
        seed = seed * 31 + (turn.check?.roll?.total ?: 0)
        return seed
    }
}
