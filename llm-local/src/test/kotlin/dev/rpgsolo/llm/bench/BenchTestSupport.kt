package dev.rpgsolo.llm.bench

import dev.rpgsolo.llm.GenParams
import dev.rpgsolo.llm.GenResult
import dev.rpgsolo.llm.LlamaEngine
import dev.rpgsolo.llm.LlamaException
import java.util.concurrent.atomic.AtomicLong

/** 5.4.2 (escrito, não executado): motor falso que responde com texto pronto, sem JNI. */
class BenchFakeEngine(
    private val responder: (prompt: String) -> String = { GOOD },
    private val failWith: Exception? = null,
) : LlamaEngine, AutoCloseable {
    val prompts = mutableListOf<String>()
    val params = mutableListOf<GenParams>()
    var closed = false

    override fun generate(
        prompt: String,
        params: GenParams,
        onToken: (String) -> Boolean,
    ): GenResult {
        prompts += prompt
        this.params += params
        failWith?.let { throw it }
        val text = responder(prompt)
        onToken(text)
        return GenResult(text, promptTokens = 100, generatedTokens = 20)
    }

    override fun close() {
        closed = true
    }

    companion object {
        const val GOOD =
            """{"narracao":"A estrada segue silenciosa entre as árvores. Você sente o frio da manhã na pele. O que você faz?","intencoes":[]}"""
    }
}

/** Relógio falso: cada leitura avança 5 ms (seguro entre threads). */
class BenchFakeClock(private val stepNanos: Long = 5_000_000L) : () -> Long {
    private val t = AtomicLong(0)

    override fun invoke(): Long = t.addAndGet(stepNanos)
}

fun benchEngines(vararg engines: Pair<BenchModel, LlamaEngine>): BenchEngineProvider {
    val map = engines.toMap()
    return BenchEngineProvider { m -> map[m] ?: throw LlamaException("sem motor para ${m.id}") }
}
