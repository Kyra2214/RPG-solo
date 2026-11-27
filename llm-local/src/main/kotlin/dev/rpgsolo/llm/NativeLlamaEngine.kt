package dev.rpgsolo.llm

import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * 5.1.2: motor real (llama.cpp via JNI). Abre o GGUF em [modelPath]; [generate] aplica temperatura, gramática GBNF e
 * sequências de parada ([StopFilter]); [countTokens] usa o vocabulário do modelo (6.2.1). Implementa [UnloadableEngine]
 * para o descarregamento sob demanda (5.2.2). Lança [LlamaException] em qualquer falha nativa.
 *
 * O prefixo comum com a geração anterior é reaproveitado no KV cache dentro da ponte nativa, de modo que
 * [GenParams.reusablePrefix] não precisa de tratamento aqui. Suposição: o contexto é fixo em [N_CTX].
 */
class NativeLlamaEngine private constructor(
    private val bridge: Bridge,
    private val handle: Long,
    private val seedSource: () -> Int,
) : UnloadableEngine, TokenizingEngine {
    /** Costura sobre [NativeBridge] para testar a lógica Kotlin sem biblioteca nativa. */
    interface Bridge {
        fun free(handle: Long)

        fun countTokens(
            handle: Long,
            text: String,
        ): Int

        fun generate(
            handle: Long,
            prompt: String,
            maxTokens: Int,
            temperature: Float,
            grammar: String?,
            seed: Int,
            sink: PieceSink,
        ): IntArray
    }

    private val lock = ReentrantReadWriteLock()
    private var closed = false

    override fun generate(
        prompt: String,
        params: GenParams,
        onToken: (String) -> Boolean,
    ): GenResult =
        lock.read {
            if (closed) throw LlamaException("motor já descarregado")
            val filter = StopFilter(params.stop)
            val out = StringBuilder()
            // Pedaços UTF-8 completos chegam da ponte; a decodificação é segura em fronteira de caractere.
            val sink =
                PieceSink { bytes ->
                    val safe = filter.feed(String(bytes, Charsets.UTF_8))
                    var keepGoing = true
                    if (safe.isNotEmpty()) {
                        out.append(safe)
                        keepGoing = onToken(safe)
                    }
                    keepGoing && !filter.stopped
                }
            val counts =
                bridge.generate(
                    handle,
                    prompt,
                    params.maxTokens,
                    (params.temperature ?: 0.0).toFloat(),
                    params.grammar?.takeIf { it.isNotBlank() },
                    seedSource(),
                    sink,
                )
            val tail = filter.flush()
            if (tail.isNotEmpty()) {
                out.append(tail)
                onToken(tail)
            }
            GenResult(out.toString(), counts.getOrElse(0) { 0 }, counts.getOrElse(1) { 0 })
        }

    override fun countTokens(text: String): Int =
        lock.read {
            if (closed) throw LlamaException("motor já descarregado")
            val n = bridge.countTokens(handle, text)
            if (n < 0) throw LlamaException("a ponte nativa não conseguiu contar tokens")
            n
        }

    override fun close() {
        lock.write {
            if (closed) return
            closed = true
            bridge.free(handle)
        }
    }

    companion object {
        /** Contexto fixo: cabe o prompt do narrador local (≈1500 tokens) mais a resposta (≤ 260) com folga. */
        const val N_CTX = 4096

        /**
         * Fábrica do motor real para o [ModelManager], ou null se esta build não tem llama.cpp (biblioteca ausente,
         * ABI sem suporte ou compilada sem o llama.cpp): então o modelo fica guardado e o jogo segue nas frases-modelo.
         */
        fun openerIfAvailable(): ((String) -> UnloadableEngine)? {
            val st = NativeBridge.status()
            return if (st is NativeStatus.Ready && st.hasLlama) { path -> open(path) } else null
        }

        /** Abre o modelo com a ponte real. Lança [LlamaException] se o nativo ou o arquivo falharem. */
        fun open(
            path: String,
            threads: Int = defaultThreads(),
        ): NativeLlamaEngine {
            val handle = NativeBridge.load(path, N_CTX, threads)
            return NativeLlamaEngine(RealBridge, handle) { System.nanoTime().toInt() }
        }

        internal fun withBridge(
            bridge: Bridge,
            handle: Long,
            seed: () -> Int = { 0 },
        ) = NativeLlamaEngine(bridge, handle, seed)

        /** Metade dos núcleos (mínimo 2, máximo 6): deixa folga para a interface e evita estrangulamento térmico. */
        fun defaultThreads(): Int = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 6)

        private object RealBridge : Bridge {
            override fun free(handle: Long) = NativeBridge.free(handle)

            override fun countTokens(
                handle: Long,
                text: String,
            ) = NativeBridge.countTokens(handle, text)

            override fun generate(
                handle: Long,
                prompt: String,
                maxTokens: Int,
                temperature: Float,
                grammar: String?,
                seed: Int,
                sink: PieceSink,
            ) = NativeBridge.generate(handle, prompt, maxTokens, temperature, grammar, seed, sink)
        }
    }
}
