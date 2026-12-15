package dev.rpgsolo.ai

import java.util.TimeZone

/**
 * Roadmap do motor local, submódulo 6.1.2: teto real de requisições ao provedor externo por dia (fuso do aparelho).
 *
 * Cada tentativa de rede consome 1, inclusive retentativas e modelos reserva, porque é isso que gasta a cota do
 * provedor. Passou do teto, [ExternalBudgetProvider] recusa com [AiError.QuotaReached] antes de abrir a conexão e o
 * [NarratorRouter] segue para o narrador local. O teto nunca é contornado pelo app. Estado (dia e contagem) é
 * entregue a [onChange] para o `app` persistir; `limit` vem do jogador.
 *
 * ASSUMINDO: padrão [DEFAULT_DAILY_LIMIT] é uma proposta ajustável; o app não conhece a cota real de cada provedor.
 */
class ExternalRequestBudget(
    limit: Int = DEFAULT_DAILY_LIMIT,
    day: Long = -1L,
    used: Int = 0,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zoneOffset: (Long) -> Int = { TimeZone.getDefault().getOffset(it) },
    /** Onda 1: chamado só quando uma tentativa externa é reservada (contador de sessão). */
    private val onAcquire: () -> Unit = {},
    private val onChange: (limit: Int, day: Long, used: Int) -> Unit = { _, _, _ -> },
) {
    private var currentDay = day
    private var count = used.coerceAtLeast(0)

    var limit: Int = limit.coerceIn(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT)
        private set

    private fun today(): Long {
        val now = clock()
        return Math.floorDiv(now + zoneOffset(now), DAY_MS)
    }

    @Synchronized
    private fun rollover() {
        val d = today()
        if (d != currentDay) {
            currentDay = d
            count = 0
        }
    }

    /** Requisições feitas hoje. */
    @Synchronized
    fun used(): Int {
        rollover()
        return count
    }

    @Synchronized
    fun remaining(): Int {
        rollover()
        return (limit - count).coerceAtLeast(0)
    }

    /** Reserva uma requisição. false = teto do dia atingido; nada é consumido. */
    @Synchronized
    fun tryAcquire(): Boolean {
        rollover()
        if (count >= limit) return false
        count++
        onChange(limit, currentDay, count)
        onAcquire()
        return true
    }

    /** Reserva ou lança [AiError.QuotaReached] sem abrir rede. Usado também por sonda/teste/fallback interno. */
    fun reserveOrThrow() {
        if (!tryAcquire()) throw AiError.QuotaReached(limit)
    }

    /** Muda o teto (limitado a [MIN_DAILY_LIMIT]..[MAX_DAILY_LIMIT]); a contagem de hoje é mantida. */
    @Synchronized
    fun setLimit(value: Int) {
        rollover()
        limit = value.coerceIn(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT)
        onChange(limit, currentDay, count)
    }

    companion object {
        const val DEFAULT_DAILY_LIMIT = 150
        const val MIN_DAILY_LIMIT = 10
        const val MAX_DAILY_LIMIT = 2_000
        private const val DAY_MS = 86_400_000L
    }
}

/** Fica rente ao provedor de rede: cada chamada que sairia pela internet passa pelo [budget] antes. */
class ExternalBudgetProvider(
    private val inner: AiProvider,
    private val budget: ExternalRequestBudget,
) : AiProvider {
    override val name: String get() = inner.name

    override fun complete(request: AiRequest): AiResponse {
        reserve()
        return inner.complete(request)
    }

    override fun stream(
        request: AiRequest,
        onChunk: (String) -> Unit,
    ): AiResponse {
        reserve()
        return inner.stream(request, onChunk)
    }

    private fun reserve() = budget.reserveOrThrow()
}
