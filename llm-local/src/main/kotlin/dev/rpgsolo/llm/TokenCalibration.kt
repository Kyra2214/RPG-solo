package dev.rpgsolo.llm

/**
 * 6.2.1: razão real de caracteres por token do modelo local, aprendida das gerações já feitas (`GenResult.promptTokens`
 * é a contagem do tokenizer do próprio modelo). Média móvel exponencial; vale entre [MIN_RATIO] e [MAX_RATIO].
 * Serve quando o motor ainda não sabe contar texto avulso ([TokenizingEngine]); antes da primeira geração é null.
 */
class TokenCalibration(private val alpha: Double = 0.3) {
    private var ratio: Double? = null

    @Synchronized
    fun observe(
        chars: Int,
        tokens: Int,
    ) {
        if (chars <= 0 || tokens <= 0) return
        val sample = (chars.toDouble() / tokens).coerceIn(MIN_RATIO, MAX_RATIO)
        ratio = ratio?.let { it + alpha * (sample - it) } ?: sample
    }

    @Synchronized
    fun charsPerToken(): Double? = ratio

    /** null enquanto não houve nenhuma observação. */
    fun estimate(text: String): Int? = charsPerToken()?.let { kotlin.math.ceil(text.length / it).toInt() }

    companion object {
        const val MIN_RATIO = 1.0
        const val MAX_RATIO = 8.0
    }
}

/**
 * 6.2.1: motor que sabe contar os tokens de um texto com o vocabulário do modelo carregado. A implementação real é
 * a chamada de tokenização do llama.cpp na ponte JNI (5.1.2, pendente). ASSUMINDO: a tokenização só lê o vocabulário
 * e pode ser chamada enquanto outra geração roda; se o motor não puder, deve devolver ou lançar e o contador cai na
 * calibração.
 */
interface TokenizingEngine {
    fun countTokens(text: String): Int
}
