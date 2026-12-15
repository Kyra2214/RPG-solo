package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiProvider
import dev.rpgsolo.ai.LiteContext
import dev.rpgsolo.ai.LiteProposalProvider
import dev.rpgsolo.ai.LocalProviderRegistry
import dev.rpgsolo.ai.TokenCounter
import dev.rpgsolo.ai.TokenEstimator

/**
 * 5.2.2: liga o narrador local ao jogo. Registra no [LocalProviderRegistry] (o `LocalProviderSlot` do app delega a ele).
 * Sem modelo instalado ([modelPath] devolve null) nada é registrado e o jogo continua no `TemplateNarrator`.
 * A instalação do modelo e a tela de gerenciamento são da 5.3.
 */
object LocalLlm {
    @Volatile private var onDemand: OnDemandEngine? = null

    @Volatile private var provider: AiProvider? = null

    /**
     * Registra o provedor local. [modelPath] diz onde está o GGUF instalado (null = nenhum); [open] cria o motor real a
     * partir desse caminho (JNI, 5.1.2). O motor só é aberto na primeira jogada que usar o narrador local.
     * Devolve true se registrou.
     */
    fun register(
        modelPath: () -> String?,
        open: (String) -> UnloadableEngine,
        idleUnloadMs: Long = OnDemandEngine.DEFAULT_IDLE_MS,
    ): Boolean {
        unregister()
        if (modelPath() == null) return false
        val engine =
            OnDemandEngine(
                load = {
                    val path = modelPath() ?: throw LlamaException("nenhum modelo instalado")
                    open(path)
                },
                idleUnloadMs = idleUnloadMs,
            )
        // Onda 1: o modelo local recebe o caminho Lite (system ≈260 tok, saída ≤260, gramática),
        // nunca o prompt completo de API. Sem isto a fiação existia mas não estava ligada.
        // playerId do app é "hero" (não o padrão "player" do LiteContext de teste).
        val p = LiteProposalProvider(
            LocalLlmProvider(engine),
            context = { LiteContext(playerId = "hero") },
            litePrompt = true,
            onlyMasterTurns = true,
        )
        onDemand = engine
        provider = p
        LocalProviderRegistry.factory = { p }
        TokenEstimator.localCounter = TokenCounter { text -> engine.countTokens(text) }
        return true
    }

    /** Remove o registro e libera o modelo. */
    fun unregister() {
        LocalProviderRegistry.factory = null
        TokenEstimator.localCounter = null
        onDemand?.unload()
        onDemand = null
        provider = null
    }

    /** Para o app chamar em `onTrimMemory` ou ao ir para segundo plano. */
    fun trimMemory() {
        onDemand?.unload()
    }

    /** Descarrega só se ocioso (chamada periódica barata). */
    fun unloadIfIdle(): Boolean = onDemand?.unloadIfIdle() ?: false

    fun isLoaded(): Boolean = onDemand?.isLoaded ?: false
}
