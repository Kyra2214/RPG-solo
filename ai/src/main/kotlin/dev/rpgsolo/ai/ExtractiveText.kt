package dev.rpgsolo.ai

/** 4.4.2: recortes de texto sem IA (extrativos) para a retomada e o resumo de capítulo. */
object ExtractiveText {
    private val SENTENCE_END = Regex("(?<=[.!?…])\\s+")

    /** Colapsa espaços e quebras de linha em um espaço só. */
    fun collapse(text: String): String = text.replace(Regex("\\s+"), " ").trim()

    /**
     * Primeiras frases do texto, até [maxChars] caracteres. Sempre devolve pelo menos a primeira frase (cortada em
     * [maxChars] com reticências se ela sozinha passar do limite). Texto em branco devolve string vazia.
     */
    fun lead(
        text: String,
        maxChars: Int = 160,
    ): String {
        val clean = collapse(text)
        if (clean.isEmpty()) return ""
        val sentences = clean.split(SENTENCE_END).filter { it.isNotBlank() }
        val out = StringBuilder()
        for (s in sentences) {
            val next = if (out.isEmpty()) s else "$out $s"
            if (next.length > maxChars) break
            out.clear()
            out.append(next)
        }
        if (out.isNotEmpty()) return out.toString()
        val first = sentences.first()
        return first.take((maxChars - 1).coerceAtLeast(1)).trimEnd() + "…"
    }
}
