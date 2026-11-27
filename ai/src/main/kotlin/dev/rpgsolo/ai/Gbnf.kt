package dev.rpgsolo.ai

/**
 * Roadmap do motor local, submódulo 5.4.1: leitor e verificador de gramáticas GBNF (o formato do llama.cpp) em Kotlin
 * puro. Serve a dois fins sem depender do llama.cpp: conferir que a gramática gerada está bem formada (regras
 * definidas, sem duplicatas, `root` presente) e dizer se um texto é aceito por ela. Os testes e a bateria da 5.4.2 usam
 * isso para medir "o JSON cabe na gramática" sem o motor nativo. O motor real aplica a MESMA gramática, em texto.
 *
 * Subconjunto aceito, o mesmo que as gramáticas deste projeto usam: literais `"..."`, classes `[a-z]`/`[^"]`,
 * referências a regras, grupos `( )`, alternância `|` e os sufixos `*`, `+`, `?`; comentários `#`. Não há repetição por
 * chaves (`{m,n}`): ela só existe em versões recentes do llama.cpp e a versão fixada ainda não foi escolhida (5.1.2).
 * Escapes: `\n \t \r \\ \" \] \[ \- \^ \xNN \uNNNN`.
 */
class Gbnf private constructor(
    private val rules: Map<String, Node>,
    private val duplicates: List<String>,
) {
    internal sealed interface Node {
        data class Lit(val text: String) : Node

        /** Classe de caracteres; [ranges] são pares inclusivos de códigos. */
        data class Cls(val negated: Boolean, val ranges: List<IntRange>) : Node

        data class Ref(val name: String) : Node

        data class Seq(val items: List<Node>) : Node

        data class Alt(val options: List<Node>) : Node

        data class Rep(val item: Node, val min: Int, val unbounded: Boolean) : Node
    }

    /** Nomes das regras definidas. */
    val ruleNames: Set<String> get() = rules.keys

    /** Problemas de forma: `root` ausente, regra duplicada ou referência a regra não definida. Vazio = bem formada. */
    fun problems(): List<String> {
        val out = mutableListOf<String>()
        if (ROOT !in rules) out += "regra 'root' ausente"
        duplicates.forEach { out += "regra '$it' definida mais de uma vez" }
        rules.forEach { (name, node) ->
            refs(node).filter { it !in rules }.distinct().forEach { out += "regra '$name' usa '$it', que não está definida" }
        }
        return out
    }

    /** true se [text] inteiro é aceito pela regra [rule] (por padrão `root`). */
    fun matches(
        text: String,
        rule: String = ROOT,
    ): Boolean {
        if (rule !in rules) return false
        return text.length in ends(Node.Ref(rule), text, setOf(0), 0)
    }

    private fun refs(n: Node): List<String> =
        when (n) {
            is Node.Ref -> listOf(n.name)
            is Node.Seq -> n.items.flatMap(::refs)
            is Node.Alt -> n.options.flatMap(::refs)
            is Node.Rep -> refs(n.item)
            else -> emptyList()
        }

    /** Posições finais possíveis ao casar [n] a partir de cada posição de [from] (busca por conjuntos, sem retrocesso exponencial). */
    private fun ends(
        n: Node,
        s: String,
        from: Set<Int>,
        depth: Int,
    ): Set<Int> {
        if (from.isEmpty()) return from
        if (depth > MAX_DEPTH) throw IllegalStateException("gramática com recursão à esquerda ou profunda demais")
        return when (n) {
            is Node.Lit -> from.filter { s.startsWith(n.text, it) }.map { it + n.text.length }.toSet()
            is Node.Cls -> from.filter { it < s.length && n.accepts(s[it].code) }.map { it + 1 }.toSet()
            is Node.Ref -> ends(rules[n.name] ?: return emptySet(), s, from, depth + 1)
            is Node.Seq -> n.items.fold(from) { acc, item -> ends(item, s, acc, depth + 1) }
            is Node.Alt -> n.options.flatMapTo(mutableSetOf()) { ends(it, s, from, depth + 1) }
            is Node.Rep -> {
                var cur = from
                repeat(n.min) { cur = ends(n.item, s, cur, depth + 1) }
                if (!n.unbounded) {
                    // `?`: zero ou uma vez (min = 0, não ilimitado).
                    if (n.min == 0) cur + ends(n.item, s, cur, depth + 1) else cur
                } else {
                    var all = cur
                    var frontier = cur
                    while (frontier.isNotEmpty()) {
                        val next = ends(n.item, s, frontier, depth + 1) - all
                        all = all + next
                        frontier = next
                    }
                    all
                }
            }
        }
    }

    private fun Node.Cls.accepts(code: Int): Boolean = ranges.any { code in it } != negated

    companion object {
        const val ROOT = "root"
        private const val MAX_DEPTH = 4000
        private val ATOM_STARTS = setOf(T.STR, T.CLS, T.NCLS, T.ID, T.OPEN)

        /** Lê o texto GBNF. Lança [IllegalArgumentException] em erro de sintaxe (com a posição aproximada). */
        fun parse(text: String): Gbnf {
            val p = Parser(Lexer(text).tokens())
            return p.grammar()
        }

        private enum class T { STR, CLS, NCLS, ID, BAR, OPEN, CLOSE, STAR, PLUS, OPT, DEF, EOF }

        private data class Tok(val t: T, val text: String = "", val ranges: List<IntRange> = emptyList(), val pos: Int = 0)

        private class Lexer(private val s: String) {
            private var i = 0

            fun tokens(): List<Tok> {
                val out = mutableListOf<Tok>()
                while (true) {
                    skip()
                    if (i >= s.length) break
                    val start = i
                    val c = s[i]
                    when {
                        c == '"' -> out += Tok(T.STR, literal(), pos = start)
                        c == '[' -> out += cls(start)
                        c == '|' -> out += single(T.BAR)
                        c == '(' -> out += single(T.OPEN)
                        c == ')' -> out += single(T.CLOSE)
                        c == '*' -> out += single(T.STAR)
                        c == '+' -> out += single(T.PLUS)
                        c == '?' -> out += single(T.OPT)
                        s.startsWith("::=", i) -> out += Tok(T.DEF, pos = start).also { i += 3 }
                        c.isLetterOrDigit() || c == '-' || c == '_' -> {
                            while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '-' || s[i] == '_')) i++
                            out += Tok(T.ID, s.substring(start, i), pos = start)
                        }
                        else -> fail("caractere inesperado '$c'", start)
                    }
                }
                out += Tok(T.EOF, pos = s.length)
                return out
            }

            private fun single(t: T): Tok = Tok(t, pos = i).also { i++ }

            private fun skip() {
                while (i < s.length) {
                    when {
                        s[i].isWhitespace() -> i++
                        s[i] == '#' -> while (i < s.length && s[i] != '\n') i++
                        else -> return
                    }
                }
            }

            private fun escape(): Int {
                // s[i] é a barra invertida.
                i++
                if (i >= s.length) fail("escape incompleto", i)
                val c = s[i++]
                return when (c) {
                    'n' -> '\n'.code
                    't' -> '\t'.code
                    'r' -> '\r'.code
                    'x' -> hex(2)
                    'u' -> hex(4)
                    '\\', '"', ']', '[', '-', '^' -> c.code
                    else -> fail("escape desconhecido '\\$c'", i - 1)
                }
            }

            private fun hex(n: Int): Int {
                if (i + n > s.length) fail("escape hexadecimal incompleto", i)
                val v = s.substring(i, i + n).toIntOrNull(16) ?: fail("escape hexadecimal inválido", i)
                i += n
                return v
            }

            private fun literal(): String {
                i++ // abre aspas
                val sb = StringBuilder()
                while (true) {
                    if (i >= s.length) fail("literal sem aspas de fechamento", i)
                    when (s[i]) {
                        '"' -> {
                            i++
                            return sb.toString()
                        }
                        '\\' -> sb.appendCodePoint(escape())
                        '\n' -> fail("quebra de linha dentro de literal", i)
                        else -> sb.append(s[i++])
                    }
                }
            }

            private fun cls(start: Int): Tok {
                i++ // abre colchete
                val neg = i < s.length && s[i] == '^'
                if (neg) i++
                val ranges = mutableListOf<IntRange>()
                while (true) {
                    if (i >= s.length) fail("classe sem ']'", start)
                    if (s[i] == ']') {
                        i++
                        break
                    }
                    val lo = classChar()
                    if (i + 1 < s.length && s[i] == '-' && s[i + 1] != ']') {
                        i++
                        val hi = classChar()
                        if (hi < lo) fail("intervalo invertido na classe", i)
                        ranges += lo..hi
                    } else {
                        ranges += lo..lo
                    }
                }
                if (ranges.isEmpty() && !neg) fail("classe vazia", start)
                return Tok(if (neg) T.NCLS else T.CLS, ranges = ranges, pos = start)
            }

            private fun classChar(): Int {
                if (i >= s.length) fail("classe incompleta", i)
                return if (s[i] == '\\') escape() else s[i++].code
            }

            private fun fail(
                msg: String,
                pos: Int,
            ): Nothing = throw IllegalArgumentException("GBNF: $msg (posição $pos)")
        }

        private class Parser(private val toks: List<Tok>) {
            private var k = 0
            private val rules = LinkedHashMap<String, Node>()
            private val dups = mutableListOf<String>()

            private fun peek(o: Int = 0) = toks[minOf(k + o, toks.lastIndex)]

            private fun fail(
                msg: String,
                t: Tok = peek(),
            ): Nothing = throw IllegalArgumentException("GBNF: $msg (posição ${t.pos})")

            fun grammar(): Gbnf {
                while (peek().t != T.EOF) {
                    val id = peek()
                    if (id.t != T.ID || peek(1).t != T.DEF) fail("esperava 'nome ::=' no início da regra")
                    k += 2
                    val body = alt()
                    if (id.text in rules) dups += id.text else rules[id.text] = body
                }
                return Gbnf(rules, dups)
            }

            private fun alt(): Node {
                val options = mutableListOf(seq())
                while (peek().t == T.BAR) {
                    k++
                    options += seq()
                }
                return if (options.size == 1) options[0] else Node.Alt(options)
            }

            /** Uma sequência termina em `|`, `)`, fim, ou no início da próxima regra (`ID ::=`). */
            private fun seq(): Node {
                val items = mutableListOf<Node>()
                while (true) {
                    val t = peek()
                    val endsHere =
                        t.t == T.BAR || t.t == T.CLOSE || t.t == T.EOF || (t.t == T.ID && peek(1).t == T.DEF)
                    if (endsHere) break
                    items += suffixed(atom())
                }
                return if (items.size == 1) items[0] else Node.Seq(items)
            }

            private fun atom(): Node {
                val t = peek()
                if (t.t !in ATOM_STARTS) fail("elemento inesperado")
                k++
                return when (t.t) {
                    T.STR -> Node.Lit(t.text)
                    T.CLS -> Node.Cls(false, t.ranges)
                    T.NCLS -> Node.Cls(true, t.ranges)
                    T.ID -> Node.Ref(t.text)
                    else -> {
                        val inner = alt()
                        if (peek().t != T.CLOSE) fail("grupo sem ')'")
                        k++
                        inner
                    }
                }
            }

            private fun suffixed(n: Node): Node {
                var cur = n
                while (true) {
                    cur =
                        when (peek().t) {
                            T.STAR -> Node.Rep(cur, min = 0, unbounded = true)
                            T.PLUS -> Node.Rep(cur, min = 1, unbounded = true)
                            T.OPT -> Node.Rep(cur, min = 0, unbounded = false)
                            else -> return cur
                        }
                    k++
                }
            }
        }
    }
}
