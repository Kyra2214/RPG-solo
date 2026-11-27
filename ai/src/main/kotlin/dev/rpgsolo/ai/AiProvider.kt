package dev.rpgsolo.ai

/** Fase 6.1.1: contrato único para qualquer provedor de IA. O motor nunca sabe qual provedor está por trás. */
enum class Role(val wire: String) { SYSTEM("system"), USER("user"), ASSISTANT("assistant") }

data class AiMessage(val role: Role, val content: String)

data class AiRequest(
    val messages: List<AiMessage>,
    val maxTokens: Int = 1000,
    val temperature: Double? = null,
    /** Pede saída em JSON, quando o provedor suporta. A validação do formato é sempre feita por nós. */
    val jsonMode: Boolean = false,
    /**
     * 5.4.1: gramática GBNF que restringe a saída (só o modelo local a aplica; provedores de API ignoram). Quando
     * presente, vale mais que [jsonMode]. null = sem gramática própria.
     */
    val grammar: String? = null,
)

data class AiUsage(
    /** Tokens de entrada fora dos campos separados de cache; provedores sem cache reportam tudo aqui. */
    val inputTokens: Int,
    val outputTokens: Int,
    val cacheReadInputTokens: Int = 0,
    val cacheCreationInputTokens: Int = 0,
)

data class AiResponse(val text: String, val usage: AiUsage? = null)

/** Erros claros para o jogador (6.2.3). [retryable] = vale tentar de novo sem mudar nada. */
sealed class AiError(message: String, val retryable: Boolean) : Exception(message) {
    class NoInternet(detail: String = "") :
        AiError("Sem conexão com a internet" + if (detail.isBlank()) "." else " ($detail).", true)

    class InvalidKey : AiError("Chave de API inválida ou sem permissão. Confira a chave nas configurações.", false)

    class RateLimited(val retryAfterMs: Long? = null) :
        AiError("Limite de requisições do provedor excedido. Aguarde um pouco.", true)

    class ServerError(val status: Int) : AiError("O provedor de IA falhou (HTTP $status).", true)

    class BadRequest(detail: String) : AiError("O provedor recusou o pedido: $detail", false)

    /** 6.1.2: o teto diário de requisições externas definido pelo jogador acabou; nenhuma chamada de rede foi feita. */
    class QuotaReached(val limit: Int) :
        AiError("Limite diário de requisições externas atingido ($limit). O jogo segue no narrador local.", false)

    class BadResponse(detail: String) : AiError("Resposta do provedor ilegível: $detail", false)
}

interface AiProvider {
    val name: String

    /** Bloqueia até ter a resposta. Lança [AiError] em qualquer falha; nunca altera o estado do jogo. */
    fun complete(request: AiRequest): AiResponse

    /** Streaming (6.1.1). Implementação padrão: entrega a resposta inteira de uma vez. */
    fun stream(
        request: AiRequest,
        onChunk: (String) -> Unit,
    ): AiResponse = complete(request).also { onChunk(it.text) }
}

/**
 * 6.2.1: contagem de tokens de um modelo concreto (o local registrado em `:llm-local`). Devolve null quando não há
 * como contar agora (modelo descarregado e sem calibração); quem chama usa então a estimativa padrão.
 */
fun interface TokenCounter {
    fun count(text: String): Int?
}

/** Estimativa grosseira (~4 caracteres por token) para orçamento e custo (6.2.4, 7.2.4). */
object TokenEstimator {
    /** Contador do modelo local, registrado e removido por `LocalLlm`. Não serve para provedores externos. */
    @Volatile var localCounter: TokenCounter? = null

    fun estimate(text: String): Int = (text.length + 3) / 4

    fun estimate(request: AiRequest): Int = request.messages.sumOf { estimate(it.content) }

    /** Tokens de [text] no modelo local, se houver contador que responda; senão a estimativa padrão. Nunca lança. */
    fun estimateLocal(text: String): Int = runCatching { localCounter?.count(text) }.getOrNull()?.coerceAtLeast(0) ?: estimate(text)

    fun estimateLocal(request: AiRequest): Int = request.messages.sumOf { estimateLocal(it.content) }
}
