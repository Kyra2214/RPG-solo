package dev.rpgsolo.ai

import java.util.concurrent.CancellationException

/** O que o roteador faz quando um narrador não entrega ([TurnOutcome.Failed], [TurnOutcome.Refused] ou exceção). */
enum class FailurePolicy {
    /** Passa ao próximo narrador da ordem D5. Padrão: nunca há turno perdido. */
    NEXT,

    /** Devolve a falha como está (ex.: o jogador pediu só o narrador externo e prefere ver o erro). */
    STOP,
}

/** Narrador na fila do roteador, com a política de falha própria. */
class NarratorSlot(
    val narrator: NarratorPort,
    val onFailure: FailurePolicy = FailurePolicy.NEXT,
)

/** Uma tentativa que não deu certo, para o registro e para a interface explicarem a queda. */
data class NarratorAttempt(val name: String, val kind: NarratorKind, val reason: String)

/** Resultado do roteamento: o desfecho, quem narrou (null se ninguém) e as tentativas descartadas antes dele. */
data class RoutedTurn(
    val outcome: TurnOutcome,
    val narrator: NarratorPort?,
    val skipped: List<NarratorAttempt> = emptyList(),
)

/**
 * Roadmap do motor local, submódulo 2.3.1: aplica a ordem de degradação D5 por jogada.
 *
 * Ordem fixa por [NarratorKind]: (1) API, (2) LOCAL, (3) TEMPLATE, qualquer que seja a ordem em que os narradores
 * foram passados (a ordem de declaração só desempata narradores do mesmo tipo). Só tenta quem responde
 * [NarratorPort.isAvailable]. Falha, recusa ou exceção de um narrador passam ao próximo (salvo [FailurePolicy.STOP]);
 * como todo narrador segue o contrato do [TurnRunner] (nada gravado em falha), a troca não deixa estado pela metade.
 * Cancelamento ([CancellationException]) nunca é engolido. O roteador também é um [NarratorPort], então pode ser
 * usado no lugar de qualquer narrador.
 */
class NarratorRouter(
    slots: List<NarratorSlot>,
    override val name: String = "router",
) : NarratorPort {
    constructor(vararg narrators: NarratorPort) : this(narrators.map { NarratorSlot(it) })

    private val ordered: List<NarratorSlot> = slots.sortedBy { it.narrator.kind.ordinal }

    /** Tipo do roteador = tipo do primeiro narrador da ordem que está disponível; TEMPLATE se não houver nenhum. */
    override val kind: NarratorKind get() = active()?.narrator?.kind ?: NarratorKind.TEMPLATE

    override fun isAvailable(): Boolean = active() != null

    /** Narrador que seria tentado primeiro agora (para o indicador da interface, 2.3.2). Sem efeitos. */
    fun active(): NarratorSlot? = ordered.firstOrNull { safeAvailable(it.narrator) }

    /** Narradores na ordem em que serão tentados. */
    fun order(): List<NarratorPort> = ordered.map { it.narrator }

    override fun narrate(turn: NarratorTurn): TurnOutcome = route(turn).outcome

    fun route(turn: NarratorTurn): RoutedTurn {
        val skipped = mutableListOf<NarratorAttempt>()
        for (slot in ordered) {
            val n = slot.narrator
            if (!safeAvailable(n)) {
                skipped += NarratorAttempt(n.name, n.kind, "indisponível")
                continue
            }
            val outcome =
                try {
                    n.narrate(turn)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    TurnOutcome.Failed(e.message ?: e::class.java.simpleName, e as? AiError)
                }
            when (outcome) {
                is TurnOutcome.Applied -> return RoutedTurn(outcome, n, skipped)
                is TurnOutcome.Refused -> {
                    skipped += NarratorAttempt(n.name, n.kind, outcome.reason)
                    if (slot.onFailure == FailurePolicy.STOP) return RoutedTurn(outcome, null, skipped)
                }
                is TurnOutcome.Failed -> {
                    skipped += NarratorAttempt(n.name, n.kind, outcome.reason)
                    if (slot.onFailure == FailurePolicy.STOP) return RoutedTurn(outcome, null, skipped)
                }
            }
        }
        val reason =
            if (skipped.isEmpty()) {
                "nenhum narrador configurado"
            } else {
                skipped.joinToString("; ") { "${it.name}: ${it.reason}" }
            }
        return RoutedTurn(TurnOutcome.Failed("Nenhum narrador conseguiu narrar a jogada ($reason)."), null, skipped)
    }

    private fun safeAvailable(n: NarratorPort): Boolean = runCatching { n.isAvailable() }.getOrDefault(false)
}
