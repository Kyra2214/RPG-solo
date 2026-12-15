package dev.rpgsolo.ai

import dev.rpgsolo.engine.RecordFact
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Roadmap do motor local, submódulo 3.2.2: política de recusa do Narrador-Lite, `CanonGuard` sobre as intenções e a
 * ligação com o lote atômico (com rollback) que já existe no [TurnRunner].
 *
 * Política (suposição registrada em `docs/RESUME_SESSION.md`):
 * - intenção **só do motor** (`damage`, `heal`, ...): com [LiteRefusal.REFUSE_BATCH] (padrão), o lote inteiro de
 *   intenções é recusado e o turno segue só com a narração ([LiteVerdict.NarrationOnly]); com [LiteRefusal.IGNORE],
 *   só aquela intenção é descartada. Motivo do padrão: um modelo que tenta comandar o motor já saiu do protocolo, e a
 *   narração dele pode ter descrito um efeito mecânico que o motor não aplicará; não gravar nada do mesmo lote evita
 *   memória e cânone derivados de uma resposta pouco confiável, sem perder o turno (D5: nunca há turno perdido);
 * - intenção **desconhecida**, malformada ou acima do limite: sempre só ignorada ([LiteVerdict.Accepted.ignored]);
 * - **cânone** ([CanonGuard]): `record_fact` que contradiz o cânone e `new_npc` com id de NPC morto recusam o lote
 *   inteiro (mesma regra do [TurnRunner]: a proposta inteira é recusada), também com a narração preservada.
 *
 * O lote atômico e o rollback continuam no [TurnRunner]: [LiteProposalProvider] entrega a ele o JSON já convertido e
 * filtrado, então `canonGuard`, `executeAll` e `rollbackTo` valem para o caminho Lite sem código duplicado.
 */
enum class LiteRefusal { IGNORE, REFUSE_BATCH }

data class LitePolicy(
    /** O que fazer quando o modelo emite uma intenção decidida só pelo motor. */
    val engineOnly: LiteRefusal = LiteRefusal.REFUSE_BATCH,
)

sealed interface LiteVerdict {
    /** Intenções aprovadas; [ignored] = o que foi descartado sem recusar o lote. */
    data class Accepted(
        val output: TurnOutput,
        val proposalJson: String,
        val converted: List<LiteIntent>,
        val ignored: List<LiteSkip>,
    ) : LiteVerdict

    /** Lote recusado pela política ou pelo cânone: fica a narração, sem nenhuma proposta. */
    data class NarrationOnly(
        val output: TurnOutput,
        val proposalJson: String,
        val reasons: List<String>,
        val ignored: List<LiteSkip>,
    ) : LiteVerdict

    /** Resposta fora do esquema Narrador-Lite (JSON ilegível, sem `narracao`, ...). */
    data class Invalid(val errors: List<String>) : LiteVerdict
}

object LiteGuard {
    fun review(
        raw: String,
        ctx: LiteContext = LiteContext(),
        canonGuard: CanonGuard? = null,
        policy: LitePolicy = LitePolicy(),
    ): LiteVerdict {
        val adapted =
            when (val a = LocalProposalAdapter.adapt(raw, ctx)) {
                is LiteResult.Invalid -> return LiteVerdict.Invalid(a.errors)
                is LiteResult.Ok -> a
            }
        val reasons = mutableListOf<String>()
        if (policy.engineOnly == LiteRefusal.REFUSE_BATCH) {
            adapted.skipped
                .filter { LiteIntent.classify(it.type) == LiteIntent.Kind.ENGINE_ONLY }
                .forEach { reasons += "intenção '${it.type}' é decidida só pelo motor" }
        }
        if (canonGuard != null) {
            adapted.output.proposals.filterIsInstance<RecordFact>().forEach { fact ->
                canonGuard.recusaFato(fact.key, fact.value)?.let { reasons += "fato recusado pelo cânone: $it" }
            }
            adapted.output.npcProposal?.id?.takeIf { it != PENDING_NPC_ID }?.let { id ->
                canonGuard.recusaNpc(id)?.let { reasons += "NPC recusado pelo cânone: $it" }
            }
        }
        if (reasons.isEmpty()) {
            return LiteVerdict.Accepted(adapted.output, adapted.proposalJson, adapted.converted, adapted.skipped)
        }
        val json =
            buildJsonObject {
                put("narrative", adapted.output.narrative)
                put("proposals", buildJsonArray { })
            }.toString()
        return when (val parsed = ProposalParser.parse(json)) {
            is ParseResult.Ok -> LiteVerdict.NarrationOnly(parsed.output, json, reasons.toList(), adapted.skipped)
            is ParseResult.Invalid -> LiteVerdict.Invalid(parsed.errors)
        }
    }

    /** Id que o [ProposalParser] dá ao NPC pedido sem id (o `TurnRunner` gera um id próprio). */
    private const val PENDING_NPC_ID = "pending"
}

/**
 * Decorador de [AiProvider] para o Narrador-Lite: chama o provedor local (que responde `{"narracao","intencoes"}`),
 * passa a resposta por [LiteGuard] e devolve ao [TurnRunner] o JSON do `ProposalParser`. Assim o lote atômico, o
 * rollback e o `CanonGuard` do `TurnRunner` valem sem mudança.
 *
 * - [LiteVerdict.Invalid] vira [AiError.BadResponse]: o turno falha sem tocar no estado e o `NarratorRouter` passa ao
 *   próximo narrador (sem segunda chamada ao modelo; alvo de 1 chamada por jogada).
 * - O `stream` padrão da interface entrega a resposta convertida de uma vez; streaming progressivo da narração do
 *   Lite fica para a Fase 5 (o provedor local real).
 * - 3.4.1: com [litePrompt] o pedido que o `ContextAssembler` monta é adaptado ao modelo pequeno: a mensagem de
 *   sistema vira [MasterPromptLite.SYSTEM] (≈ 258 tokens, em vez de ≈ 4,5 mil), a saída é limitada a
 *   [LITE_MAX_OUTPUT_TOKENS] e pede-se JSON. Padrão `false`: o decorador só converte a resposta (3.2.2).
 */
class LiteProposalProvider(
    private val delegate: AiProvider,
    private val context: () -> LiteContext = { LiteContext() },
    private val canonGuard: CanonGuard? = null,
    private val policy: LitePolicy = LitePolicy(),
    private val litePrompt: Boolean = false,
    /** Onda 1: no registro local, só o turno do mestre vira Lite; criação/lore passam como montados. */
    private val onlyMasterTurns: Boolean = false,
) : AiProvider {
    override val name: String get() = delegate.name

    /** Último veredicto (para registro e para o indicador do narrador). */
    @Volatile
    var lastVerdict: LiteVerdict? = null
        private set

    override fun complete(request: AiRequest): AiResponse {
        // Onda 1: registrado para todos os papéis locais, mas só o turno do mestre vira Lite.
        // Criação/lore/resumo explícito passam como foram montados, sem esquema de intenções.
        if (litePrompt && onlyMasterTurns && !isMasterTurn(request)) return delegate.complete(request)
        val response = delegate.complete(if (litePrompt) adapt(request) else request)
        val verdict = LiteGuard.review(response.text, context(), canonGuard, policy)
        lastVerdict = verdict
        return when (verdict) {
            is LiteVerdict.Accepted -> response.copy(text = verdict.proposalJson)
            is LiteVerdict.NarrationOnly -> response.copy(text = verdict.proposalJson)
            is LiteVerdict.Invalid -> throw AiError.BadResponse(verdict.errors.joinToString("; "))
        }
    }

    /**
     * Troca a primeira mensagem de sistema pelo prompt Lite; sem ela, o prompt Lite entra no início.
     * Onda 1: quando o pedido foi montado para o externo e o roteador cai no local (cota estourada), o contexto
     * também é cortado ao teto Lite, preservando o fim da mensagem do jogador (ação e resultado vêm por último).
     */
    internal fun adapt(request: AiRequest): AiRequest {
        val i = request.messages.indexOfFirst { it.role == Role.SYSTEM }
        val lite = AiMessage(Role.SYSTEM, MasterPromptLite.SYSTEM)
        val base =
            if (i < 0) listOf(lite) + request.messages else request.messages.toMutableList().also { it[i] = lite }
        val maxUserChars = MasterPromptLite.CONTEXT_TOKENS * 4
        var remaining = maxUserChars
        val messages =
            base.map { message ->
                if (message.role == Role.SYSTEM) {
                    message
                } else if (message.content.length <= remaining) {
                    remaining -= message.content.length
                    message
                } else if (remaining <= 0) {
                    message.copy(content = "")
                } else {
                    val kept = message.content.takeLast(remaining)
                    remaining = 0
                    message.copy(content = "…(contexto cortado para o modelo local)\n" + kept)
                }
            }
        return request.copy(
            messages = messages,
            maxTokens = minOf(request.maxTokens, LITE_MAX_OUTPUT_TOKENS),
            jsonMode = true,
            // 5.4.1: o modelo local só consegue escrever JSON do esquema Lite; provedores de API ignoram o campo.
            grammar = LiteGrammar.GBNF,
        )
    }

    private fun isMasterTurn(request: AiRequest): Boolean {
        val system = request.messages.firstOrNull { it.role == Role.SYSTEM }?.content.orEmpty()
        return system.startsWith("Você é o mestre de um RPG solo") || system == MasterPromptLite.SYSTEM
    }

    companion object {
        /** Saída máxima do Narrador-Lite (roadmap, riscos: saída ≤ ≈ 260 tokens). */
        const val LITE_MAX_OUTPUT_TOKENS = 260
    }
}
