package dev.rpgsolo.ai

/**
 * Ponto de encaixe do narrador local (roadmap, Fase 1). O módulo de inferência (`:llm-local`, Fase 5) registra aqui
 * a sua implementação; enquanto não houver uma, qualquer chamada falha com [AiError.BadRequest], sem tocar no jogo.
 */
object LocalProviderRegistry {
    @Volatile
    var factory: (() -> AiProvider)? = null

    fun isAvailable(): Boolean = factory != null
}

/** Provedor "sem rede": delega ao que estiver registrado em [LocalProviderRegistry] no momento da chamada. */
class LocalProviderSlot : AiProvider {
    override val name: String get() = "local"

    private fun delegate(): AiProvider =
        LocalProviderRegistry.factory?.invoke()
            ?: throw AiError.BadRequest("narrador local indisponível: nenhum modelo instalado")

    override fun complete(request: AiRequest): AiResponse = delegate().complete(request)

    override fun stream(
        request: AiRequest,
        onChunk: (String) -> Unit,
    ): AiResponse = delegate().stream(request, onChunk)
}
