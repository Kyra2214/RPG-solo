package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiError
import dev.rpgsolo.ai.AiProvider
import dev.rpgsolo.ai.AiRequest
import dev.rpgsolo.ai.AiResponse
import dev.rpgsolo.ai.AiUsage
import dev.rpgsolo.ai.CancelToken
import dev.rpgsolo.ai.JsonGrammar
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 5.2.1: provedor de IA local sobre um [LlamaEngine]. A geração roda numa thread própria e única (o contexto nativo não
 * é concorrente); quem chama bloqueia, como nos demais provedores. Cancelamento no mesmo contrato do `CancelToken`:
 * o token da thread de quem chama, ao ser cancelado, para a geração entre tokens e a chamada lança
 * [CancellationException] (que não é [AiError] e não é repetida). Falhas do motor viram [AiError] para o
 * `NarratorRouter` cair no próximo narrador (D5). O streaming entrega pedaços incrementais, como os provedores de API.
 */
class LocalLlmProvider(
    private val engine: LlamaEngine,
    private val template: PromptTemplate = ChatMlTemplate,
    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor { r -> Thread(r, "rpgsolo-llm").apply { isDaemon = true } },
) : AiProvider {
    override val name: String get() = "local-llm"

    override fun complete(request: AiRequest): AiResponse = stream(request) { }

    override fun stream(
        request: AiRequest,
        onChunk: (String) -> Unit,
    ): AiResponse {
        val token = CancelToken.current()
        token?.throwIfCancelled()
        val stop = AtomicBoolean(false)
        val params =
            GenParams(
                maxTokens = request.maxTokens.coerceAtLeast(1),
                temperature = request.temperature,
                jsonMode = request.jsonMode,
                // 5.4.1: gramática do pedido (Lite) ou, se só pediu JSON, qualquer objeto JSON; sem JSON, texto livre.
                grammar = request.grammar ?: if (request.jsonMode) JsonGrammar.ANY_OBJECT else null,
                stop = template.stop,
                reusablePrefix = template.renderPrefix(request.messages),
            )
        val prompt = template.render(request.messages)
        val future =
            executor.submit<GenResult> {
                engine.generate(prompt, params) { piece ->
                    if (stop.get()) return@generate false
                    // Quem chama recebe os pedaços na thread de inferência; a interface cuida de trocar de thread.
                    onChunk(piece)
                    !stop.get()
                }
            }
        token?.attach {
            stop.set(true)
        }
        try {
            val result = future.get()
            token?.throwIfCancelled()
            return AiResponse(result.text, AiUsage(inputTokens = result.promptTokens, outputTokens = result.generatedTokens))
        } catch (e: ExecutionException) {
            throw when (val c = e.cause) {
                is LlamaException -> AiError.BadResponse(c.message ?: "falha do modelo local")
                is AiError -> c
                is CancellationException -> c
                else -> AiError.BadResponse("erro inesperado no modelo local: ${c?.message ?: e.message}")
            }
        } catch (e: InterruptedException) {
            stop.set(true)
            future.cancel(true)
            Thread.currentThread().interrupt()
            throw CancellationException("operação cancelada")
        } finally {
            token?.attach(null)
        }
    }
}
