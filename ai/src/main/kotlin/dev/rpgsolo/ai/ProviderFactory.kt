package dev.rpgsolo.ai

enum class ProviderKind(val label: String) {
    OPENAI_COMPATIBLE("OpenAI-compatível"),
    ANTHROPIC("Anthropic"),

    /** Narrador no aparelho (sem chave, sem rede). O motor local entra por [LocalProviderSlot]. */
    LOCAL("Local (sem internet)"),
}

/** Monta o provedor pronto para uso: fila de limite + retentativas + contagem de uso (6.1.4, 6.2). */
object ProviderFactory {
    fun build(
        kind: ProviderKind,
        config: ProviderConfig,
        usage: UsageTracker? = null,
        transport: HttpTransport = JavaNetTransport(),
        maxRequestsPerMinute: Int = 20,
        limiter: RateLimiter? = null,
        budget: ExternalRequestBudget? = null,
    ): AiProvider {
        val extraCall: () -> Unit = { budget?.reserveOrThrow() }
        val net: AiProvider =
            when (kind) {
                ProviderKind.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(config, transport, extraCall)
                ProviderKind.ANTHROPIC -> AnthropicProvider(config, transport, onExtraNetworkCall = extraCall)
                ProviderKind.LOCAL -> LocalProviderSlot()
            }
        // 6.1.2: o teto conta cada tentativa de rede (retentativas incluídas); o local não passa por ele.
        val base = if (budget != null && kind != ProviderKind.LOCAL) ExternalBudgetProvider(net, budget) else net
        val tracked = if (usage != null) UsageTrackingProvider(base, usage) else base
        val limited = RateLimitedProvider(tracked, limiter ?: RateLimiter(maxRequestsPerMinute, 60_000))
        return RetryingProvider(limited)
    }

    /**
     * Modo gratuito: o modelo principal e os reservas formam uma cadeia. Se um esgotar ou ficar indisponível,
     * a mesma jogada continua no próximo. Os três papéis usam a mesma cadeia.
     */
    fun buildFreeFallback(
        config: ProviderConfig,
        fallbackModels: List<String>,
        usage: UsageTracker? = null,
        transport: HttpTransport = JavaNetTransport(),
        maxRequestsPerMinute: Int = 20,
        limiter: RateLimiter? = null,
        onAllFailed: (() -> Unit)? = null,
        budget: ExternalRequestBudget? = null,
    ): AiRoles {
        val models = (listOf(config.model) + fallbackModels.map { it.trim() }.filter { it.isNotEmpty() }).distinct()
        val requestLimiter = limiter ?: RateLimiter(maxRequestsPerMinute, 60_000)
        val candidates: List<Pair<String, AiProvider>> =
            models.map { model ->
                model to
                    RateLimitedProvider(
                        OpenAiCompatibleProvider(config.copy(model = model), transport) { budget?.reserveOrThrow() }.let {
                            if (budget != null) ExternalBudgetProvider(it, budget) else it
                        },
                        requestLimiter,
                    )
            }
        val base: AiProvider = FallbackProvider(candidates, onAllFailed = onAllFailed)
        val tracked = if (usage != null) UsageTrackingProvider(base, usage) else base
        val provider = RetryingProvider(tracked)
        // O modo gratuito também é externo (rede e chave): `external` fica no padrão true (corrige o false herdado).
        return AiRoles(provider, provider, provider)
    }

    /**
     * 6.4.1/6.4.2: três papéis sobre o mesmo endpoint e chave, mudando só o modelo. Modelo em branco = usa o principal.
     * Fila, retentativas e contagem de uso valem para os três.
     */
    fun buildRoles(
        kind: ProviderKind,
        config: ProviderConfig,
        cheapModel: String? = null,
        premiumModel: String? = null,
        usage: UsageTracker? = null,
        transport: HttpTransport = JavaNetTransport(),
        maxRequestsPerMinute: Int = 20,
        budget: ExternalRequestBudget? = null,
    ): AiRoles {
        if (kind == ProviderKind.LOCAL) return buildLocalRoles(usage)
        val endpointLimiter = RateLimiter(maxRequestsPerMinute, 60_000)

        fun make(model: String?) =
            build(
                kind,
                if (model.isNullOrBlank() || model.trim() == config.model) config else config.copy(model = model.trim()),
                usage,
                transport,
                maxRequestsPerMinute,
                endpointLimiter,
                budget,
            )
        val narrator = make(null)
        val cheap = if (cheapModel.isNullOrBlank() || cheapModel.trim() == config.model) narrator else make(cheapModel)
        val premium = if (premiumModel.isNullOrBlank() || premiumModel.trim() == config.model) narrator else make(premiumModel)
        return AiRoles(cheap, narrator, premium)
    }

    /** Os três papéis sobre o narrador local: sem chave, sem fila de limite e sem retentativa de rede. */
    fun buildLocalRoles(usage: UsageTracker? = null): AiRoles {
        val base: AiProvider = LocalProviderSlot()
        val provider = if (usage != null) UsageTrackingProvider(base, usage) else base
        return AiRoles(provider, provider, provider, external = false)
    }
}
