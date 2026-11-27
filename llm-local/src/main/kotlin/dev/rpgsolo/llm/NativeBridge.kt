package dev.rpgsolo.llm

/** ABIs com biblioteca nativa (5.1.1). Deve bater com `abiFilters` em `llm-local/build.gradle.kts`. */
object LlmAbis {
    const val DEVICE = "arm64-v8a"
    const val EMULATOR = "x86_64"
    val SUPPORTED: List<String> = listOf(DEVICE, EMULATOR)

    /** Primeira ABI da lista do aparelho que o módulo suporta, ou null (aparelho de 32 bits, por exemplo). */
    fun pick(deviceAbis: List<String>): String? = deviceAbis.firstOrNull { it in SUPPORTED }
}

/** Estado da biblioteca nativa: sem exceções para a camada de cima, que cai no próximo narrador (D5). */
sealed interface NativeStatus {
    /** Carregou; [hasLlama] é falso enquanto só a ponte existe (5.1.1). */
    data class Ready(val bridgeVersion: Int, val hasLlama: Boolean) : NativeStatus

    data class Unavailable(val reason: String) : NativeStatus
}

/**
 * Ponte JNI do `:llm-local`. [status] carrega `rpgsolo_llm` uma vez e nunca lança: aparelho sem a ABI, biblioteca
 * ausente ou versão da ponte diferente viram [NativeStatus.Unavailable]. A inferência (llama.cpp, 5.1.2) passa por [load], [free], [countTokens] e [generate].
 */
object NativeBridge {
    const val LIBRARY = "rpgsolo_llm"
    const val EXPECTED_VERSION = 2

    @Volatile private var cached: NativeStatus? = null

    fun status(): NativeStatus =
        cached ?: synchronized(this) {
            cached ?: load().also { cached = it }
        }

    private fun load(): NativeStatus =
        try {
            System.loadLibrary(LIBRARY)
            val v = nativeBridgeVersion()
            if (v != EXPECTED_VERSION) {
                NativeStatus.Unavailable("ponte nativa v$v, esperada v$EXPECTED_VERSION")
            } else {
                NativeStatus.Ready(v, nativeHasLlama() == 1)
            }
        } catch (e: UnsatisfiedLinkError) {
            NativeStatus.Unavailable(e.message ?: "biblioteca nativa indisponível")
        }

    /** Carrega o GGUF em [path]. Lança [LlamaException] se a biblioteca ou o modelo falharem. */
    fun load(
        path: String,
        nCtx: Int,
        nThreads: Int,
    ): Long {
        val st = status()
        if (st !is NativeStatus.Ready || !st.hasLlama) throw LlamaException("motor nativo indisponível")
        return try {
            nativeLoad(path, nCtx, nThreads)
        } catch (e: IllegalStateException) {
            throw LlamaException(e.message ?: "falha ao carregar o modelo", e)
        }
    }

    fun free(handle: Long) = nativeFree(handle)

    /** Tokens de [text] pelo vocabulário carregado; negativo se a ponte não conseguiu contar. */
    fun countTokens(
        handle: Long,
        text: String,
    ): Int = nativeCountTokens(handle, text)

    /** Devolve `[promptTokens, generatedTokens]`. [temperature] <= 0 = amostragem gulosa. */
    fun generate(
        handle: Long,
        prompt: String,
        maxTokens: Int,
        temperature: Float,
        grammar: String?,
        seed: Int,
        sink: PieceSink,
    ): IntArray =
        try {
            nativeGenerate(handle, prompt, maxTokens, temperature, grammar, seed, sink)
        } catch (e: IllegalStateException) {
            throw LlamaException(e.message ?: "falha na geração", e)
        }

    private external fun nativeBridgeVersion(): Int

    private external fun nativeHasLlama(): Int

    private external fun nativeLoad(
        path: String,
        nCtx: Int,
        nThreads: Int,
    ): Long

    private external fun nativeFree(handle: Long)

    private external fun nativeCountTokens(
        handle: Long,
        text: String,
    ): Int

    private external fun nativeGenerate(
        handle: Long,
        prompt: String,
        maxTokens: Int,
        temperature: Float,
        grammar: String?,
        seed: Int,
        sink: PieceSink,
    ): IntArray
}

/** Retorno de chamada da ponte nativa: recebe pedaços de texto UTF-8 completos; devolver false interrompe a geração. */
fun interface PieceSink {
    fun onPiece(bytes: ByteArray): Boolean
}
