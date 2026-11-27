package dev.rpgsolo.llm

/**
 * 5.1.2: aplica as sequências de parada ([GenParams.stop]) ao texto que chega aos pedaços. Guarda o final que ainda pode
 * ser o começo de uma sequência de parada e só o libera quando fica claro que não é. Ao achar uma sequência, o texto dela
 * e o que vem depois são descartados e [stopped] fica verdadeiro. Sem estado nativo: testável na JVM.
 */
class StopFilter(stops: List<String>) {
    private val stops = stops.filter { it.isNotEmpty() }
    private val hold = StringBuilder()

    var stopped: Boolean = false
        private set

    /** Texto seguro para entregar agora (pode ser vazio). */
    fun feed(piece: String): String {
        if (stopped) return ""
        hold.append(piece)
        val text = hold.toString()
        val hit = stops.map { text.indexOf(it) }.filter { it >= 0 }.minOrNull()
        if (hit != null) {
            stopped = true
            hold.setLength(0)
            return text.substring(0, hit)
        }
        // Segura o maior sufixo de [text] que seja prefixo próprio de alguma sequência de parada.
        var keep = 0
        for (s in stops) {
            val max = minOf(s.length - 1, text.length)
            for (k in max downTo keep + 1) {
                if (text.endsWith(s.substring(0, k))) {
                    keep = k
                    break
                }
            }
        }
        hold.setLength(0)
        hold.append(text, text.length - keep, text.length)
        return text.substring(0, text.length - keep)
    }

    /** Fim da geração sem parada: libera o que estava retido (não era sequência de parada completa). */
    fun flush(): String {
        if (stopped) return ""
        val rest = hold.toString()
        hold.setLength(0)
        return rest
    }
}
