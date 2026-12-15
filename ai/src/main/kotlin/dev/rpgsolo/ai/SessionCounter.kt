package dev.rpgsolo.ai

/** Degrau que resolveu um turno (Onda 1: contador visível para conferir zero API em turno comum). */
enum class TurnTier(val label: String) {
    LOCAL_ACTION("ação local"),
    TEMPLATE("frases-modelo"),
    MINI_LLM("modelo local"),
    EXTERNAL("provedor externo"),
}

data class SessionStats(
    val apiCallsSession: Int,
    val apiCallsToday: Int,
    val dailyLimit: Int,
    val remainingToday: Int,
    val estimatedInputTokens: Long,
    val estimatedOutputTokens: Long,
    val turnsByTier: Map<TurnTier, Int>,
    val lastTier: TurnTier?,
) {
    /** Uma linha curta para a tela de jogo/configuração. Sem dinheiro, sem bastidor. */
    fun summaryLine(): String {
        val turns = TurnTier.entries.mapNotNull { tier ->
            turnsByTier[tier]?.takeIf { it > 0 }?.let { "${tier.label}: $it" }
        }.joinToString(" · ")
        return buildString {
            append("API nesta sessão: $apiCallsSession · hoje: $apiCallsToday/$dailyLimit")
            if (turns.isNotEmpty()) append(" · turnos — $turns")
            lastTier?.let { append(" · último turno: ${it.label}") }
        }
    }
}

/**
 * Contador de sessão (Onda 1). Tentativas externas contam ao reservar no orçamento (inclusive sonda,
 * teste de conexão, retentativa e fallback stream->complete); turnos contam pelo degrau que respondeu.
 * Tokens são os estimados/reportados pelo provedor externo ([UsageTracker] só do externo).
 */
class SessionCounter {
    private var apiCalls = 0
    private val turns = mutableMapOf<TurnTier, Int>()
    private var last: TurnTier? = null

    @Synchronized
    fun recordApiAttempt() {
        apiCalls++
    }

    @Synchronized
    fun recordTurn(tier: TurnTier) {
        turns[tier] = (turns[tier] ?: 0) + 1
        last = tier
    }

    @Synchronized
    fun apiCallsSession(): Int = apiCalls

    @Synchronized
    fun snapshot(
        budget: ExternalRequestBudget?,
        usage: UsageTracker?,
    ): SessionStats =
        SessionStats(
            apiCallsSession = apiCalls,
            apiCallsToday = budget?.used() ?: apiCalls,
            dailyLimit = budget?.limit ?: 0,
            remainingToday = budget?.remaining() ?: 0,
            estimatedInputTokens = usage?.inputTokens ?: 0,
            estimatedOutputTokens = usage?.outputTokens ?: 0,
            turnsByTier = turns.toMap(),
            lastTier = last,
        )
}
