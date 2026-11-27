package dev.rpgsolo.llm

/** Parâmetros de uma geração local (5.2.1). */
data class GenParams(
    val maxTokens: Int,
    val temperature: Double? = null,
    /** Restringe a saída a JSON. Na 5.4.1 o provedor traduz isso numa [grammar] (qualquer objeto JSON, se não houver outra). */
    val jsonMode: Boolean = false,
    /**
     * 5.4.1: gramática GBNF que o motor aplica na amostragem (só tokens aceitos pela gramática). null = texto livre.
     * O motor real (5.1.2) recebe o texto e o entrega ao llama.cpp; o motor falso dos testes só o registra.
     */
    val grammar: String? = null,
    /** Sequências que encerram a geração (ex.: `<|im_end|>`). Não entram no texto devolvido. */
    val stop: List<String> = emptyList(),
    /**
     * Início fixo do prompt (a mensagem de sistema renderizada). Se o motor guardou o KV cache desse mesmo texto na
     * geração anterior, pode pular a avaliação dele; se não bater, avalia tudo. Vazio = sem reaproveitamento.
     */
    val reusablePrefix: String = "",
)

/** Resultado de uma geração: [text] sem as sequências de parada e a contagem de tokens. */
data class GenResult(
    val text: String,
    val promptTokens: Int,
    val generatedTokens: Int,
)

/** Falha da inferência local (modelo ausente, contexto cheio, erro nativo). */
class LlamaException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Motor de inferência local. A implementação real (JNI + llama.cpp) vem da 5.1.2; o [LocalLlmProvider] só conhece
 * esta interface, o que permite testar o contrato com um motor falso. Um motor não é seguro para uso concorrente:
 * o provedor serializa as chamadas numa thread própria.
 */
interface LlamaEngine {
    /**
     * Gera a continuação de [prompt]. Chama [onToken] a cada pedaço de texto novo (incremental); se [onToken] devolver
     * false, a geração para e devolve o que já foi gerado. Lança [LlamaException] em falha.
     */
    fun generate(
        prompt: String,
        params: GenParams,
        onToken: (String) -> Boolean,
    ): GenResult
}

/** Motor que ocupa memória nativa e pode ser descarregado (5.2.2). [close] libera o modelo e o KV cache. */
interface UnloadableEngine : LlamaEngine, AutoCloseable
