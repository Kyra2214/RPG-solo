package dev.rpgsolo.llm

/**
 * 5.2.2: carrega o modelo só na primeira geração e o descarrega quando fica ocioso ou quando o app pede (pouca memória),
 * para não manter ≈1 GB ocupado fora da partida. [load] cria o motor real (modelo + contexto); [now] é injetável nos testes.
 * Uma geração por vez (o provedor já serializa); [unload] e [unloadIfIdle] esperam a geração em curso terminar.
 */
class OnDemandEngine(
    private val load: () -> UnloadableEngine,
    private val idleUnloadMs: Long = DEFAULT_IDLE_MS,
    private val now: () -> Long = System::currentTimeMillis,
) : LlamaEngine {
    private val lock = Any()
    private var engine: UnloadableEngine? = null
    private var lastUsed = 0L

    /** 6.2.1: razão caracteres/token aprendida das gerações; sobrevive à descarga do modelo. */
    val calibration = TokenCalibration()

    /** Tokenizador do motor carregado, fora do [lock] para contar sem esperar uma geração em curso. */
    @Volatile private var tokenizer: TokenizingEngine? = null

    /**
     * 6.2.1: tokens de [text] pelo vocabulário do modelo, só se ele já está carregado (nunca carrega o modelo só para
     * contar); senão pela calibração; senão null.
     */
    fun countTokens(text: String): Int? =
        runCatching { tokenizer?.countTokens(text) }.getOrNull()?.coerceAtLeast(0) ?: calibration.estimate(text)

    val isLoaded: Boolean get() = synchronized(lock) { engine != null }

    override fun generate(
        prompt: String,
        params: GenParams,
        onToken: (String) -> Boolean,
    ): GenResult =
        synchronized(lock) {
            val e =
                engine ?: try {
                    load().also {
                        engine = it
                        tokenizer = it as? TokenizingEngine
                    }
                } catch (ex: LlamaException) {
                    throw ex
                } catch (ex: Exception) {
                    throw LlamaException("não foi possível carregar o modelo: ${ex.message}", ex)
                }
            try {
                e.generate(prompt, params, onToken).also { calibration.observe(prompt.length, it.promptTokens) }
            } finally {
                lastUsed = now()
            }
        }

    /** Descarrega agora (libera memória nativa). Sem efeito se já descarregado. */
    fun unload() {
        synchronized(lock) {
            val e = engine ?: return
            engine = null
            tokenizer = null
            runCatching { e.close() }
        }
    }

    /** Descarrega se passou [idleUnloadMs] desde o último uso. Devolve true se descarregou. */
    fun unloadIfIdle(): Boolean =
        synchronized(lock) {
            if (engine != null && now() - lastUsed >= idleUnloadMs) {
                unload()
                true
            } else {
                false
            }
        }

    companion object {
        const val DEFAULT_IDLE_MS = 120_000L
    }
}
